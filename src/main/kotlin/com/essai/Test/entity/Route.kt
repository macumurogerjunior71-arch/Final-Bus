package com.essai.Test.entity

import jakarta.persistence.*

enum class City { BUJUMBURA, NGOZI, RUMONGE }

@Entity
@Table(uniqueConstraints = [UniqueConstraint(columnNames = ["origin", "destination"])])
class Route(
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var origin: City,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var destination: City,

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
)
