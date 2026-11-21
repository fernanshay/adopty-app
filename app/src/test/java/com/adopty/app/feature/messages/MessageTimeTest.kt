package com.adopty.app.feature.messages

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

/** MSG_CA09: la hora de cada conversación. */
class MessageTimeTest {

    private val lima = ZoneId.of("America/Lima")
    private val now = Instant.parse("2026-11-21T15:00:00Z") // 10:00 en Lima

    @Test
    fun MSG_CA09_deHoyMuestraLaHora() {
        val at = Instant.parse("2026-11-21T14:30:00Z") // 09:30

        assertEquals(MessageTime.Hour("09:30"), messageTime(at, now, lima))
    }

    @Test
    fun MSG_CA09_deAyerDiceAyer() {
        val at = Instant.parse("2026-11-20T23:00:00Z")

        assertEquals(MessageTime.Yesterday, messageTime(at, now, lima))
    }

    @Test
    fun MSG_CA09_masAntiguoMuestraDiaYMes() {
        val at = Instant.parse("2026-11-15T20:00:00Z")

        val label = messageTime(at, now, lima) as MessageTime.Day
        assertTrue(label.text, label.text.startsWith("15 nov"))
    }

    @Test
    fun MSG_CA09_ElDiaSeCuentaEnLaZonaDelUsuarioNoEnUtc() {
        // 23:30 en Lima del 20 es el 21 a las 04:30 UTC: para el usuario sigue siendo "ayer", no "hoy".
        val at = Instant.parse("2026-11-21T04:30:00Z")

        assertEquals(MessageTime.Yesterday, messageTime(at, now, lima))
    }

    @Test
    fun MSG_CA09_unMensajeDelFuturoPorRelojDesfasadoSeMuestraComoHoy() {
        val at = Instant.parse("2026-11-21T15:05:00Z")

        assertEquals(MessageTime.Hour("10:05"), messageTime(at, now, lima))
    }
}
