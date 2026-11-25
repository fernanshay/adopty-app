package com.adopty.app.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adopty.app.core.form.FieldError
import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.domain.model.ProfileUpdate
import com.adopty.app.domain.model.Role
import com.adopty.app.domain.model.UserProfile
import com.adopty.app.core.draft.DraftStore
import com.adopty.app.core.session.SessionRepository
import com.adopty.app.data.repository.UserRepository
import com.adopty.app.feature.auth.AuthEvent
import com.adopty.app.feature.publication.PublicationForm
import com.adopty.app.feature.report.ReportForm
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Pestaña Perfil (spec 05, HU-03). */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val users: UserRepository,
    private val sessions: SessionRepository,
    private val changes: ProfileChanges,
    private val publicationDrafts: DraftStore<PublicationForm>,
    private val reportDrafts: DraftStore<ReportForm>,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private val _events = Channel<AuthEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        load()
    }

    /** "Reintentar" cuando el perfil no cargó. */
    fun retry() = load()

    /** PROF_CA05: abre el formulario con los datos actuales. */
    fun onEdit() = _uiState.update { state ->
        val profile = (state.load as? ProfileLoad.Success)?.profile ?: return@update state
        state.copy(form = ProfileFormValidator.formOf(profile), serverErrors = emptyMap(), error = null, saved = false)
    }

    fun onCancel() = _uiState.update { state ->
        if (state.saving) state else state.copy(form = null, serverErrors = emptyMap(), error = null)
    }

    /** Al editar un campo se quita el error que el backend había dado para él. */
    fun onFormChange(transform: (ProfileForm) -> ProfileForm) = _uiState.update { state ->
        val old = state.form ?: return@update state
        if (state.saving) return@update state
        val form = transform(old)
        state.copy(
            form = form,
            serverErrors = state.serverErrors.filterKeys { old.value(it) == form.value(it) },
            error = null,
        )
    }

    fun save() {
        val state = _uiState.value
        if (!state.canSave) return
        val before = (state.load as? ProfileLoad.Success)?.profile ?: return
        val update = state.form?.let(ProfileFormValidator::toUpdateOrNull) ?: return
        _uiState.update { it.copy(saving = true, serverErrors = emptyMap(), error = null) }

        viewModelScope.launch {
            when (val result = users.update(update)) {
                is ApiResult.Success -> {
                    changes.onSaved(lifestyleChanged = update.changesLifestyleOf(before))
                    _uiState.update {
                        it.copy(load = ProfileLoad.Success(result.data), form = null, saving = false, saved = true)
                    }
                }
                is ApiResult.Failure -> _uiState.update { it.withFailure(result.error) }
            }
        }
    }

    fun consumeSaved() = _uiState.update { it.copy(saved = false) }

    /** AUTH_CA07. */
    fun signOut() {
        viewModelScope.launch {
            sessions.clear()
            // Los borradores son de quien los escribió: al cerrar sesión no deben verlos otras cuentas
            // (una sesión vencida, en cambio, los conserva).
            publicationDrafts.clear()
            reportDrafts.clear()
            _events.send(AuthEvent.SignedOut)
        }
    }

    private fun load() {
        _uiState.update { it.copy(load = ProfileLoad.Loading) }
        viewModelScope.launch {
            // PROF_CA11: el rol sale de la sesión porque `users/me` no lo devuelve.
            val showLifestyle = sessions.current()?.role != Role.SHELTER
            val load = when (val result = users.me()) {
                is ApiResult.Success -> ProfileLoad.Success(result.data)
                is ApiResult.Failure -> ProfileLoad.Error
            }
            _uiState.update { it.copy(load = load, showLifestyle = showLifestyle) }
        }
    }

    private fun ProfileUiState.withFailure(error: ApiError): ProfileUiState {
        val stopped = copy(saving = false)
        if (error is ApiError.Network) return stopped.copy(error = ProfileSaveError.NETWORK)
        val byField = (error as? ApiError.Http)?.validations.orEmpty()
            .mapNotNull { (key, message) -> BACKEND_FIELDS[key]?.let { it to FieldError.Server(message) } }
            .toMap()
        return if (byField.isNotEmpty()) {
            stopped.copy(serverErrors = byField)
        } else {
            stopped.copy(error = ProfileSaveError.GENERIC)
        }
    }

    private fun ProfileForm.value(field: ProfileField): Any? = when (field) {
        ProfileField.FIRST_NAME -> firstName
        ProfileField.LAST_NAME -> lastName
        ProfileField.PHONE -> phone
        ProfileField.HOURS -> hours
        ProfileField.HOUSING -> housingType
        ProfileField.ACTIVITY -> activityLevel
    }

    /** PROF_CA10: solo estos datos intervienen en la compatibilidad. */
    private fun ProfileUpdate.changesLifestyleOf(profile: UserProfile): Boolean =
        hoursAwayPerDay != profile.hoursAwayPerDay || hasChildren != profile.hasChildren ||
            hasOtherPets != profile.hasOtherPets || housingType != profile.housingType ||
            activityLevel != profile.activityLevel

    private companion object {
        val BACKEND_FIELDS = mapOf(
            "firstName" to ProfileField.FIRST_NAME,
            "lastName" to ProfileField.LAST_NAME,
            "phone" to ProfileField.PHONE,
            "hoursAwayPerDay" to ProfileField.HOURS,
            "housingType" to ProfileField.HOUSING,
            "activityLevel" to ProfileField.ACTIVITY,
        )
    }
}
