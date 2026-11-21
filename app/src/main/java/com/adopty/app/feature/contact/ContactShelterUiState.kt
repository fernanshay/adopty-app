package com.adopty.app.feature.contact

data class ContactUiState(
    val text: String = "",
    val sending: Boolean = false,
    val error: Boolean = false,
    /** Conversación creada: la pantalla navega al chat y la consume. */
    val conversationId: Long? = null,
) {
    /** CON_CA04 y CA05: hay texto y no se está enviando. */
    val canSend: Boolean get() = text.isNotBlank() && !sending
}
