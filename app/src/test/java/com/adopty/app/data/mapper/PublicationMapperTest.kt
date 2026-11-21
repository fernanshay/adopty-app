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
import com.adopty.app.domain.model.GeoPoint

/** Mapper de PC1 (`POST /api/publications/creation`, parte `data`). */
class PublicationMapperTest {

    @Test
    fun toDto_copiaTodosLosCamposConLosNombresDelBackend() {
        val publication = NewPublication(
            title = "Rocky busca hogar",
            detail = "Muy tranquilo",
            location = "San Isidro, Lima",
            point = GeoPoint(-12.0977, -77.0365),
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
            location = "San Isidro, Lima",
            latitude = -12.0977,
            longitude = -77.0365,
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

    @Test
    fun PUB_CA13_toFormFields_usaCamposPlanosConLaClaveDelBackend() {
        val dto = PublicationCreationRequestDto(
            title = "Rocky busca hogar", detail = "Muy tranquilo", location = "San Isidro, Lima",
            latitude = -12.0977, longitude = -77.0365,
            pet = PetRequestDto(
                name = "Rocky", breed = "Labrador", age = 5, weight = 30.0, description = "Le gusta pasear",
                vaccinated = true, sterilized = false, goodWithChildren = true, goodWithOtherPets = false,
                healthCondition = "Displasia leve", specie = "DOG", gender = "MALE",
                idealHousing = "HOUSE_WITH_GARDEN", energyLevel = "LOW",
            ),
        )

        assertEquals(
            mapOf(
                "title" to "Rocky busca hogar", "detail" to "Muy tranquilo", "location" to "San Isidro, Lima",
                "latitude" to "-12.0977", "longitude" to "-77.0365",
                "pet.name" to "Rocky", "pet.breed" to "Labrador", "pet.age" to "5", "pet.weight" to "30.0",
                "pet.description" to "Le gusta pasear", "pet.vaccinated" to "true", "pet.sterilized" to "false",
                "pet.goodWithChildren" to "true", "pet.goodWithOtherPets" to "false",
                "pet.healthCondition" to "Displasia leve", "pet.specie" to "DOG", "pet.gender" to "MALE",
                "pet.idealHousing" to "HOUSE_WITH_GARDEN", "pet.energyLevel" to "LOW",
            ),
            dto.toFormFields(),
        )
    }

    @Test
    fun PUB_CA13_toFormFields_sinCondicionDeSaludNoEnviaLaClave() {
        val dto = PublicationCreationRequestDto(
            title = "T", detail = "D", location = "L", latitude = 1.0, longitude = 2.0,
            pet = PetRequestDto(
                name = "N", breed = "B", age = 1, weight = 0.5, description = "x",
                vaccinated = false, sterilized = false, goodWithChildren = false, goodWithOtherPets = false,
                healthCondition = null, specie = "CAT", gender = "FEMALE", idealHousing = "APARTMENT", energyLevel = "HIGH",
            ),
        )

        assertEquals(false, dto.toFormFields().containsKey("pet.healthCondition"))
        assertEquals("0.5", dto.toFormFields()["pet.weight"])
    }
}
