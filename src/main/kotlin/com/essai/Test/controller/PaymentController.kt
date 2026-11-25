package com.essai.Test.controller

import com.essai.Test.dto.PaymentCallbackRequest
import com.essai.Test.dto.PaymentResponse
import com.essai.Test.service.PaymentService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.*

@RestController
class PaymentController(private val paymentService: PaymentService) {

    @PostMapping("/api/bookings/{id}/pay")
    @ResponseStatus(HttpStatus.CREATED)
    fun pay(@PathVariable id: Long, @AuthenticationPrincipal jwt: Jwt): PaymentResponse =
        PaymentResponse.from(paymentService.start(jwt.subject!!.toLong(), id))

    // Public (the provider has no user token). Safe because it only triggers a server-side check.
    @PostMapping("/api/payments/callback")
    fun callback(@Valid @RequestBody req: PaymentCallbackRequest): PaymentResponse =
        PaymentResponse.from(paymentService.confirm(req.merchantReference))
}
