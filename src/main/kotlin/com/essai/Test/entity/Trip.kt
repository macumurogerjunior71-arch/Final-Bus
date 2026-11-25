package com.essai.Test.entity

import jakarta.persistence.*
import java.time.Instant

@Entity
class Trip(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    var route: Route,

    @Column(nullable = false)
    var departureTime: Instant,

    // Whole Burundian francs: BIF has no minor unit.
    @Column(nullable = false)
    var price: Long,

    @Column(nullable = false)
    var totalSeats: Int,

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
)
