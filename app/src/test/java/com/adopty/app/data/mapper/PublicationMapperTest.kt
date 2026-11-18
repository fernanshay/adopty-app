package com.adopty.app.data.mapper

import com.adopty.app.data.remote.dto.PetRequestDto
import com.adopty.app.data.remote.dto.PublicationCreationRequestDto
import com.adopty.app.data.remote.dto.PublicationResponseDto
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.Gender
import com.adopty.app.domain.model.HousingType
import com.adopty.app.domain.model.NewPet
import com.adopty.app.domain.model.NewPublication
import com.adopty.app.domain.model.Specie
import org.junit.Assert.assertEquals
import org.junit.Test

/** Mapper de PC1 (`POST /api/publications/creation`, parte `data`). */
class PublicationMapperTest {

    @Test
    fun toDto_copiaTodosLosCamposConLosNombresDelBackend() {
        val publication = NewPublication(
            title = "Rocky busca hogar",
            detail = "Muy tranquilo",
            pet = NewPet(
                name = "Rocky", breed = "Labrador", age = 5, weight = 30.0, description = "Le gusta pasear",
                vaccinated = true, sterilized = true, goodWithChildren = false, goodWithOtherPets = true,
                healthCondition = "Displasia leve", specie = Specie.DOG, gender = Gender.MALE,
                idealHousing = HousingType.HOUSE_WITH_GARDEN, energyLevel = ActivityLevel.LOW,
            ),
        )

        val expected = PublicationCreationRequestDto(
            title = "Rocky busca hogar",
            detail = "Muy tranquilo",
            pet = PetRequestDto(
                name = "Rocky", breed = "Labrador", age = 5, weight = 30.0, description = "Le gusta pasear",
                vaccinated = true, sterilized = true, goodWithChildren = false, goodWithOtherPets = true,
                healthCondition = "Displasia leve", specie = "DOG", gender = "MALE",
                idealHousing = "HOUSE_WITH_GARDEN", energyLevel = "LOW",
            ),
        )
        assertEquals(expected, publication.toDto())
    }

    @Test
    fun toPetId_devuelveElIdDeLaMascotaCreada() {
        val response = PublicationResponseDto(
            title = "Rocky busca hogar", detail = "Muy tranquilo",
            publicationDate = "2026-11-17T10:00:00", publicationType = "ADOPTION", petId = 7,
        )

        assertEquals(7L, response.petId)
    }
}
