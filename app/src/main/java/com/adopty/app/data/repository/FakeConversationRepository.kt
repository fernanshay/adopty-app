package com.adopty.app.data.repository

import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.domain.model.Conversation
import com.adopty.app.domain.model.Message
import kotlinx.coroutines.delay
import java.time.Instant

/** Una conversación de ejemplo con sus mensajes. */
data class SeedConversation(val conversation: Conversation, val messages: List<Message>)

/**
 * Mensajería falsa en memoria (C1–C4 `PENDIENTE`): se pierde al cerrar la app. Para poder ver el sondeo del chat, el
 * albergue "responde" [replyDelayMillis] después de cada mensaje del usuario.
 */
class FakeConversationRepository(
    seed: List<SeedConversation> = FakeData.conversations,
    private val delayMillis: Long = 400,
    private val replyDelayMillis: Long = 6_000,
    private val clock: () -> Instant = { Instant.now() },
) : ConversationRepository {

    /** Si se asigna, todas las operaciones fallan con este error. */
    var forcedError: ApiError? = null

    /** Si es `true`, el próximo envío falla una sola vez (para ver "Reintentar"). */
    var failNextSend: Boolean = false

    private class PendingReply(val conversationId: Long, val dueAt: Instant)

    private val lock = Any()
    private val conversations = LinkedHashMap<Long, Conversation>()
    private val threads = HashMap<Long, MutableList<Message>>()
    private val pendingReplies = mutableListOf<PendingReply>()
    private var nextConversationId = 1L
    private var nextMessageId = 1L
    private var repliesSent = 0

    init {
        seed.forEach { entry ->
            conversations[entry.conversation.id] = entry.conversation
            threads[entry.conversation.id] = entry.messages.toMutableList()
            nextConversationId = maxOf(nextConversationId, entry.conversation.id + 1)
            nextMessageId = maxOf(nextMessageId, (entry.messages.maxOfOrNull { it.id } ?: 0L) + 1)
        }
    }

    override suspend fun conversations(): ApiResult<List<Conversation>> = respond {
        deliverDueReplies()
        ApiResult.Success(conversations.values.toList())
    }

    override suspend fun conversation(conversationId: Long): ApiResult<Conversation> = respond {
        deliverDueReplies()
        conversations[conversationId]?.let { ApiResult.Success(it) } ?: notFound()
    }

    override suspend fun start(petId: Long, petName: String, message: String): ApiResult<Long> = respond {
        val existing = conversations.values.firstOrNull { it.petId == petId }
        val id = existing?.id ?: createConversation(petId, petName)
        appendMine(id, message)
        ApiResult.Success(id)
    }

    override suspend fun messages(conversationId: Long): ApiResult<List<Message>> = respond {
        deliverDueReplies()
        val thread = threads[conversationId] ?: return@respond notFound()
        conversations[conversationId] = conversations.getValue(conversationId).copy(unreadCount = 0)
        ApiResult.Success(thread.toList())
    }

    override suspend fun send(conversationId: Long, text: String): ApiResult<Message> = respond {
        if (failNextSend) {
            failNextSend = false
            return@respond ApiResult.Failure(ApiError.Network)
        }
        if (conversationId !in conversations) return@respond notFound()
        ApiResult.Success(appendMine(conversationId, text))
    }

    private suspend fun <T> respond(block: () -> ApiResult<T>): ApiResult<T> {
        if (delayMillis > 0) delay(delayMillis)
        forcedError?.let { return ApiResult.Failure(it) }
        return synchronized(lock) { block() }
    }

    private fun <T> notFound(): ApiResult<T> =
        ApiResult.Failure(ApiError.Http(NOT_FOUND, "Conversación no encontrada"))

    private fun createConversation(petId: Long, petName: String): Long {
        val id = nextConversationId++
        conversations[id] = Conversation(
            id = id, title = "Albergue de $petName", verified = true, petId = petId, petName = petName,
            lastMessage = "", lastMessageAt = clock(), unreadCount = 0,
        )
        threads[id] = mutableListOf()
        return id
    }

    private fun appendMine(conversationId: Long, text: String): Message {
        val message = Message(id = nextMessageId++, text = text, mine = true, sentAt = clock())
        threads.getValue(conversationId) += message
        conversations[conversationId] = conversations.getValue(conversationId)
            .copy(lastMessage = text, lastMessageAt = message.sentAt)
        pendingReplies += PendingReply(conversationId, message.sentAt.plusMillis(replyDelayMillis))
        return message
    }

    /** Entrega las respuestas cuyo momento ya llegó; cada una suma un no leído hasta que se abra el chat. */
    private fun deliverDueReplies() {
        val now = clock()
        val due = pendingReplies.filter { !it.dueAt.isAfter(now) }
        pendingReplies.removeAll(due.toSet())
        due.forEach { reply ->
            val text = REPLIES[repliesSent++ % REPLIES.size]
            threads.getValue(reply.conversationId) += Message(nextMessageId++, text, mine = false, sentAt = reply.dueAt)
            val current = conversations.getValue(reply.conversationId)
            conversations[reply.conversationId] =
                current.copy(lastMessage = text, lastMessageAt = reply.dueAt, unreadCount = current.unreadCount + 1)
        }
    }

    private companion object {
        const val NOT_FOUND = 404
        val REPLIES = listOf(
            "¡Hola! Gracias por escribirnos. Con gusto te contamos más.",
            "Claro, podemos coordinar una visita esta semana.",
            "Estamos para ayudarte. ¿Tienes alguna otra pregunta?",
        )
    }
}
