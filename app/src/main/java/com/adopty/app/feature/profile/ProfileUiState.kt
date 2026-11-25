package com.adopty.app.feature.profile

import com.adopty.app.core.form.FieldError
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.HousingType
import com.adopty.app.domain.model.UserProfile

/** Campos del formulario que pueden mostrar error. */
enum class ProfileField { FIRST_NAME, LAST_NAME, PHONE, HOURS, HOUSING, ACTIVITY }

/** Lo que se edita en la pestaña Perfil. Las horas son texto para poder dejar el campo vacío. */
data class ProfileForm(
    val firstName: String = "",
    val lastName: String = "",
    val phone: String = "",
    val hours: String = "",
    val hasChildren: Boolean = false,
    val hasOtherPets: Boolean = false,
    val housingType: HousingType? = null,
    val activityLevel: ActivityLevel? = null,
)

sealed interface ProfileLoad {
    data object Loading : ProfileLoad
    data object Error : ProfileLoad
    data class Success(val profile: UserProfile) : ProfileLoad
}

/** Error al guardar que no pertenece a un campo. */
enum class ProfileSaveError { NETWORK, GENERIC }

data class ProfileUiState(
    val load: ProfileLoad = ProfileLoad.Loading,
    /** `null` en la vista de solo lectura; con datos, se está editando. */
    val form: ProfileForm? = null,
    val saving: Boolean = false,
    /** Errores que devolvió el backend; se quitan al editar el campo. */
    val serverErrors: Map<ProfileField, FieldError> = emptyMap(),
    val error: ProfileSaveError? = null,
    /** "Perfil actualizado", una sola vez. */
    val saved: Boolean = false,
    /** PROF_CA11: un albergue no ve el estilo de vida. */
    val showLifestyle: Boolean = true,
) {
    val canSave: Boolean
        get() = !saving && form != null && ProfileFormValidator.validate(form).isEmpty()

    /** Los del backend tienen prioridad sobre los de la app. */
    val fieldErrors: Map<ProfileField, FieldError>
        get() = form?.let { ProfileFormValidator.validate(it) + serverErrors }.orEmpty()
}
