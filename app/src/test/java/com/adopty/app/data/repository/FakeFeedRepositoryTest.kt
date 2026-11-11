package com.adopty.app.data.repository

import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.domain.model.FeedFilter
import com.adopty.app.domain.model.FeedPage
import com.adopty.app.domain.model.PostType
import com.adopty.app.domain.model.ReportType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** El Fake sostiene los tests del feed en S1, así que verificamos que se comporta como la API esperada. */
class FakeFeedRepositoryTest {

    private val repository = FakeFeedRepository(delayMillis = 500, pageSize = 3)

    private suspend fun page(filter: FeedFilter, page: Int = 0): FeedPage =
        (repository.getFeed(filter, page) as ApiResult.Success).data

    @Test
    fun paginaElFeedCompleto() = runTest {
        val first = page(FeedFilter.ALL, 0)
        val second = page(FeedFilter.ALL, 1)

        assertEquals(3, first.posts.size)
        assertTrue(first.hasMore)
        assertTrue(second.posts.isNotEmpty())
        assertFalse(second.hasMore)
        val keys = (first.posts + second.posts).map { it.key }
        assertEquals("las claves de la lista deben ser únicas", keys.size, keys.toSet().size)
    }

    @Test
    fun filtraPorAdopcion() = runTest {
        val posts = page(FeedFilter.ADOPTION).posts
        assertTrue(posts.isNotEmpty())
        assertTrue(posts.all { it.type == PostType.ADOPTION })
    }

    @Test
    fun filtraPorPerdidosYEncontrados() = runTest {
        val lost = page(FeedFilter.LOST).posts
        val found = page(FeedFilter.FOUND).posts
        assertTrue(lost.isNotEmpty() && lost.all { it.type == PostType.REPORT && it.reportType == ReportType.LOST })
        assertTrue(found.isNotEmpty() && found.all { it.type == PostType.REPORT && it.reportType == ReportType.FOUND })
    }

    @Test
    fun soloLasAdopcionesTienenCompatibilidad() = runTest {
        val all = page(FeedFilter.ALL, 0).posts + page(FeedFilter.ALL, 1).posts
        assertTrue(all.filter { it.type == PostType.REPORT }.all { it.compatibilityScore == null })
        assertTrue(all.any { it.type == PostType.ADOPTION && it.compatibilityScore != null })
    }

    @Test
    fun simulaElRetardoDeLaRed() = runTest {
        repository.getFeed(FeedFilter.ALL, 0)
        assertEquals(500, testScheduler.currentTime)
    }

    @Test
    fun devuelveElErrorForzado() = runTest {
        val post = page(FeedFilter.ALL).posts.first()
        repository.forcedError = ApiError.Network

        assertEquals(ApiResult.Failure(ApiError.Network), repository.getFeed(FeedFilter.ALL, 0))
        assertEquals(ApiResult.Failure(ApiError.Network), repository.setLiked(post, true))
    }

    @Test
    fun recuerdaLosLikesAlVolverAPedirElFeed() = runTest {
        val canela = page(FeedFilter.ALL).posts.first()

        repository.setLiked(canela, true)
        val liked = page(FeedFilter.ADOPTION).posts.single { it.key == canela.key }
        assertTrue(liked.likedByMe)
        assertEquals(canela.likeCount + 1, liked.likeCount)

        repository.setLiked(liked, false)
        val unliked = page(FeedFilter.ALL).posts.single { it.key == canela.key }
        assertFalse(unliked.likedByMe)
        assertEquals(canela.likeCount, unliked.likeCount)
    }

    @Test
    fun unLikeFallidoNoSeRecuerda() = runTest {
        val canela = page(FeedFilter.ALL).posts.first()
        repository.forcedError = ApiError.Network
        repository.setLiked(canela, true)
        repository.forcedError = null

        assertFalse(page(FeedFilter.ALL).posts.first().likedByMe)
    }
}
