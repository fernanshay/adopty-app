package com.adopty.app.feature.auth

import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.HousingType
import com.adopty.app.domain.model.NewAccount
import com.adopty.app.core.form.FieldError

/** Campos del paso 1 que pueden mostrar error. */
enum class RegisterField { FIRST_NAME, LAST_NAME, EMAIL, PHONE, PASSWORD, CONFIRM_PASSWORD }

/** Lo que el usuario escribe en los dos pasos. Los del paso 2 son `null` hasta que elige. */
data class RegisterForm(
    val firstName: String = "",
    val lastName: String = "",
    val email: String = "",
    val phone: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val hoursAwayPerDay: Int? = null,
    val hasChildren: Boolean? = null,
    val hasOtherPets: Boolean? = null,
    val housingType: HousingType? = null,
    val activityLevel: ActivityLevel? = null,
) {
    /** AUTH_CA09: el paso 2 exige los cinco datos. */
    val isLifestyleComplete: Boolean
        get() = hoursAwayPerDay != null && hasChildren != null && hasOtherPets != null &&
            housingType != null && activityLevel != null

    fun value(field: RegisterField): String = when (field) {
        RegisterField.FIRST_NAME -> firstName
        RegisterField.LAST_NAME -> lastName
        RegisterField.EMAIL -> email
        RegisterField.PHONE -> phone
        RegisterField.PASSWORD -> password
        RegisterField.CONFIRM_PASSWORD -> confirmPassword
    }

    /** Datos limpios para el backend, o `null` si falta algo del paso 2. */
    fun toNewAccountOrNull(): NewAccount? = NewAccount(
        firstName = firstName.trim(),
        lastName = lastName.trim(),
        email = email.trim(),
        phone = phone.trim().ifEmpty { null },
        password = password,
        hoursAwayPerDay = hoursAwayPerDay ?: return null,
        hasChildren = hasChildren ?: return null,
        hasOtherPets = hasOtherPets ?: return null,
        housingType = housingType ?: return null,
        activityLevel = activityLevel ?: return null,
    )
}

/** Error que no pertenece a un campo. */
sealed interface RegisterError {
    data object Network : RegisterError
    data object Generic : RegisterError
}

data class RegisterUiState(
    val step: Int = 1,
    val form: RegisterForm = RegisterForm(),
    val isLoading: Boolean = false,
    /** Errores que devolvió el backend; se quitan al editar el campo. */
    val serverErrors: Map<RegisterField, FieldError> = emptyMap(),
    val error: RegisterError? = null,
) {
    /** AUTH_CA04: "Continuar" se habilita solo con el paso 1 válido. */
    val canContinue: Boolean get() = CredentialsValidator.validateAccount(form).isEmpty()

    /** AUTH_CA09: "Crear cuenta" exige el paso 1 válido y el paso 2 completo. */
    val canSubmit: Boolean get() = !isLoading && canContinue && form.isLifestyleComplete

    /**
     * Errores que se muestran. "Obligatorio" no aparece en campos vacíos (el botón ya está deshabilitado);
     * los demás aparecen mientras el campo tenga texto. Los del backend tienen prioridad.
     */
    val fieldErrors: Map<RegisterField, FieldError>
        get() = CredentialsValidator.validateAccount(form)
            .filter { (field, error) -> error != FieldError.Required && form.value(field).isNotEmpty() } + serverErrors
}
