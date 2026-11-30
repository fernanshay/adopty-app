package com.adopty.app.feature.contact

import androidx.lifecycle.SavedStateHandle
import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.feature.messages.CONTACT_UNAVAILABLE
import com.adopty.app.testutil.MainDispatcherRule
import com.adopty.app.testutil.ScriptedConversationRepository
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

/** Criterios del contacto rápido con el albergue (docs/specs/08-contact-shelter.md). */
@OptIn(ExperimentalCoroutinesApi::class)
class ContactShelterViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = ScriptedConversationRepository()

    private fun viewModel() = ContactShelterViewModel(SavedStateHandle(mapOf("petId" to 5L)), repository)

    @Test
    fun CON_CA01_unaPreguntaRapidaPasaAlCampoYSePuedeEditar() {
        val viewModel = viewModel()

        viewModel.onSuggestionSelected("¡Hola! Me encantó Canela. ¿Sigue disponible para adopción?")
        assertEquals("¡Hola! Me encantó Canela. ¿Sigue disponible para adopción?", viewModel.uiState.value.text)

        viewModel.onTextChange("¡Hola! Me encantó Canela. ¿Podemos hablar?")
        assertEquals("¡Hola! Me encantó Canela. ¿Podemos hablar?", viewModel.uiState.value.text)
    }

    @Test
    fun CON_CA01_otraPreguntaReemplazaAlaAnterior() {
        val viewModel = viewModel()
        viewModel.onSuggestionSelected("uno")

        viewModel.onSuggestionSelected("dos")

        assertEquals("dos", viewModel.uiState.value.text)
    }

    @Test
    fun CON_CA03_enviarCreaLaConversacionConLaMascotaYElMensajeSinEspaciosSobrantes() = runTest {
        repository.startResult = ApiResult.Success(42L)
        val viewModel = viewModel()
        viewModel.onTextChange("  ¿Sigue disponible?  ")

        viewModel.submit("Canela")
        advanceUntilIdle()

        assertEquals(listOf(Triple(5L, "Canela", "¿Sigue disponible?")), repository.started)
        assertEquals(42L, viewModel.uiState.value.conversationId)
        assertFalse(viewModel.uiState.value.sending)
    }

    @Test
    fun CON_CA03_elIdDeLaConversacionSeConsumeUnaSolaVezParaNoNavegarDosVeces() = runTest {
        val viewModel = viewModel()
        viewModel.onTextChange("Hola")
        viewModel.submit("Canela")
        advanceUntilIdle()

        viewModel.consumeConversation()

        assertNull(viewModel.uiState.value.conversationId)
    }

    @Test
    fun CON_CA04_unMensajeVacioONoPuedeEnviarse() = runTest {
        val viewModel = viewModel()
        assertFalse(viewModel.uiState.value.canSend)

        viewModel.submit("Canela")
        viewModel.onTextChange("   \n ")
        assertFalse(viewModel.uiState.value.canSend)
        viewModel.submit("Canela")
        advanceUntilIdle()

        assertTrue("no se llama al repositorio", repository.started.isEmpty())
    }

    @Test
    fun CON_CA04_conTextoSePuedeEnviar() {
        val viewModel = viewModel()

        viewModel.onTextChange("Hola")

        assertTrue(viewModel.uiState.value.canSend)
    }

    @Test
    fun CON_CA05_mientrasSeEnviaNoPermiteUnSegundoEnvio() = runTest {
        repository.startGate = CompletableDeferred()
        val viewModel = viewModel()
        viewModel.onTextChange("Hola")

        viewModel.submit("Canela")
        runCurrent()
        assertTrue(viewModel.uiState.value.sending)
        assertFalse("tampoco se puede volver a pulsar", viewModel.uiState.value.canSend)

        viewModel.submit("Canela")
        runCurrent()
        assertEquals(1, repository.started.size)

        repository.startGate!!.complete(Unit)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.sending)
    }

    @Test
    fun CON_CA05_siFallaMuestraElErrorConservaElTextoYSePuedeReintentar() = runTest {
        repository.startResult = ApiResult.Failure(ApiError.Network)
        val viewModel = viewModel()
        viewModel.onTextChange("Hola")
        viewModel.submit("Canela")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.error)
        assertEquals("Hola", viewModel.uiState.value.text)
        assertNull(viewModel.uiState.value.conversationId)

        repository.startResult = ApiResult.Success(9L)
        viewModel.submit("Canela")
        advanceUntilIdle()

        assertFalse("el reintento limpia el error", viewModel.uiState.value.error)
        assertEquals(9L, viewModel.uiState.value.conversationId)
    }

    @Test
    fun CON_CA05_escribirDespuesDeUnErrorLoOculta() = runTest {
        repository.startResult = ApiResult.Failure(ApiError.Network)
        val viewModel = viewModel()
        viewModel.onTextChange("Hola")
        viewModel.submit("Canela")
        advanceUntilIdle()

        viewModel.onTextChange("Hola, ¿me ayudas?")

        assertFalse(viewModel.uiState.value.error)
    }

    @Test
    fun CON_CA07_siElContactoNoEstaDisponibleLoDiceYNoDejaReintentar() = runTest {
        repository.startResult = ApiResult.Failure(CONTACT_UNAVAILABLE)
        val viewModel = viewModel()
        viewModel.onTextChange("Hola")

        viewModel.submit("Canela")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.unavailable)
        assertFalse("no es un error que se arregle reintentando", viewModel.uiState.value.error)
        viewModel.onTextChange("Otra vez")
        assertFalse(viewModel.uiState.value.canSend)
    }
}
