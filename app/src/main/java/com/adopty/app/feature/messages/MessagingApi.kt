package com.adopty.app.feature.messages

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/** Mensajería del backend (spec 12). Roles `USER` y `SHELTER`. */
interface MessagingApi {

    @GET("api/conversations/mine")
    suspend fun conversations(): List<ConversationDto>

    /** Crea la conversación con ese usuario o devuelve la que ya existe. */
    @POST("api/conversations/{otherUserId}")
    suspend fun createOrGet(@Path("otherUserId") otherUserId: Long): ConversationDto

    @GET("api/conversations/{id}/messages")
    suspend fun messages(@Path("id") conversationId: Long): List<MessageDto>

    @POST("api/conversations/{id}/messages")
    suspend fun send(@Path("id") conversationId: Long, @Body body: MessageRequestDto): MessageDto

    /** Responde 204 sin cuerpo. */
    @PATCH("api/messages/{id}/read")
    suspend fun markRead(@Path("id") messageId: Long): Response<Unit>

    /** Solo para saber de quién es la publicación de una mascota (CON_CA06). */
    @GET("api/publications/type")
    suspend fun publications(@Query("publicationType") type: String = "ADOPTION"): List<PublicationOwnerDto>
}

@Serializable
data class ConversationDto(
    val idConversation: Long,
    /** El otro participante. */
    val userId: Long,
    val userName: String = "",
    val lastMessage: String? = null,
    val lastMessageDate: String? = null,
)

@Serializable
data class MessageDto(
    val idMessage: Long,
    val senderId: Long,
    val content: String,
    val sentAt: String,
    val read: Boolean = false,
)

@Serializable
data class MessageRequestDto(val content: String)

/** `userId` es el dueño. Opcional: un backend sin ese campo deja el contacto como no disponible (CON_CA07). */
@Serializable
data class PublicationOwnerDto(val petId: Long, val userId: Long? = null)
