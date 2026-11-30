package com.adopty.app.feature.messages

import androidx.lifecycle.SavedStateHandle
import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.domain.model.Message
import com.adopty.app.testutil.MainDispatcherRule
import com.adopty.app.testutil.ScriptedConversationRepository
import com.adopty.app.testutil.T0
import com.adopty.app.testutil.conversation
import com.adopty.app.testutil.message
import com.adopty.app.testutil.minutesAfter
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.ZoneOffset

/** Chat (docs/specs/04-messages.md, 4B). */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = ScriptedConversationRepository()
    private val clock = Clock.fixed(T0, ZoneOffset.UTC)

    private fun viewModel() = ChatViewModel(SavedStateHandle(mapOf("conversationId" to 1L)), repository, clock)

    private fun ChatViewModel.texts() = uiState.value.messages.map { it.text }

    private fun ChatViewModel.statuses() = uiState.value.messages.map { it.status }

    private fun ChatViewModel.started() = also { it.onStart() }

    // --- MSG_CA03: abrir el chat ---

    @Test
    fun MSG_CA03_alAbrirSeCargaLaConversacionYLosMensajesEnOrden() = runTest {
        repository.conversationResult = ApiResult.Success(conversation(1, title = "Albergue Huellitas", petName = "Canela"))
        repository.messagesResult = ApiResult.Success(
            listOf(message(2, "segundo", at = minutesAfter(2)), message(1, "primero", at = minutesAfter(1))),
        )
        val viewModel = viewModel().started()
        runCurrent()

        assertEquals("Albergue Huellitas", viewModel.uiState.value.conversation?.title)
        assertEquals(listOf("primero", "segundo"), viewModel.texts())
        assertEquals(ChatContent.Success, viewModel.uiState.value.content)
        viewModel.onStop()
    }

    @Test
    fun MSG_CA03_mientrasCargaMuestraElIndicadorYSiFallaUnErrorConReintentar() = runTest {
        repository.messagesResult = ApiResult.Failure(ApiError.Network)
        val viewModel = viewModel().started()
        runCurrent()
        assertEquals(ChatContent.Error, viewModel.uiState.value.content)

        repository.messagesResult = ApiResult.Success(listOf(message(1, "hola")))
        viewModel.retryLoad()
        runCurrent()

        assertEquals(ChatContent.Success, viewModel.uiState.value.content)
        assertEquals(listOf("hola"), viewModel.texts())
        viewModel.onStop()
    }

    @Test
    fun MSG_CA03_elChatNoEsUnErrorSiSoloFallaUnaConsultaDelSondeo() = runTest {
        repository.messagesResult = ApiResult.Success(listOf(message(1, "hola")))
        val viewModel = viewModel().started()
        runCurrent()

        repository.messagesResult = ApiResult.Failure(ApiError.Network)
        advanceTimeBy(5_000)
        runCurrent()

        assertEquals(ChatContent.Success, viewModel.uiState.value.content)
        assertEquals(listOf("hola"), viewModel.texts())
        viewModel.onStop()
    }

    // --- MSG_CA04: enviar ---

    @Test
    fun MSG_CA04_alEnviarApareceDeInmediatoComoEnviandoYLuegoConfirmado() = runTest {
        repository.sendGate = CompletableDeferred()
        val viewModel = viewModel().started()
        runCurrent()
        viewModel.onDraftChange("Hola")

        viewModel.send()
        runCurrent()

        assertEquals(listOf("Hola"), viewModel.texts())
        assertEquals(listOf(DeliveryStatus.SENDING), viewModel.statuses())
        assertEquals("el campo se vacía al enviar", "", viewModel.uiState.value.draft)

        repository.sendGate!!.complete(Unit)
        runCurrent()
        assertEquals(listOf(DeliveryStatus.SENT), viewModel.statuses())
        assertEquals(listOf("Hola"), viewModel.texts())
        viewModel.onStop()
    }

    @Test
    fun MSG_CA04_elMensajeConfirmadoNoSeDuplicaCuandoElSondeoLoTrae() = runTest {
        val viewModel = viewModel().started()
        runCurrent()
        viewModel.onDraftChange("Hola")
        viewModel.send()
        runCurrent()

        repository.messagesResult = ApiResult.Success(listOf(Message(500L, "Hola", mine = true, sentAt = T0)))
        advanceTimeBy(5_000)
        runCurrent()

        assertEquals(listOf("Hola"), viewModel.texts())
        viewModel.onStop()
    }

    @Test
    fun MSG_CA04_siFallaElMensajeQuedaMarcadoYReintentarLoEnvia() = runTest {
        repository.sendResult = { ApiResult.Failure(ApiError.Network) }
        val viewModel = viewModel().started()
        runCurrent()
        viewModel.onDraftChange("Hola")
        viewModel.send()
        runCurrent()

        assertEquals(listOf(DeliveryStatus.FAILED), viewModel.statuses())

        repository.sendResult = { ApiResult.Success(Message(501L, it, mine = true, sentAt = T0)) }
        viewModel.retry(viewModel.uiState.value.messages.single().key)
        runCurrent()

        assertEquals(listOf(DeliveryStatus.SENT), viewModel.statuses())
        assertEquals(listOf("Hola", "Hola"), repository.sent)
        assertEquals("no queda un mensaje duplicado", listOf("Hola"), viewModel.texts())
        viewModel.onStop()
    }

    @Test
    fun MSG_CA04_unMensajeFallidoSobreviveAlSondeo() = runTest {
        repository.sendResult = { ApiResult.Failure(ApiError.Network) }
        val viewModel = viewModel().started()
        runCurrent()
        viewModel.onDraftChange("Hola")
        viewModel.send()
        runCurrent()

        advanceTimeBy(5_000)
        runCurrent()

        assertEquals(listOf(DeliveryStatus.FAILED), viewModel.statuses())
        viewModel.onStop()
    }

    @Test
    fun MSG_CA04_losMensajesNuevosDelAlbergueLlegadosPorSondeoQuedanDespuesDeLosPropiosPendientes() = runTest {
        repository.sendResult = { ApiResult.Failure(ApiError.Network) }
        val viewModel = viewModel().started()
        runCurrent()
        viewModel.onDraftChange("Hola")
        viewModel.send()
        runCurrent()

        repository.messagesResult = ApiResult.Success(listOf(message(1, "Respuesta del albergue", at = minutesAfter(-1))))
        advanceTimeBy(5_000)
        runCurrent()

        assertEquals(listOf("Respuesta del albergue", "Hola"), viewModel.texts())
        viewModel.onStop()
    }

    // --- MSG_CA05: enviar vacío ---

    @Test
    fun MSG_CA05_conElCampoVacioONoSePuedeEnviar() = runTest {
        val viewModel = viewModel().started()
        runCurrent()
        assertFalse(viewModel.uiState.value.canSend)

        viewModel.onDraftChange("   ")
        assertFalse(viewModel.uiState.value.canSend)
        viewModel.send()
        runCurrent()

        assertTrue(repository.sent.isEmpty())
        assertTrue(viewModel.texts().isEmpty())
        viewModel.onStop()
    }

    @Test
    fun MSG_CA05_elTextoSeEnviaSinEspaciosSobrantes() = runTest {
        val viewModel = viewModel().started()
        runCurrent()
        viewModel.onDraftChange("  Hola  ")

        viewModel.send()
        runCurrent()

        assertEquals(listOf("Hola"), repository.sent)
        viewModel.onStop()
    }

    @Test
    fun MSG_CA05_unaRespuestaRapidaPasaAlCampo() = runTest {
        val viewModel = viewModel()

        viewModel.onQuickReply("¿Cuándo puedo visitarlo?")

        assertEquals("¿Cuándo puedo visitarlo?", viewModel.uiState.value.draft)
        assertTrue(viewModel.uiState.value.canSend)
    }

    // --- MSG_CA06: sondeo ---

    @Test
    fun MSG_CA06_mientrasElChatEstaAbiertoSeConsultaCadaCincoSegundos() = runTest {
        val viewModel = viewModel().started()
        runCurrent()
        assertEquals("carga inicial", 1, repository.messagesCalls)

        advanceTimeBy(4_999)
        assertEquals(1, repository.messagesCalls)
        advanceTimeBy(1)
        runCurrent()
        assertEquals(2, repository.messagesCalls)
        advanceTimeBy(5_000)
        runCurrent()
        assertEquals(3, repository.messagesCalls)
        viewModel.onStop()
    }

    @Test
    fun MSG_CA06_alSalirDeLaPantallaElSondeoSeDetiene() = runTest {
        val viewModel = viewModel().started()
        runCurrent()

        viewModel.onStop()
        advanceTimeBy(30_000)
        runCurrent()

        assertEquals(1, repository.messagesCalls)
    }

    @Test
    fun MSG_CA06_unMensajeNuevoLlegadoPorSondeoAparece() = runTest {
        repository.messagesResult = ApiResult.Success(listOf(message(1, "hola")))
        val viewModel = viewModel().started()
        runCurrent()

        repository.messagesResult = ApiResult.Success(listOf(message(1, "hola"), message(2, "¿sigues ahí?", at = minutesAfter(1))))
        advanceTimeBy(5_000)
        runCurrent()

        assertEquals(listOf("hola", "¿sigues ahí?"), viewModel.texts())
        viewModel.onStop()
    }

    @Test
    fun MSG_CA06_volverAEntrarNoDuplicaElSondeo() = runTest {
        val viewModel = viewModel().started()
        runCurrent()
        viewModel.onStart() // por ejemplo, rotar la pantalla
        runCurrent()
        val before = repository.messagesCalls

        advanceTimeBy(5_000)
        runCurrent()

        assertEquals("una sola consulta por ciclo", before + 1, repository.messagesCalls)
        viewModel.onStop()
    }

    @Test
    fun MSG_CA06_alVolverAlPrimerPlanoSeRetomaElSondeo() = runTest {
        val viewModel = viewModel().started()
        runCurrent()
        viewModel.onStop()

        viewModel.onStart()
        advanceTimeBy(5_000)
        runCurrent()

        assertTrue(repository.messagesCalls >= 3)
        viewModel.onStop()
    }

    @Test
    fun MSG_CA14_elCampoNoPasaDeLos2000CaracteresQueAdmiteElBackend() = runTest {
        val viewModel = viewModel()

        viewModel.onDraftChange("a".repeat(2_001))

        assertEquals(2_000, viewModel.uiState.value.draft.length)
    }
}
