package com.essai.Test

import com.essai.Test.entity.PaymentStatus
import com.essai.Test.exception.IhelaException
import com.essai.Test.service.IhelaClient
import com.essai.Test.service.IhelaGateway
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

// Hits the real iHela test server; runs only when the credentials are in the environment.
@EnabledIfEnvironmentVariable(named = "IHELA_CLIENT_ID", matches = ".+")
class IhelaClientLiveTest {
    private val client = IhelaClient(
        "https://api.ihela.bi/testswitch/ihela/api/v1/",
        System.getenv("IHELA_CLIENT_ID"),
        System.getenv("IHELA_CLIENT_SECRET"),
    )
    private val gateway = IhelaGateway(client)

    @Test
    fun `test phone resolves to an iHela wallet`() {
        val lookup = client.lookup("25779382789")
        assertEquals("25779382789", lookup["account_number"])
        assertEquals("HELABIBI", lookup["bank_code"])
    }

    @Test
    fun `only phones with an IPS account pass the account check`() {
        assertEquals("IHELA", gateway.requireAccount("+25779382789"))
        val e = assertFailsWith<ResponseStatusException> { gateway.requireAccount("+25700000000") }
        assertEquals(HttpStatus.BAD_REQUEST, e.statusCode)
    }

    @Test
    fun `payment request is accepted and its status can be read back`() {
        val ref = "BUS-LIVETEST-" + System.currentTimeMillis()
        val providerRef = gateway.requestPayment(ref, 100, "+25779382789", "GoTicket live test")
        assertTrue(providerRef.isNotBlank())

        // Nobody approves it on the phone, so iHela says "Initial", which must stay PENDING (never paid).
        assertEquals(PaymentStatus.PENDING, gateway.check(providerRef).status)
    }

    @Test
    fun `unknown reference is an iHela error, not a payment`() {
        assertFailsWith<IhelaException> { gateway.check("BUS-never-sent-" + System.currentTimeMillis()) }
    }
}
