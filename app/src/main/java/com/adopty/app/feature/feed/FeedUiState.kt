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
    /** Aviso de una sola vez (p. ej. "¡Canela ya está publicada!") que la pantalla muestra y luego cierra. */
    val notice: FeedNotice? = null,
    /** Falló un "me gusta" o un "guardar" y ya se deshizo. */
    val actionFailed: Boolean = false,
)

/** Avisos que otra pantalla deja al volver al Feed. */
sealed interface FeedNotice {
    /** Se publicó una mascota (PUB_CA05): "Ver ficha" abre `pet/{petId}`. */
    data class PetPublished(val petId: Long, val petName: String) : FeedNotice

    /** Se publicó un reporte con todas sus fotos (REP_CA06). */
    data object ReportPublished : FeedNotice

    /** El reporte se publicó pero faltaron fotos y el usuario eligió "Ahora no" (REP_CA08). */
    data object ReportPublishedWithoutPhotos : FeedNotice
}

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
        /** Id de publicación por [FeedPost.key]. Solo estas admiten like, comentarios y guardar. */
        val publicationIds: Map<String, Long> = emptyMap(),
    ) : FeedContent
}
