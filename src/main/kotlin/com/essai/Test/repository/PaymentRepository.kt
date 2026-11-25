package com.essai.Test.repository

import com.essai.Test.entity.Payment
import com.essai.Test.entity.PaymentStatus
import org.springframework.data.jpa.repository.JpaRepository

interface PaymentRepository : JpaRepository<Payment, Long> {
    fun findByMerchantReference(merchantReference: String): Payment?
    fun existsByBookingIdAndStatusIn(bookingId: Long, statuses: Collection<PaymentStatus>): Boolean
}
