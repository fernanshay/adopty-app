package com.adopty.app.core.form

/** Error de un campo de formulario. La pantalla lo convierte en un texto de `strings.xml`. */
sealed interface FieldError {
    data object Required : FieldError
    data class TooLong(val max: Int) : FieldError
    data object InvalidEmail : FieldError
    data object InvalidPhone : FieldError
    data object PasswordLength : FieldError
    data object PasswordMismatch : FieldError

    /** El backend respondió 409: ya existe una cuenta con ese correo. */
    data object EmailTaken : FieldError

    /** Edad de la mascota: entero de 0 a 50. */
    data object InvalidAge : FieldError

    /** Peso de la mascota: número mayor que 0. */
    data object InvalidWeight : FieldError

    /** Mensaje de validación que devolvió el backend para el campo. */
    data class Server(val message: String) : FieldError
}
