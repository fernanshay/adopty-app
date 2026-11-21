package com.adopty.app.data.mapper

import com.adopty.app.data.remote.dto.PetResponseDto
import com.adopty.app.data.remote.dto.PhotoPetDto
import com.adopty.app.data.remote.dto.PublicationResponseDto
import com.adopty.app.data.remote.dto.ReportPhotoDto
import com.adopty.app.data.remote.dto.ReportResponseDto
import com.adopty.app.domain.model.PostType
import com.adopty.app.domain.model.ReportType
import com.adopty.app.domain.model.Specie
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

/** Spec 01 en S2: publicaciones (+ mascota) y reportes del backend → [com.adopty.app.domain.model.FeedPost]. */
class FeedMapperTest {

    private val publication = PublicationResponseDto(
        title = "Canela busca hogar",
        detail = "Rescatada en Miraflores, muy cariñosa",
        publicationDate = "2026-11-17T10:15:30",
        publicationType = "ADOPTION",
        petId = 42,
    )

    private val pet = PetResponseDto(
        idPet = 42, name = "Canela", breed = "Mestiza", age = 2, weight = 12.5, description = "Juguetona",
        vaccinated = true, sterilized = true, goodWithChildren = true, goodWithOtherPets = false,
        healthCondition = null, specie = "DOG", gender = "FEMALE", petStatus = "AVAILABLE",
        idealHousing = "HOUSE", energyLevel = "MEDIUM", createdAt = "2026-11-01T09:00:00",
        photos = listOf(
            PhotoPetDto(idPhotoPet = 2, imageUrl = "https://img/2.jpg", primaryPhoto = false, displayOrder = 1),
            PhotoPetDto(idPhotoPet = 1, imageUrl = "https://img/1.jpg", primaryPhoto = true, displayOrder = 0),
        ),
    )

    @Test
    fun publicacionConSuMascota_seConvierteEnPostDeAdopcion() {
        val post = publication.toFeedPost(pet, likedByMe = false)

        assertEquals(42L, post.id) // el backend no envía id de publicación: se usa el de la mascota
        assertEquals(PostType.ADOPTION, post.type)
        assertEquals(42L, post.pet.id)
        assertEquals("Canela", post.pet.name)
        assertEquals(Specie.DOG, post.pet.specie)
        assertEquals("Mestiza", post.pet.breed)
        assertEquals(2, post.pet.ageYears)
        assertEquals(listOf("https://img/1.jpg", "https://img/2.jpg"), post.pet.photoUrls) // principal primero
        assertEquals("Rescatada en Miraflores, muy cariñosa", post.description)
        assertEquals(LocalDateTime.of(2026, 11, 17, 10, 15, 30), post.createdAt)
        assertNull(post.author)
        assertNull(post.district)
        assertNull(post.compatibilityScore)
        assertNull(post.reportType)
        assertEquals(0, post.likeCount)
        assertFalse(post.likedByMe)
    }

    @Test
    fun reporte_seConvierteEnPostDeReporteConLaUbicacionComoUltimaVez() {
        val report = ReportResponseDto(
            idReport = 7, title = "Gatito perdido en Surco", description = "Siamés con collar rojo",
            location = "Parque Kennedy, Miraflores", type = "LOST", reportDate = "2026-11-16T18:00:00.123456",
            photos = listOf(ReportPhotoDto(idReportPhoto = 3, imageUrl = "https://img/r3.jpg")),
        )

        val post = report.toFeedPost(likedByMe = true)

        assertEquals(7L, post.id)
        assertEquals(PostType.REPORT, post.type)
        assertEquals(ReportType.LOST, post.reportType)
        assertNull(post.pet.id)
        assertEquals("Gatito perdido en Surco", post.pet.name) // el reporte no tiene nombre de mascota
        assertNull(post.pet.specie)
        assertEquals(listOf("https://img/r3.jpg"), post.pet.photoUrls)
        assertEquals("Siamés con collar rojo", post.description)
        assertEquals("Parque Kennedy, Miraflores", post.lastSeenText)
        assertEquals(LocalDateTime.of(2026, 11, 16, 18, 0, 0, 123_456_000), post.createdAt)
        assertTrue(post.likedByMe)
    }

    @Test
    fun valoresDeEnumDesconocidos_noRompenElMapeo() {
        val post = publication.toFeedPost(pet.copy(specie = "BIRD"), likedByMe = false)

        assertNull(post.pet.specie)
    }
}
