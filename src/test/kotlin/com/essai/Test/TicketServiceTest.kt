package com.essai.Test

import com.essai.Test.dto.RejectReason
import com.essai.Test.entity.*
import com.essai.Test.repository.TicketRepository
import com.essai.Test.service.TicketService
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import java.time.Duration
import java.time.Instant
import java.util.Optional
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TicketServiceTest {
    private val tickets = mock(TicketRepository::class.java)
    private val service = TicketService(tickets, "test-ticket-secret-at-least-32-bytes-long")
    private val code = "3f2b8c1e-0000-4000-8000-000000000001"

    // A paid booking on a trip leaving in 2 hours.
    private val now = Instant.parse("2026-11-21T06:00:00Z") // 08:00 in Bujumbura
    private val trip = Trip(Route(City.BUJUMBURA, City.NGOZI, id = 1), now.plus(Duration.ofHours(2)), 12_000, 30, id = 5)
    private val booking = Booking(User("Jean", "+25779000001", "x", Role.PASSENGER, id = 1), trip, 12,
        status = BookingStatus.PAID, expiresAt = now, id = 9)
    private val ticket = Ticket(booking, code, service.sign(code), id = 77)

    init {
        `when`(tickets.findForValidation(code)).thenReturn(ticket)
        // The database flips VALID -> USED once; a second attempt changes nothing.
        `when`(tickets.markUsed(eq(77L), any(Instant::class.java) ?: now)).thenAnswer {
            if (ticket.status == TicketStatus.VALID) { ticket.status = TicketStatus.USED; ticket.usedAt = it.arguments[1] as Instant; 1 } else 0
        }
        `when`(tickets.findById(77L)).thenReturn(Optional.of(ticket))
    }

    private fun qr(c: String = code, sig: String = service.sign(c)) = "$c.$sig"

    @Test
    fun `genuine signature is accepted`() {
        val sig = service.sign(code)
        assertEquals(43, sig.length)
        assertTrue(service.isAuthentic(code, sig))
    }

    @Test
    fun `forged or swapped signatures are rejected`() {
        val sig = service.sign(code)
        assertFalse(service.isAuthentic(code, sig.dropLast(1) + if (sig.last() == 'A') 'B' else 'A'))
        assertFalse(service.isAuthentic("3f2b8c1e-0000-4000-8000-000000000002", sig))
        val other = TicketService(tickets, "another-secret-that-is-32-bytes-long!!")
        assertFalse(service.isAuthentic(code, other.sign(code)))
    }

    @Test
    fun `first scan is accepted, second scan is rejected`() {
        val first = service.validate(qr(), now)
        assertTrue(first.valid)
        assertNull(first.reason)
        assertEquals(12, first.seatNumber)

        val second = service.validate(qr(), now.plusSeconds(30))
        assertFalse(second.valid)
        assertEquals(RejectReason.ALREADY_USED, second.reason)
        assertEquals(now, second.usedAt)
    }

    @Test
    fun `fake QR is rejected without a database lookup`() {
        val fake = service.validate("$code.not-the-real-signature", now)
        assertEquals(RejectReason.FORGED, fake.reason)
        assertEquals(RejectReason.FORGED, service.validate("garbage", now).reason)
        verify(tickets, never()).findForValidation(anyString())
    }

    @Test
    fun `ticket for another day is rejected and stays valid`() {
        val r = service.validate(qr(), now.plus(Duration.ofDays(1)))
        assertEquals(RejectReason.WRONG_DAY, r.reason)
        assertEquals(TicketStatus.VALID, ticket.status)
    }
}
