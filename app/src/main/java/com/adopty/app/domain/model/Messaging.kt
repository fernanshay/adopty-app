package com.adopty.app.domain.model

import java.time.Instant

/**
 * Conversación con un albergue sobre una mascota (C1). **Solo existe en el Fake**: el backend no tiene mensajería.
 */
data class Conversation(
    val id: Long,
    val title: String,
    val verified: Boolean,
    val petId: Long,
    val petName: String,
    val lastMessage: String,
    val lastMessageAt: Instant,
    val unreadCount: Int,
)

/** Mensaje de una conversación (C3). [mine] es `true` si lo escribió el usuario. */
data class Message(val id: Long, val text: String, val mine: Boolean, val sentAt: Instant)
