package com.adopty.app.feature.messages

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.util.Base64

/**
 * Id del usuario con sesión: el claim `sub` del JWT (MSG_CA10). No valida la firma: solo sirve para dibujar de qué lado
 * va cada mensaje. Devuelve `null` si el token no se puede leer.
 */
fun userIdOf(token: String): Long? = try {
    val payload = token.split('.').getOrNull(1)
    val json = payload?.let { Json.parseToJsonElement(String(Base64.getUrlDecoder().decode(it))) }
    ((json as? JsonObject)?.get("sub") as? JsonPrimitive)?.content?.toLongOrNull()
} catch (e: IllegalArgumentException) {
    null // Base64 inválido
} catch (e: SerializationException) {
    null
}
