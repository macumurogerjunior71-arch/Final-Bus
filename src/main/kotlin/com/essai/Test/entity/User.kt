package com.essai.Test.entity

import jakarta.persistence.*

enum class Role { PASSENGER, CONTROLLER, ADMIN }

@Entity
@Table(name = "users") // "user" is a reserved word in PostgreSQL
class User(
    @Column(nullable = false)
    var name: String,

    @Column(nullable = false, unique = true)
    var phone: String,

    @Column(nullable = false)
    var passwordHash: String,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var role: Role = Role.PASSENGER,

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
)
