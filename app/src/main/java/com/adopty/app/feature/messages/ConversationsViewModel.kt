package com.adopty.app.feature.messages

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adopty.app.core.network.ApiResult
import com.adopty.app.data.repository.ConversationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Lista de conversaciones (spec 04, 4A). */
@HiltViewModel
class ConversationsViewModel @Inject constructor(
    @RemoteMessaging private val repository: ConversationRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConversationsUiState())
    val uiState: StateFlow<ConversationsUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        load(showLoading = false)
    }

    /** "Reintentar" del error a pantalla completa. */
    fun retry() = load(showLoading = true)

    /** Al volver del chat la lista cambió (no leídos, último mensaje): se actualiza sin el indicador de carga. */
    fun refresh() {
        if (loadJob?.isActive == true) return // ya hay una carga en curso
        load(showLoading = false)
    }

    fun onFilterSelected(filter: ConversationFilter) = _uiState.update { it.copy(filter = filter) }

    private fun load(showLoading: Boolean) {
        if (showLoading) _uiState.update { it.copy(content = ConversationsContent.Loading) }
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            when (val result = repository.conversations()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(content = result.data.toContent())
                }
                // Si ya se tenía una lista, un fallo al refrescar no la borra.
                is ApiResult.Failure -> _uiState.update {
                    if (it.content is ConversationsContent.Success) it else it.copy(content = ConversationsContent.Error)
                }
            }
        }
    }

    /** MSG_CA01: del mensaje más reciente al más antiguo. */
    private fun List<com.adopty.app.domain.model.Conversation>.toContent(): ConversationsContent =
        if (isEmpty()) ConversationsContent.Empty
        else ConversationsContent.Success(sortedByDescending { it.lastMessageAt })
}
