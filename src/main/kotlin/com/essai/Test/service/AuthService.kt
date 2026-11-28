package com.essai.Test.service

import com.essai.Test.dto.ChangePasswordRequest
import com.essai.Test.dto.LoginRequest
import com.essai.Test.dto.RegisterRequest
import com.essai.Test.dto.TokenResponse
import com.essai.Test.entity.Role
import com.essai.Test.entity.User
import com.essai.Test.repository.UserRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.JwsHeader
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import java.time.Duration
import java.time.Instant

@Service
class AuthService(
    private val users: UserRepository,
    private val encoder: PasswordEncoder,
    private val jwtEncoder: JwtEncoder,
    private val gateway: PaymentGateway,
    @Value("\${jwt.expiration:PT24H}") private val expiration: Duration,
) {
    fun register(req: RegisterRequest): TokenResponse {
        if (users.existsByPhone(req.phone)) throw ResponseStatusException(HttpStatus.CONFLICT, "Phone already registered")
        // Passengers pay from the account their phone is linked to on IPS, so a phone without one can't sign up.
        gateway.requireAccount(req.phone)
        // Self-registration is always PASSENGER; only an admin may grant other roles.
        val user = users.save(
            User(name = req.name, phone = req.phone, passwordHash = encoder.encode(req.password)!!, role = Role.PASSENGER)
        )
        return issueToken(user)
    }

    fun login(req: LoginRequest): TokenResponse {
        val user = users.findByPhone(req.phone)
        // Same error for unknown phone and wrong password, so phones can't be probed.
        if (user == null || !encoder.matches(req.password, user.passwordHash)) {
            throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid phone or password")
        }
        return issueToken(user)
    }

    /** The institution the user's fares are pulled from, e.g. "IHELA" or "BANCOBU". */
    fun paymentBank(userId: Long): String {
        val user = users.findByIdOrNull(userId) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found")
        return gateway.requireAccount(user.phone)
    }

    fun changePassword(userId: Long, req: ChangePasswordRequest) {
        val user = users.findByIdOrNull(userId) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found")
        // 400, not 401: a wrong current password must not look like an expired session to the app.
        if (!encoder.matches(req.currentPassword, user.passwordHash)) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect")
        }
        if (req.newPassword == req.currentPassword) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "The new password must be different")
        }
        user.passwordHash = encoder.encode(req.newPassword)!!
        users.save(user)
    }

    private fun issueToken(user: User): TokenResponse {
        val now = Instant.now()
        val claims = JwtClaimsSet.builder()
            .subject(user.id.toString())
            .claim("role", user.role.name)
            .issuedAt(now)
            .expiresAt(now.plus(expiration))
            .build()
        val header = JwsHeader.with(MacAlgorithm.HS256).build()
        return TokenResponse(jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).tokenValue, user.name, user.phone, user.role)
    }
}
