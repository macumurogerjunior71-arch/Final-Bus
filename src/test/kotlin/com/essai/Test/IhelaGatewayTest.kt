package com.essai.Test

import com.essai.Test.entity.PaymentStatus.*
import com.essai.Test.service.IhelaGateway.Companion.statusOf
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class IhelaGatewayTest {
    @Test
    fun `iHela statuses map to payment statuses`() {
        assertEquals(SUCCESS, statusOf("completed"))
        assertEquals(SUCCESS, statusOf("settled"))
        assertEquals(FAILED, statusOf("expired"))
        assertEquals(FAILED, statusOf("Rejected"))
        assertEquals(PENDING, statusOf("pending"))
        assertEquals(PENDING, statusOf(null)) // unknown never counts as paid
    }
}
