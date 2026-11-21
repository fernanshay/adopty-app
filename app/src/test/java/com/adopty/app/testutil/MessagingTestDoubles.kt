package com.adopty.app.testutil

import com.adopty.app.core.network.ApiResult
import com.adopty.app.data.repository.ConversationRepository
import com.adopty.app.domain.model.Conversation
import com.adopty.app.domain.model.Message
import kotlinx.coroutines.CompletableDeferred
import java.time.Instant

/** Una hora fija para los tests: sábado 21 de noviembre de 2026, 10:00 en Lima (15:00 UTC). */
val T0: Instant = Instant.parse("2026-11-21T15:00:00Z")

fun minutesAfter(minutes: Long): Instant = T0.plusSeconds(minutes * 60)

fun conversation(
    id: Long,
    lastAt: Instant = T0,
    unread: Int = 0,
    title: String = "Albergue $id",
    petId: Long = 10L + id,
    petName: String = "Mascota $id",
    lastMessage: String = "Hola $id",
) = Conversation(
    id = id, title = title, verified = true, petId = petId, petName = petName,
    lastMessage = lastMessage, lastMessageAt = lastAt, unreadCount = unread,
)

// Fuera de la clase: dentro de ella, `conversation(...)` se confundiría con el método del repositorio.
private fun defaultConversation() = conversation(1)

fun message(id: Long, text: String = "Mensaje $id", mine: Boolean = false, at: Instant = T0) =
    Message(id = id, text = text, mine = mine, sentAt = at)

/**
 * Repositorio de mensajes con respuestas programadas: cada test decide qué responde cada operación y cuántas veces se
 * la llamó. Con [startGate] y [sendGate] se detiene la operación para probar el doble envío.
 */
class ScriptedConversationRepository : ConversationRepository {
    var conversationsResult: ApiResult<List<Conversation>> = ApiResult.Success(emptyList())
    var conversationResult: ApiResult<Conversation> = ApiResult.Success(defaultConversation())
    var messagesResult: ApiResult<List<Message>> = ApiResult.Success(emptyList())
    var startResult: ApiResult<Long> = ApiResult.Success(7L)
    var sendResult: (text: String) -> ApiResult<Message> = { ApiResult.Success(Message(500L, it, mine = true, sentAt = T0)) }
    var startGate: CompletableDeferred<Unit>? = null
    var sendGate: CompletableDeferred<Unit>? = null

    var conversationsCalls = 0
    var messagesCalls = 0
    val started = mutableListOf<Triple<Long, String, String>>() // petId, petName, mensaje
    val sent = mutableListOf<String>()

    override suspend fun conversations(): ApiResult<List<Conversation>> {
        conversationsCalls++
        return conversationsResult
    }

    override suspend fun conversation(conversationId: Long): ApiResult<Conversation> = conversationResult

    override suspend fun start(petId: Long, petName: String, message: String): ApiResult<Long> {
        started += Triple(petId, petName, message)
        startGate?.await()
        return startResult
    }

    override suspend fun messages(conversationId: Long): ApiResult<List<Message>> {
        messagesCalls++
        return messagesResult
    }

    override suspend fun send(conversationId: Long, text: String): ApiResult<Message> {
        sent += text
        sendGate?.await()
        return sendResult(text)
    }
}
