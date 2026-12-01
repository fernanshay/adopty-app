package com.adopty.app.feature.notifications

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

/** Lista de notificaciones (spec 12). */
@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val repository: NotificationRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationsUiState())
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    fun retry() {
        _uiState.update { it.copy(content = NotificationsContent.Loading) }
        load()
    }

    /** Al volver a la pantalla, sin indicador de carga. */
    fun refresh() {
        if (loadJob?.isActive != true) load()
    }

    /** NOT_CA03: cambia al instante y se revierte si el servidor falla. */
    fun markRead(id: Long) {
        if (id !in unreadIds()) return
        setRead(setOf(id), true)
        viewModelScope.launch {
            if (repository.markRead(id) is ApiResult.Failure) setRead(setOf(id), false)
        }
    }

    /** NOT_CA04. */
    fun markAllRead() {
        val ids = unreadIds()
        if (ids.isEmpty()) return
        setRead(ids, true)
        viewModelScope.launch {
            if (repository.markAllRead() is ApiResult.Failure) setRead(ids, false)
        }
    }

    private fun unreadIds(): Set<Long> = (_uiState.value.content as? NotificationsContent.Success)
        ?.notifications.orEmpty().filterNot { it.read }.map { it.id }.toSet()

    private fun setRead(ids: Set<Long>, read: Boolean) = _uiState.update { state ->
        val content = state.content as? NotificationsContent.Success ?: return@update state
        state.copy(
            content = NotificationsContent.Success(
                content.notifications.map { if (it.id in ids) it.copy(read = read) else it },
            ),
        )
    }

    private fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            when (val result = repository.notifications()) {
                is ApiResult.Success -> _uiState.update { state ->
                    val sorted = result.data.sortedByDescending { it.createdAt }
                    state.copy(
                        content = if (sorted.isEmpty()) NotificationsContent.Empty else NotificationsContent.Success(sorted),
                    )
                }
                // Un fallo al refrescar no borra la lista que ya se tenía.
                is ApiResult.Failure -> _uiState.update {
                    if (it.content is NotificationsContent.Success) it else it.copy(content = NotificationsContent.Error)
                }
            }
        }
    }
}
