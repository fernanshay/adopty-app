package com.adopty.app.feature.messages

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** La hora de una conversación, sin textos: la pantalla elige las palabras (MSG_CA09). */
sealed interface MessageTime {
    data class Hour(val text: String) : MessageTime
    data object Yesterday : MessageTime
    data class Day(val text: String) : MessageTime
}

private val spanish = Locale.forLanguageTag("es-PE")
private val hourFormat = DateTimeFormatter.ofPattern("HH:mm", spanish)
private val dayFormat = DateTimeFormatter.ofPattern("d MMM", spanish)

/** `HH:mm` de un mensaje, en la zona del usuario. */
fun hourText(at: Instant, zone: ZoneId): String = hourFormat.format(at.atZone(zone))

/** El día se cuenta en la zona del usuario, no en UTC. Un mensaje "del futuro" por reloj desfasado cuenta como de hoy. */
fun messageTime(at: Instant, now: Instant, zone: ZoneId): MessageTime {
    val moment = at.atZone(zone)
    val today = now.atZone(zone).toLocalDate()
    val day = moment.toLocalDate()
    return when {
        !day.isBefore(today) -> MessageTime.Hour(hourFormat.format(moment))
        day == today.minusDays(1) -> MessageTime.Yesterday
        else -> MessageTime.Day(dayFormat.format(moment))
    }
}
