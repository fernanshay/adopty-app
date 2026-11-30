package com.adopty.app.feature.contact

data class ContactUiState(
    val text: String = "",
    val sending: Boolean = false,
    val error: Boolean = false,
    /** CON_CA07: no se sabe a quién escribirle; reintentar no sirve. */
    val unavailable: Boolean = false,
    /** Conversación creada: la pantalla navega al chat y la consume. */
    val conversationId: Long? = null,
) {
    /** CON_CA04, CA05 y CA07: hay texto, no se está enviando y el contacto está disponible. */
    val canSend: Boolean get() = text.isNotBlank() && !sending && !unavailable
}
