package com.adopty.app.domain.model

/** Datos para crear un reporte de animal perdido o encontrado (R2, spec 06). La ubicación es texto libre. */
data class NewReport(
    val type: ReportType,
    val title: String,
    val description: String,
    /** Referencia en texto (calle, parque…). */
    val location: String,
    /** Coordenadas obtenidas con "Usar mi ubicación actual": el backend las exige. */
    val point: GeoPoint,
)
