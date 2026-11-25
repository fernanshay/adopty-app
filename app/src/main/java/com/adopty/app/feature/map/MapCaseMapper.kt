package com.adopty.app.feature.map

import com.adopty.app.data.mapper.sortedPhotoUrls
import com.adopty.app.data.mapper.toEnumOrNull
import com.adopty.app.data.remote.dto.PetResponseDto
import com.adopty.app.data.remote.dto.PublicationResponseDto
import com.adopty.app.data.remote.dto.ReportResponseDto
import com.adopty.app.domain.model.GeoPoint
import com.adopty.app.domain.model.ReportType

// MAP_CA02: lo que no se puede ubicar o ya no está vigente no genera marcador (`null`).

fun PublicationResponseDto.toMapCase(): MapCase? {
    val point = validPoint(latitude, longitude) ?: return null
    return MapCase(
        id = petId,
        type = MapCaseType.ADOPTION,
        point = point,
        title = title.orEmpty(),
        place = location.orNullIfBlank(),
        description = detail.orNullIfBlank(),
        photoUrl = null,
    )
}

fun ReportResponseDto.toMapCase(): MapCase? {
    if (status == STATUS_CLOSED) return null
    val caseType = when (type.toEnumOrNull<ReportType>()) {
        ReportType.LOST -> MapCaseType.LOST
        ReportType.FOUND -> MapCaseType.FOUND
        null -> return null
    }
    val point = validPoint(latitude, longitude) ?: return null
    return MapCase(
        id = idReport,
        type = caseType,
        point = point,
        title = title,
        place = location.orNullIfBlank(),
        description = description.orNullIfBlank(),
        photoUrl = photos.firstOrNull()?.imageUrl,
    )
}

/** Solo lo que muestra la tarjeta: así un enum desconocido en otro campo no la rompe. */
fun PetResponseDto.toMapPetPreview() = MapPetPreview(
    name = name,
    breed = breed,
    weightKg = weight,
    photoUrl = photos.sortedPhotoUrls().firstOrNull(),
)

private fun validPoint(latitude: Double?, longitude: Double?): GeoPoint? =
    if (latitude != null && longitude != null && latitude in -90.0..90.0 && longitude in -180.0..180.0) {
        GeoPoint(latitude, longitude)
    } else {
        null
    }

private fun String?.orNullIfBlank(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

private const val STATUS_CLOSED = "CLOSED"
