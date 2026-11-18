package com.adopty.app.data.mapper

import com.adopty.app.data.remote.dto.PetRequestDto
import com.adopty.app.data.remote.dto.PublicationCreationRequestDto
import com.adopty.app.domain.model.NewPet
import com.adopty.app.domain.model.NewPublication

fun NewPublication.toDto() = PublicationCreationRequestDto(
    title = title,
    detail = detail,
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
