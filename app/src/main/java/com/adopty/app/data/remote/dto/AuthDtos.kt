package com.adopty.app.data.remote.dto

import kotlinx.serialization.Serializable

/** LoginRequestDTO del backend. */
@Serializable
data class LoginRequestDto(val email: String, val password: String)

/** LoginResponseDTO: `expiresIn` está en **segundos**. Sin datos del usuario (ver api-contract.md → A2). */
@Serializable
data class LoginResponseDto(
    val tokenType: String? = null,
    val accessToken: String,
    val expiresIn: Long,
)

/** UserRequestDTO del backend (`POST /api/users`). Los enums viajan como texto. */
@Serializable
data class UserRequestDto(
    val firstName: String,
    val lastName: String,
    val email: String,
    val phone: String? = null,
    val password: String,
    val hoursAwayPerDay: Int,
    val hasChildren: Boolean,
    val hasOtherPets: Boolean,
    val housingType: String,
    val activityLevel: String,
)

/** UserResponseDTO: solo se usa para confirmar que la cuenta se creó (201). */
@Serializable
data class UserResponseDto(
    val firstName: String? = null,
    val email: String? = null,
)
