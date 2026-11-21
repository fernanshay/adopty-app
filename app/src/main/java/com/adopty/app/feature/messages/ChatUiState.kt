package com.adopty.app.feature.messages

import com.adopty.app.domain.model.Conversation
import java.time.Instant

enum class ChatContent { Loading, Success, Error }

enum class DeliveryStatus { SENT, SENDING, FAILED }

/** Un mensaje tal como se dibuja. [key] es estable aunque el mensaje pase de "enviando" a confirmado. */
data class ChatMessage(
    val key: String,
    val text: String,
    val mine: Boolean,
    val sentAt: Instant,
    val status: DeliveryStatus,
)

data class ChatUiState(
    val conversation: Conversation? = null,
    val content: ChatContent = ChatContent.Loading,
    val messages: List<ChatMessage> = emptyList(),
    val draft: String = "",
) {
    /** MSG_CA05: no se puede enviar un campo vacío o de solo espacios. */
    val canSend: Boolean get() = draft.isNotBlank()
}
