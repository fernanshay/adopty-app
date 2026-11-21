package com.adopty.app.data.mapper

import com.adopty.app.data.remote.dto.CompatibilityResponseDto
import com.adopty.app.domain.model.Compatibility
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Test

/** P2 real (`GET /api/compatibility/{idPet}`): `{score, reason, recommendation}` → [Compatibility]. */
class CompatibilityMapperTest {

    @Test
    fun PET_CA03_copiaElPuntajeElMotivoYLaRecomendacion() {
        val dto = CompatibilityResponseDto(
            score = 87, reason = "Vives en departamento y Canela es tranquila.", recommendation = "Pasea 2 veces al día.",
        )

        assertEquals(
            Compatibility(87, "Vives en departamento y Canela es tranquila.", "Pasea 2 veces al día."),
            dto.toCompatibility(),
        )
    }

    @Test
    fun PET_CA03_recortaLosEspaciosDeLosTextosQueGeneraLaIa() {
        val dto = CompatibilityResponseDto(score = 50, reason = "  Buen match.\n", recommendation = " Paseos largos. ")

        assertEquals(Compatibility(50, "Buen match.", "Paseos largos."), dto.toCompatibility())
    }

    @Test
    fun PET_CA03_unPuntajeFueraDeRangoSeAcotaAl0O100() {
        assertEquals(100, CompatibilityResponseDto(score = 140, reason = "x", recommendation = "y").toCompatibility().score)
        assertEquals(0, CompatibilityResponseDto(score = -5, reason = "x", recommendation = "y").toCompatibility().score)
    }

    @Test
    fun PET_CA03_sinMotivoNiRecomendacionQuedanVacios() {
        assertEquals(Compatibility(70, "", ""), CompatibilityResponseDto(score = 70).toCompatibility())
    }

    @Test(expected = SerializationException::class)
    fun PET_CA03_sinPuntajeEsUnaRespuestaInesperada() {
        CompatibilityResponseDto(reason = "x").toCompatibility()
    }
}
