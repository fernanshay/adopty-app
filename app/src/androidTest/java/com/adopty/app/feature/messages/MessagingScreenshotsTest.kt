package com.adopty.app.feature.messages

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.platform.app.InstrumentationRegistry
import com.adopty.app.data.repository.FakeData
import com.adopty.app.feature.contact.ContactShelterSheet
import com.adopty.app.feature.contact.ContactUiState
import com.adopty.app.ui.theme.AdoptyTheme
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.time.Instant

/**
 * No verifica nada: dibuja las pantallas de mensajes (specs 04 y 08) en cada estado y guarda una captura en
 * `/sdcard/Android/data/com.adopty.app/files/capturas-mensajes/` para aprobar el diseño.
 * Se trae con: `adb pull /sdcard/Android/data/com.adopty.app/files/capturas-mensajes docs/specs/capturas/04-mensajes`
 */
class MessagingScreenshotsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val directory: File by lazy { File(context.getExternalFilesDir(null), "capturas-mensajes").apply { mkdirs() } }
    private val seed = FakeData.conversations
    private val conversations = seed.map { it.conversation }
    private val thread = seed.first().messages.map { ChatMessage("m${it.id}", it.text, it.mine, it.sentAt, DeliveryStatus.SENT) }

    private fun capture(name: String, content: @Composable () -> Unit) {
        composeRule.setContent { AdoptyTheme { content() } }
        composeRule.waitForIdle()
        val bitmap = composeRule.onRoot().captureToImage().asAndroidBitmap()
        File(directory, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun listCapture(name: String, state: ConversationsUiState) =
        capture(name) { ConversationsScreen(state, onFilterSelected = {}, onRetry = {}, onOpenChat = {}) }

    private fun chatCapture(name: String, state: ChatUiState) = capture(name) {
        ChatScreen(
            state, onBack = {}, onOpenPet = {}, onDraftChange = {}, onSend = {}, onRetryMessage = {}, onQuickReply = {}, onRetryLoad = {},
        )
    }

    private fun success(filter: ConversationFilter = ConversationFilter.ALL) =
        ConversationsUiState(ConversationsContent.Success(conversations), filter)

    @Test
    fun a01_lista() = listCapture("04a-01-lista", success())

    @Test
    fun a02_filtro_sin_leer() = listCapture("04a-02-filtro-sin-leer", success(ConversationFilter.UNREAD))

    @Test
    fun a03_vacia() = listCapture("04a-03-vacia", ConversationsUiState(ConversationsContent.Empty))

    @Test
    fun a04_error() = listCapture("04a-04-error", ConversationsUiState(ConversationsContent.Error))

    @Test
    fun b01_chat() = chatCapture("04b-01-chat", ChatUiState(conversations.first(), ChatContent.Success, thread))

    @Test
    fun b02_enviando_y_fallido() = chatCapture(
        "04b-02-enviando-y-fallido",
        ChatUiState(
            conversations.first(), ChatContent.Success,
            thread + listOf(
                ChatMessage("p1", "¿Puedo ir el sábado a las 10?", true, Instant.now(), DeliveryStatus.FAILED),
                ChatMessage("p2", "También puedo el domingo", true, Instant.now(), DeliveryStatus.SENDING),
            ),
            draft = "Gracias",
        ),
    )

    @Test
    fun b03_error() = chatCapture("04b-03-error", ChatUiState(conversations.first(), ChatContent.Error))

    private fun contactCapture(name: String, state: ContactUiState) = capture(name) {
        Column(Modifier.background(MaterialTheme.colorScheme.surface), verticalArrangement = Arrangement.Bottom) {
            ContactShelterSheet("Canela", null, state, {}, {}, {}, {})
        }
    }

    @Test
    fun c01_contacto() = contactCapture("08-01-contacto", ContactUiState())

    @Test
    fun c02_contacto_con_texto() =
        contactCapture("08-02-con-texto", ContactUiState(text = "¿Es posible coordinar una visita para conocer a Canela?"))

    @Test
    fun c03_contacto_enviando() =
        contactCapture("08-03-enviando", ContactUiState(text = "¡Hola! Me encantó Canela.", sending = true))

    @Test
    fun c04_contacto_error() = contactCapture("08-04-error", ContactUiState(text = "¡Hola!", error = true))
}
