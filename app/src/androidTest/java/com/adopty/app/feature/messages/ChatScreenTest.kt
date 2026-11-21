package com.adopty.app.feature.messages

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import com.adopty.app.R
import com.adopty.app.domain.model.Conversation
import com.adopty.app.ui.theme.AdoptyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

/** Chat (spec 04, 4B). Requiere emulador. */
class ChatScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val at = Instant.parse("2026-11-21T14:30:00Z") // 09:30 en Lima
    private val conversation = Conversation(
        id = 1, title = "Albergue Huellitas", verified = true, petId = 5, petName = "Canela",
        lastMessage = "Hola", lastMessageAt = at, unreadCount = 0,
    )

    private var back = 0
    private val pets = mutableListOf<Long>()
    private val drafts = mutableListOf<String>()
    private var sent = 0
    private val retried = mutableListOf<String>()
    private val quick = mutableListOf<String>()
    private var loadRetried = 0

    private fun message(key: String, text: String, mine: Boolean, status: DeliveryStatus = DeliveryStatus.SENT) =
        ChatMessage(key, text, mine, at, status)

    private fun show(state: ChatUiState) {
        composeRule.setContent {
            AdoptyTheme {
                ChatScreen(
                    state = state,
                    onBack = { back++ },
                    onOpenPet = { pets += it },
                    onDraftChange = { drafts += it },
                    onSend = { sent++ },
                    onRetryMessage = { retried += it },
                    onQuickReply = { quick += it },
                    onRetryLoad = { loadRetried++ },
                    zone = ZoneId.of("America/Lima"),
                )
            }
        }
    }

    private fun loaded(vararg messages: ChatMessage, draft: String = "") =
        ChatUiState(conversation, ChatContent.Success, messages.toList(), draft)

    @Test
    fun MSG_CA03_muestraElAlbergueLaTarjetaDeLaSolicitudYLosMensajesConSuHora() {
        show(loaded(message("m1", "Hola, ¿sigue disponible?", mine = true), message("m2", "Sí, sigue disponible", mine = false)))

        composeRule.onNodeWithText("Albergue Huellitas").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.chat_request_card, "Canela")).assertIsDisplayed()
        composeRule.onNodeWithText("Hola, ¿sigue disponible?").assertIsDisplayed()
        composeRule.onNodeWithText("Sí, sigue disponible").assertIsDisplayed()
        composeRule.onAllNodesWithTextCount("09:30", expected = 2)
    }

    @Test
    fun MSG_CA08_fichaAbreElPerfilDeLaMascota() {
        show(loaded(message("m1", "Hola", mine = true)))

        composeRule.onNodeWithText(context.getString(R.string.chat_see_pet)).performClick()

        assertEquals(listOf(5L), pets)
    }

    @Test
    fun MSG_CA04_unMensajeEnviandoLoDice() {
        show(loaded(message("p1", "Hola", mine = true, status = DeliveryStatus.SENDING)))

        composeRule.onNodeWithText(context.getString(R.string.chat_sending)).assertIsDisplayed()
    }

    @Test
    fun MSG_CA04_unMensajeFallidoOfreceReintentar() {
        show(loaded(message("p1", "Hola", mine = true, status = DeliveryStatus.FAILED)))

        composeRule.onNodeWithText(context.getString(R.string.chat_failed)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.chat_retry)).performClick()

        assertEquals(listOf("p1"), retried)
    }

    @Test
    fun MSG_CA05_conElCampoVacioElBotonEnviarEstaDeshabilitado() {
        show(loaded(message("m1", "Hola", mine = false), draft = ""))

        composeRule.onNodeWithTag(CHAT_SEND_TAG).assertIsNotEnabled()
    }

    @Test
    fun MSG_CA05_conTextoSePuedeEnviar() {
        show(loaded(message("m1", "Hola", mine = false), draft = "Gracias"))

        composeRule.onNodeWithTag(CHAT_SEND_TAG).assertIsEnabled().performClick()

        assertEquals(1, sent)
    }

    @Test
    fun MSG_CA05_escribirAvisaAlViewModel() {
        show(loaded(message("m1", "Hola", mine = false)))

        composeRule.onNodeWithTag(CHAT_INPUT_TAG).performTextInput("¿Puedo ir mañana?")

        assertEquals("¿Puedo ir mañana?", drafts.last())
    }

    @Test
    fun MSG_CA05_unaRespuestaRapidaAvisaAlViewModel() {
        show(loaded(message("m1", "Hola", mine = false)))

        composeRule.onNodeWithText(context.getString(R.string.chat_quick_visit)).performClick()

        assertEquals(listOf(context.getString(R.string.chat_quick_visit)), quick)
    }

    @Test
    fun MSG_CA03_sinMensajesInvitaAEscribirElPrimero() {
        show(loaded())

        composeRule.onNodeWithText(context.getString(R.string.chat_empty)).assertIsDisplayed()
    }

    @Test
    fun MSG_CA03_siFallaLaCargaElErrorOfreceReintentarYNoMuestraElCampo() {
        show(ChatUiState(conversation, ChatContent.Error))

        composeRule.onNodeWithText(context.getString(R.string.state_retry)).performClick()
        assertEquals(1, loadRetried)
        composeRule.onNodeWithTag(CHAT_INPUT_TAG).assertDoesNotExist()
    }

    @Test
    fun MSG_CA03_volverAvisaALaNavegacion() {
        show(loaded(message("m1", "Hola", mine = false)))

        composeRule.onNodeWithContentDescription(context.getString(R.string.chat_back)).performClick()

        assertEquals(1, back)
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithTextCount(text: String, expected: Int) {
        assertEquals(expected, onAllNodesWithText(text).fetchSemanticsNodes().size)
    }
}
