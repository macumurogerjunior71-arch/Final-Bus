package com.essai.Test.dto

import com.essai.Test.entity.Booking
import com.essai.Test.entity.BookingStatus
import com.essai.Test.entity.City
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotNull
import java.time.Instant

data class CreateBookingRequest(
    @field:NotNull val tripId: Long?,
    @field:NotNull @field:Min(1) val seatNumber: Int?,
)

data class BookingResponse(
    val id: Long,
    val tripId: Long,
    val seatNumber: Int,
    val status: BookingStatus,
    val expiresAt: Instant,
) {
    companion object {
        fun from(b: Booking) = BookingResponse(b.id!!, b.trip.id!!, b.seatNumber, b.status, b.expiresAt)
    }
}

/** One line of the passenger's booking history: every booking, paid or not. */
data class BookingHistoryItem(
    val id: Long,
    val origin: City,
    val destination: City,
    val departureTime: Instant,
    val seatNumber: Int,
    val price: Long,
    val status: BookingStatus,
) {
    companion object {
        fun from(b: Booking) = BookingHistoryItem(
            b.id!!, b.trip.route.origin, b.trip.route.destination, b.trip.departureTime, b.seatNumber, b.trip.price, b.status,
        )
    }
}
