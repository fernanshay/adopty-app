package com.adopty.app.domain.model

/** Estado de una solicitud de adopción en el backend. */
enum class AdoptionStatus { PENDING, APPROVED, REJECTED, NOT_SELECTED, CANCELLED }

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
    /** Nombre y apellido por separado y correo: los usa la pestaña Perfil para editar (spec 05). */
    val firstName: String = "",
    val lastName: String = "",
    val email: String = "",
)

/** Perfil completo que pide `PUT /api/users/me` (U2). El correo no se puede cambiar. */
data class ProfileUpdate(
    val firstName: String,
    val lastName: String,
    val phone: String?,
    val hoursAwayPerDay: Int,
    val hasChildren: Boolean,
    val hasOtherPets: Boolean,
    val housingType: HousingType,
    val activityLevel: ActivityLevel,
)
