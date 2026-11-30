package com.adopty.app.feature.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adopty.app.core.network.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface CommentList {
    data object Loading : CommentList
    data object Empty : CommentList
    data object Error : CommentList
    data class Success(val comments: List<Comment>) : CommentList
}

data class CommentsUiState(
    val list: CommentList = CommentList.Loading,
    val draft: String = "",
    val sending: Boolean = false,
    val sendFailed: Boolean = false,
) {
    val canSend: Boolean get() = draft.isNotBlank() && !sending && list != CommentList.Loading
}

private const val COMMENT_MAX_LENGTH = 1000

/** Comentarios de una publicación (SOC_CA03 y CA04). */
@HiltViewModel
class CommentsViewModel @Inject constructor(
    private val repository: SocialRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CommentsUiState())
    val uiState: StateFlow<CommentsUiState> = _uiState.asStateFlow()

    private var publicationId: Long? = null
    private var loadJob: Job? = null

    fun open(id: Long) {
        publicationId = id
        _uiState.value = CommentsUiState()
        load()
    }

    fun load() {
        val id = publicationId ?: return
        loadJob?.cancel()
        _uiState.update { it.copy(list = CommentList.Loading) }
        loadJob = viewModelScope.launch {
            val list = when (val result = repository.getComments(id)) {
                is ApiResult.Failure -> CommentList.Error
                is ApiResult.Success ->
                    if (result.data.isEmpty()) CommentList.Empty else CommentList.Success(result.data)
            }
            _uiState.update { it.copy(list = list) }
        }
    }

    fun onDraftChange(text: String) =
        _uiState.update { it.copy(draft = text.take(COMMENT_MAX_LENGTH), sendFailed = false) }

    /** [onSent] avisa al Feed para subir el contador. */
    fun send(onSent: () -> Unit) {
        val id = publicationId ?: return
        val state = _uiState.value
        if (!state.canSend) return
        _uiState.update { it.copy(sending = true, sendFailed = false) }
        viewModelScope.launch {
            val result = repository.addComment(id, state.draft.trim())
            if (result is ApiResult.Success) onSent()
            if (publicationId != id) return@launch // ya se abrió otra publicación
            when (result) {
                is ApiResult.Failure -> _uiState.update { it.copy(sending = false, sendFailed = true) }
                is ApiResult.Success -> {
                    val current = _uiState.value.list
                    _uiState.update { it.copy(draft = "", sending = false) }
                    // Si la lista había fallado se vuelve a pedir, para no mostrar solo el nuevo.
                    if (current == CommentList.Error) {
                        load()
                    } else {
                        val previous = (current as? CommentList.Success)?.comments.orEmpty()
                        _uiState.update { it.copy(list = CommentList.Success(previous + result.data)) }
                    }
                }
            }
        }
    }
}
