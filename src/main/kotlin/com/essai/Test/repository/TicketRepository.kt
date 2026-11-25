package com.essai.Test.repository

import com.essai.Test.entity.Ticket
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

interface TicketRepository : JpaRepository<Ticket, Long> {
    fun findByBookingId(bookingId: Long): Ticket?

    /** A passenger's tickets with trip, route and name, newest trip first. */
    @Query(
        """select t from Ticket t join fetch t.booking b join fetch b.user u join fetch b.trip tr join fetch tr.route
           where u.id = :userId order by tr.departureTime desc"""
    )
    fun findAllForUser(userId: Long): List<Ticket>

    /** [tripId, number of tickets scanned (USED)] for each of the given trips that has any. */
    @Query(
        """select t.booking.trip.id, count(t) from Ticket t
           where t.status = com.essai.Test.entity.TicketStatus.USED and t.booking.trip.id in :tripIds
           group by t.booking.trip.id"""
    )
    fun countBoardedByTrip(tripIds: Collection<Long>): List<Array<Any>>

    /** Ticket with everything the scanner shows (passenger, seat, route, departure), in one query. */
    @Query(
        """select t from Ticket t join fetch t.booking b join fetch b.user join fetch b.trip tr join fetch tr.route
           where t.code = :code"""
    )
    fun findForValidation(code: String): Ticket?

    /**
     * VALID -> USED in one statement. Returns 0 if it was already USED, so two controllers
     * scanning the same ticket at the same moment can't both accept it.
     */
    @Transactional
    @Modifying
    @Query(
        """update Ticket t set t.status = com.essai.Test.entity.TicketStatus.USED, t.usedAt = :now
           where t.id = :id and t.status = com.essai.Test.entity.TicketStatus.VALID"""
    )
    fun markUsed(id: Long, now: Instant): Int
}
