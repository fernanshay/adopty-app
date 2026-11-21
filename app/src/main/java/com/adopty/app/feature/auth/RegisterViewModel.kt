package com.adopty.app.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.data.repository.AuthRepository
import com.adopty.app.domain.model.RegisterOutcome
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.adopty.app.core.form.FieldError

/** Registro en 2 pasos (spec 00): AUTH_CA04, CA09, CA10 y CA13. */
@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val auth: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    private val _events = Channel<AuthEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    /** Cambia el formulario. Al editar un campo se quita el error que el backend había dado para él. */
    fun onFormChange(transform: (RegisterForm) -> RegisterForm) = _uiState.update { state ->
        val form = transform(state.form)
        state.copy(
            form = form,
            serverErrors = state.serverErrors.filterKeys { state.form.value(it) == form.value(it) },
            error = null,
        )
    }

    fun onContinue() = _uiState.update { if (it.canContinue) it.copy(step = 2, error = null) else it }

    /** "Atrás" del paso 2: no se pierde nada de lo escrito. */
    fun onBack() = _uiState.update { it.copy(step = 1, error = null) }

    fun submit() {
        val state = _uiState.value
        if (state.step != 2 || !state.canSubmit) return
        val account = state.form.toNewAccountOrNull() ?: return
        _uiState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            when (val result = auth.register(account)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isLoading = false) }
                    _events.send(
                        when (result.data) {
                            RegisterOutcome.SIGNED_IN -> AuthEvent.SignedIn
                            RegisterOutcome.CREATED_BUT_NOT_SIGNED_IN -> AuthEvent.AccountCreated
                        },
                    )
                }
                is ApiResult.Failure -> _uiState.update { it.withFailure(result.error) }
            }
        }
    }

    private fun RegisterUiState.withFailure(error: ApiError): RegisterUiState {
        val stopped = copy(isLoading = false)
        if (error is ApiError.Network) return stopped.copy(error = RegisterError.Network)
        if (error !is ApiError.Http) return stopped.copy(error = RegisterError.Generic)

        // 409: ya existe una cuenta con ese correo (AUTH_CA10).
        if (error.status == HTTP_CONFLICT) {
            return stopped.copy(step = 1, serverErrors = mapOf(RegisterField.EMAIL to FieldError.EmailTaken))
        }
        // 400 con `validations`: cada mensaje va en su campo; si es del paso 1 se vuelve a ese paso.
        val byField = error.validations.mapNotNull { (key, message) ->
            BACKEND_FIELDS[key]?.let { it to FieldError.Server(message) }
        }.toMap()
        return if (byField.isNotEmpty()) {
            stopped.copy(step = 1, serverErrors = byField)
        } else {
            stopped.copy(error = RegisterError.Generic)
        }
    }

    private companion object {
        const val HTTP_CONFLICT = 409
        val BACKEND_FIELDS = mapOf(
            "firstName" to RegisterField.FIRST_NAME,
            "lastName" to RegisterField.LAST_NAME,
            "email" to RegisterField.EMAIL,
            "phone" to RegisterField.PHONE,
            "password" to RegisterField.PASSWORD,
        )
    }
}
