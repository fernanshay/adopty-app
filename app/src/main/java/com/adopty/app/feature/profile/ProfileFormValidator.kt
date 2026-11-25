package com.adopty.app.feature.profile

import com.adopty.app.core.form.FieldError
import com.adopty.app.domain.model.ProfileUpdate
import com.adopty.app.domain.model.UserProfile
import com.adopty.app.feature.auth.CredentialsValidator
import com.adopty.app.feature.auth.RegisterField
import com.adopty.app.feature.auth.RegisterForm

/** PROF_CA08: mismas reglas que el registro (y que `UserUpdateRequestDTO`). */
object ProfileFormValidator {

    private const val MAX_HOURS = 24

    fun validate(form: ProfileForm): Map<ProfileField, FieldError> = buildMap {
        // Nombre, apellido y teléfono se validan igual que en el registro.
        val account = CredentialsValidator.validateAccount(
            RegisterForm(firstName = form.firstName, lastName = form.lastName, phone = form.phone),
        )
        account[RegisterField.FIRST_NAME]?.let { put(ProfileField.FIRST_NAME, it) }
        account[RegisterField.LAST_NAME]?.let { put(ProfileField.LAST_NAME, it) }
        account[RegisterField.PHONE]?.let { put(ProfileField.PHONE, it) }
        // La pantalla muestra para las horas su propio texto ("de 0 a 24").
        if (hoursOf(form) == null) put(ProfileField.HOURS, FieldError.Required)
        if (form.housingType == null) put(ProfileField.HOUSING, FieldError.Required)
        if (form.activityLevel == null) put(ProfileField.ACTIVITY, FieldError.Required)
    }

    /** Datos limpios para el backend, o `null` si el formulario no es válido. */
    fun toUpdateOrNull(form: ProfileForm): ProfileUpdate? {
        if (validate(form).isNotEmpty()) return null
        return ProfileUpdate(
            firstName = form.firstName.trim(),
            lastName = form.lastName.trim(),
            phone = form.phone.trim().ifEmpty { null },
            hoursAwayPerDay = hoursOf(form) ?: return null,
            hasChildren = form.hasChildren,
            hasOtherPets = form.hasOtherPets,
            housingType = form.housingType ?: return null,
            activityLevel = form.activityLevel ?: return null,
        )
    }

    fun formOf(profile: UserProfile): ProfileForm = ProfileForm(
        firstName = profile.firstName,
        lastName = profile.lastName,
        phone = profile.phone.orEmpty(),
        hours = profile.hoursAwayPerDay.toString(),
        hasChildren = profile.hasChildren,
        hasOtherPets = profile.hasOtherPets,
        housingType = profile.housingType,
        activityLevel = profile.activityLevel,
    )

    private fun hoursOf(form: ProfileForm): Int? = form.hours.toIntOrNull()?.takeIf { it in 0..MAX_HOURS }
}
