package com.essai.Test.controller

import com.essai.Test.dto.SeatMap
import com.essai.Test.dto.TripSummary
import com.essai.Test.entity.City
import com.essai.Test.repository.BookingRepository
import com.essai.Test.repository.TicketRepository
import com.essai.Test.repository.TripRepository
import com.essai.Test.service.TicketService
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import org.springframework.web.server.ResponseStatusException
import java.time.LocalDate

@RestController
@RequestMapping("/api/trips")
class TripController(
    private val trips: TripRepository,
    private val bookings: BookingRepository,
    private val tickets: TicketRepository,
) {

    /** Trips on one day (Bujumbura time), optionally for one route. E.g. ?date=2026-11-21&from=BUJUMBURA&to=NGOZI */
    @GetMapping
    fun search(
        @RequestParam date: LocalDate,
        @RequestParam(required = false) from: City?,
        @RequestParam(required = false) to: City?,
    ): List<TripSummary> {
        val start = date.atStartOfDay(TicketService.ZONE).toInstant()
        val found = trips.search(start, date.plusDays(1).atStartOfDay(TicketService.ZONE).toInstant(), from, to)
        if (found.isEmpty()) return emptyList()
        val ids = found.map { it.id!! }
        // Two grouped queries instead of one per trip.
        val held = bookings.countHeldByTrip(ids).associate { (it[0] as Long) to (it[1] as Long).toInt() }
        val boarded = tickets.countBoardedByTrip(ids).associate { (it[0] as Long) to (it[1] as Long).toInt() }
        return found.map { t ->
            TripSummary(
                t.id!!, t.route.origin, t.route.destination, t.departureTime, t.price, t.totalSeats,
                seatsLeft = t.totalSeats - (held[t.id] ?: 0), boarded = boarded[t.id] ?: 0,
            )
        }
    }

    @GetMapping("/{id}/seats")
    fun seats(@PathVariable id: Long): SeatMap {
        val trip = trips.findById(id).orElseThrow { ResponseStatusException(HttpStatus.NOT_FOUND, "Trip $id not found") }
        return SeatMap(trip.totalSeats, bookings.takenSeats(id).sorted())
    }
}
