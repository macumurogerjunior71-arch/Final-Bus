package com.essai.Test.entity

import jakarta.persistence.*
import java.time.Instant

enum class TicketStatus { VALID, USED }

@Entity
class Ticket(
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(unique = true)
    var booking: Booking,

    @Column(nullable = false, unique = true)
    var code: String,

    @Column(nullable = false)
    var signature: String,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: TicketStatus = TicketStatus.VALID,

    var usedAt: Instant? = null,

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
)
