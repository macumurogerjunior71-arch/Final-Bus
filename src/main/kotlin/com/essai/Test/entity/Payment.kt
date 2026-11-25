package com.essai.Test.entity

import jakarta.persistence.*
import java.util.UUID

enum class PaymentStatus { PENDING, SUCCESS, FAILED }

@Entity
class Payment(
    // Many-to-one so a failed payment can be retried on the same booking.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    var booking: Booking,

    // Whole Burundian francs.
    @Column(nullable = false)
    var amount: Long,

    @Column(unique = true)
    var providerReference: String? = null,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: PaymentStatus = PaymentStatus.PENDING,

    // Our id for this payment at the provider (iHela "merchant_reference", max 40 chars there).
    // Random rather than "PAY-<id>" so a reset test database never reuses one iHela has already seen.
    @Column(nullable = false, unique = true, length = 40)
    var merchantReference: String = "BUS-" + UUID.randomUUID().toString().replace("-", ""),

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
)
