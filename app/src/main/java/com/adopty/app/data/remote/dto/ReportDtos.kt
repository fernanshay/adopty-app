package com.adopty.app.data.remote.dto

import kotlinx.serialization.Serializable

/** ReportRequestDTO del backend (`POST /api/reports`). [type] es `LOST` o `FOUND`. */
@Serializable
data class ReportRequestDto(
    val title: String,
    val description: String,
    val location: String,
    val type: String,
)

/** ReportResponseDTO del backend (`GET /api/reports`, `GET /api/reports/type?type=`). */
@Serializable
data class ReportResponseDto(
    val idReport: Long,
    val title: String = "",
    val description: String? = null,
    val location: String? = null,
    val type: String? = null,
    val reportDate: String? = null,
    val photos: List<ReportPhotoDto> = emptyList(),
)

/** ReportPhotoResponseDTO del backend. */
@Serializable
data class ReportPhotoDto(
    val idReportPhoto: Long,
    val imageUrl: String,
)
