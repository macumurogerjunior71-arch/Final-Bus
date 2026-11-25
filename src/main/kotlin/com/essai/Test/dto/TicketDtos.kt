package com.essai.Test.dto

import com.essai.Test.entity.City
import com.essai.Test.entity.Ticket
import com.essai.Test.entity.TicketStatus
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.Instant

data class TicketResponse(
    val code: String,
    val signature: String,
    val status: TicketStatus,
    val usedAt: Instant?,
    /** What the app puts in the QR code: "<code>.<signature>". */
    val qrPayload: String,
) {
    companion object {
        fun from(t: Ticket) = TicketResponse(t.code, t.signature, t.status, t.usedAt, "${t.code}.${t.signature}")
    }
}

/** One line of the passenger's "My tickets" list, with everything the ticket screen shows. */
data class MyTicketResponse(
    val bookingId: Long,
    val code: String,
    val qrPayload: String,
    val status: TicketStatus,
    val usedAt: Instant?,
    val origin: City,
    val destination: City,
    val departureTime: Instant,
    val seatNumber: Int,
    val price: Long,
    val passengerName: String,
) {
    companion object {
        fun from(t: Ticket): MyTicketResponse {
            val b = t.booking
            return MyTicketResponse(
                b.id!!, t.code, "${t.code}.${t.signature}", t.status, t.usedAt,
                b.trip.route.origin, b.trip.route.destination, b.trip.departureTime, b.seatNumber, b.trip.price, b.user.name,
            )
        }
    }
}

/** The raw text read from the QR code. */
data class ValidateTicketRequest(
    @field:NotBlank @field:Size(max = 200) val qrPayload: String,
)

enum class RejectReason { FORGED, UNKNOWN_TICKET, NOT_PAID, WRONG_DAY, ALREADY_USED }

/** Always 200: the scanner shows green (valid) or red (reason + message). */
data class ValidationResult(
    val valid: Boolean,
    val reason: RejectReason? = null,
    val message: String,
    val passengerName: String? = null,
    val seatNumber: Int? = null,
    val origin: City? = null,
    val destination: City? = null,
    val departureTime: Instant? = null,
    val usedAt: Instant? = null,
)
