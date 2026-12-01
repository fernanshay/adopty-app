package com.adopty.app.feature.feed

import com.adopty.app.core.network.ApiError
import com.adopty.app.data.repository.FakeData
import com.adopty.app.data.repository.FakeFeedRepository
import com.adopty.app.domain.model.FeedFilter
import com.adopty.app.domain.model.FeedPost
import com.adopty.app.domain.model.PostType
import com.adopty.app.domain.model.ReportType
import com.adopty.app.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Criterios de aceptación del feed (docs/specs/01-home-feed.md). */
@OptIn(ExperimentalCoroutinesApi::class)
class FeedViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val delayMillis = 800L

    private val social = FakeSocialRepository()
    private val favorites = FakeFavoritesRepository()

    private fun viewModel(repository: FakeFeedRepository) = FeedViewModel(repository, social, favorites)

    private fun repository(posts: List<FeedPost> = FakeData.posts) =
        FakeFeedRepository(delayMillis = delayMillis, pageSize = 20, posts = posts)

    @Test
    fun FEED_CA01_muestraLaListaEnElOrdenRecibido() = runTest {
        val viewModel = viewModel(repository())

        advanceUntilIdle()

        val content = viewModel.uiState.value.content as FeedContent.Success
        assertEquals(FakeData.posts.map { it.key }, content.posts.map { it.key })
    }

    @Test
    fun FEED_CA02_estaCargandoHastaRecibirRespuesta() = runTest {
        val viewModel = viewModel(repository())

        assertEquals(FeedContent.Loading, viewModel.uiState.value.content)
        advanceTimeBy(delayMillis - 1)
        assertEquals(FeedContent.Loading, viewModel.uiState.value.content)

        advanceUntilIdle()
        assertEquals(FeedContent.Success::class, viewModel.uiState.value.content::class)
    }

    @Test
    fun FEED_CA03_listaVaciaMuestraEstadoVacio() = runTest {
        val viewModel = viewModel(repository(posts = emptyList()))

        advanceUntilIdle()

        assertEquals(FeedContent.Empty, viewModel.uiState.value.content)
    }

    @Test
    fun FEED_CA04_errorMuestraEstadoErrorYReintentarVuelveAPedirElFeed() = runTest {
        val repository = repository().apply { forcedError = ApiError.Network }
        val viewModel = viewModel(repository)
        advanceUntilIdle()
        assertEquals(FeedContent.Error(ApiError.Network), viewModel.uiState.value.content)

        repository.forcedError = null
        viewModel.retry()
        assertEquals(FeedContent.Loading, viewModel.uiState.value.content)

        advanceUntilIdle()
        assertEquals(FeedContent.Success::class, viewModel.uiState.value.content::class)
    }

    private fun FeedViewModel.successContent() = uiState.value.content as FeedContent.Success

    // --- FEED_CA05: filtros ---

    @Test
    fun FEED_CA05_alElegirEnAdopcionSePideElFeedFiltradoYElChipQuedaMarcado() = runTest {
        val viewModel = viewModel(repository())
        advanceUntilIdle()

        viewModel.onFilterSelected(FeedFilter.ADOPTION)

        assertEquals(FeedFilter.ADOPTION, viewModel.uiState.value.selectedFilter)
        assertEquals(FeedContent.Loading, viewModel.uiState.value.content)
        advanceUntilIdle()
        val posts = viewModel.successContent().posts
        assertTrue(posts.isNotEmpty())
        assertTrue(posts.all { it.type == PostType.ADOPTION })
    }

    @Test
    fun FEED_CA05_losChipsPerdidosYRescatadosFiltranReportes() = runTest {
        val viewModel = viewModel(repository())

        viewModel.onFilterSelected(FeedFilter.LOST)
        advanceUntilIdle()
        assertTrue(viewModel.successContent().posts.all { it.reportType == ReportType.LOST })

        viewModel.onFilterSelected(FeedFilter.FOUND)
        advanceUntilIdle()
        assertTrue(viewModel.successContent().posts.all { it.reportType == ReportType.FOUND })
    }

    @Test
    fun FEED_CA05_siCambiaElFiltroAntesDeResponderSeIgnoraLaRespuestaAnterior() = runTest {
        val viewModel = viewModel(repository())

        viewModel.onFilterSelected(FeedFilter.LOST) // la carga inicial (ALL) sigue en curso
        advanceUntilIdle()

        assertEquals(FeedFilter.LOST, viewModel.uiState.value.selectedFilter)
        assertTrue(viewModel.successContent().posts.all { it.reportType == ReportType.LOST })
    }

    @Test
    fun FEED_CA05_reintentarUsaElFiltroElegido() = runTest {
        val repository = repository().apply { forcedError = ApiError.Network }
        val viewModel = viewModel(repository)
        viewModel.onFilterSelected(FeedFilter.ADOPTION)
        advanceUntilIdle()

        repository.forcedError = null
        viewModel.retry()
        advanceUntilIdle()

        assertTrue(viewModel.successContent().posts.all { it.type == PostType.ADOPTION })
    }

    // --- FEED_CA07: paginación ---

    private fun pagedRepository() =
        FakeFeedRepository(delayMillis = delayMillis, pageSize = 3, posts = FakeData.posts)

    @Test
    fun FEED_CA07_alLlegarAlFinalSePideLaPaginaSiguienteYSeAgregaAlFinal() = runTest {
        val viewModel = viewModel(pagedRepository())
        advanceUntilIdle()
        assertTrue(viewModel.successContent().hasMore)

        viewModel.loadNextPage()
        assertTrue(viewModel.successContent().isLoadingMore)
        advanceUntilIdle()

        val content = viewModel.successContent()
        assertEquals(FakeData.posts.map { it.key }, content.posts.map { it.key })
        assertFalse(content.hasMore)
        assertFalse(content.isLoadingMore)
    }

    @Test
    fun FEED_CA07_sinMasPaginasNoSePideNada() = runTest {
        val viewModel = viewModel(repository()) // una sola página
        advanceUntilIdle()
        val before = viewModel.uiState.value

        viewModel.loadNextPage()

        assertEquals(before, viewModel.uiState.value)
    }

    @Test
    fun FEED_CA07_variasLlamadasSeguidasPidenUnaSolaPagina() = runTest {
        val viewModel = viewModel(pagedRepository())
        advanceUntilIdle()

        viewModel.loadNextPage()
        viewModel.loadNextPage()
        advanceUntilIdle()

        val keys = viewModel.successContent().posts.map { it.key }
        assertEquals(FakeData.posts.size, keys.size)
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test
    fun FEED_CA10_siFallaLaPaginaSiguienteSeConservaLaListaYSePuedeReintentar() = runTest {
        val repository = pagedRepository()
        val viewModel = viewModel(repository)
        advanceUntilIdle()
        val firstPage = viewModel.successContent().posts

        repository.forcedError = ApiError.Network
        viewModel.loadNextPage()
        advanceUntilIdle()
        val failed = viewModel.successContent()
        assertEquals(firstPage, failed.posts)
        assertTrue(failed.hasMore)
        assertTrue(failed.loadMoreFailed)

        repository.forcedError = null
        viewModel.loadNextPage()
        advanceUntilIdle()
        assertEquals(FakeData.posts.size, viewModel.successContent().posts.size)
        assertFalse(viewModel.successContent().loadMoreFailed)
    }

    // --- FEED_CA06: "me gusta" optimista ---

    private fun FeedViewModel.post(key: String) = successContent().posts.single { it.key == key }

    private val canela = FakeData.posts.first() // likedByMe = false, likeCount = 48

    @Test
    fun FEED_CA06_alPulsarCorazonSeMarcaYSubeElContadorAlInstante() = runTest {
        val viewModel = viewModel(repository())
        advanceUntilIdle()

        viewModel.onLikeClick(viewModel.post(canela.key))

        // sin avanzar el tiempo: la API todavía no respondió
        assertTrue(viewModel.post(canela.key).likedByMe)
        assertEquals(canela.likeCount + 1, viewModel.post(canela.key).likeCount)
    }

    @Test
    fun FEED_CA06_siLaApiRespondeBienElLikeSeMantiene() = runTest {
        val viewModel = viewModel(repository())
        advanceUntilIdle()

        viewModel.onLikeClick(viewModel.post(canela.key))
        advanceUntilIdle()

        assertTrue(viewModel.post(canela.key).likedByMe)
        assertEquals(canela.likeCount + 1, viewModel.post(canela.key).likeCount)
    }

    @Test
    fun FEED_CA06_likeOptimistaSeRevierteSiFalla() = runTest {
        val viewModel = viewModel(repository())
        advanceUntilIdle()
        social.forcedError = ApiError.Network

        viewModel.onLikeClick(viewModel.post(canela.key))
        assertTrue(viewModel.post(canela.key).likedByMe)
        advanceUntilIdle()

        assertFalse(viewModel.post(canela.key).likedByMe)
        assertEquals(canela.likeCount, viewModel.post(canela.key).likeCount)
    }

    @Test
    fun FEED_CA06_quitarElLikeBajaElContadorYTambienSeRevierte() = runTest {
        val liked = canela.copy(likedByMe = true)
        social.likedPets += liked.id
        val viewModel = viewModel(repository(posts = listOf(liked)))
        advanceUntilIdle()

        viewModel.onLikeClick(viewModel.post(liked.key))
        assertFalse(viewModel.post(liked.key).likedByMe)
        assertEquals(liked.likeCount - 1, viewModel.post(liked.key).likeCount)

        advanceUntilIdle()
        social.forcedError = ApiError.Network
        viewModel.onLikeClick(viewModel.post(liked.key)) // vuelve a marcar, y esta vez falla
        advanceUntilIdle()
        assertFalse(viewModel.post(liked.key).likedByMe)
        assertEquals(liked.likeCount - 1, viewModel.post(liked.key).likeCount)
    }

    @Test
    fun FEED_CA06_soloCambiaLaPublicacionPulsada() = runTest {
        val viewModel = viewModel(repository())
        advanceUntilIdle()
        val others = viewModel.successContent().posts.drop(1)

        viewModel.onLikeClick(viewModel.post(canela.key))
        advanceUntilIdle()

        assertEquals(others, viewModel.successContent().posts.drop(1))
    }

    // --- Spec 11 ---

    @Test
    fun SOC_CA01_lasAdopcionesMuestranLosDatosDelBackendYLosReportesNoSonInteractivos() = runTest {
        social.likedPets += canela.id
        favorites.saved += FakeSocialRepository.publicationId(canela.id)
        val viewModel = viewModel(repository())

        advanceUntilIdle()

        assertTrue(viewModel.post(canela.key).likedByMe)
        assertTrue(viewModel.post(canela.key).savedByMe)
        val ids = viewModel.successContent().publicationIds
        assertEquals(FakeSocialRepository.publicationId(canela.id), ids[canela.key])
        assertTrue(viewModel.successContent().posts.filter { it.type == PostType.REPORT }.none { it.key in ids })
    }

    @Test
    fun SOC_CA01_siFallaLaParteSocialElFeedSeMuestraSinAcciones() = runTest {
        social.forcedError = ApiError.Network
        val viewModel = viewModel(repository())

        advanceUntilIdle()

        assertTrue(viewModel.successContent().posts.isNotEmpty())
        assertTrue(viewModel.successContent().publicationIds.isEmpty())
    }

    @Test
    fun SOC_CA02_seEnviaElIdDePublicacionYUnSegundoToqueEnCursoSeIgnora() = runTest {
        val viewModel = viewModel(repository())
        advanceUntilIdle()

        viewModel.onLikeClick(viewModel.post(canela.key))
        viewModel.onLikeClick(viewModel.post(canela.key))
        advanceUntilIdle()

        assertEquals(listOf(FakeSocialRepository.publicationId(canela.id) to true), social.likeCalls)
        assertTrue(viewModel.post(canela.key).likedByMe)
    }

    @Test
    fun FAV_CA01_guardarSeMarcaAlInstanteYSeEnvia() = runTest {
        val viewModel = viewModel(repository())
        advanceUntilIdle()
        val before = viewModel.post(canela.key).savedByMe

        viewModel.onSaveClick(viewModel.post(canela.key))
        assertEquals(!before, viewModel.post(canela.key).savedByMe)
        advanceUntilIdle()

        assertTrue(FakeSocialRepository.publicationId(canela.id) in favorites.saved)
    }

    @Test
    fun FAV_CA01_siFallaGuardarSeDeshaceYAvisa() = runTest {
        val viewModel = viewModel(repository())
        advanceUntilIdle()
        favorites.forcedError = ApiError.Network

        viewModel.onSaveClick(viewModel.post(canela.key))
        advanceUntilIdle()

        assertFalse(viewModel.post(canela.key).savedByMe)
        assertTrue(viewModel.uiState.value.actionFailed)
        viewModel.onActionErrorShown()
        assertFalse(viewModel.uiState.value.actionFailed)
    }

    @Test
    fun SOC_CA04_alAgregarUnComentarioSubeElContador() = runTest {
        val viewModel = viewModel(repository())
        advanceUntilIdle()
        val before = viewModel.post(canela.key).commentCount

        viewModel.onCommentAdded(canela.key)

        assertEquals(before + 1, viewModel.post(canela.key).commentCount)
    }

    @Test
    fun SOC_CA05_elTextoCompartidoOmiteLoVacio() {
        assertEquals("Canela busca un hogar\nCariñosa\nSurco", shareText("Canela busca un hogar", "Cariñosa", "Surco"))
        assertEquals("Canela busca un hogar", shareText("Canela busca un hogar", " ", null))
    }

    @Test
    fun PUB_CA05_alPublicarRecargaElFeedYMuestraElAvisoHastaQueSeCierra() = runTest {
        val viewModel = viewModel(repository())
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.notice)

        viewModel.onPublished(FeedNotice.PetPublished(petId = 42, petName = "Canela"))

        assertEquals(FeedNotice.PetPublished(42, "Canela"), viewModel.uiState.value.notice)
        assertEquals("recarga la lista", FeedContent.Loading, viewModel.uiState.value.content)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.content is FeedContent.Success)
        assertEquals("el aviso sigue visible tras recargar", FeedNotice.PetPublished(42, "Canela"), viewModel.uiState.value.notice)

        viewModel.onNoticeShown()
        assertNull(viewModel.uiState.value.notice)
    }

    @Test
    fun REP_CA06_alReportarRecargaElFeedYMuestraElAvisoDelReporte() = runTest {
        val viewModel = viewModel(repository())
        advanceUntilIdle()

        viewModel.onPublished(FeedNotice.ReportPublished)
        assertEquals(FeedNotice.ReportPublished, viewModel.uiState.value.notice)
        assertEquals(FeedContent.Loading, viewModel.uiState.value.content)
        advanceUntilIdle()

        viewModel.onPublished(FeedNotice.ReportPublishedWithoutPhotos)
        assertEquals(FeedNotice.ReportPublishedWithoutPhotos, viewModel.uiState.value.notice)
    }
}
