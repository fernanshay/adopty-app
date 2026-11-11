package com.adopty.app.domain.model

/** Categorías del desglose de compatibilidad (P2); definen el ícono de cada fila. */
enum class CompatibilityCategory { HOUSING, FAMILY, TIME, PREFERENCES }

/** Puntaje que calcula el backend; la app solo lo muestra (PET_CA03). */
data class Compatibility(
    val score: Int,
    val maxScore: Int,
    val summary: String,
    val items: List<CompatibilityItem>,
)

data class CompatibilityItem(
    val category: CompatibilityCategory,
    val label: String,
    val points: Int,
    val max: Int,
    val detail: String,
)
