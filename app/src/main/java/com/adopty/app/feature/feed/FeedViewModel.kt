package com.adopty.app.feature.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adopty.app.core.network.ApiResult
import com.adopty.app.data.repository.FeedRepository
import com.adopty.app.domain.model.FeedFilter
import com.adopty.app.domain.model.FeedPost
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Feed principal (spec 01): carga por páginas, filtros por chip y reintento. */
@HiltViewModel
class FeedViewModel @Inject constructor(
    private val repository: FeedRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FeedUiState())
    val uiState: StateFlow<FeedUiState> = _uiState.asStateFlow()

    /** Carga en curso (primera página o siguiente). Se cancela al cambiar de filtro. */
    private var loadJob: Job? = null

    init {
        loadFirstPage()
    }

    /** Botón "Reintentar" del estado de error (FEED_CA04). */
    fun retry() = loadFirstPage()

    /** Otra pantalla creó algo (PUB_CA05): se guarda el aviso y se recarga el feed para que aparezca. */
    fun onPublished(notice: FeedNotice) {
        _uiState.update { it.copy(notice = notice) }
        loadFirstPage()
    }

    /** La pantalla ya mostró (o descartó) el aviso. */
    fun onNoticeShown() = _uiState.update { it.copy(notice = null) }

    /** Chip de filtro (FEED_CA05): marca el chip y vuelve a pedir el feed desde la primera página. */
    fun onFilterSelected(filter: FeedFilter) {
        if (filter == _uiState.value.selectedFilter && _uiState.value.content !is FeedContent.Error) return
        _uiState.update { it.copy(selectedFilter = filter) }
        loadFirstPage()
    }

    /** Llamado al llegar al final de la lista (FEED_CA07). Ignora llamadas repetidas mientras carga. */
    fun loadNextPage() {
        val content = _uiState.value.content as? FeedContent.Success ?: return
        if (!content.hasMore || content.isLoadingMore) return

        updateSuccess { it.copy(isLoadingMore = true, loadMoreFailed = false) }
        val filter = _uiState.value.selectedFilter
        loadJob = viewModelScope.launch {
            when (val result = repository.getFeed(filter, page = content.page + 1)) {
                is ApiResult.Failure -> updateSuccess { it.copy(isLoadingMore = false, loadMoreFailed = true) }
                is ApiResult.Success -> updateSuccess {
                    it.copy(
                        posts = it.posts + result.data.posts,
                        page = result.data.page,
                        hasMore = result.data.hasMore,
                        isLoadingMore = false,
                    )
                }
            }
        }
    }

    /**
     * Corazón de una publicación (FEED_CA06): se marca o desmarca al instante y, si la API falla,
     * se deshace solo ese cambio (aunque el usuario haya tocado otras publicaciones mientras tanto).
     */
    fun onLikeClick(post: FeedPost) {
        val liked = !post.likedByMe
        setLiked(post.key, liked)
        viewModelScope.launch {
            if (repository.setLiked(post, liked) is ApiResult.Failure) {
                setLiked(post.key, !liked)
            }
        }
    }

    /** Aplica el estado de "me gusta" a la publicación [key] si no lo tiene ya, ajustando el contador. */
    private fun setLiked(key: String, liked: Boolean) = updateSuccess { content ->
        content.copy(
            posts = content.posts.map { post ->
                if (post.key != key || post.likedByMe == liked) {
                    post
                } else {
                    post.copy(likedByMe = liked, likeCount = post.likeCount + if (liked) 1 else -1)
                }
            },
        )
    }

    private fun loadFirstPage() {
        loadJob?.cancel() // una respuesta de otro filtro ya no sirve
        _uiState.update { it.copy(content = FeedContent.Loading) }
        val filter = _uiState.value.selectedFilter
        loadJob = viewModelScope.launch {
            val content = when (val result = repository.getFeed(filter, page = 0)) {
                is ApiResult.Failure -> FeedContent.Error(result.error)
                is ApiResult.Success -> if (result.data.posts.isEmpty()) {
                    FeedContent.Empty
                } else {
                    FeedContent.Success(
                        posts = result.data.posts,
                        hasMore = result.data.hasMore,
                        page = result.data.page,
                    )
                }
            }
            _uiState.update { it.copy(content = content) }
        }
    }

    private fun updateSuccess(transform: (FeedContent.Success) -> FeedContent.Success) {
        _uiState.update { state ->
            val content = state.content as? FeedContent.Success ?: return@update state
            state.copy(content = transform(content))
        }
    }
}
