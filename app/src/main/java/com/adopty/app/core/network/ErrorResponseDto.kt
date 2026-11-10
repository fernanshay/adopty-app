package com.adopty.app.core.network

import kotlinx.serialization.Serializable

/** Cuerpo de error del backend (ErrorResponseBody en el repo de Stefany). */
@Serializable
internal data class ErrorResponseDto(
    val timestamp: String? = null,
    val status: Int? = null,
    val error: String? = null,
    val message: String? = null,
    val validations: Map<String, String>? = null,
)
