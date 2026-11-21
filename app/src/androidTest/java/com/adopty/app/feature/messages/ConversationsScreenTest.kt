package com.adopty.app.feature.messages

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.adopty.app.R
import com.adopty.app.domain.model.Conversation
import com.adopty.app.ui.theme.AdoptyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

/** Lista de conversaciones (spec 04, 4A). Requiere emulador. */
class ConversationsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val now = Instant.parse("2026-11-21T15:00:00Z")
    private val lima = ZoneId.of("America/Lima")

    private val opened = mutableListOf<Long>()
    private val filters = mutableListOf<ConversationFilter>()
    private var retried = 0

    private fun conversation(id: Long, title: String, unread: Int = 0, at: String = "2026-11-21T14:30:00Z") = Conversation(
        id = id, title = title, verified = true, petId = id, petName = "Mascota$id", lastMessage = "Último $id",
        lastMessageAt = Instant.parse(at), unreadCount = unread,
    )

    private fun show(state: ConversationsUiState) {
        composeRule.setContent {
            AdoptyTheme {
                ConversationsScreen(
                    state = state,
                    onFilterSelected = { filters += it },
                    onRetry = { retried++ },
                    onOpenChat = { opened += it },
                    now = now,
                    zone = lima,
                )
            }
        }
    }

    private fun success(vararg items: Conversation, filter: ConversationFilter = ConversationFilter.ALL) =
        ConversationsUiState(ConversationsContent.Success(items.toList()), filter)

    @Test
    fun MSG_CA02_laConversacionConNoLeidosMuestraSuContador() {
        show(success(conversation(1, "Albergue Uno", unread = 3), conversation(2, "Albergue Dos")))

        composeRule.onNodeWithContentDescription(context.getString(R.string.messages_unread_count, 3)).assertIsDisplayed()
        composeRule.onNodeWithText("Albergue Dos").assertIsDisplayed()
    }

    @Test
    fun MSG_CA02_elChipSinLeerMuestraCuantasConversacionesTienenNoLeidos() {
        show(success(conversation(1, "Uno", unread = 2), conversation(2, "Dos", unread = 1), conversation(3, "Tres")))

        composeRule.onNodeWithText(context.getString(R.string.messages_filter_unread, 2)).performClick()

        assertEquals(listOf(ConversationFilter.UNREAD), filters)
    }

    @Test
    fun MSG_CA02_conElFiltroSinLeerSoloSeVeLaConversacionSinLeer() {
        show(success(conversation(1, "Uno", unread = 2), conversation(2, "Dos"), filter = ConversationFilter.UNREAD))

        composeRule.onNodeWithText("Uno").assertIsDisplayed()
        composeRule.onNodeWithText("Dos").assertDoesNotExist()
    }

    @Test
    fun MSG_CA02_sinNoLeidosElFiltroLoDiceEnVezDeQuedarEnBlanco() {
        show(success(conversation(1, "Uno"), filter = ConversationFilter.UNREAD))

        composeRule.onNodeWithText(context.getString(R.string.messages_empty_unread)).assertIsDisplayed()
    }

    @Test
    fun MSG_CA03_tocarUnaConversacionAbreSuChat() {
        show(success(conversation(7, "Albergue Siete")))

        composeRule.onNodeWithText("Albergue Siete").performClick()

        assertEquals(listOf(7L), opened)
    }

    @Test
    fun MSG_CA09_laHoraSeMuestraSegunLaAntiguedad() {
        show(
            success(
                conversation(1, "Hoy", at = "2026-11-21T14:30:00Z"),
                conversation(2, "Ayer", at = "2026-11-20T23:00:00Z"),
                conversation(3, "Antigua", at = "2026-11-15T20:00:00Z"),
            ),
        )

        composeRule.onNodeWithText("09:30").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.messages_yesterday)).assertIsDisplayed()
        composeRule.onNodeWithText("15 nov", substring = true).assertIsDisplayed()
    }

    @Test
    fun MSG_CA07_sinConversacionesLoDiceConUnaGuia() {
        show(ConversationsUiState(ConversationsContent.Empty))

        composeRule.onNodeWithText(context.getString(R.string.messages_empty)).assertIsDisplayed()
    }

    @Test
    fun MSG_CA07_elErrorOfreceReintentar() {
        show(ConversationsUiState(ConversationsContent.Error))

        composeRule.onNodeWithText(context.getString(R.string.state_retry)).performClick()

        assertEquals(1, retried)
    }

    @Test
    fun MSG_CA07_cargandoMuestraElIndicador() {
        show(ConversationsUiState(ConversationsContent.Loading))

        composeRule.onNodeWithContentDescription(context.getString(R.string.state_loading)).assertIsDisplayed()
    }
}
