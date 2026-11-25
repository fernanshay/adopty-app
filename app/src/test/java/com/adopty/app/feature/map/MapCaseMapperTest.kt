package com.adopty.app.feature.map

import com.adopty.app.data.remote.dto.PetResponseDto
import com.adopty.app.data.remote.dto.PhotoPetDto
import com.adopty.app.data.remote.dto.PublicationResponseDto
import com.adopty.app.data.remote.dto.ReportPhotoDto
import com.adopty.app.data.remote.dto.ReportResponseDto
import com.adopty.app.domain.model.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MapCaseMapperTest {

    private val report = ReportResponseDto(
        idReport = 9,
        title = "Perro perdido",
        description = "Collar rojo",
        location = "Parque de Surco",
        latitude = -12.14,
        longitude = -77.01,
        type = "LOST",
        status = "OPEN",
        photos = listOf(ReportPhotoDto(1, "https://f/1.jpg"), ReportPhotoDto(2, "https://f/2.jpg")),
    )
    private val publication = PublicationResponseDto(
        title = "Canela busca hogar",
        detail = "Muy cariñosa",
        location = "Miraflores, Lima",
        latitude = -12.1211,
        longitude = -77.0297,
        petId = 3,
    )

    @Test
    fun MAP_CA02_unReporteAbiertoSeConvierteEnMarcador() {
        val expected = MapCase(
            id = 9,
            type = MapCaseType.LOST,
            point = GeoPoint(-12.14, -77.01),
            title = "Perro perdido",
            place = "Parque de Surco",
            description = "Collar rojo",
            photoUrl = "https://f/1.jpg",
        )
        assertEquals(expected, report.toMapCase())
        assertEquals(MapCaseType.FOUND, report.copy(type = "FOUND").toMapCase()?.type)
    }

    @Test
    fun MAP_CA02_unaPublicacionSeConvierteEnMarcadorDeAdopcionSinFoto() {
        val case = publication.toMapCase()!!

        assertEquals("ADOPTION-3", case.key)
        assertEquals("Canela busca hogar", case.title)
        assertEquals("Miraflores, Lima", case.place)
        assertEquals("Muy cariñosa", case.description)
        assertNull(case.photoUrl)
    }

    @Test
    fun MAP_CA02_losReportesCerradosYDeTipoDesconocidoNoAparecen() {
        assertNull(report.copy(status = "CLOSED").toMapCase())
        assertNull(report.copy(type = "SIGHTED").toMapCase())
        assertNull(report.copy(type = null).toMapCase())
    }

    @Test
    fun MAP_CA02_sinCoordenadasValidasNoHayMarcador() {
        assertNull(report.copy(latitude = null).toMapCase())
        assertNull(report.copy(longitude = null).toMapCase())
        assertNull(report.copy(latitude = 90.5).toMapCase())
        assertNull(report.copy(longitude = -180.5).toMapCase())
        assertNull(publication.copy(latitude = null).toMapCase())
        assertNull(publication.copy(longitude = 181.0).toMapCase())
    }

    @Test
    fun MAP_CA02_losTextosEnBlancoQuedanVacios() {
        val case = report.copy(location = "  ", description = "", photos = emptyList()).toMapCase()!!

        assertNull(case.place)
        assertNull(case.description)
        assertNull(case.photoUrl)
    }

    @Test
    fun MAP_CA04_laVistaPreviaUsaLaFotoPrincipalDeLaMascota() {
        val pet = PetResponseDto(
            idPet = 3,
            name = "Canela",
            breed = "Mestiza",
            weight = 12.5,
            photos = listOf(
                PhotoPetDto(1, "https://f/segunda.jpg", primaryPhoto = false, displayOrder = 0),
                PhotoPetDto(2, "https://f/principal.jpg", primaryPhoto = true, displayOrder = 1),
            ),
        )

        assertEquals(MapPetPreview("Canela", "Mestiza", 12.5, "https://f/principal.jpg"), pet.toMapPetPreview())
        assertNull(pet.copy(photos = emptyList()).toMapPetPreview().photoUrl)
    }
}
