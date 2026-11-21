package com.adopty.app.domain.model

/** Rol del usuario (claim `role` del JWT). Un `ADMIN` cambia el rol de quien debe ser `SHELTER`. */
enum class Role { USER, SHELTER, ADMIN }

/** Datos para crear una cuenta (A1, spec 00): paso 1 "Tu cuenta" + paso 2 "Tu estilo de vida". */
data class NewAccount(
    val firstName: String,
    val lastName: String,
    val email: String,
    val phone: String?,
    val password: String,
    val hoursAwayPerDay: Int,
    val hasChildren: Boolean,
    val hasOtherPets: Boolean,
    val housingType: HousingType,
    val activityLevel: ActivityLevel,
)

/** Resultado de registrarse: el backend no devuelve token, así que se inicia sesión aparte (AUTH_CA09). */
enum class RegisterOutcome {
    /** La cuenta se creó y la sesión quedó iniciada. */
    SIGNED_IN,

    /** La cuenta se creó, pero el inicio de sesión automático falló: hay que ingresar a mano (AUTH_CA13). */
    CREATED_BUT_NOT_SIGNED_IN,
}
