package com.essai.Test.service

import com.essai.Test.entity.PaymentStatus
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Test double for iHela (test code only, so the app can never use it): every requested payment is approved at once.
 * A reference it never issued reports FAILED, so a made-up callback still can't mark anything paid.
 * shortcut: state lives in memory and is lost on restart; fine for a mock.
 */
class MockIhelaGateway : PaymentGateway {
    private val requested = ConcurrentHashMap<String, Long>()

    override fun requireAccount(phone: String) = "IHELA" // every phone has an account here

    override fun requestPayment(merchantReference: String, amountBif: Long, phone: String, description: String): String {
        val providerReference = "MOCK-" + UUID.randomUUID()
        requested[providerReference] = amountBif
        return providerReference
    }

    override fun check(providerReference: String): GatewayCheck {
        val amount = requested[providerReference] ?: return GatewayCheck(PaymentStatus.FAILED)
        return GatewayCheck(PaymentStatus.SUCCESS, amount)
    }
}
