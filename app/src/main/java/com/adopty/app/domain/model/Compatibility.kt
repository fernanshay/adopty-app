package com.adopty.app.domain.model

/**
 * Compatibilidad entre el usuario y una mascota (P2, `GET /api/compatibility/{idPet}`). La calcula el backend con una IA
 * externa; la app solo la muestra (PET_CA03). [score] va de 0 a 100; [reason] explica el puntaje y [recommendation]
 * sugiere qué hacer.
 */
data class Compatibility(
    val score: Int,
    val reason: String,
    val recommendation: String,
)
