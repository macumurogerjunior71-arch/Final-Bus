package com.essai.Test

import com.essai.Test.controller.AdminController
import com.essai.Test.dto.RegisterRequest
import com.essai.Test.entity.Role
import com.essai.Test.entity.User
import com.essai.Test.repository.UserRepository
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.factory.PasswordEncoderFactories
import org.springframework.web.server.ResponseStatusException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AdminControllerTest {
    private val users = mock(UserRepository::class.java)
    private val encoder = PasswordEncoderFactories.createDelegatingPasswordEncoder()
    private val admin = AdminController(users, encoder)

    @Test
    fun `new inspector gets the CONTROLLER role and a hashed password`() {
        `when`(users.save(any(User::class.java))).thenAnswer { (it.arguments[0] as User).apply { id = 5 } }

        val created = admin.createInspector(RegisterRequest("Jean Baptiste", "+25771555018", "password123"))

        assertEquals(Role.CONTROLLER, created.role)
        verify(users).save(argThat { it.role == Role.CONTROLLER && encoder.matches("password123", it.passwordHash) })
    }

    @Test
    fun `phone already used is a 409`() {
        `when`(users.existsByPhone("+25779000001")).thenReturn(true)
        val e = assertFailsWith<ResponseStatusException> { admin.createInspector(RegisterRequest("X", "+25779000001", "password123")) }
        assertEquals(HttpStatus.CONFLICT, e.statusCode)
    }
}
