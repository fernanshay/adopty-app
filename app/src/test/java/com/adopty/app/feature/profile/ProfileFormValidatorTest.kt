package com.adopty.app.feature.profile

import com.adopty.app.core.form.FieldError
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.HousingType
import com.adopty.app.testutil.ANA
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** PROF_CA08 (docs/specs/05-user-profile.md). */
class ProfileFormValidatorTest {

    private val valid = ProfileForm(
        firstName = "Ana", lastName = "Torres", phone = "987654321", hours = "4",
        housingType = HousingType.APARTMENT, activityLevel = ActivityLevel.MEDIUM,
    )

    private fun errors(form: ProfileForm) = ProfileFormValidator.validate(form)

    @Test
    fun PROF_CA08_unFormularioCompletoNoTieneErrores() {
        assertEquals(emptyMap<ProfileField, FieldError>(), errors(valid))
        assertEquals(emptyMap<ProfileField, FieldError>(), errors(valid.copy(phone = "", hours = "0")))
    }

    @Test
    fun PROF_CA08_nombreYApellidoSonObligatoriosDeHasta100() {
        assertEquals(FieldError.Required, errors(valid.copy(firstName = "  "))[ProfileField.FIRST_NAME])
        assertEquals(FieldError.TooLong(100), errors(valid.copy(lastName = "a".repeat(101)))[ProfileField.LAST_NAME])
    }

    @Test
    fun PROF_CA08_elTelefonoTieneDe7A20Digitos() {
        assertEquals(FieldError.InvalidPhone, errors(valid.copy(phone = "123456"))[ProfileField.PHONE])
        assertNull(errors(valid.copy(phone = "+51987654321"))[ProfileField.PHONE])
    }

    @Test
    fun PROF_CA08_lasHorasVanDe0A24() {
        listOf("", "25", "x").forEach { assertTrue(it, ProfileField.HOURS in errors(valid.copy(hours = it))) }
        assertNull(errors(valid.copy(hours = "24"))[ProfileField.HOURS])
    }

    @Test
    fun PROF_CA08_viviendaYActividadSinSeleccionSonObligatorias() {
        val result = errors(valid.copy(housingType = null, activityLevel = null))

        assertEquals(FieldError.Required, result[ProfileField.HOUSING])
        assertEquals(FieldError.Required, result[ProfileField.ACTIVITY])
    }

    @Test
    fun PROF_CA08_alEnviarSeRecortaYElTelefonoVacioEsNulo() {
        val update = ProfileFormValidator.toUpdateOrNull(valid.copy(firstName = " Ana ", phone = "  "))!!

        assertEquals("Ana", update.firstName)
        assertNull(update.phone)
        assertEquals(4, update.hoursAwayPerDay)
        assertNull(ProfileFormValidator.toUpdateOrNull(valid.copy(hours = "")))
    }

    @Test
    fun PROF_CA05_elFormularioSePrecargaConElPerfil() {
        assertEquals(
            ProfileForm(
                firstName = "Ana", lastName = "Torres", phone = "987654321", hours = "4",
                hasChildren = false, hasOtherPets = true,
                housingType = HousingType.APARTMENT, activityLevel = ActivityLevel.MEDIUM,
            ),
            ProfileFormValidator.formOf(ANA),
        )
    }
}
