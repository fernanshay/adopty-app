package com.adopty.app.domain.model

/** Datos para crear un reporte de animal perdido o encontrado (R2, spec 06). La ubicación es texto libre. */
data class NewReport(
    val type: ReportType,
    val title: String,
    val description: String,
    val location: String,
)
