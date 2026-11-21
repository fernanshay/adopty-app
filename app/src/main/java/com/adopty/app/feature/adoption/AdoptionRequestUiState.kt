package com.adopty.app.feature.adoption

import com.adopty.app.domain.model.AdoptionStatus
import com.adopty.app.domain.model.UserProfile

/** Resumen del usuario dentro del modal (ADP_CA01 y CA02). */
sealed interface ProfileContent {
    data object Loading : ProfileContent
    data class Success(val profile: UserProfile) : ProfileContent

    /** Aviso discreto: no impide enviar la solicitud. */
    data object Error : ProfileContent
}

/** Errores que se muestran dentro del modal, que sigue abierto (ADP_CA06). */
enum class AdoptionError { PET_UNAVAILABLE, NOT_ALLOWED, FAILED }

/** Aviso que se muestra una vez en el perfil al cerrarse el modal (ADP_CA03 y CA05). */
enum class AdoptionNotice { SENT, ALREADY_SENT }

data class AdoptionRequestUiState(
    /** Estado de la solicitud que ya existe para esta mascota; `null` si todavía no se envió ninguna. */
    val status: AdoptionStatus? = null,
    val profile: ProfileContent = ProfileContent.Loading,
    val sending: Boolean = false,
    val error: AdoptionError? = null,
    val notice: AdoptionNotice? = null,
)
