package com.adopty.app.data.mapper

import kotlinx.serialization.SerializationException
import java.time.LocalDateTime
import java.time.format.DateTimeParseException

/** Valor del enum con ese nombre exacto, o `null` si el backend envía uno que la app no conoce. */
internal inline fun <reified T : Enum<T>> String?.toEnumOrNull(): T? =
    enumValues<T>().firstOrNull { it.name == this }

/** Como [toEnumOrNull] pero para campos obligatorios: un valor desconocido es una respuesta inesperada. */
internal inline fun <reified T : Enum<T>> String?.toEnum(field: String): T =
    toEnumOrNull<T>() ?: throw SerializationException("Valor desconocido en $field: $this")

/** El backend envía `LocalDateTime` sin zona (`2026-11-09T14:30:00`, a veces con fracciones de segundo). */
internal fun String?.toBackendDateTime(field: String): LocalDateTime = try {
    LocalDateTime.parse(this ?: throw SerializationException("Falta $field"))
} catch (e: DateTimeParseException) {
    throw SerializationException("Fecha inválida en $field: $this", e)
}
