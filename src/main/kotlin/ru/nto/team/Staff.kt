package ru.nto.team

import jakarta.persistence.*

// TODO: connect this class to staff using JPA; id is generated, code is unique.
@Entity
@Table(name = "staff")
class Staff(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long = 0,

    @Column(name = "code", nullable = false, unique = true, length = 4)
    var code: String,

    @Column(name = "full_name", nullable = false)
    var fullName: String,
)