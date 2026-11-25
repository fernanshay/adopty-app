package com.adopty.app.feature.adoption

import androidx.lifecycle.SavedStateHandle
import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.domain.model.AdoptionRequest
import com.adopty.app.domain.model.AdoptionStatus
import com.adopty.app.testutil.ANA
import com.adopty.app.testutil.FakeAdoptionRepository
import com.adopty.app.testutil.FakeUserRepository
import com.adopty.app.testutil.MainDispatcherRule
import com.adopty.app.feature.profile.ProfileChanges
import com.adopty.app.testutil.httpError
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Criterios de aceptación de la solicitud de adopción (docs/specs/07-adoption-request.md). */
@OptIn(ExperimentalCoroutinesApi::class)
class AdoptionRequestViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val petId = 5L
    private val adoptions = FakeAdoptionRepository(petId)
    private val users = FakeUserRepository()
    private val changes = ProfileChanges()

    private fun viewModel() = AdoptionRequestViewModel(SavedStateHandle(mapOf("petId" to petId)), adoptions, users, changes)

    private fun request(pet: Long = petId, status: AdoptionStatus = AdoptionStatus.PENDING) =
        AdoptionRequest(id = 1L, petId = pet, status = status)

    // --- ADP_CA01 y CA02: el resumen del usuario ---

    @Test
    fun PROF_CA10_siElPerfilCambioElModalLoVuelveAPedir() = runTest {
        val viewModel = viewModel()
        viewModel.onSheetOpened()
        advanceUntilIdle()

        users.meResult = ApiResult.Success(ANA.copy(phone = "999999999"))
        changes.onSaved(lifestyleChanged = false)
        viewModel.onSheetOpened()
        advanceUntilIdle()

        assertEquals(ProfileContent.Success(ANA.copy(phone = "999999999")), viewModel.uiState.value.profile)
        assertEquals(2, users.meCalls)
    }

    @Test
    fun ADP_CA01_alAbrirElModalSePideElPerfilYSeMuestra() = runTest {
        users.gate = CompletableDeferred()
        val viewModel = viewModel()
        advanceUntilIdle()
        assertEquals(0, users.meCalls) // no se pide hasta abrir el modal

        viewModel.onSheetOpened()
        runCurrent()
        assertEquals(ProfileContent.Loading, viewModel.uiState.value.profile)
        users.gate!!.complete(Unit)
        advanceUntilIdle()

        assertEquals(ProfileContent.Success(ANA), viewModel.uiState.value.profile)
    }

    @Test
    fun ADP_CA01_abrirElModalOtraVezNoVuelveAPedirUnPerfilYaCargado() = runTest {
        val viewModel = viewModel()
        viewModel.onSheetOpened()
        advanceUntilIdle()

        viewModel.onSheetOpened()
        advanceUntilIdle()

        assertEquals(1, users.meCalls)
    }

    @Test
    fun ADP_CA02_siElPerfilFallaSeAvisaYIgualSePuedeEnviar() = runTest {
        users.meResult = ApiResult.Failure(ApiError.Network)
        val viewModel = viewModel()
        viewModel.onSheetOpened()
        advanceUntilIdle()

        assertEquals(ProfileContent.Error, viewModel.uiState.value.profile)

        viewModel.submit()
        advanceUntilIdle()

        assertEquals(listOf(petId), adoptions.sentPetIds)
        assertEquals(AdoptionStatus.PENDING, viewModel.uiState.value.status)
    }

    @Test
    fun ADP_CA02_reintentarVuelveAPedirElPerfil() = runTest {
        users.meResult = ApiResult.Failure(ApiError.Network)
        val viewModel = viewModel()
        viewModel.onSheetOpened()
        advanceUntilIdle()

        users.meResult = ApiResult.Success(ANA)
        viewModel.retryProfile()
        advanceUntilIdle()

        assertEquals(ProfileContent.Success(ANA), viewModel.uiState.value.profile)
        assertEquals(2, users.meCalls)
    }

    // --- ADP_CA03: envío ---

    @Test
    fun ADP_CA03_enviarMandaElIdDeLaMascotaYAvisaQueSeEnvio() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.submit()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(listOf(petId), adoptions.sentPetIds)
        assertEquals(AdoptionStatus.PENDING, state.status)
        assertEquals(AdoptionNotice.SENT, state.notice)
        assertFalse(state.sending)
        assertNull(state.error)
    }

    @Test
    fun ADP_CA03_elAvisoSeLimpiaAlMostrarlo() = runTest {
        val viewModel = viewModel()
        viewModel.submit()
        advanceUntilIdle()

        viewModel.consumeNotice()

        assertNull(viewModel.uiState.value.notice)
        assertEquals(AdoptionStatus.PENDING, viewModel.uiState.value.status) // la solicitud sigue enviada
    }

    // --- ADP_CA04: doble envío ---

    @Test
    fun ADP_CA04_mientrasSeEnviaMuestraProgresoYNoPermiteUnSegundoEnvio() = runTest {
        adoptions.sendGate = CompletableDeferred()
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.submit()
        runCurrent()
        assertTrue(viewModel.uiState.value.sending)

        viewModel.submit()
        runCurrent()
        assertEquals("un solo envío", 1, adoptions.sentPetIds.size)

        adoptions.sendGate!!.complete(Unit)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.sending)
    }

    // --- ADP_CA05: ya existe una solicitud (409) ---

    @Test
    fun ADP_CA05_siYaExisteUnaSolicitudSeAvisaYElPerfilPasaAEnviada() = runTest {
        adoptions.sendResult = httpError(409, "Ya existe una solicitud de adopción para esta mascota y publicación")
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.submit()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(AdoptionNotice.ALREADY_SENT, state.notice)
        assertEquals(AdoptionStatus.PENDING, state.status)
        assertNull(state.error)
        assertFalse(state.sending)
    }

    @Test
    fun ADP_CA05_trasElConflictoSeTomaElEstadoRealDeLaSolicitud() = runTest {
        adoptions.sendResult = httpError(409)
        val viewModel = viewModel()
        advanceUntilIdle()
        adoptions.mineResult = ApiResult.Success(listOf(request(status = AdoptionStatus.APPROVED)))

        viewModel.submit()
        advanceUntilIdle()

        assertEquals(AdoptionStatus.APPROVED, viewModel.uiState.value.status)
    }

    // --- ADP_CA06: errores ---

    @Test
    fun ADP_CA06_sinPublicacionActivaDiceQueYaNoEstaDisponible() = runTest {
        adoptions.sendResult = httpError(404)
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.submit()
        advanceUntilIdle()

        assertEquals(AdoptionError.PET_UNAVAILABLE, viewModel.uiState.value.error)
        assertNull(viewModel.uiState.value.status)
        assertNull(viewModel.uiState.value.notice)
    }

    @Test
    fun ADP_CA06_unaCuentaQueNoEsDeUsuarioNoPuedeSolicitar() = runTest {
        adoptions.sendResult = httpError(403)
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.submit()
        advanceUntilIdle()

        assertEquals(AdoptionError.NOT_ALLOWED, viewModel.uiState.value.error)
    }

    @Test
    fun ADP_CA06_sinConexionElModalSigueAbiertoYSePuedeReintentar() = runTest {
        adoptions.sendResult = ApiResult.Failure(ApiError.Network)
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.submit()
        advanceUntilIdle()
        assertEquals(AdoptionError.FAILED, viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.sending)

        adoptions.sendResult = ApiResult.Success(request())
        viewModel.submit()
        advanceUntilIdle()

        assertNull("el reintento limpia el error", viewModel.uiState.value.error)
        assertEquals(AdoptionStatus.PENDING, viewModel.uiState.value.status)
        assertEquals(2, adoptions.sentPetIds.size)
    }

    // --- ADP_CA07 y CA08: solicitudes que ya existen ---

    @Test
    fun ADP_CA07_alAbrirElPerfilSeBuscaUnaSolicitudDeEsaMascota() = runTest {
        adoptions.mineResult = ApiResult.Success(listOf(request(pet = 99L), request(pet = petId)))
        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals(AdoptionStatus.PENDING, viewModel.uiState.value.status)
        assertNull("no es un envío nuevo: no hay aviso", viewModel.uiState.value.notice)
    }

    @Test
    fun ADP_CA07_unaSolicitudDeOtraMascotaNoCuenta() = runTest {
        adoptions.mineResult = ApiResult.Success(listOf(request(pet = 99L)))
        val viewModel = viewModel()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.status)
    }

    @Test
    fun ADP_CA07_siLaConsultaFallaElBotonQuedaNormal() = runTest {
        adoptions.mineResult = httpError(403) // un albergue no tiene "mis solicitudes"
        val viewModel = viewModel()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.status)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun ADP_CA07_elBotonReflejaElEstadoDeLaSolicitud() = runTest {
        for (status in AdoptionStatus.entries) {
            adoptions.mineResult = ApiResult.Success(listOf(request(status = status)))
            val viewModel = viewModel()
            advanceUntilIdle()
            assertEquals(status, viewModel.uiState.value.status)
        }
    }

    @Test
    fun ADP_CA08_unaSolicitudRechazadaTampocoDejaEnviarOtra() = runTest {
        adoptions.mineResult = ApiResult.Success(listOf(request(status = AdoptionStatus.REJECTED)))
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.submit()
        advanceUntilIdle()

        assertTrue("no se llama al backend", adoptions.sentPetIds.isEmpty())
        assertEquals(AdoptionStatus.REJECTED, viewModel.uiState.value.status)
    }
}
