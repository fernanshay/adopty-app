package com.adopty.app.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.core.session.SessionRepository
import com.adopty.app.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Login (spec 00): AUTH_CA01, CA02, CA03 y CA12. */
@HiltViewModel
class LoginViewModel @Inject constructor(
    private val auth: AuthRepository,
    sessions: SessionRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _events = Channel<AuthEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        // AUTH_CA12: el último correo usado aparece escrito (sin pisar lo que el usuario ya haya tecleado).
        viewModelScope.launch {
            sessions.lastEmail()?.let { last ->
                _uiState.update { if (it.email.isEmpty()) it.copy(email = last) else it }
            }
        }
    }

    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value, error = null) }

    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value, error = null) }

    fun submit() {
        val state = _uiState.value
        if (!state.canSubmit) return
        _uiState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            when (val result = auth.login(state.email.trim(), state.password)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isLoading = false) }
                    _events.send(AuthEvent.SignedIn)
                }
                is ApiResult.Failure -> _uiState.update { it.copy(isLoading = false, error = result.error.toLoginError()) }
            }
        }
    }

    private fun ApiError.toLoginError(): LoginError = when {
        this is ApiError.Http && isUnauthorized -> LoginError.InvalidCredentials
        this is ApiError.Network -> LoginError.Network
        else -> LoginError.Generic
    }
}
