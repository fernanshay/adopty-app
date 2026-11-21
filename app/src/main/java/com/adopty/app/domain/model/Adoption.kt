package com.adopty.app.domain.model

/** Estado de una solicitud de adopción en el backend. */
enum class AdoptionStatus { PENDING, APPROVED, REJECTED }

/** Solicitud de adopción del usuario (AD1/AD2). El backend solo guarda a qué mascota se pidió y en qué estado está. */
data class AdoptionRequest(val id: Long, val petId: Long, val status: AdoptionStatus)

/** Datos del usuario que verá el albergue (U1, `GET /api/users/me`). Los enums desconocidos quedan en `null`. */
data class UserProfile(
    val fullName: String,
    val phone: String?,
    val housingType: HousingType?,
    val hoursAwayPerDay: Int,
    val hasChildren: Boolean,
    val hasOtherPets: Boolean,
    val activityLevel: ActivityLevel?,
)
