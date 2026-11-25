package com.essai.Test.controller

import com.essai.Test.dto.LoginRequest
import com.essai.Test.dto.RegisterRequest
import com.essai.Test.dto.TokenResponse
import com.essai.Test.service.AuthService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/auth")
class AuthController(private val auth: AuthService) {

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    fun register(@Valid @RequestBody req: RegisterRequest): TokenResponse = auth.register(req)

    @PostMapping("/login")
    fun login(@Valid @RequestBody req: LoginRequest): TokenResponse = auth.login(req)
}
