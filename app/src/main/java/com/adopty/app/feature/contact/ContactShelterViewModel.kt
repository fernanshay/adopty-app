package com.adopty.app.feature.contact

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adopty.app.core.network.ApiResult
import com.adopty.app.data.repository.ConversationRepository
import com.adopty.app.feature.messages.CONTACT_UNAVAILABLE
import com.adopty.app.feature.messages.RemoteMessaging
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Contacto rápido con el albergue (spec 08). Vive en el perfil de la mascota y lee el `petId` de su ruta. */
@HiltViewModel
class ContactShelterViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    @RemoteMessaging private val repository: ConversationRepository,
) : ViewModel() {

    private val petId: Long = checkNotNull(savedStateHandle["petId"]) { "PetRoute sin petId" }

    private val _uiState = MutableStateFlow(ContactUiState())
    val uiState: StateFlow<ContactUiState> = _uiState.asStateFlow()

    /** Escribir después de un error lo oculta. */
    fun onTextChange(text: String) = _uiState.update { it.copy(text = text, error = false) }

    /** CON_CA01: una pregunta rápida pasa al campo, donde se puede editar. */
    fun onSuggestionSelected(text: String) = onTextChange(text)

    /** CON_CA03 a CA05. [petName] sale del perfil que ya está en pantalla. */
    fun submit(petName: String) {
        val state = _uiState.value
        if (!state.canSend) return
        _uiState.update { it.copy(sending = true, error = false) }
        viewModelScope.launch {
            when (val result = repository.start(petId, petName, state.text.trim())) {
                is ApiResult.Success -> _uiState.update { it.copy(sending = false, text = "", conversationId = result.data) }
                is ApiResult.Failure -> _uiState.update {
                    val unavailable = result.error == CONTACT_UNAVAILABLE
                    it.copy(sending = false, error = !unavailable, unavailable = unavailable)
                }
            }
        }
    }

    fun consumeConversation() = _uiState.update { it.copy(conversationId = null) }
}
