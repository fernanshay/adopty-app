package com.adopty.app.data.mapper

import com.adopty.app.data.remote.dto.PetResponseDto
import com.adopty.app.data.remote.dto.PhotoPetDto
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.Gender
import com.adopty.app.domain.model.HousingType
import com.adopty.app.domain.model.PetStatus
import com.adopty.app.domain.model.Specie
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/** Spec 02 en S2 (P1): `GET /api/pets/{id}` → [com.adopty.app.domain.model.Pet]. */
class PetMapperTest {

    private val dto = PetResponseDto(
        idPet = 5, name = "Rocky", breed = "Labrador", age = 4, weight = 28.5, description = "Tranquilo",
        vaccinated = true, sterilized = false, goodWithChildren = true, goodWithOtherPets = true,
        healthCondition = "Displasia leve", specie = "DOG", gender = "MALE", petStatus = "ADOPTED",
        idealHousing = "HOUSE_WITH_GARDEN", energyLevel = "LOW", createdAt = "2026-11-01T09:00:00",
        photos = listOf(
            PhotoPetDto(idPhotoPet = 3, imageUrl = "https://img/c.jpg", primaryPhoto = false, displayOrder = 2),
            PhotoPetDto(idPhotoPet = 1, imageUrl = "https://img/a.jpg", primaryPhoto = false, displayOrder = 0),
            PhotoPetDto(idPhotoPet = 2, imageUrl = "https://img/b.jpg", primaryPhoto = true, displayOrder = 1),
        ),
    )

    @Test
    fun PET_CA01_copiaLosDatosDelBackend() {
        val pet = dto.toPet()

        assertEquals(5L, pet.id)
        assertEquals("Rocky", pet.name)
        assertEquals(Specie.DOG, pet.specie)
        assertEquals("Labrador", pet.breed)
        assertEquals(4, pet.ageYears)
        assertEquals(28.5, pet.weightKg!!, 0.0)
        assertEquals(Gender.MALE, pet.gender)
        assertEquals(PetStatus.ADOPTED, pet.status)
        assertEquals(ActivityLevel.LOW, pet.energyLevel)
        assertEquals(HousingType.HOUSE_WITH_GARDEN, pet.idealHousing)
        assertEquals("Displasia leve", pet.healthCondition)
        assertEquals(true, pet.vaccinated)
        assertEquals(false, pet.sterilized)
    }

    @Test
    fun PET_CA01_fotoPrincipalPrimeroYLuegoPorOrden() {
        assertEquals(
            listOf("https://img/b.jpg", "https://img/a.jpg", "https://img/c.jpg"),
            dto.toPet().photoUrls,
        )
    }

    @Test
    fun camposQueElBackendNoTiene_quedanVacios() {
        val pet = dto.toPet()

        assertNull(pet.size)
        assertNull(pet.district)
        assertNull(pet.shelter)
        assertFalse(pet.isFavorite)
    }

    @Test
    fun condicionDeSaludEnBlanco_seConsideraNula() {
        assertNull(dto.copy(healthCondition = "  ").toPet().healthCondition)
    }

    @Test(expected = SerializationException::class)
    fun especieDesconocida_esUnaRespuestaInesperada() {
        dto.copy(specie = "BIRD").toPet()
    }
}
