package com.adopty.app.feature.auth

/** Error de un campo del formulario. La pantalla lo convierte en un texto de `strings.xml`. */
sealed interface FieldError {
    data object Required : FieldError
    data class TooLong(val max: Int) : FieldError
    data object InvalidEmail : FieldError
    data object InvalidPhone : FieldError
    data object PasswordLength : FieldError
    data object PasswordMismatch : FieldError

    /** El backend respondió 409: ya existe una cuenta con ese correo. */
    data object EmailTaken : FieldError

    /** Mensaje de validación que devolvió el backend para el campo. */
    data class Server(val message: String) : FieldError
}

/**
 * Reglas del formulario, con los mismos límites que el backend (`UserRequestDTO`, `UserConstant`).
 * Los textos se recortan (`trim`) antes de validar; la contraseña no.
 */
object CredentialsValidator {

    private val EMAIL_REGEX = Regex("""^[^\s@]+@[^\s@]+\.[^\s@]+$""")
    private val PHONE_REGEX = Regex("""^[+]?\d{7,20}$""")

    const val NAME_MAX = 100
    const val EMAIL_MAX = 150
    const val PASSWORD_MIN = 8
    const val PASSWORD_MAX = 32

    fun isValidEmail(email: String): Boolean = EMAIL_REGEX.matches(email)

    /** AUTH_CA01. */
    fun canLogin(email: String, password: String): Boolean =
        isValidEmail(email.trim()) && password.isNotEmpty()

    /** AUTH_CA04: errores del paso 1 del registro. Vacío = todo válido. */
    fun validateAccount(form: RegisterForm): Map<RegisterField, FieldError> = buildMap {
        name(form.firstName)?.let { put(RegisterField.FIRST_NAME, it) }
        name(form.lastName)?.let { put(RegisterField.LAST_NAME, it) }
        email(form.email.trim())?.let { put(RegisterField.EMAIL, it) }
        phone(form.phone.trim())?.let { put(RegisterField.PHONE, it) }
        password(form.password)?.let { put(RegisterField.PASSWORD, it) }
        confirmation(form.password, form.confirmPassword)?.let { put(RegisterField.CONFIRM_PASSWORD, it) }
    }

    private fun name(value: String): FieldError? = value.trim().let {
        when {
            it.isEmpty() -> FieldError.Required
            it.length > NAME_MAX -> FieldError.TooLong(NAME_MAX)
            else -> null
        }
    }

    private fun email(value: String): FieldError? = when {
        value.isEmpty() -> FieldError.Required
        value.length > EMAIL_MAX -> FieldError.TooLong(EMAIL_MAX)
        !isValidEmail(value) -> FieldError.InvalidEmail
        else -> null
    }

    private fun phone(value: String): FieldError? =
        if (value.isEmpty() || PHONE_REGEX.matches(value)) null else FieldError.InvalidPhone

    private fun password(value: String): FieldError? = when {
        value.isEmpty() -> FieldError.Required
        value.length !in PASSWORD_MIN..PASSWORD_MAX -> FieldError.PasswordLength
        else -> null
    }

    private fun confirmation(password: String, confirm: String): FieldError? = when {
        confirm.isEmpty() -> FieldError.Required
        confirm != password -> FieldError.PasswordMismatch
        else -> null
    }
}
