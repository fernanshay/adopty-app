package com.adopty.app.data.repository

import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.domain.model.FeedFilter
import com.adopty.app.domain.model.FeedPage
import com.adopty.app.domain.model.FeedPost
import com.adopty.app.domain.model.PostType
import com.adopty.app.domain.model.ReportType
import kotlinx.coroutines.delay

/**
 * Feed en memoria para avanzar sin backend (S1). Simula el retardo de red, pagina y permite
 * forzar un error con [forcedError] para probar los estados de la pantalla.
 */
class FakeFeedRepository(
    private val delayMillis: Long = 800,
    private val pageSize: Int = 3,
    private val posts: List<FeedPost> = FakeData.posts,
) : FeedRepository {

    var forcedError: ApiError? = null

    override suspend fun getFeed(filter: FeedFilter, page: Int): ApiResult<FeedPage> {
        delay(delayMillis)
        forcedError?.let { return ApiResult.Failure(it) }
        val filtered = posts.filter { it.matches(filter) }
        val pagePosts = filtered.drop(page * pageSize).take(pageSize)
        return ApiResult.Success(
            FeedPage(posts = pagePosts, page = page, hasMore = (page + 1) * pageSize < filtered.size),
        )
    }

    override suspend fun setLiked(post: FeedPost, liked: Boolean): ApiResult<Unit> {
        delay(delayMillis / 2)
        forcedError?.let { return ApiResult.Failure(it) }
        return ApiResult.Success(Unit)
    }

    private fun FeedPost.matches(filter: FeedFilter): Boolean = when (filter) {
        FeedFilter.ALL -> true
        FeedFilter.ADOPTION -> type == PostType.ADOPTION
        FeedFilter.LOST -> type == PostType.REPORT && reportType == ReportType.LOST
        FeedFilter.FOUND -> type == PostType.REPORT && reportType == ReportType.FOUND
    }
}
