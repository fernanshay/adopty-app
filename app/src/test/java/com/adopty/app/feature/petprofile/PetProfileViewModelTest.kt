package com.adopty.app.feature.petprofile

import androidx.lifecycle.SavedStateHandle
import com.adopty.app.core.network.ApiError
import com.adopty.app.data.repository.FakeData
import com.adopty.app.data.repository.FakePetRepository
import com.adopty.app.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Criterios de aceptación del perfil de mascota (docs/specs/02-pet-profile.md). */
@OptIn(ExperimentalCoroutinesApi::class)
class PetProfileViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val delayMillis = 800L
    private val repository = FakePetRepository(delayMillis = delayMillis)

    private fun viewModel(petId: Long = FakeData.CANELA_ID) =
        PetProfileViewModel(SavedStateHandle(mapOf("petId" to petId)), repository)

    private fun PetProfileViewModel.petContent() = uiState.value.pet as PetContent.Success

    @Test
    fun PET_CA01_conUnIdValidoMuestraLosDatosDeLaMascota() = runTest {
        val viewModel = viewModel()
        assertEquals(PetContent.Loading, viewModel.uiState.value.pet)

        advanceUntilIdle()

        val pet = viewModel.petContent().pet
        assertEquals(FakeData.CANELA_ID, pet.id)
        assertEquals("Canela", pet.name)
    }

    @Test
    fun PET_CA01_siLaFichaFallaMuestraErrorYReintentarVuelveAPedirla() = runTest {
        repository.forcedError = ApiError.Network
        val viewModel = viewModel()
        advanceUntilIdle()
        assertEquals(PetContent.Error(ApiError.Network), viewModel.uiState.value.pet)

        repository.forcedError = null
        viewModel.retry()
        advanceUntilIdle()
        assertEquals("Canela", viewModel.petContent().pet.name)
    }

    @Test
    fun PET_CA01_idInexistenteMuestraError() = runTest {
        val viewModel = viewModel(petId = 9_999)
        advanceUntilIdle()
        val error = (viewModel.uiState.value.pet as PetContent.Error).error as ApiError.Http
        assertEquals(404, error.status)
    }

    @Test
    fun PET_CA03_laCompatibilidadSeMuestraTalComoVieneDeLaApi() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()

        val shown = (viewModel.uiState.value.compatibility as CompatibilityContent.Success).compatibility
        assertEquals(FakeData.compatibility.getValue(FakeData.CANELA_ID), shown)
    }

    @Test
    fun PET_CA06_mascotaDisponiblePermiteSolicitarAdopcion() = runTest {
        val viewModel = viewModel(FakeData.CANELA_ID)
        advanceUntilIdle()
        assertTrue(viewModel.petContent().canRequestAdoption)
    }

    @Test
    fun PET_CA06_mascotaAdoptadaNoPermiteSolicitarAdopcion() = runTest {
        val viewModel = viewModel(FakeData.ROCKY_ID) // Rocky está ADOPTED
        advanceUntilIdle()
        assertFalse(viewModel.petContent().canRequestAdoption)
    }
}
