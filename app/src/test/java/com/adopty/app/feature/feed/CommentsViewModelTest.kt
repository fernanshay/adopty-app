package com.adopty.app.feature.feed

import com.adopty.app.core.network.ApiError
import com.adopty.app.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CommentsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeSocialRepository()
    private val viewModel = CommentsViewModel(repository)
    private val previous = Comment(1, "Ana", "Qué linda")

    @Test
    fun SOC_CA03_pasaDeCargandoAExitoOVacio() = runTest {
        viewModel.open(5)
        assertEquals(CommentList.Loading, viewModel.uiState.value.list)
        advanceUntilIdle()
        assertEquals(CommentList.Empty, viewModel.uiState.value.list)

        repository.comments = listOf(previous)
        viewModel.open(5)
        advanceUntilIdle()
        assertEquals(CommentList.Success(listOf(previous)), viewModel.uiState.value.list)
    }

    @Test
    fun SOC_CA03_errorYReintento() = runTest {
        repository.forcedError = ApiError.Network
        viewModel.open(5)
        advanceUntilIdle()
        assertEquals(CommentList.Error, viewModel.uiState.value.list)

        repository.forcedError = null
        viewModel.load()
        advanceUntilIdle()
        assertEquals(CommentList.Empty, viewModel.uiState.value.list)
    }

    @Test
    fun SOC_CA04_enviarAgregaElComentarioYAvisaUnaVez() = runTest {
        repository.comments = listOf(previous)
        viewModel.open(5)
        advanceUntilIdle()
        var added = 0

        viewModel.onDraftChange("  Me interesa  ")
        viewModel.send { added++ }
        viewModel.send { added++ }
        advanceUntilIdle()

        assertEquals(listOf("Me interesa"), repository.sent)
        assertEquals(1, added)
        assertEquals("", viewModel.uiState.value.draft)
        val list = viewModel.uiState.value.list as CommentList.Success
        assertEquals(listOf("Qué linda", "Me interesa"), list.comments.map { it.content })
    }

    @Test
    fun SOC_CA04_siFallaSeConservaElTexto() = runTest {
        viewModel.open(5)
        advanceUntilIdle()
        repository.forcedError = ApiError.Network

        viewModel.onDraftChange("Hola")
        viewModel.send {}
        advanceUntilIdle()

        assertEquals("Hola", viewModel.uiState.value.draft)
        assertEquals(true, viewModel.uiState.value.sendFailed)
    }

    @Test
    fun SOC_CA04_unComentarioEnBlancoNoSeEnvia() = runTest {
        viewModel.open(5)
        advanceUntilIdle()

        viewModel.onDraftChange("   ")
        viewModel.send {}

        assertEquals(emptyList<String>(), repository.sent)
    }
}
