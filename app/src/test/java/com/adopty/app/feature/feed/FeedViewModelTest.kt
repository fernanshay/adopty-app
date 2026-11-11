package com.adopty.app.feature.feed

import com.adopty.app.core.network.ApiError
import com.adopty.app.data.repository.FakeData
import com.adopty.app.data.repository.FakeFeedRepository
import com.adopty.app.domain.model.FeedPost
import com.adopty.app.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Criterios de aceptación del feed (docs/specs/01-home-feed.md). */
@OptIn(ExperimentalCoroutinesApi::class)
class FeedViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val delayMillis = 800L

    private fun repository(posts: List<FeedPost> = FakeData.posts) =
        FakeFeedRepository(delayMillis = delayMillis, pageSize = 20, posts = posts)

    @Test
    fun FEED_CA01_muestraLaListaEnElOrdenRecibido() = runTest {
        val viewModel = FeedViewModel(repository())

        advanceUntilIdle()

        val content = viewModel.uiState.value.content as FeedContent.Success
        assertEquals(FakeData.posts.map { it.key }, content.posts.map { it.key })
    }

    @Test
    fun FEED_CA02_estaCargandoHastaRecibirRespuesta() = runTest {
        val viewModel = FeedViewModel(repository())

        assertEquals(FeedContent.Loading, viewModel.uiState.value.content)
        advanceTimeBy(delayMillis - 1)
        assertEquals(FeedContent.Loading, viewModel.uiState.value.content)

        advanceUntilIdle()
        assertEquals(FeedContent.Success::class, viewModel.uiState.value.content::class)
    }

    @Test
    fun FEED_CA03_listaVaciaMuestraEstadoVacio() = runTest {
        val viewModel = FeedViewModel(repository(posts = emptyList()))

        advanceUntilIdle()

        assertEquals(FeedContent.Empty, viewModel.uiState.value.content)
    }

    @Test
    fun FEED_CA04_errorMuestraEstadoErrorYReintentarVuelveAPedirElFeed() = runTest {
        val repository = repository().apply { forcedError = ApiError.Network }
        val viewModel = FeedViewModel(repository)
        advanceUntilIdle()
        assertEquals(FeedContent.Error(ApiError.Network), viewModel.uiState.value.content)

        repository.forcedError = null
        viewModel.retry()
        assertEquals(FeedContent.Loading, viewModel.uiState.value.content)

        advanceUntilIdle()
        assertEquals(FeedContent.Success::class, viewModel.uiState.value.content::class)
    }
}
