package com.essai.Test.service

import com.essai.Test.entity.PaymentStatus

/** What the provider says happened to a payment. [amountBif] is null if the provider doesn't report it. */
data class GatewayCheck(val status: PaymentStatus, val amountBif: Long? = null)

/**
 * A payment provider. The app's only implementation is IhelaGateway; tests swap in a fake.
 */
interface PaymentGateway {
    /**
     * Returns the name of the institution (iHela, BANCOBU, Interbank...) that [phone] pays from.
     * Throws a 400 ResponseStatusException if [phone] has no account on the network, so it could never pay.
     */
    fun requireAccount(phone: String): String

    /** Asks the provider to collect [amountBif] from [phone]. Returns the provider's own reference. */
    fun requestPayment(merchantReference: String, amountBif: Long, phone: String, description: String): String

    /** Asks the provider, server to server, what happened to the payment [requestPayment] returned [providerReference] for. The only source of truth for "paid". */
    fun check(providerReference: String): GatewayCheck
}
