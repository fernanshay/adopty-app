package com.adopty.app.feature.publication

import com.adopty.app.core.form.FieldError
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.Gender
import com.adopty.app.domain.model.HousingType
import com.adopty.app.domain.model.NewPet
import com.adopty.app.domain.model.NewPublication
import com.adopty.app.domain.model.Specie
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.adopty.app.domain.model.GeoPoint

/** PUB_CA02: reglas del formulario, con los mismos límites que `PublicationCreationRequestDTO` y `PetRequestDTO`. */
class PublicationFormValidatorTest {

    private val valid = PublicationForm(
        title = "Canela busca hogar", detail = "Rescatada en Miraflores", name = "Canela", breed = "Mestiza",
        age = "2", weight = "12.5", description = "Juguetona y cariñosa",
        specie = Specie.DOG, gender = Gender.FEMALE, idealHousing = HousingType.HOUSE, energyLevel = ActivityLevel.MEDIUM,
        location = "Miraflores, Lima", point = GeoPoint(-12.1211, -77.0297),
    )

    private fun errors(form: PublicationForm) = PublicationFormValidator.validate(form)

    @Test
    fun PUB_CA02_formularioValidoNoTieneErrores() {
        assertTrue(errors(valid).isEmpty())
        assertTrue(valid.hasAllChoices)
    }

    @Test
    fun PUB_CA02_tituloYDetalleObligatoriosConSusLimites() {
        assertEquals(FieldError.Required, errors(valid.copy(title = "  "))[PublicationField.TITLE])
        assertEquals(FieldError.TooLong(150), errors(valid.copy(title = "a".repeat(151)))[PublicationField.TITLE])
        assertTrue(errors(valid.copy(title = "a".repeat(150))).isEmpty())
        assertEquals(FieldError.Required, errors(valid.copy(detail = ""))[PublicationField.DETAIL])
        assertEquals(FieldError.TooLong(500), errors(valid.copy(detail = "a".repeat(501)))[PublicationField.DETAIL])
    }

    @Test
    fun PUB_CA02_nombreRazaYDescripcionObligatoriosConSusLimites() {
        assertEquals(FieldError.Required, errors(valid.copy(name = ""))[PublicationField.NAME])
        assertEquals(FieldError.TooLong(120), errors(valid.copy(name = "a".repeat(121)))[PublicationField.NAME])
        assertEquals(FieldError.Required, errors(valid.copy(breed = ""))[PublicationField.BREED])
        assertEquals(FieldError.TooLong(80), errors(valid.copy(breed = "a".repeat(81)))[PublicationField.BREED])
        assertEquals(FieldError.Required, errors(valid.copy(description = ""))[PublicationField.DESCRIPTION])
        assertEquals(FieldError.TooLong(500), errors(valid.copy(description = "a".repeat(501)))[PublicationField.DESCRIPTION])
    }

    @Test
    fun PUB_CA02_laCondicionDeSaludEsOpcionalPeroDeHasta200() {
        assertTrue(errors(valid.copy(healthCondition = "")).isEmpty())
        assertTrue(errors(valid.copy(healthCondition = "a".repeat(200))).isEmpty())
        assertEquals(FieldError.TooLong(200), errors(valid.copy(healthCondition = "a".repeat(201)))[PublicationField.HEALTH_CONDITION])
    }

    @Test
    fun PUB_CA02_edadEnteraDe0a50() {
        assertEquals(FieldError.Required, errors(valid.copy(age = ""))[PublicationField.AGE])
        listOf("-1", "51", "2.5", "abc", "1e1", "+3", "1000").forEach { age ->
            assertEquals(age, FieldError.InvalidAge, errors(valid.copy(age = age))[PublicationField.AGE])
        }
        listOf("0", "1", "50").forEach { age -> assertNull(age, errors(valid.copy(age = age))[PublicationField.AGE]) }
    }

    @Test
    fun PUB_CA02_pesoMayorQueCeroAceptandoComaOPunto() {
        assertEquals(FieldError.Required, errors(valid.copy(weight = ""))[PublicationField.WEIGHT])
        listOf("0", "0.0", "-3", "abc", "NaN", "Infinity", "1.2.3", "12,5,1").forEach { weight ->
            assertEquals(weight, FieldError.InvalidWeight, errors(valid.copy(weight = weight))[PublicationField.WEIGHT])
        }
        listOf("0.1", "12", "12.5", "12,5").forEach { weight ->
            assertNull(weight, errors(valid.copy(weight = weight))[PublicationField.WEIGHT])
        }
    }

    @Test
    fun PUB_CA02_hacenFaltaLasCuatroElecciones() {
        assertFalse(valid.copy(specie = null).hasAllChoices)
        assertFalse(valid.copy(gender = null).hasAllChoices)
        assertFalse(valid.copy(idealHousing = null).hasAllChoices)
        assertFalse(valid.copy(energyLevel = null).hasAllChoices)
    }

    @Test
    fun PUB_CA04_losDatosSeEnvianLimpiosYLaComaSeVuelvePunto() {
        val form = valid.copy(
            title = "  Canela busca hogar ", name = " Canela ", breed = " Mestiza ", weight = " 12,5 ",
            healthCondition = "  ", vaccinated = true, goodWithChildren = true,
        )

        assertEquals(
            NewPublication(
                title = "Canela busca hogar", detail = "Rescatada en Miraflores",
                location = "Miraflores, Lima", point = GeoPoint(-12.1211, -77.0297),
                pet = NewPet(
                    name = "Canela", breed = "Mestiza", age = 2, weight = 12.5, description = "Juguetona y cariñosa",
                    vaccinated = true, sterilized = false, goodWithChildren = true, goodWithOtherPets = false,
                    healthCondition = null, specie = Specie.DOG, gender = Gender.FEMALE,
                    idealHousing = HousingType.HOUSE, energyLevel = ActivityLevel.MEDIUM,
                ),
            ),
            form.toNewPublicationOrNull(),
        )
    }

    @Test
    fun PUB_CA04_sinTodosLosDatosNoSeArmaLaPublicacion() {
        assertNull(valid.copy(specie = null).toNewPublicationOrNull())
        assertNull(valid.copy(age = "abc").toNewPublicationOrNull())
        assertNull(valid.copy(weight = "").toNewPublicationOrNull())
        assertNull("sin coordenadas el backend responde 400", valid.copy(point = null).toNewPublicationOrNull())
        assertNull(valid.copy(location = " ").toNewPublicationOrNull())
    }

    @Test
    fun PUB_CA12_laUbicacionEsObligatoriaYDeHasta200() {
        assertEquals(FieldError.Required, errors(valid.copy(location = " "))[PublicationField.LOCATION])
        assertEquals(FieldError.TooLong(200), errors(valid.copy(location = "a".repeat(201)))[PublicationField.LOCATION])
        assertTrue(errors(valid.copy(location = "a".repeat(200))).isEmpty())
    }
}
