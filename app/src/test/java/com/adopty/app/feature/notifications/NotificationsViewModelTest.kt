package com.adopty.app.feature.notifications

import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.testutil.MainDispatcherRule
import com.adopty.app.testutil.minutesAfter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Lista de notificaciones (docs/specs/11-messaging-notifications.md). */
@OptIn(ExperimentalCoroutinesApi::class)
class NotificationsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class Scripted : NotificationRepository {
        var list: ApiResult<List<AppNotification>> = ApiResult.Success(emptyList())
        var markResult: ApiResult<Unit> = ApiResult.Success(Unit)
        val marked = mutableListOf<Long>()
        var allCalls = 0
        override suspend fun notifications() = list
        override suspend fun markRead(id: Long): ApiResult<Unit> {
            marked += id
            return markResult
        }
        override suspend fun markAllRead(): ApiResult<Unit> {
            allCalls++
            return markResult
        }
    }

    private val repository = Scripted()

    private fun notification(id: Long, read: Boolean = false) =
        AppNotification(id, "Título $id", "Texto $id", read, minutesAfter(id))

    private fun NotificationsViewModel.items() =
        (uiState.value.content as NotificationsContent.Success).notifications

    @Test
    fun NOT_CA01_seMuestranDeLaMasRecienteALaMasAntigua() = runTest {
        repository.list = ApiResult.Success(listOf(notification(1), notification(2)))
        val viewModel = NotificationsViewModel(repository)
        advanceUntilIdle()

        assertEquals(listOf(2L, 1L), viewModel.items().map { it.id })
    }

    @Test
    fun NOT_CA02_cubreCargandoVacioYErrorConReintento() = runTest {
        assertEquals(NotificationsContent.Loading, NotificationsUiState().content)
        repository.list = ApiResult.Failure(ApiError.Network)
        val viewModel = NotificationsViewModel(repository)
        advanceUntilIdle()
        assertEquals(NotificationsContent.Error, viewModel.uiState.value.content)

        repository.list = ApiResult.Success(emptyList())
        viewModel.retry()
        advanceUntilIdle()

        assertEquals(NotificationsContent.Empty, viewModel.uiState.value.content)
    }

    @Test
    fun NOT_CA03_tocarUnaSinLeerLaMarcaYUnaLeidaNoLlamaAlServidor() = runTest {
        repository.list = ApiResult.Success(listOf(notification(1), notification(2, read = true)))
        val viewModel = NotificationsViewModel(repository)
        advanceUntilIdle()

        viewModel.markRead(1)
        viewModel.markRead(2)
        advanceUntilIdle()

        assertEquals(listOf(1L), repository.marked)
        assertEquals(0, viewModel.uiState.value.unreadCount)
    }

    @Test
    fun NOT_CA03_siMarcarFallaVuelveAQuedarSinLeer() = runTest {
        repository.list = ApiResult.Success(listOf(notification(1)))
        repository.markResult = ApiResult.Failure(ApiError.Network)
        val viewModel = NotificationsViewModel(repository)
        advanceUntilIdle()

        viewModel.markRead(1)
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.unreadCount)
    }

    @Test
    fun NOT_CA04_marcarTodasLasDejaLeidasYSiFallaLasRestaura() = runTest {
        repository.list = ApiResult.Success(listOf(notification(1), notification(2)))
        val viewModel = NotificationsViewModel(repository)
        advanceUntilIdle()

        repository.markResult = ApiResult.Failure(ApiError.Network)
        viewModel.markAllRead()
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.unreadCount)

        repository.markResult = ApiResult.Success(Unit)
        viewModel.markAllRead()
        advanceUntilIdle()

        assertEquals(0, viewModel.uiState.value.unreadCount)
        assertEquals(2, repository.allCalls)
    }
}
