package com.essai.Test.repository

import com.essai.Test.entity.Booking
import com.essai.Test.entity.BookingStatus
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

interface BookingRepository : JpaRepository<Booking, Long> {

    /** All of a passenger's bookings with trip and route, newest trip first. */
    @Query("select b from Booking b join fetch b.trip t join fetch t.route where b.user.id = :userId order by t.departureTime desc")
    fun findAllForUser(userId: Long): List<Booking>

    /** Seat numbers currently held (PENDING or PAID) on a trip. */
    @Query("select b.activeSeat from Booking b where b.trip.id = :tripId and b.activeSeat is not null")
    fun takenSeats(tripId: Long): List<Int>

    /** [tripId, number of held seats] for each of the given trips that has any. */
    @Query("select b.trip.id, count(b) from Booking b where b.activeSeat is not null and b.trip.id in :tripIds group by b.trip.id")
    fun countHeldByTrip(tripIds: Collection<Long>): List<Array<Any>>

    /** Loads the booking with its user and trip, so they can be read outside a transaction. */
    @Query("select b from Booking b join fetch b.user join fetch b.trip where b.id = :id")
    fun findWithUserAndTrip(id: Long): Booking?

    /** Expires overdue PENDING bookings and frees their seats in one statement. Returns how many changed. */
    @Transactional
    @Modifying
    @Query(
        """update Booking b set b.status = com.essai.Test.entity.BookingStatus.EXPIRED, b.activeSeat = null
           where b.status = com.essai.Test.entity.BookingStatus.PENDING and b.expiresAt < :now"""
    )
    fun expireOverdue(now: Instant): Int

    /**
     * PENDING -> PAID in one statement, so it can't interleave with [expireOverdue].
     * Returns 0 if the booking was no longer PENDING (e.g. it expired first).
     */
    @Transactional
    @Modifying
    @Query(
        """update Booking b set b.status = com.essai.Test.entity.BookingStatus.PAID
           where b.id = :id and b.status = com.essai.Test.entity.BookingStatus.PENDING"""
    )
    fun markPaid(id: Long): Int
}
