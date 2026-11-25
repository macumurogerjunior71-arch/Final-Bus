package com.essai.Test

import com.essai.Test.entity.*
import com.essai.Test.repository.BookingRepository
import com.essai.Test.repository.TripRepository
import com.essai.Test.repository.UserRepository
import com.essai.Test.service.BookingService
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.time.Duration
import java.time.Instant
import java.util.Optional
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class BookingServiceTest {
    private val bookings = mock(BookingRepository::class.java)
    private val trips = mock(TripRepository::class.java)
    private val users = mock(UserRepository::class.java)
    private val service = BookingService(bookings, trips, users)

    private val trip = Trip(Route(City.BUJUMBURA, City.NGOZI, id = 1), Instant.now().plus(Duration.ofDays(1)), 12_000, 30, id = 5)

    init {
        `when`(trips.findById(5L)).thenReturn(Optional.of(trip))
        `when`(users.getReferenceById(1L)).thenReturn(User("P", "+25779000001", "x", Role.PASSENGER, id = 1))
    }

    @Test
    fun `new booking is pending, holds the seat and expires in 10 minutes`() {
        `when`(bookings.saveAndFlush(any(Booking::class.java))).thenAnswer { it.arguments[0] }

        val b = service.create(1, 5, 12)

        assertEquals(BookingStatus.PENDING, b.status)
        assertEquals(12, b.activeSeat)
        val hold = Duration.between(Instant.now(), b.expiresAt)
        assertTrue(hold > Duration.ofMinutes(9) && hold <= Duration.ofMinutes(10))
    }

    @Test
    fun `taken seat is a 409`() {
        `when`(bookings.saveAndFlush(any(Booking::class.java))).thenThrow(DataIntegrityViolationException("uk"))
        val e = assertFailsWith<ResponseStatusException> { service.create(1, 5, 12) }
        assertEquals(HttpStatus.CONFLICT, e.statusCode)
    }

    @Test
    fun `seat outside the bus is a 400`() {
        val e = assertFailsWith<ResponseStatusException> { service.create(1, 5, 31) }
        assertEquals(HttpStatus.BAD_REQUEST, e.statusCode)
    }
}
