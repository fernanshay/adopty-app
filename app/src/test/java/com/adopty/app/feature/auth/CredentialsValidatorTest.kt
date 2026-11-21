package com.adopty.app.feature.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import com.adopty.app.core.form.FieldError

/** AUTH_CA01 (botón "Ingresar") y AUTH_CA04 (paso 1 del registro), con los límites del backend. */
class CredentialsValidatorTest {

    private val valid = RegisterForm(
        firstName = "Mariana", lastName = "Gómez", email = "mariana@mail.com", phone = "",
        password = "secreta123", confirmPassword = "secreta123",
    )

    private fun errors(form: RegisterForm) = CredentialsValidator.validateAccount(form)

    // --- AUTH_CA01 ---

    @Test
    fun AUTH_CA01_correoValido() {
        assertTrue(CredentialsValidator.isValidEmail("mariana@mail.com"))
        assertTrue(CredentialsValidator.isValidEmail("m.gomez+adopty@mail.com.pe"))
    }

    @Test
    fun AUTH_CA01_correoInvalido() {
        assertFalse(CredentialsValidator.isValidEmail(""))
        assertFalse(CredentialsValidator.isValidEmail("mariana"))
        assertFalse(CredentialsValidator.isValidEmail("mariana@"))
        assertFalse(CredentialsValidator.isValidEmail("@mail.com"))
        assertFalse(CredentialsValidator.isValidEmail("mariana@mail"))
        assertFalse(CredentialsValidator.isValidEmail("mari ana@mail.com"))
    }

    @Test
    fun AUTH_CA01_ingresarSoloConCorreoValidoYContrasenaNoVacia() {
        assertTrue(CredentialsValidator.canLogin("mariana@mail.com", "x"))
        assertFalse(CredentialsValidator.canLogin("mariana@mail.com", ""))
        assertFalse(CredentialsValidator.canLogin("mariana", "secreta123"))
        assertFalse(CredentialsValidator.canLogin("", ""))
    }

    // --- AUTH_CA04 ---

    @Test
    fun AUTH_CA04_formularioValidoNoTieneErrores() {
        assertTrue(errors(valid).isEmpty())
    }

    @Test
    fun AUTH_CA04_nombreYApellidoObligatoriosYDeHasta100() {
        assertEquals(FieldError.Required, errors(valid.copy(firstName = "  "))[RegisterField.FIRST_NAME])
        assertEquals(FieldError.Required, errors(valid.copy(lastName = ""))[RegisterField.LAST_NAME])
        assertEquals(FieldError.TooLong(100), errors(valid.copy(firstName = "a".repeat(101)))[RegisterField.FIRST_NAME])
        assertEquals(FieldError.TooLong(100), errors(valid.copy(lastName = "a".repeat(101)))[RegisterField.LAST_NAME])
        assertTrue(errors(valid.copy(firstName = "a".repeat(100))).isEmpty())
    }

    @Test
    fun AUTH_CA04_correoObligatorioValidoYDeHasta150() {
        assertEquals(FieldError.Required, errors(valid.copy(email = ""))[RegisterField.EMAIL])
        assertEquals(FieldError.InvalidEmail, errors(valid.copy(email = "mariana"))[RegisterField.EMAIL])
        val tooLong = "a".repeat(145) + "@x.com" // 151 caracteres
        assertEquals(FieldError.TooLong(150), errors(valid.copy(email = tooLong))[RegisterField.EMAIL])
    }

    @Test
    fun AUTH_CA04_telefonoVacioOCon7a20DigitosYMasOpcional() {
        assertTrue(errors(valid.copy(phone = "")).isEmpty())
        assertTrue(errors(valid.copy(phone = "987654321")).isEmpty())
        assertTrue(errors(valid.copy(phone = "+51987654321")).isEmpty())
        assertTrue(errors(valid.copy(phone = "1234567")).isEmpty())
        assertTrue(errors(valid.copy(phone = "1".repeat(20))).isEmpty())
    }

    @Test
    fun AUTH_CA04_telefonoInvalido() {
        listOf("123456", "1".repeat(21), "98765abc4", "+51 987 654 321", "++51987654321").forEach { phone ->
            assertEquals(phone, FieldError.InvalidPhone, errors(valid.copy(phone = phone))[RegisterField.PHONE])
        }
    }

    @Test
    fun AUTH_CA04_contrasenaDe8a32Caracteres() {
        assertEquals(FieldError.Required, errors(valid.copy(password = "", confirmPassword = ""))[RegisterField.PASSWORD])
        assertEquals(
            FieldError.PasswordLength,
            errors(valid.copy(password = "1234567", confirmPassword = "1234567"))[RegisterField.PASSWORD],
        )
        assertEquals(
            FieldError.PasswordLength,
            errors(valid.copy(password = "a".repeat(33), confirmPassword = "a".repeat(33)))[RegisterField.PASSWORD],
        )
        assertTrue(errors(valid.copy(password = "12345678", confirmPassword = "12345678")).isEmpty())
        assertTrue(errors(valid.copy(password = "a".repeat(32), confirmPassword = "a".repeat(32))).isEmpty())
    }

    @Test
    fun AUTH_CA04_lasContrasenasDebenCoincidir() {
        assertEquals(FieldError.PasswordMismatch, errors(valid.copy(confirmPassword = "otra-clave"))[RegisterField.CONFIRM_PASSWORD])
        assertEquals(FieldError.Required, errors(valid.copy(confirmPassword = ""))[RegisterField.CONFIRM_PASSWORD])
    }

    @Test
    fun AUTH_CA09_elPaso2EstaCompletoSoloConLosCincoDatos() {
        val complete = valid.copy(
            hoursAwayPerDay = 4, hasChildren = false, hasOtherPets = true,
            housingType = com.adopty.app.domain.model.HousingType.APARTMENT,
            activityLevel = com.adopty.app.domain.model.ActivityLevel.MEDIUM,
        )
        assertTrue(complete.isLifestyleComplete)
        assertFalse(complete.copy(hoursAwayPerDay = null).isLifestyleComplete)
        assertFalse(complete.copy(hasChildren = null).isLifestyleComplete)
        assertFalse(complete.copy(hasOtherPets = null).isLifestyleComplete)
        assertFalse(complete.copy(housingType = null).isLifestyleComplete)
        assertFalse(complete.copy(activityLevel = null).isLifestyleComplete)
    }
}
