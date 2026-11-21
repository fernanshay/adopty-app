package com.adopty.app.data.mapper

import com.adopty.app.data.remote.dto.PetResponseDto
import com.adopty.app.data.remote.dto.PublicationResponseDto
import com.adopty.app.data.remote.dto.ReportResponseDto
import com.adopty.app.domain.model.FeedPost
import com.adopty.app.domain.model.PostPet
import com.adopty.app.domain.model.PostType
import com.adopty.app.domain.model.ReportType

// Spec 01 en S2. El backend no tiene autor, distrito, etiquetas, compatibilidad, likes ni comentarios:
// esos campos quedan vacíos (ver api-contract.md → F1, F2, F3, P2).

/**
 * Publicación de adopción + su mascota (P1). El backend no envía id de publicación; como una mascota solo
 * puede tener una publicación activa, se usa el id de la mascota.
 */
fun PublicationResponseDto.toFeedPost(pet: PetResponseDto, likedByMe: Boolean) = FeedPost(
    id = petId,
    type = PostType.ADOPTION,
    author = null,
    pet = PostPet(
        id = pet.idPet,
        name = pet.name,
        specie = pet.specie.toEnumOrNull(),
        breed = pet.breed,
        ageYears = pet.age,
        photoUrls = pet.photos.sortedPhotoUrls(),
    ),
    district = location?.takeIf { it.isNotBlank() },
    createdAt = (publicationDate ?: pet.createdAt).toBackendDateTime("publicationDate"),
    description = detail ?: pet.description.orEmpty(),
    tags = emptyList(),
    hashtags = emptyList(),
    compatibilityScore = null,
    aiBadge = null,
    lastSeenText = null,
    reportType = null,
    likeCount = if (likedByMe) 1 else 0,
    commentCount = 0,
    likedByMe = likedByMe,
    savedByMe = false,
)

/** Reporte de animal perdido o encontrado. No tiene mascota registrada: el título hace de nombre. */
fun ReportResponseDto.toFeedPost(likedByMe: Boolean) = FeedPost(
    id = idReport,
    type = PostType.REPORT,
    author = null,
    pet = PostPet(
        id = null,
        name = title,
        specie = null,
        breed = "",
        ageYears = null,
        photoUrls = photos.map { it.imageUrl },
    ),
    district = null,
    createdAt = reportDate.toBackendDateTime("reportDate"),
    description = description.orEmpty(),
    tags = emptyList(),
    hashtags = emptyList(),
    compatibilityScore = null,
    aiBadge = null,
    lastSeenText = location?.takeIf { it.isNotBlank() },
    reportType = type.toEnum<ReportType>("type"),
    likeCount = if (likedByMe) 1 else 0,
    commentCount = 0,
    likedByMe = likedByMe,
    savedByMe = false,
)
