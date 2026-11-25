package com.essai.Test.entity

import jakarta.persistence.*
import java.time.Instant

enum class BookingStatus { PENDING, PAID, EXPIRED, CANCELLED }

@Entity
@Table(uniqueConstraints = [UniqueConstraint(name = "uk_booking_trip_active_seat", columnNames = ["trip_id", "active_seat"])])
class Booking(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    var user: User,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    var trip: Trip,

    @Column(nullable = false)
    var seatNumber: Int,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: BookingStatus = BookingStatus.PENDING,

    @Column(nullable = false)
    var expiresAt: Instant,

    // Equals seatNumber while the booking holds the seat (PENDING/PAID), null once EXPIRED/CANCELLED.
    // The unique (trip, active_seat) constraint ignores nulls, so the database itself stops two
    // live bookings on one seat while old bookings never block it.
    var activeSeat: Int? = seatNumber,

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
)
