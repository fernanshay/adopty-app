package com.adopty.app.data.remote.dto

import kotlinx.serialization.Serializable

/** CompatibilityResponseDTO del backend (`GET /api/compatibility/{idPet}`, solo rol `USER`). */
@Serializable
data class CompatibilityResponseDto(
    val score: Int? = null,
    val reason: String? = null,
    val recommendation: String? = null,
)
