package com.essai.Test.dto

import com.essai.Test.entity.Payment
import com.essai.Test.entity.PaymentStatus
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

/** Only a reference: the callback never says "paid", the server asks the gateway. */
data class PaymentCallbackRequest(
    @field:NotBlank @field:Size(max = 40) val merchantReference: String,
)

data class PaymentResponse(
    val id: Long,
    val bookingId: Long,
    val amount: Long,
    val status: PaymentStatus,
    val merchantReference: String,
) {
    companion object {
        fun from(p: Payment) = PaymentResponse(p.id!!, p.booking.id!!, p.amount, p.status, p.merchantReference)
    }
}
