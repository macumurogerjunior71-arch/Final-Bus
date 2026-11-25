package com.essai.Test.controller

import com.essai.Test.dto.MyTicketResponse
import com.essai.Test.dto.ValidateTicketRequest
import com.essai.Test.dto.ValidationResult
import com.essai.Test.repository.TicketRepository
import com.essai.Test.service.TicketService
import jakarta.validation.Valid
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/tickets")
class TicketController(
    private val ticketService: TicketService,
    private val tickets: TicketRepository,
) {

    /** The signed-in passenger's tickets, newest trip first. */
    @GetMapping("/mine")
    fun mine(@AuthenticationPrincipal jwt: Jwt): List<MyTicketResponse> =
        tickets.findAllForUser(jwt.subject!!.toLong()).map(MyTicketResponse::from)

    // CONTROLLER role only (see SecurityConfig).
    @PostMapping("/validate")
    fun validate(@Valid @RequestBody req: ValidateTicketRequest): ValidationResult = ticketService.validate(req.qrPayload)
}
