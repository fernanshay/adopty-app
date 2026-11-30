package com.adopty.app.feature.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adopty.app.core.network.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface FavoritesUiState {
    data object Loading : FavoritesUiState
    data object Empty : FavoritesUiState
    data object Error : FavoritesUiState
    data class Success(val items: List<FavoriteItem>, val removeFailed: Boolean = false) : FavoritesUiState
}

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val repository: FavoritesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<FavoritesUiState>(FavoritesUiState.Loading)
    val uiState: StateFlow<FavoritesUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        _uiState.value = FavoritesUiState.Loading
        viewModelScope.launch {
            _uiState.value = when (val result = repository.getFavorites()) {
                is ApiResult.Failure -> FavoritesUiState.Error
                is ApiResult.Success -> stateOf(result.data)
            }
        }
    }

    /** FAV_CA04: se quita al instante; si falla, vuelve a su sitio. */
    fun remove(item: FavoriteItem) {
        val items = (_uiState.value as? FavoritesUiState.Success)?.items ?: return
        val position = items.indexOf(item)
        if (position < 0) return
        _uiState.value = stateOf(items - item)
        viewModelScope.launch {
            if (repository.setSaved(item.publicationId, saved = false) is ApiResult.Failure) {
                _uiState.update { state ->
                    val current = when (state) {
                        is FavoritesUiState.Success -> state.items
                        FavoritesUiState.Empty -> emptyList()
                        else -> return@update state
                    }
                    val restored = current.toMutableList().apply { add(position.coerceAtMost(size), item) }
                    FavoritesUiState.Success(restored, removeFailed = true)
                }
            }
        }
    }

    private fun stateOf(items: List<FavoriteItem>) =
        if (items.isEmpty()) FavoritesUiState.Empty else FavoritesUiState.Success(items)
}
