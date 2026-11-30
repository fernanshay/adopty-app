package com.adopty.app.feature.favorites

import com.adopty.app.core.network.ApiError
import com.adopty.app.feature.feed.FakeFavoritesRepository
import com.adopty.app.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FavoritesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val canela = FavoriteItem(7, 2, "Canela", "Surco", null, available = true)
    private val rocky = FavoriteItem(8, 3, "Rocky", null, null, available = false)
    private val repository = FakeFavoritesRepository()

    @Test
    fun FAV_CA02_cargandoExitoYVacio() = runTest {
        repository.items = listOf(canela, rocky)
        val viewModel = FavoritesViewModel(repository)
        assertEquals(FavoritesUiState.Loading, viewModel.uiState.value)
        advanceUntilIdle()
        assertEquals(FavoritesUiState.Success(listOf(canela, rocky)), viewModel.uiState.value)

        repository.items = emptyList()
        viewModel.load()
        advanceUntilIdle()
        assertEquals(FavoritesUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun FAV_CA02_errorYReintento() = runTest {
        repository.forcedError = ApiError.Network
        val viewModel = FavoritesViewModel(repository)
        advanceUntilIdle()
        assertEquals(FavoritesUiState.Error, viewModel.uiState.value)

        repository.forcedError = null
        viewModel.load()
        advanceUntilIdle()
        assertEquals(FavoritesUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun FAV_CA04_quitarLoSacaAlInstante() = runTest {
        repository.items = listOf(canela, rocky)
        val viewModel = FavoritesViewModel(repository)
        advanceUntilIdle()

        viewModel.remove(canela)

        assertEquals(FavoritesUiState.Success(listOf(rocky)), viewModel.uiState.value)
    }

    @Test
    fun FAV_CA04_siFallaVuelveASuSitio() = runTest {
        repository.items = listOf(canela, rocky)
        val viewModel = FavoritesViewModel(repository)
        advanceUntilIdle()
        repository.forcedError = ApiError.Network

        viewModel.remove(canela)
        advanceUntilIdle()

        assertEquals(FavoritesUiState.Success(listOf(canela, rocky), removeFailed = true), viewModel.uiState.value)
    }
}
