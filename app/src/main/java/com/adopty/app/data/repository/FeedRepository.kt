package com.adopty.app.data.repository

import com.adopty.app.core.network.ApiResult
import com.adopty.app.domain.model.FeedFilter
import com.adopty.app.domain.model.FeedPage
import com.adopty.app.domain.model.FeedPost

/** Datos del feed (spec 01). Implementaciones: [FakeFeedRepository] (S1) y RemoteFeedRepository (S2). */
interface FeedRepository {
    /** Página [page] (desde 0) del feed con el [filter] indicado. */
    suspend fun getFeed(filter: FeedFilter, page: Int): ApiResult<FeedPage>

    /** Marca o desmarca "me gusta" (F2, PENDIENTE en el backend). */
    suspend fun setLiked(post: FeedPost, liked: Boolean): ApiResult<Unit>
}
