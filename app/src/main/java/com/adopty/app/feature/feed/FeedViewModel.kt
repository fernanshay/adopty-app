package com.adopty.app.feature.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adopty.app.core.network.ApiResult
import com.adopty.app.data.repository.FeedRepository
import com.adopty.app.domain.model.FeedFilter
import com.adopty.app.domain.model.FeedPost
import com.adopty.app.domain.model.PostType
import com.adopty.app.feature.favorites.FavoritesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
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
    private val social: SocialRepository,
    private val favorites: FavoritesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FeedUiState())
    val uiState: StateFlow<FeedUiState> = _uiState.asStateFlow()

    /** Carga en curso (primera página o siguiente). Se cancela al cambiar de filtro. */
    private var loadJob: Job? = null

    /** "Me gusta" y "guardar" en curso: un segundo toque se ignora hasta que responda. */
    private val pending = mutableSetOf<String>()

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
                is ApiResult.Success -> {
                    val added = FeedContent.Success(result.data.posts, result.data.hasMore).withSocial(fetchSocial())
                    updateSuccess {
                        it.copy(
                            posts = it.posts + added.posts,
                            publicationIds = it.publicationIds + added.publicationIds,
                            page = result.data.page,
                            hasMore = result.data.hasMore,
                            isLoadingMore = false,
                        )
                    }
                }
            }
        }
    }

    /** Corazón (SOC_CA02): cambia al instante y, si la API falla, se deshace. */
    fun onLikeClick(post: FeedPost) {
        val liked = !(current(post.key)?.likedByMe ?: return)
        toggle(post.key, "like", apply = { setLiked(post.key, liked) }, undo = { setLiked(post.key, !liked) }) { id ->
            social.setLiked(id, liked)
        }
    }

    /** "Guardar" (FAV_CA01): igual que el corazón, contra favoritos. */
    fun onSaveClick(post: FeedPost) {
        val saved = !(current(post.key)?.savedByMe ?: return)
        toggle(post.key, "save", apply = { setSaved(post.key, saved) }, undo = { setSaved(post.key, !saved) }) { id ->
            favorites.setSaved(id, saved)
        }
    }

    fun onActionErrorShown() = _uiState.update { it.copy(actionFailed = false) }

    /** SOC_CA04: se envió un comentario. */
    fun onCommentAdded(key: String) = updatePost(key) { it.copy(commentCount = it.commentCount + 1) }

    /** Al volver al Feed: pudo cambiar algo en Favoritos o en el servidor. */
    fun refreshSocial() {
        if (_uiState.value.content !is FeedContent.Success || pending.isNotEmpty()) return
        viewModelScope.launch {
            val fresh = fetchSocial()
            if (pending.isEmpty()) updateSuccess { it.withSocial(fresh) }
        }
    }

    private fun toggle(
        key: String,
        action: String,
        apply: () -> Unit,
        undo: () -> Unit,
        request: suspend (publicationId: Long) -> ApiResult<Unit>,
    ) {
        val content = _uiState.value.content as? FeedContent.Success ?: return
        val publicationId = content.publicationIds[key] ?: return
        if (!pending.add("$action-$key")) return
        apply()
        viewModelScope.launch {
            val result = request(publicationId)
            pending.remove("$action-$key")
            if (result is ApiResult.Failure) {
                undo()
                _uiState.update { it.copy(actionFailed = true) }
            }
        }
    }

    private fun current(key: String) =
        (_uiState.value.content as? FeedContent.Success)?.posts?.firstOrNull { it.key == key }

    private fun setLiked(key: String, liked: Boolean) = updatePost(key) { post ->
        if (post.likedByMe == liked) {
            post
        } else {
            post.copy(likedByMe = liked, likeCount = post.likeCount + if (liked) 1 else -1)
        }
    }

    private fun setSaved(key: String, saved: Boolean) = updatePost(key) { it.copy(savedByMe = saved) }

    private fun updatePost(key: String, transform: (FeedPost) -> FeedPost) = updateSuccess { content ->
        content.copy(posts = content.posts.map { if (it.key == key) transform(it) else it })
    }

    private class Social(val byPet: Map<Long, PostSocial>, val savedIds: Set<Long>?)

    /** Si falla, el Feed sigue: sin acciones, o sin saber qué estaba guardado. */
    private suspend fun fetchSocial(): Social = coroutineScope {
        val byPet = async { social.getSocialByPet() }
        val saved = async { favorites.getSavedIds() }
        Social(
            byPet = (byPet.await() as? ApiResult.Success)?.data.orEmpty(),
            savedIds = (saved.await() as? ApiResult.Success)?.data,
        )
    }

    private fun FeedContent.Success.withSocial(fresh: Social): FeedContent.Success {
        val ids = publicationIds.toMutableMap()
        val updated = posts.map { post ->
            val data = if (post.type == PostType.ADOPTION) fresh.byPet[post.id] else null
            if (data == null) {
                post
            } else {
                ids[post.key] = data.publicationId
                post.copy(
                    likeCount = data.likeCount,
                    commentCount = data.commentCount,
                    likedByMe = data.likedByMe,
                    savedByMe = fresh.savedIds?.contains(data.publicationId) ?: post.savedByMe,
                )
            }
        }
        return copy(posts = updated, publicationIds = ids)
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
                    ).withSocial(fetchSocial())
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
