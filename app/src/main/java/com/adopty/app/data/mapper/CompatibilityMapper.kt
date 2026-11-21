package com.adopty.app.data.mapper

import com.adopty.app.data.remote.dto.CompatibilityResponseDto
import com.adopty.app.domain.model.Compatibility
import kotlinx.serialization.SerializationException

private const val MAX_SCORE = 100

/**
 * P2 → [Compatibility]. Los textos los genera una IA, así que se recortan; un puntaje fuera de 0..100 se acota. Sin puntaje
 * la respuesta no sirve y se trata como inesperada.
 */
fun CompatibilityResponseDto.toCompatibility() = Compatibility(
    score = (score ?: throw SerializationException("Falta el puntaje de compatibilidad")).coerceIn(0, MAX_SCORE),
    reason = reason.orEmpty().trim(),
    recommendation = recommendation.orEmpty().trim(),
)
