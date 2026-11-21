package com.adopty.app.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adopty.app.core.session.SessionRepository
import com.adopty.app.feature.auth.AuthEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AccountUiState(val email: String? = null)

/**
 * **Provisional** (spec 00): correo del usuario y "Cerrar sesión" en la pestaña Perfil (AUTH_CA07).
 * La spec 05 reemplaza esta pantalla.
 */
@HiltViewModel
class AccountViewModel @Inject constructor(
    private val sessions: SessionRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AccountUiState())
    val uiState: StateFlow<AccountUiState> = _uiState.asStateFlow()

    private val _events = Channel<AuthEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch { _uiState.value = AccountUiState(email = sessions.lastEmail()) }
    }

    fun signOut() {
        viewModelScope.launch {
            sessions.clear()
            _events.send(AuthEvent.SignedOut)
        }
    }
}
