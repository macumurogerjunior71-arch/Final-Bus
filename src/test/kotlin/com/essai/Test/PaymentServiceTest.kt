package com.essai.Test

import com.essai.Test.entity.*
import com.essai.Test.repository.BookingRepository
import com.essai.Test.repository.PaymentRepository
import com.essai.Test.repository.TicketRepository
import com.essai.Test.service.GatewayCheck
import com.essai.Test.service.MockIhelaGateway
import com.essai.Test.service.PaymentGateway
import com.essai.Test.service.PaymentService
import com.essai.Test.service.TicketService
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.time.Duration
import java.time.Instant
import java.util.Optional
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PaymentServiceTest {
    private val payments = mock(PaymentRepository::class.java)
    private val bookings = mock(BookingRepository::class.java)

    private val user = User("P", "+25779382789", "x", Role.PASSENGER, id = 1)
    private val trip = Trip(Route(City.BUJUMBURA, City.NGOZI, id = 1), Instant.now().plus(Duration.ofDays(1)), 12_000, 30, id = 5)
    private val booking = Booking(user, trip, 12, expiresAt = Instant.now().plus(Duration.ofMinutes(10)), id = 9)
    private val saved = mutableMapOf<String, Payment>()
    private val tickets = mock(TicketRepository::class.java)
    private val issued = mutableListOf<Ticket>()
    private val ticketService = TicketService(tickets, "test-ticket-secret-at-least-32-bytes-long")

    init {
        `when`(bookings.findById(9L)).thenReturn(Optional.of(booking))
        `when`(bookings.findWithUserAndTrip(9L)).thenReturn(booking)
        `when`(tickets.save(any(Ticket::class.java))).thenAnswer { (it.arguments[0] as Ticket).also { t -> issued += t } }
        `when`(payments.save(any(Payment::class.java))).thenAnswer {
            (it.arguments[0] as Payment).apply { if (id == null) id = 100; saved[merchantReference] = this }
        }
        `when`(payments.findByMerchantReference(anyString())).thenAnswer { saved[it.arguments[0]] }
        `when`(bookings.markPaid(9L)).thenAnswer { booking.status = BookingStatus.PAID; 1 }
    }

    private fun service(gateway: PaymentGateway = MockIhelaGateway()) = PaymentService(payments, bookings, gateway, ticketService)

    @Test
    fun `pay then callback marks the booking paid`() {
        val svc = service()
        val p = svc.start(1, 9)
        assertEquals(PaymentStatus.PENDING, p.status)
        assertEquals(12_000, p.amount)

        assertEquals(PaymentStatus.SUCCESS, svc.confirm(p.merchantReference).status)
        assertEquals(BookingStatus.PAID, booking.status)

        // Exactly one ticket, with a signature only the server's key produces.
        assertEquals(1, issued.size)
        assertTrue(ticketService.isAuthentic(issued[0].code, issued[0].signature))
    }

    @Test
    fun `callback with a made-up reference changes nothing`() {
        val e = assertFailsWith<ResponseStatusException> { service().confirm("BUS-forged") }
        assertEquals(HttpStatus.NOT_FOUND, e.statusCode)
        assertEquals(BookingStatus.PENDING, booking.status)
    }

    @Test
    fun `callback is ignored when the gateway says it was not paid`() {
        val gateway = mock(PaymentGateway::class.java)
        `when`(gateway.requestPayment(anyString(), anyLong(), anyString(), anyString())).thenReturn("REF")
        `when`(gateway.check(anyString())).thenReturn(GatewayCheck(PaymentStatus.FAILED))
        val svc = service(gateway)

        val p = svc.start(1, 9)
        assertEquals(PaymentStatus.FAILED, svc.confirm(p.merchantReference).status)
        assertEquals(BookingStatus.PENDING, booking.status)
    }

    @Test
    fun `wrong amount from the provider is not accepted`() {
        val gateway = mock(PaymentGateway::class.java)
        `when`(gateway.requestPayment(anyString(), anyLong(), anyString(), anyString())).thenReturn("REF")
        `when`(gateway.check(anyString())).thenReturn(GatewayCheck(PaymentStatus.SUCCESS, 100))
        val svc = service(gateway)

        val p = svc.start(1, 9)
        assertEquals(PaymentStatus.FAILED, svc.confirm(p.merchantReference).status)
        assertEquals(BookingStatus.PENDING, booking.status)
    }

    @Test
    fun `someone else's booking can't be paid`() {
        val e = assertFailsWith<ResponseStatusException> { service().start(2, 9) }
        assertEquals(HttpStatus.NOT_FOUND, e.statusCode)
    }
}
