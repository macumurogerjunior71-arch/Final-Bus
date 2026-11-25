package com.essai.Test.service

import com.essai.Test.entity.Booking
import com.essai.Test.repository.BookingRepository
import com.essai.Test.repository.TripRepository
import com.essai.Test.repository.UserRepository
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import java.time.Duration
import java.time.Instant

@Service
class BookingService(
    private val bookings: BookingRepository,
    private val trips: TripRepository,
    private val users: UserRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun create(userId: Long, tripId: Long, seatNumber: Int): Booking {
        val trip = trips.findByIdOrNull(tripId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Trip $tripId not found")
        val now = Instant.now()
        if (!trip.departureTime.isAfter(now)) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "This trip has already left")
        if (seatNumber !in 1..trip.totalSeats) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Seat must be between 1 and ${trip.totalSeats}")
        }

        val booking = Booking(
            user = users.getReferenceById(userId),
            trip = trip,
            seatNumber = seatNumber,
            expiresAt = now.plus(HOLD),
        )
        // No pre-check on purpose: the unique (trip, active_seat) constraint is the only race-free check.
        return try {
            bookings.saveAndFlush(booking)
        } catch (e: DataIntegrityViolationException) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Seat $seatNumber is already taken on this trip")
        }
    }

    // Runs every minute, so a seat is free again at most ~1 minute after its hold ends.
    @Scheduled(fixedDelay = 60_000)
    fun expireOverdue() {
        val n = bookings.expireOverdue(Instant.now())
        if (n > 0) log.info("Expired {} unpaid booking(s)", n)
    }

    companion object {
        val HOLD: Duration = Duration.ofMinutes(10)
    }
}
