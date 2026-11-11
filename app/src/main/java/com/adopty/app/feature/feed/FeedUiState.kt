package com.adopty.app.feature.feed

import com.adopty.app.core.network.ApiError
import com.adopty.app.domain.model.FeedFilter
import com.adopty.app.domain.model.FeedPost

/**
 * Estado de la pantalla del feed (spec 01). El filtro va aparte del contenido para que los chips
 * sigan visibles mientras la lista carga o falla.
 */
data class FeedUiState(
    val selectedFilter: FeedFilter = FeedFilter.ALL,
    val content: FeedContent = FeedContent.Loading,
)

sealed interface FeedContent {
    data object Loading : FeedContent
    data object Empty : FeedContent
    data class Error(val error: ApiError) : FeedContent
    /**
     * Lista cargada. [page] es la última página recibida; [isLoadingMore] muestra el indicador al final
     * de la lista y [loadMoreFailed] permite mostrar "Reintentar" ahí sin perder lo ya cargado (FEED_CA07).
     */
    data class Success(
        val posts: List<FeedPost>,
        val hasMore: Boolean,
        val page: Int = 0,
        val isLoadingMore: Boolean = false,
        val loadMoreFailed: Boolean = false,
    ) : FeedContent
}
