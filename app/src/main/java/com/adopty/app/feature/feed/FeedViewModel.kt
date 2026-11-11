package com.adopty.app.feature.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adopty.app.core.network.ApiResult
import com.adopty.app.data.repository.FeedRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Feed principal (spec 01): carga la primera página y permite reintentar. */
@HiltViewModel
class FeedViewModel @Inject constructor(
    private val repository: FeedRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FeedUiState())
    val uiState: StateFlow<FeedUiState> = _uiState.asStateFlow()

    init {
        loadFirstPage()
    }

    /** Botón "Reintentar" del estado de error (FEED_CA04). */
    fun retry() = loadFirstPage()

    private fun loadFirstPage() {
        _uiState.update { it.copy(content = FeedContent.Loading) }
        viewModelScope.launch {
            val content = when (val result = repository.getFeed(_uiState.value.selectedFilter, page = 0)) {
                is ApiResult.Failure -> FeedContent.Error(result.error)
                is ApiResult.Success -> if (result.data.posts.isEmpty()) {
                    FeedContent.Empty
                } else {
                    FeedContent.Success(posts = result.data.posts, hasMore = result.data.hasMore)
                }
            }
            _uiState.update { it.copy(content = content) }
        }
    }
}
