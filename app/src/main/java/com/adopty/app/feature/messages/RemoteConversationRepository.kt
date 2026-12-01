package com.adopty.app.feature.messages

import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.core.network.safeApiCall
import com.adopty.app.core.session.SessionRepository
import com.adopty.app.data.mapper.toBackendDateTime
import com.adopty.app.data.repository.ConversationRepository
import com.adopty.app.domain.model.Conversation
import com.adopty.app.domain.model.Message
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

/** CON_CA07: la publicación no dice de quién es, así que no hay a quién escribirle. */
val CONTACT_UNAVAILABLE = ApiError.Http(status = 0, message = "contact_unavailable")

/**
 * Mensajería real (spec 12). El backend no relaciona la conversación con una mascota (`petId` queda en 0 y `petName`
 * vacío) ni cuenta los no leídos: se calculan con los mensajes de cada conversación.
 */
class RemoteConversationRepository @Inject constructor(
    private val api: MessagingApi,
    private val sessions: SessionRepository,
) : ConversationRepository {

    override suspend fun conversations(): ApiResult<List<Conversation>> = asUser { me ->
        coroutineScope {
            api.conversations().map { dto -> async { dto.toConversation(unreadCount(dto.idConversation, me)) } }.awaitAll()
        }
    }

    override suspend fun conversation(conversationId: Long): ApiResult<Conversation> {
        val result = safeApiCall { api.conversations().firstOrNull { it.idConversation == conversationId } }
        return when (result) {
            is ApiResult.Failure -> result
            is ApiResult.Success -> result.data?.let { ApiResult.Success(it.toConversation(unread = 0)) }
                ?: ApiResult.Failure(ApiError.Http(NOT_FOUND, null))
        }
    }

    override suspend fun start(petId: Long, petName: String, message: String): ApiResult<Long> {
        val owner = when (val result = safeApiCall { api.publications().firstOrNull { it.petId == petId }?.userId }) {
            is ApiResult.Failure -> return result
            is ApiResult.Success -> result.data ?: return ApiResult.Failure(CONTACT_UNAVAILABLE)
        }
        val result = safeApiCall {
            val id = api.createOrGet(owner).idConversation
            api.send(id, MessageRequestDto(message))
            id
        }
        // 409: la publicación es del propio usuario; reintentar no sirve.
        val ownPublication = ((result as? ApiResult.Failure)?.error as? ApiError.Http)?.status == CONFLICT
        return if (ownPublication) ApiResult.Failure(CONTACT_UNAVAILABLE) else result
    }

    /** MSG_CA12: pedir los mensajes es abrir el chat, así que los ajenos pasan a leídos. */
    override suspend fun messages(conversationId: Long): ApiResult<List<Message>> = asUser { me ->
        val messages = api.messages(conversationId)
        // Si marcar falla no importa: el siguiente sondeo lo reintenta.
        messages.filter { !it.read && it.senderId != me }.forEach { safeApiCall { api.markRead(it.idMessage) } }
        messages.map { it.toMessage(me) }
    }

    override suspend fun send(conversationId: Long, text: String): ApiResult<Message> = asUser { me ->
        api.send(conversationId, MessageRequestDto(text)).toMessage(me)
    }

    private suspend fun <T> asUser(call: suspend (me: Long) -> T): ApiResult<T> {
        val me = sessions.current()?.token?.let(::userIdOf)
            ?: return ApiResult.Failure(ApiError.Http(UNAUTHORIZED, null))
        return safeApiCall { call(me) }
    }

    private suspend fun unreadCount(conversationId: Long, me: Long): Int =
        when (val result = safeApiCall { api.messages(conversationId) }) {
            is ApiResult.Success -> result.data.count { !it.read && it.senderId != me }
            is ApiResult.Failure -> 0 // la lista se muestra igual
        }

    private fun ConversationDto.toConversation(unread: Int) = Conversation(
        id = idConversation,
        title = userName,
        verified = false,
        petId = 0,
        petName = "",
        lastMessage = lastMessage.orEmpty(),
        lastMessageAt = lastMessageDate?.toInstant("lastMessageDate") ?: Instant.EPOCH,
        unreadCount = unread,
    )

    private fun MessageDto.toMessage(me: Long) =
        Message(id = idMessage, text = content, mine = senderId == me, sentAt = sentAt.toInstant("sentAt"))

    /** El backend manda la hora sin zona: se toma la del celular. */
    private fun String.toInstant(field: String): Instant =
        toBackendDateTime(field).atZone(ZoneId.systemDefault()).toInstant()

    private companion object {
        const val UNAUTHORIZED = 401
        const val NOT_FOUND = 404
        const val CONFLICT = 409
    }
}
