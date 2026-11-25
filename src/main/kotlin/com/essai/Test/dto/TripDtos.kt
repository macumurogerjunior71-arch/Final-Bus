package com.essai.Test.dto

import com.essai.Test.entity.City
import java.time.Instant

data class TripSummary(
    val id: Long,
    val origin: City,
    val destination: City,
    val departureTime: Instant,
    val price: Long,
    val totalSeats: Int,
    val seatsLeft: Int,
    /** Tickets already scanned by an inspector (shown on the inspector's trip list). */
    val boarded: Int,
)

/** Seat numbers run 1..totalSeats; [taken] are held by a PENDING or PAID booking. */
data class SeatMap(val totalSeats: Int, val taken: List<Int>)
