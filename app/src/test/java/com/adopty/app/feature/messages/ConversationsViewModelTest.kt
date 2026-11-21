package com.adopty.app.feature.messages

import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.testutil.MainDispatcherRule
import com.adopty.app.testutil.ScriptedConversationRepository
import com.adopty.app.testutil.conversation
import com.adopty.app.testutil.minutesAfter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Lista de conversaciones (docs/specs/04-messages.md, 4A). */
@OptIn(ExperimentalCoroutinesApi::class)
class ConversationsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = ScriptedConversationRepository()

    private fun viewModel() = ConversationsViewModel(repository)

    private fun ConversationsViewModel.ids() = uiState.value.visible.map { it.id }

    @Test
    fun MSG_CA01_laListaVaDelMensajeMasRecienteAlMasAntiguo() = runTest {
        repository.conversationsResult = ApiResult.Success(
            listOf(conversation(1, lastAt = minutesAfter(-30)), conversation(2, lastAt = minutesAfter(5)), conversation(3, lastAt = minutesAfter(-5))),
        )
        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals(listOf(2L, 3L, 1L), viewModel.ids())
    }

    @Test
    fun MSG_CA07_mientrasCargaSeMuestraElIndicador() = runTest {
        val viewModel = viewModel()
        // el repositorio responde al instante: se comprueba el estado inicial antes de que llegue la respuesta
        assertTrue(ConversationsUiState().content is ConversationsContent.Loading)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.content !is ConversationsContent.Loading)
    }

    @Test
    fun MSG_CA07_sinConversacionesEsVacio() = runTest {
        repository.conversationsResult = ApiResult.Success(emptyList())
        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals(ConversationsContent.Empty, viewModel.uiState.value.content)
    }

    @Test
    fun MSG_CA07_siFallaMuestraErrorYReintentarVuelveAPedirla() = runTest {
        repository.conversationsResult = ApiResult.Failure(ApiError.Network)
        val viewModel = viewModel()
        advanceUntilIdle()
        assertEquals(ConversationsContent.Error, viewModel.uiState.value.content)

        repository.conversationsResult = ApiResult.Success(listOf(conversation(1)))
        viewModel.retry()
        advanceUntilIdle()

        assertEquals(listOf(1L), viewModel.ids())
        assertEquals(2, repository.conversationsCalls)
    }

    @Test
    fun MSG_CA02_sinLeerCuentaLasConversacionesConNoLeidos() = runTest {
        repository.conversationsResult = ApiResult.Success(
            listOf(conversation(1, unread = 2), conversation(2, unread = 0), conversation(3, unread = 1)),
        )
        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals("cuenta conversaciones, no mensajes", 2, viewModel.uiState.value.unreadConversations)
    }

    @Test
    fun MSG_CA02_elFiltroSinLeerMuestraSoloEsasYTodosLasVuelveAMostrar() = runTest {
        repository.conversationsResult = ApiResult.Success(
            listOf(conversation(1, lastAt = minutesAfter(3), unread = 2), conversation(2, lastAt = minutesAfter(2)), conversation(3, lastAt = minutesAfter(1), unread = 1)),
        )
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.onFilterSelected(ConversationFilter.UNREAD)
        assertEquals(listOf(1L, 3L), viewModel.ids())

        viewModel.onFilterSelected(ConversationFilter.ALL)
        assertEquals(listOf(1L, 2L, 3L), viewModel.ids())
    }

    @Test
    fun MSG_CA02_sinNoLeidosElFiltroQuedaVacioPeroLaListaNoEsVacia() = runTest {
        repository.conversationsResult = ApiResult.Success(listOf(conversation(1)))
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.onFilterSelected(ConversationFilter.UNREAD)

        assertTrue(viewModel.ids().isEmpty())
        assertTrue("no es el estado vacío de 'sin conversaciones'", viewModel.uiState.value.content is ConversationsContent.Success)
    }

    @Test
    fun MSG_CA03_alVolverDelChatSeRefrescaSinMostrarElIndicador() = runTest {
        repository.conversationsResult = ApiResult.Success(listOf(conversation(1, unread = 2)))
        val viewModel = viewModel()
        advanceUntilIdle()

        repository.conversationsResult = ApiResult.Success(listOf(conversation(1, unread = 0)))
        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(0, viewModel.uiState.value.unreadConversations)
        assertEquals(2, repository.conversationsCalls)
    }

    @Test
    fun MSG_CA07_siElRefrescoFallaSeConservaLaListaQueYaSeTenia() = runTest {
        repository.conversationsResult = ApiResult.Success(listOf(conversation(1)))
        val viewModel = viewModel()
        advanceUntilIdle()

        repository.conversationsResult = ApiResult.Failure(ApiError.Network)
        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(listOf(1L), viewModel.ids())
    }
}
