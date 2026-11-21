package com.adopty.app.data.mapper

import com.adopty.app.data.remote.dto.PetResponseDto
import com.adopty.app.data.remote.dto.PhotoPetDto
import com.adopty.app.domain.model.Pet

/** P1 → [Pet]. Tamaño, distrito, albergue y favorito no existen en el backend y quedan vacíos. */
fun PetResponseDto.toPet() = Pet(
    id = idPet,
    name = name,
    specie = specie.toEnum("specie"),
    breed = breed,
    ageYears = age,
    weightKg = weight,
    gender = gender.toEnum("gender"),
    status = petStatus.toEnum("petStatus"),
    energyLevel = energyLevel.toEnum("energyLevel"),
    description = description.orEmpty(),
    vaccinated = vaccinated,
    sterilized = sterilized,
    goodWithChildren = goodWithChildren,
    goodWithOtherPets = goodWithOtherPets,
    idealHousing = idealHousing.toEnumOrNull(),
    healthCondition = healthCondition?.takeIf { it.isNotBlank() },
    photoUrls = photos.sortedPhotoUrls(),
)

/** La foto principal primero y el resto según `displayOrder`. */
internal fun List<PhotoPetDto>.sortedPhotoUrls(): List<String> =
    sortedWith(compareByDescending<PhotoPetDto> { it.primaryPhoto }.thenBy { it.displayOrder })
        .map { it.imageUrl }
