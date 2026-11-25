package com.essai.Test.controller

import com.essai.Test.dto.RegisterRequest
import com.essai.Test.dto.UserSummary
import com.essai.Test.entity.Role
import com.essai.Test.entity.User
import com.essai.Test.repository.UserRepository
import jakarta.validation.Valid
import org.springframework.data.domain.Sort
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.web.bind.annotation.*
import org.springframework.web.server.ResponseStatusException

// ADMIN only: SecurityConfig restricts every path under /api/admin to the ADMIN role.
@RestController
@RequestMapping("/api/admin")
class AdminController(
    private val users: UserRepository,
    private val encoder: PasswordEncoder,
) {

    @GetMapping("/users")
    fun users(): List<UserSummary> = users.findAll(Sort.by("name")).map(UserSummary::from)

    /** Creates a CONTROLLER account. Same name/phone/password rules as self-registration. */
    @PostMapping("/inspectors")
    @ResponseStatus(HttpStatus.CREATED)
    fun createInspector(@Valid @RequestBody req: RegisterRequest): UserSummary {
        if (users.existsByPhone(req.phone)) throw ResponseStatusException(HttpStatus.CONFLICT, "Phone already registered")
        val user = User(name = req.name.trim(), phone = req.phone, passwordHash = encoder.encode(req.password)!!, role = Role.CONTROLLER)
        return UserSummary.from(users.save(user))
    }
}
