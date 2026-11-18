package com.adopty.app.data.remote.dto

import kotlinx.serialization.Serializable

/**
 * PetResponseDTO del backend (`GET /api/pets/{id}`). Los enums llegan como texto y el mapper los valida,
 * para que un valor nuevo en el backend no rompa toda la lista.
 */
@Serializable
data class PetResponseDto(
    val idPet: Long,
    val name: String,
    val breed: String = "",
    val age: Int = 0,
    val weight: Double? = null,
    val description: String? = null,
    val vaccinated: Boolean = false,
    val sterilized: Boolean = false,
    val goodWithChildren: Boolean = false,
    val goodWithOtherPets: Boolean = false,
    val healthCondition: String? = null,
    val specie: String? = null,
    val gender: String? = null,
    val petStatus: String? = null,
    val idealHousing: String? = null,
    val energyLevel: String? = null,
    val createdAt: String? = null,
    val photos: List<PhotoPetDto> = emptyList(),
)

/** PhotoPetResponseDTO del backend. */
@Serializable
data class PhotoPetDto(
    val idPhotoPet: Long,
    val imageUrl: String,
    val primaryPhoto: Boolean = false,
    val displayOrder: Int = 0,
)
