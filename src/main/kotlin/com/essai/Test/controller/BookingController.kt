package com.essai.Test.controller

import com.essai.Test.dto.BookingHistoryItem
import com.essai.Test.dto.BookingResponse
import com.essai.Test.dto.CreateBookingRequest
import com.essai.Test.dto.TicketResponse
import com.essai.Test.repository.BookingRepository
import com.essai.Test.repository.TicketRepository
import com.essai.Test.service.BookingService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.*
import org.springframework.web.server.ResponseStatusException

@RestController
@RequestMapping("/api/bookings")
class BookingController(
    private val bookingService: BookingService,
    private val bookings: BookingRepository,
    private val tickets: TicketRepository,
) {

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@Valid @RequestBody req: CreateBookingRequest, @AuthenticationPrincipal jwt: Jwt): BookingResponse =
        BookingResponse.from(bookingService.create(jwt.subject!!.toLong(), req.tripId!!, req.seatNumber!!))

    /** Booking history: every booking of the signed-in user, including expired and cancelled ones. */
    @GetMapping("/mine")
    fun mine(@AuthenticationPrincipal jwt: Jwt): List<BookingHistoryItem> =
        bookings.findAllForUser(jwt.subject!!.toLong()).map(BookingHistoryItem::from)

    /** The passenger's ticket for a paid booking; the app turns qrPayload into a QR code. */
    @GetMapping("/{id}/ticket")
    fun ticket(@PathVariable id: Long, @AuthenticationPrincipal jwt: Jwt): TicketResponse {
        val booking = bookings.findWithUserAndTrip(id)
        if (booking == null || booking.user.id != jwt.subject!!.toLong()) throw ResponseStatusException(HttpStatus.NOT_FOUND, "Booking $id not found")
        val ticket = tickets.findByBookingId(id) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No ticket yet: the booking isn't paid")
        return TicketResponse.from(ticket)
    }
}
