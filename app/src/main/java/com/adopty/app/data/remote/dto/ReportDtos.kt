package com.adopty.app.data.remote.dto

import kotlinx.serialization.Serializable

/** ReportRequestDTO del backend (`POST /api/reports`). [type] es `LOST` o `FOUND`. */
@Serializable
data class ReportRequestDto(
    val title: String,
    val description: String,
    val location: String,
    val latitude: Double,
    val longitude: Double,
    val type: String,
)

/** ReportResponseDTO del backend (`GET /api/reports/type?type=`; la lista completa `GET /api/reports` ya no existe). */
@Serializable
data class ReportResponseDto(
    val idReport: Long,
    val title: String = "",
    val description: String? = null,
    val location: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val type: String? = null,
    /** `OPEN` o `CLOSED`. Los reportes cerrados ya no se muestran en el Feed. Ausente en un backend anterior. */
    val status: String? = null,
    val reportDate: String? = null,
    val photos: List<ReportPhotoDto> = emptyList(),
)

/** ReportPhotoResponseDTO del backend. */
@Serializable
data class ReportPhotoDto(
    val idReportPhoto: Long,
    val imageUrl: String,
)
