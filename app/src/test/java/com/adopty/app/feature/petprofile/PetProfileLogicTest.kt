package com.adopty.app.feature.petprofile

import com.adopty.app.data.repository.FakeData
import com.adopty.app.domain.model.HousingType
import org.junit.Assert.assertEquals
import org.junit.Test

class PetProfileLogicTest {

    private val canela = FakeData.pets.first { it.id == FakeData.CANELA_ID }

    @Test
    fun losRasgosSalenDeLosDatosDeLaMascotaEnElOrdenDelFigma() {
        assertEquals(
            listOf(
                PetTrait.STERILIZED, PetTrait.VACCINATED, PetTrait.APARTMENT_FRIENDLY,
                PetTrait.GOOD_WITH_CHILDREN, PetTrait.GOOD_WITH_PETS,
            ),
            canela.traits,
        )
    }

    @Test
    fun soloSeMuestranLosRasgosQueCumple() {
        val pet = canela.copy(
            sterilized = false, vaccinated = true, idealHousing = HousingType.HOUSE_WITH_GARDEN,
            goodWithChildren = false, goodWithOtherPets = false,
        )
        assertEquals(listOf(PetTrait.VACCINATED), pet.traits)
    }

    @Test
    fun sinViviendaIdealNoSeMuestraAptoParaDepartamento() {
        assertEquals(false, PetTrait.APARTMENT_FRIENDLY in canela.copy(idealHousing = null).traits)
    }
}

class FormatWeightTest {
    @Test
    fun pesoEnteroSinDecimales() = assertEquals("14", formatWeightKg(14.0))

    @Test
    fun pesoConDecimalUsaPuntoComoEnPeru() = assertEquals("3.5", formatWeightKg(3.5))

    @Test
    fun redondeaAUnDecimal() = assertEquals("9.3", formatWeightKg(9.26))
}
