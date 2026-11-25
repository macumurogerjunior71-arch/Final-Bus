package com.essai.Test.service

import com.essai.Test.entity.PaymentStatus
import com.essai.Test.exception.IhelaException
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Component
import org.springframework.web.server.ResponseStatusException

/** The real payment provider: the fare is pulled from the passenger's iHela wallet with an IPS account top-up. */
@Component
class IhelaGateway(private val client: IhelaClient) : PaymentGateway {

    override fun requireAccount(phone: String) {
        lookup(phone)
    }

    override fun requestPayment(merchantReference: String, amountBif: Long, phone: String, description: String): String =
        client.topUp(amountBif, merchantReference, description, lookup(phone))

    private fun lookup(phone: String): Map<String, Any?> = try {
        // iHela wants the number without "+" (e.g. 25779382789).
        client.lookup(phone.removePrefix("+"))
    } catch (e: IhelaException) {
        // "01" = iHela answered: no account behind this number. Anything else (down, auth) stays a 502.
        if (e.code == "01") throw ResponseStatusException(HttpStatus.BAD_REQUEST, "No iHela account for $phone. Open an iHela account with this number first.", e)
        throw e
    }

    override fun check(providerReference: String): GatewayCheck {
        val res = client.status(providerReference)
        return GatewayCheck(statusOf(res["status"] as? String), (res["amount"] as? String)?.toBigDecimalOrNull()?.toLong())
    }

    companion object {
        // Guide §8-9: settled/completed = paid; failed/expired/rejected are final. Anything else is still in flight.
        fun statusOf(ihelaStatus: String?): PaymentStatus = when (ihelaStatus?.lowercase()) {
            "completed", "settled", "success", "successful" -> PaymentStatus.SUCCESS
            "failed", "expired", "rejected", "cancelled", "canceled" -> PaymentStatus.FAILED
            else -> PaymentStatus.PENDING
        }
    }
}
