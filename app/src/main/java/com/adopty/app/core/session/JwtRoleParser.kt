package com.adopty.app.core.session

import com.adopty.app.domain.model.Role
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.Base64

/**
 * Lee el claim `role` del JWT (AUTH_CA11). No valida la firma: el rol solo sirve para mostrar u ocultar
 * opciones; el backend lo vuelve a validar en cada petición.
 */
object JwtRoleParser {

    fun roleOf(token: String): Role = try {
        val payload = token.split('.').getOrNull(PAYLOAD_PART) ?: return Role.USER
        val json = String(Base64.getUrlDecoder().decode(payload))
        val claim = Json.parseToJsonElement(json).jsonObject[ROLE_CLAIM]?.jsonPrimitive
        Role.entries.firstOrNull { claim != null && claim.isString && it.name == claim.content } ?: Role.USER
    } catch (e: IllegalArgumentException) {
        Role.USER // Base64 inválido o JSON que no es un objeto
    } catch (e: SerializationException) {
        Role.USER
    }

    private const val PAYLOAD_PART = 1
    private const val ROLE_CLAIM = "role"
}
