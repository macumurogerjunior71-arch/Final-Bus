package com.essai.Test.service

import com.essai.Test.entity.BookingStatus
import com.essai.Test.entity.Payment
import com.essai.Test.entity.PaymentStatus
import com.essai.Test.repository.BookingRepository
import com.essai.Test.repository.PaymentRepository
import org.slf4j.LoggerFactory
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import java.time.Instant

// No @Transactional on purpose: never hold a database transaction open while waiting on the provider.
@Service
class PaymentService(
    private val payments: PaymentRepository,
    private val bookings: BookingRepository,
    private val gateway: PaymentGateway,
    private val ticketService: TicketService,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun start(userId: Long, bookingId: Long): Payment {
        val booking = bookings.findWithUserAndTrip(bookingId)
        // Someone else's booking looks the same as a missing one, so ids can't be probed.
        if (booking == null || booking.user.id != userId) throw ResponseStatusException(HttpStatus.NOT_FOUND, "Booking $bookingId not found")
        if (booking.status != BookingStatus.PENDING || !booking.expiresAt.isAfter(Instant.now())) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Booking is ${booking.status.name.lowercase()}, it can't be paid")
        }
        if (payments.existsByBookingIdAndStatusIn(bookingId, listOf(PaymentStatus.PENDING, PaymentStatus.SUCCESS))) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "A payment for this booking is already in progress")
        }

        val payment = payments.save(Payment(booking = booking, amount = booking.trip.price))
        try {
            payment.providerReference = gateway.requestPayment(
                payment.merchantReference, payment.amount, booking.user.phone, "Bus ticket, booking ${booking.id}",
            )
        } catch (e: RuntimeException) {
            // Any refusal (iHela down, no iHela account) must not leave a PENDING payment blocking a retry.
            payment.status = PaymentStatus.FAILED
            payments.save(payment)
            throw e
        }
        return payments.save(payment)
    }

    /**
     * Called by the provider (or by the app after paying). Whatever the caller claims, the result comes
     * from asking the gateway directly. Safe to call any number of times.
     */
    fun confirm(merchantReference: String): Payment {
        val payment = payments.findByMerchantReference(merchantReference)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown payment")
        if (payment.status != PaymentStatus.PENDING) return payment // already settled: idempotent

        // No provider reference means iHela never accepted the request (crash mid-start), so nothing can be paid.
        val providerReference = payment.providerReference ?: return payments.save(payment.apply { status = PaymentStatus.FAILED })
        val check = gateway.check(providerReference)
        when {
            check.status == PaymentStatus.PENDING -> return payment
            check.status == PaymentStatus.SUCCESS && check.amountBif != null && check.amountBif != payment.amount -> {
                log.error("Payment {} amount mismatch: expected {}, provider says {}", merchantReference, payment.amount, check.amountBif)
                payment.status = PaymentStatus.FAILED
            }
            check.status == PaymentStatus.SUCCESS -> {
                payment.status = PaymentStatus.SUCCESS
                val bookingId = payment.booking.id!!
                bookings.markPaid(bookingId)
                // Re-read instead of trusting markPaid's count: a parallel confirm may have marked it PAID first.
                val booking = bookings.findByIdOrNull(bookingId)
                if (booking?.status == BookingStatus.PAID) {
                    // Issued before the payment row is saved: if this fails, the payment stays PENDING
                    // and the next callback retries the whole step.
                    ticketService.issue(booking)
                } else {
                    // Money arrived after the hold ran out and the seat was released.
                    log.error("Payment {} succeeded but booking {} was no longer pending: refund needed", merchantReference, bookingId)
                }
            }
            else -> payment.status = PaymentStatus.FAILED
        }
        return payments.save(payment)
    }
}
