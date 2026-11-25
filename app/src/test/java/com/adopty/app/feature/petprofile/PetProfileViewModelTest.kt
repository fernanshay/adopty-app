package com.adopty.app.feature.petprofile

import androidx.lifecycle.SavedStateHandle
import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.data.repository.FakeData
import com.adopty.app.data.repository.FakePetRepository
import com.adopty.app.testutil.MainDispatcherRule
import com.adopty.app.feature.profile.ProfileChanges
import com.adopty.app.testutil.FakePublicationLocationRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

    private val locations = FakePublicationLocationRepository()
    private val changes = ProfileChanges()

    private fun viewModel(petId: Long = FakeData.CANELA_ID) =
        PetProfileViewModel(SavedStateHandle(mapOf("petId" to petId)), repository, locations, changes)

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

    // --- PET_CA02: compatibilidad ---

    @Test
    fun PET_CA02_laCompatibilidadSeCargaEnParaleloConLaFicha() = runTest {
        val viewModel = viewModel()

        advanceTimeBy(delayMillis)
        runCurrent()

        // si fueran en serie, a este tiempo solo habría llegado la ficha
        assertTrue(viewModel.uiState.value.pet is PetContent.Success)
        assertTrue(viewModel.uiState.value.compatibility is CompatibilityContent.Success)
    }

    @Test
    fun PET_CA02_sinTestDeAdopcionMuestraLaInvitacion() = runTest {
        repository.testCompleted = false
        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals(CompatibilityContent.TestRequired, viewModel.uiState.value.compatibility)
        assertTrue("la ficha se muestra igual", viewModel.uiState.value.pet is PetContent.Success)
    }

    @Test
    fun PET_CA02_otroErrorDeCompatibilidadEsDiscretoYNoTapaLaFicha() = runTest {
        val noCompatibility = FakePetRepository(delayMillis = delayMillis, compatibility = emptyMap()) // responde 404
        val viewModel = PetProfileViewModel(SavedStateHandle(mapOf("petId" to FakeData.CANELA_ID)), noCompatibility, locations, changes)
        advanceUntilIdle()

        assertEquals(CompatibilityContent.Error, viewModel.uiState.value.compatibility)
        assertTrue(viewModel.uiState.value.pet is PetContent.Success)
    }

    @Test
    fun PET_CA02_siElBackendNiegaLaCompatibilidadSeOcultaLaTarjeta() = runTest {
        // Un albergue (rol SHELTER) recibe 403: la ficha no debe mostrar una tarjeta de error que no le corresponde.
        repository.compatibilityError = ApiError.Http(403, "Acceso denegado")
        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals(CompatibilityContent.Hidden, viewModel.uiState.value.compatibility)
        assertTrue(viewModel.uiState.value.pet is PetContent.Success)
    }

    // --- PET_CA04: favorito optimista ---

    @Test
    fun PET_CA04_alPulsarElCorazonSeMarcaAlInstanteYSeGuarda() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.onFavoriteClick()
        assertTrue(viewModel.petContent().pet.isFavorite)
        advanceUntilIdle()

        assertTrue(viewModel.petContent().pet.isFavorite)
        val saved = repository.getPet(FakeData.CANELA_ID) as ApiResult.Success
        assertTrue(saved.data.isFavorite)
    }

    @Test
    fun PET_CA04_siLaApiFallaElFavoritoSeRevierte() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        repository.forcedError = ApiError.Network

        viewModel.onFavoriteClick()
        assertTrue(viewModel.petContent().pet.isFavorite)
        advanceUntilIdle()

        assertFalse(viewModel.petContent().pet.isFavorite)
    }

    @Test
    fun PET_CA04_sinFichaCargadaNoHaceNada() = runTest {
        val viewModel = viewModel()
        viewModel.onFavoriteClick() // todavía cargando
        advanceUntilIdle()
        assertFalse(viewModel.petContent().pet.isFavorite)
    }

    // --- Mascotas similares (sección que se oculta si falla, spec 02) ---

    @Test
    fun cargaLasMascotasSimilaresSinIncluirALaMisma() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()

        val similar = viewModel.uiState.value.similarPets
        assertTrue(similar.isNotEmpty())
        assertTrue(similar.none { it.id == FakeData.CANELA_ID })
    }

    // --- HU-05: ubicación aproximada ---

    @Test
    fun PET_CA08_muestraLaUbicacionDeLaPublicacion() = runTest {
        locations.result = ApiResult.Success("Miraflores")
        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals("Miraflores", viewModel.uiState.value.location)
    }

    @Test
    fun PET_CA09_siLaUbicacionFallaLaFichaSigueIgual() = runTest {
        locations.result = ApiResult.Failure(ApiError.Network)
        val viewModel = viewModel()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.location)
        assertTrue(viewModel.uiState.value.pet is PetContent.Success)
    }

    // --- PROF_CA10: la compatibilidad se vuelve a pedir ---

    @Test
    fun PROF_CA10_alCambiarElEstiloDeVidaSeVuelveAPedirLaCompatibilidad() = runTest {
        repository.testCompleted = false
        val viewModel = viewModel()
        advanceUntilIdle()
        assertEquals(CompatibilityContent.TestRequired, viewModel.uiState.value.compatibility)

        repository.testCompleted = true
        changes.onSaved(lifestyleChanged = true)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.compatibility is CompatibilityContent.Success)
        assertTrue("la ficha no se vuelve a cargar", viewModel.uiState.value.pet is PetContent.Success)
    }

    @Test
    fun PROF_CA10_siNoCambiaElEstiloDeVidaNoSeVuelveAPedir() = runTest {
        repository.testCompleted = false
        val viewModel = viewModel()
        advanceUntilIdle()

        repository.testCompleted = true
        changes.onSaved(lifestyleChanged = false)
        advanceUntilIdle()

        assertEquals(CompatibilityContent.TestRequired, viewModel.uiState.value.compatibility)
    }
}
