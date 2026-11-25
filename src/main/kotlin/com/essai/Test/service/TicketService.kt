package com.essai.Test.service

import com.essai.Test.dto.RejectReason
import com.essai.Test.dto.ValidationResult
import com.essai.Test.entity.Booking
import com.essai.Test.entity.BookingStatus
import com.essai.Test.entity.Ticket
import com.essai.Test.entity.TicketStatus
import com.essai.Test.repository.TicketRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import java.security.MessageDigest
import java.time.Instant
import java.time.ZoneId
import java.util.Base64
import java.util.UUID
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

@Service
class TicketService(
    private val tickets: TicketRepository,
    @Value("\${ticket.secret}") secret: String,
) {
    private val key = run {
        require(secret.toByteArray().size >= 32) { "ticket.secret (TICKET_SECRET) must be at least 32 bytes" }
        SecretKeySpec(secret.toByteArray(), "HmacSHA256")
    }

    /** One ticket per paid booking. Calling it again returns the existing ticket. */
    fun issue(booking: Booking): Ticket {
        tickets.findByBookingId(booking.id!!)?.let { return it }
        val code = UUID.randomUUID().toString()
        return try {
            tickets.save(Ticket(booking = booking, code = code, signature = sign(code)))
        } catch (e: DataIntegrityViolationException) {
            // Two confirmations raced; the unique booking constraint let only one ticket in.
            tickets.findByBookingId(booking.id!!) ?: throw e
        }
    }

    /** HMAC-SHA256 of the code, base64url without padding (43 chars, compact for a QR code). */
    fun sign(code: String): String {
        val mac = Mac.getInstance("HmacSHA256").apply { init(key) }
        return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(code.toByteArray()))
    }

    /** True only if [signature] was made by this server for [code]. Constant-time compare. */
    fun isAuthentic(code: String, signature: String): Boolean =
        MessageDigest.isEqual(sign(code).toByteArray(), signature.toByteArray())

    /** Controller scan. Accepts a ticket once; every later scan of the same QR is rejected as ALREADY_USED. */
    fun validate(qrPayload: String, now: Instant = Instant.now()): ValidationResult {
        // Signature first: a fake QR is rejected without touching the database.
        val code = qrPayload.substringBeforeLast('.', "")
        val signature = qrPayload.substringAfterLast('.', "")
        if (code.isEmpty() || !isAuthentic(code, signature)) {
            return ValidationResult(false, RejectReason.FORGED, "Fake ticket: the signature doesn't match")
        }

        val ticket = tickets.findForValidation(code)
            ?: return ValidationResult(false, RejectReason.UNKNOWN_TICKET, "No such ticket")
        val booking = ticket.booking
        val trip = booking.trip
        fun result(valid: Boolean, reason: RejectReason?, message: String, usedAt: Instant? = ticket.usedAt) = ValidationResult(
            valid, reason, message, booking.user.name, booking.seatNumber, trip.route.origin, trip.route.destination, trip.departureTime, usedAt,
        )

        if (booking.status != BookingStatus.PAID) return result(false, RejectReason.NOT_PAID, "Booking is ${booking.status.name.lowercase()}")
        if (trip.departureTime.atZone(ZONE).toLocalDate() != now.atZone(ZONE).toLocalDate()) {
            return result(false, RejectReason.WRONG_DAY, "This ticket is for ${trip.departureTime.atZone(ZONE).toLocalDate()}")
        }
        if (ticket.status == TicketStatus.USED || tickets.markUsed(ticket.id!!, now) == 0) {
            val usedAt = ticket.usedAt ?: tickets.findByIdOrNull(ticket.id!!)?.usedAt
            return result(false, RejectReason.ALREADY_USED, "Already used at $usedAt", usedAt)
        }
        return result(true, null, "Valid ticket, welcome aboard", now)
    }

    companion object {
        val ZONE: ZoneId = ZoneId.of("Africa/Bujumbura")
    }
}
