package com.adopty.app.data.remote.dto

import kotlinx.serialization.Serializable

/** Datos de `POST /api/publications/creation` (PublicationCreationRequestDTO del backend); viajan como campos planos. */
@Serializable
data class PublicationCreationRequestDto(
    val title: String,
    val detail: String,
    val location: String,
    val latitude: Double,
    val longitude: Double,
    val pet: PetRequestDto,
)

/** PetRequestDTO del backend. Los enums viajan como texto con el nombre del backend. */
@Serializable
data class PetRequestDto(
    val name: String,
    val breed: String,
    val age: Int,
    val weight: Double,
    val description: String,
    val vaccinated: Boolean,
    val sterilized: Boolean,
    val goodWithChildren: Boolean,
    val goodWithOtherPets: Boolean,
    val healthCondition: String? = null,
    val specie: String,
    val gender: String,
    val idealHousing: String,
    val energyLevel: String,
)

/** PublicationResponseDTO del backend (sin id de publicación; ver api-contract → F1). */
@Serializable
data class PublicationResponseDto(
    val title: String? = null,
    val detail: String? = null,
    val location: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val publicationDate: String? = null,
    val publicationType: String? = null,
    val petId: Long,
)
