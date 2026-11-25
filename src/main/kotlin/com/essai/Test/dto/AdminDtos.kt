package com.essai.Test.dto

import com.essai.Test.entity.Role
import com.essai.Test.entity.User

data class UserSummary(val id: Long, val name: String, val phone: String, val role: Role) {
    companion object {
        fun from(u: User) = UserSummary(u.id!!, u.name, u.phone, u.role)
    }
}
