package com.adopty.app.data.repository

import com.adopty.app.core.network.ApiResult
import com.adopty.app.domain.model.Conversation
import com.adopty.app.domain.model.Message

/**
 * Mensajes con los albergues (specs 04 y 08). C1–C4 están `PENDIENTE` en el backend: hoy solo existe
 * [FakeConversationRepository], que guarda todo en memoria.
 */
interface ConversationRepository {

    /** C1: las conversaciones del usuario, en cualquier orden (la pantalla las ordena). */
    suspend fun conversations(): ApiResult<List<Conversation>>

    /** Datos de una conversación para la cabecera del chat. */
    suspend fun conversation(conversationId: Long): ApiResult<Conversation>

    /**
     * C2: inicia la conversación con el albergue de una mascota y envía el primer mensaje. Si ya existía una para esa
     * mascota, la reutiliza. Devuelve el id de la conversación.
     */
    suspend fun start(petId: Long, petName: String, message: String): ApiResult<Long>

    /** C3: los mensajes de la conversación. Abrirla la marca como leída. */
    suspend fun messages(conversationId: Long): ApiResult<List<Message>>

    /** C4: envía un mensaje y devuelve el mensaje ya guardado. */
    suspend fun send(conversationId: Long, text: String): ApiResult<Message>
}
