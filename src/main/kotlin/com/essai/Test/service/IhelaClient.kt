package com.essai.Test.service

import com.essai.Test.exception.IhelaException
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.util.LinkedMultiValueMap
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import org.springframework.web.client.RestClientResponseException
import org.springframework.web.client.body
import java.time.Instant

/**
 * Vizion Bank Switch (iHela IPS) merchant API, per ips-integration-api-guide.pdf v1.5.
 * Collecting a fare = "account top-up": the passenger's wallet is debited, the merchant account credited.
 */
@Component
class IhelaClient(
    @Value("\${ihela.base-url}") baseUrl: String,
    @Value("\${ihela.client-id}") private val clientId: String,
    @Value("\${ihela.client-secret}") private val clientSecret: String,
) {
    private val http = RestClient.create(baseUrl)
    private var token: String? = null
    private var tokenExpiresAt: Instant = Instant.EPOCH

    /** Finds the IPS account behind a phone/account number. Pass the result unchanged to [topUp]. */
    @Suppress("UNCHECKED_CAST")
    fun lookup(accountNumber: String): Map<String, Any?> =
        post("ips/account-lookup/", mapOf("phone_number" to accountNumber))["lookup_data"] as? Map<String, Any?>
            ?: throw IhelaException("iHela lookup returned no account for $accountNumber")

    /**
     * Asks iHela to debit the looked-up account. Returns iHela's operation reference.
     * Success only means the request was created; the money arrives later (webhook or [status]).
     */
    fun topUp(amountBif: Long, merchantReference: String, description: String, lookupData: Map<String, Any?>): String =
        post(
            "account/topup/",
            mapOf(
                "amount" to "$amountBif.00",
                "merchant_reference" to merchantReference,
                "description" to description,
                "lookup_data" to lookupData,
            ),
        )["reference"] as? String ?: throw IhelaException("iHela top-up returned no reference")

    /**
     * Current state of an operation (e.g. status = Initial / completed / failed).
     * Must be iHela's reference from [topUp]: the test switch answers "Could not find the operation" for our merchant reference, despite the guide.
     */
    fun status(reference: String): Map<String, Any?> =
        post("transaction-status/", mapOf("reference" to reference))

    @Synchronized
    private fun accessToken(): String {
        if (token == null || Instant.now().isAfter(tokenExpiresAt)) {
            val form = LinkedMultiValueMap<String, String>().apply {
                add("grant_type", "client_credentials")
                add("client_id", clientId)
                add("client_secret", clientSecret)
            }
            val body = send { http.post().uri("external/token/").contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form).retrieve().body<Map<String, Any?>>() }
            token = body["access_token"] as? String ?: throw IhelaException("iHela returned no access token")
            // Renew a minute early so a token never expires mid-request.
            tokenExpiresAt = Instant.now().plusSeconds(((body["expires_in"] as? Number)?.toLong() ?: 3600) - 60)
        }
        return token!!
    }

    @Suppress("UNCHECKED_CAST")
    private fun post(path: String, json: Any): Map<String, Any?> {
        val res = send {
            http.post().uri(path).headers { it.setBearerAuth(accessToken()) }
                .contentType(MediaType.APPLICATION_JSON).body(json).retrieve().body<Map<String, Any?>>()
        }
        if (res["success"] != true) throw IhelaException("iHela $path failed: ${res["response_message"]}", code = res["response_code"] as? String)
        return res["response_data"] as? Map<String, Any?> ?: emptyMap()
    }

    private fun send(call: () -> Map<String, Any?>?): Map<String, Any?> = try {
        call() ?: throw IhelaException("iHela returned an empty response")
    } catch (e: RestClientResponseException) {
        if (e.statusCode == HttpStatus.UNAUTHORIZED) synchronized(this) { token = null } // force a fresh token next time
        throw IhelaException("iHela HTTP ${e.statusCode.value()}: ${e.responseBodyAsString.take(300)}", e)
    } catch (e: RestClientException) {
        throw IhelaException("iHela unreachable: ${e.message}", e)
    }
}
