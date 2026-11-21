package com.adopty.app.data.mapper

import com.adopty.app.data.remote.dto.PetRequestDto
import com.adopty.app.data.remote.dto.PublicationCreationRequestDto
import com.adopty.app.domain.model.NewPet
import com.adopty.app.domain.model.NewPublication

fun NewPublication.toDto() = PublicationCreationRequestDto(
    title = title,
    detail = detail,
    location = location,
    latitude = point.latitude,
    longitude = point.longitude,
    pet = pet.toDto(),
)

private fun NewPet.toDto() = PetRequestDto(
    name = name,
    breed = breed,
    age = age,
    weight = weight,
    description = description,
    vaccinated = vaccinated,
    sterilized = sterilized,
    goodWithChildren = goodWithChildren,
    goodWithOtherPets = goodWithOtherPets,
    healthCondition = healthCondition,
    specie = specie.name,
    gender = gender.name,
    idealHousing = idealHousing.name,
    energyLevel = energyLevel.name,
)

/**
 * Campos de formulario de `POST /api/publications/creation`. Desde el commit `162aa4f` del backend ya no es una parte
 * JSON `data` sino campos planos (`@ModelAttribute`): `title`, `detail`, `location`, `latitude`, `longitude` y los de la
 * mascota con el prefijo `pet.`. La condición de salud solo se envía si hay.
 */
fun PublicationCreationRequestDto.toFormFields(): Map<String, String> = buildMap {
    put("title", title)
    put("detail", detail)
    put("location", location)
    put("latitude", latitude.plain())
    put("longitude", longitude.plain())
    put("pet.name", pet.name)
    put("pet.breed", pet.breed)
    put("pet.age", pet.age.toString())
    put("pet.weight", pet.weight.plain())
    put("pet.description", pet.description)
    put("pet.vaccinated", pet.vaccinated.toString())
    put("pet.sterilized", pet.sterilized.toString())
    put("pet.goodWithChildren", pet.goodWithChildren.toString())
    put("pet.goodWithOtherPets", pet.goodWithOtherPets.toString())
    pet.healthCondition?.let { put("pet.healthCondition", it) }
    put("pet.specie", pet.specie)
    put("pet.gender", pet.gender)
    put("pet.idealHousing", pet.idealHousing)
    put("pet.energyLevel", pet.energyLevel)
}

/** Sin notación científica (`1.0E7`), que el backend no entiende. */
private fun Double.plain(): String = toBigDecimal().toPlainString()
