package com.adopty.app.feature.messages

import com.adopty.app.domain.model.Conversation

sealed interface ConversationsContent {
    data object Loading : ConversationsContent
    data object Empty : ConversationsContent
    data object Error : ConversationsContent
    data class Success(val conversations: List<Conversation>) : ConversationsContent
}

enum class ConversationFilter { ALL, UNREAD }

data class ConversationsUiState(
    val content: ConversationsContent = ConversationsContent.Loading,
    val filter: ConversationFilter = ConversationFilter.ALL,
) {
    private val all: List<Conversation> get() = (content as? ConversationsContent.Success)?.conversations.orEmpty()

    /** Las conversaciones que se dibujan según el filtro (MSG_CA02). */
    val visible: List<Conversation>
        get() = if (filter == ConversationFilter.UNREAD) all.filter { it.unreadCount > 0 } else all

    /** Cuántas conversaciones (no mensajes) tienen algo sin leer: el "n" de "Sin leer (n)". */
    val unreadConversations: Int get() = all.count { it.unreadCount > 0 }
}
