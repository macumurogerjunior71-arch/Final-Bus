package com.essai.Test.dto

import com.essai.Test.entity.Role
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class RegisterRequest(
    @field:NotBlank @field:Size(max = 100) val name: String,
    // One format only, so the same number can't be registered twice in different spellings.
    @field:Pattern(regexp = "^\\+257\\d{8}$", message = "must be a Burundi number like +25768937416")
    val phone: String,
    @field:Size(min = 8, max = 72) val password: String, // bcrypt ignores bytes past 72
)

data class ChangePasswordRequest(
    @field:NotBlank val currentPassword: String,
    @field:Size(min = 8, max = 72) val newPassword: String,
)

data class LoginRequest(
    @field:NotBlank val phone: String,
    @field:NotBlank val password: String,
)

/** The app keeps name/phone/role for the profile and to pick the passenger or inspector screens. */
data class TokenResponse(val token: String, val name: String, val phone: String, val role: Role)
