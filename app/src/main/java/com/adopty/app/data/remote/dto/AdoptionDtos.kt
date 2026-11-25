package com.adopty.app.data.remote.dto

import kotlinx.serialization.Serializable

/** AdoptionRequestDTO: el backend solo recibe la mascota. */
@Serializable
data class AdoptionRequestBodyDto(val idPet: Long)

/** AdoptionRequestResponseDTO (`POST /api/adoption-requests` y `GET /api/adoption-requests/mine`). */
@Serializable
data class AdoptionRequestResponseDto(
    val idAdoptionRequest: Long? = null,
    val adoptionRequestStatus: String? = null,
    val requestDate: String? = null,
    val idPet: Long? = null,
)

/** UserResponseDTO de `GET /api/users/me`. */
@Serializable
data class UserMeResponseDto(
    val firstName: String? = null,
    val lastName: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val hoursAwayPerDay: Int = 0,
    val hasChildren: Boolean = false,
    val hasOtherPets: Boolean = false,
    val housingType: String? = null,
    val activityLevel: String? = null,
    val registrationDate: String? = null,
)

/** UserUpdateRequestDTO (`PUT /api/users/me`): el perfil completo, sin correo ni contraseña. */
@Serializable
data class UserUpdateRequestDto(
    val firstName: String,
    val lastName: String,
    val phone: String? = null,
    val hoursAwayPerDay: Int,
    val hasChildren: Boolean,
    val hasOtherPets: Boolean,
    val housingType: String,
    val activityLevel: String,
)
