package com.essai.Test

import com.essai.Test.config.SecurityConfig
import com.essai.Test.dto.ChangePasswordRequest
import com.essai.Test.dto.LoginRequest
import com.essai.Test.dto.RegisterRequest
import com.essai.Test.entity.Role
import com.essai.Test.entity.User
import com.essai.Test.repository.UserRepository
import com.essai.Test.service.AuthService
import com.essai.Test.service.PaymentGateway
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.factory.PasswordEncoderFactories
import org.springframework.web.server.ResponseStatusException
import java.time.Duration
import java.util.Optional
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class AuthServiceTest {
    private val security = SecurityConfig("test-secret-that-is-at-least-32-bytes-long")
    private val encoder = PasswordEncoderFactories.createDelegatingPasswordEncoder()
    private val users = mock(UserRepository::class.java)
    private val gateway = mock(PaymentGateway::class.java)
    private val auth = AuthService(users, encoder, security.jwtEncoder(), gateway, Duration.ofHours(1))

    @Test
    fun `login returns a token carrying the user's role`() {
        val user = User("Admin", "+25779000003", encoder.encode("password123")!!, Role.ADMIN, id = 7)
        `when`(users.findByPhone("+25779000003")).thenReturn(user)

        val jwt = security.jwtDecoder().decode(auth.login(LoginRequest("+25779000003", "password123")).token)

        assertEquals("7", jwt.subject)
        assertEquals("ADMIN", jwt.getClaimAsString("role"))
    }

    @Test
    fun `wrong password is rejected`() {
        `when`(users.findByPhone("+25779000003")).thenReturn(User("A", "+25779000003", encoder.encode("password123")!!, Role.ADMIN, id = 7))
        assertFailsWith<ResponseStatusException> { auth.login(LoginRequest("+25779000003", "nope")) }
    }

    @Test
    fun `register always creates a passenger`() {
        `when`(users.existsByPhone(anyString())).thenReturn(false)
        `when`(users.save(any(User::class.java))).thenAnswer { (it.arguments[0] as User).apply { id = 1 } }

        val jwt = security.jwtDecoder().decode(auth.register(RegisterRequest("New", "+25779000099", "password123")).token)

        assertEquals("PASSENGER", jwt.getClaimAsString("role"))
    }

    @Test
    fun `phone without an iHela account can't register`() {
        `when`(users.existsByPhone(anyString())).thenReturn(false)
        doThrow(ResponseStatusException(HttpStatus.BAD_REQUEST, "No iHela account")).`when`(gateway).requireAccount("+25700000000")

        val e = assertFailsWith<ResponseStatusException> { auth.register(RegisterRequest("New", "+25700000000", "password123")) }
        assertEquals(HttpStatus.BAD_REQUEST, e.statusCode)
        verify(users, never()).save(any(User::class.java))
    }

    @Test
    fun `payment bank is the institution the user's phone resolves to`() {
        `when`(users.findById(5)).thenReturn(java.util.Optional.of(User("P", "+25779000005", "x", Role.PASSENGER, id = 5)))
        `when`(gateway.requireAccount("+25779000005")).thenReturn("BANCOBU")
        assertEquals("BANCOBU", auth.paymentBank(5))
    }

    @Test
    fun `change password needs the current one and stores a new hash`() {
        val user = User("P", "+25779000001", encoder.encode("password123")!!, Role.PASSENGER, id = 1)
        `when`(users.findById(1L)).thenReturn(Optional.of(user))

        assertFailsWith<ResponseStatusException> { auth.changePassword(1, ChangePasswordRequest("wrong-one", "newpassword1")) }
        assertTrue(encoder.matches("password123", user.passwordHash))

        auth.changePassword(1, ChangePasswordRequest("password123", "newpassword1"))
        assertTrue(encoder.matches("newpassword1", user.passwordHash))
    }
}
