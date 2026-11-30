package com.adopty.app.data.mapper

import com.adopty.app.data.remote.dto.AdoptionRequestResponseDto
import com.adopty.app.data.remote.dto.UserMeResponseDto
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.AdoptionRequest
import com.adopty.app.domain.model.AdoptionStatus
import com.adopty.app.domain.model.HousingType
import com.adopty.app.domain.model.UserProfile
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** AD1/AD2 y U1 del backend → modelos de dominio (spec 07). */
class AdoptionMapperTest {

    @Test
    fun ADP_CA03_laSolicitudCopiaIdMascotaYEstado() {
        val dto = AdoptionRequestResponseDto(
            idAdoptionRequest = 12, adoptionRequestStatus = "APPROVED", requestDate = "2026-11-20T10:00:00", idPet = 5,
        )

        assertEquals(AdoptionRequest(id = 12, petId = 5, status = AdoptionStatus.APPROVED), dto.toAdoptionRequest())
    }

    @Test
    fun ADP_CA07_reconoceLosEstadosCanceladaYNoSeleccionadaDelBackend() {
        assertEquals(AdoptionStatus.CANCELLED, AdoptionRequestResponseDto(1, "CANCELLED", null, 5).toAdoptionRequest().status)
        assertEquals(AdoptionStatus.NOT_SELECTED, AdoptionRequestResponseDto(1, "NOT_SELECTED", null, 5).toAdoptionRequest().status)
    }

    @Test(expected = SerializationException::class)
    fun ADP_CA03_unEstadoDesconocidoEsUnaRespuestaInesperada() {
        AdoptionRequestResponseDto(1, "OTRO", null, 5).toAdoptionRequest()
    }

    @Test(expected = SerializationException::class)
    fun ADP_CA03_sinIdDeMascotaEsUnaRespuestaInesperada() {
        AdoptionRequestResponseDto(1, "PENDING", null, null).toAdoptionRequest()
    }

    @Test
    fun ADP_CA01_elPerfilUneNombreYApellidoYCopiaLosDatosDelHogar() {
        val dto = UserMeResponseDto(
            firstName = "Ana", lastName = "Torres", email = "ana@mail.com", phone = "987654321",
            hoursAwayPerDay = 4, hasChildren = true, hasOtherPets = false, housingType = "HOUSE_WITH_GARDEN", activityLevel = "HIGH",
        )

        assertEquals(
            UserProfile(
                fullName = "Ana Torres", phone = "987654321", housingType = HousingType.HOUSE_WITH_GARDEN,
                hoursAwayPerDay = 4, hasChildren = true, hasOtherPets = false, activityLevel = ActivityLevel.HIGH,
                firstName = "Ana", lastName = "Torres", email = "ana@mail.com",
            ),
            dto.toUserProfile(),
        )
    }

    @Test
    fun ADP_CA01_sinApellidoNiTelefonoNoQuedanHuecos() {
        val profile = UserMeResponseDto(firstName = " Ana ", lastName = null, phone = "  ").toUserProfile()

        assertEquals("Ana", profile.fullName)
        assertNull(profile.phone)
    }

    @Test
    fun ADP_CA01_unEnumDesconocidoNoRompeElResumen() {
        val profile = UserMeResponseDto(firstName = "Ana", housingType = "CASTLE", activityLevel = "EXTREME").toUserProfile()

        assertNull(profile.housingType)
        assertNull(profile.activityLevel)
    }
}
