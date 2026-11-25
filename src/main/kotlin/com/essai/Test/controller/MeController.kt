package com.essai.Test.controller

import com.essai.Test.dto.ChangePasswordRequest
import com.essai.Test.service.AuthService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.*

/** The signed-in user's own account. */
@RestController
@RequestMapping("/api/me")
class MeController(private val auth: AuthService) {

    @PostMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun changePassword(@Valid @RequestBody req: ChangePasswordRequest, @AuthenticationPrincipal jwt: Jwt) =
        auth.changePassword(jwt.subject!!.toLong(), req)
}
