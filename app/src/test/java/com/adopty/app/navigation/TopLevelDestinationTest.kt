package com.adopty.app.navigation

import kotlinx.serialization.serializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** NAV_CA01 — La barra inferior permite ir a Inicio, Mapa, Reportar, Mensajes y Perfil, y marca la pestaña activa. */
class TopLevelDestinationTest {

    // Así arma Navigation Compose la ruta de un destino con tipo: nombre serializado + argumentos.
    private inline fun <reified T> routeOf(): String = serializer<T>().descriptor.serialName

    @Test
    fun NAV_CA01_barraTieneLasCincoPestanasEnOrden() {
        assertEquals(
            listOf("FEED", "MAP", "REPORT", "MESSAGES", "PROFILE"),
            TopLevelDestination.entries.map { it.name },
        )
    }

    @Test
    fun NAV_CA01_marcaLaPestanaDeLaRutaActual() {
        assertEquals(TopLevelDestination.valueOf("FEED"), selectedTab(routeOf<FeedRoute>()))
        assertEquals(TopLevelDestination.valueOf("MAP"), selectedTab(routeOf<MapRoute>()))
        assertEquals(TopLevelDestination.valueOf("REPORT"), selectedTab(routeOf<ReportRoute>()))
        assertEquals(TopLevelDestination.valueOf("MESSAGES"), selectedTab(routeOf<MessagesRoute>()))
        assertEquals(TopLevelDestination.valueOf("PROFILE"), selectedTab(routeOf<ProfileRoute>()))
    }

    @Test
    fun NAV_CA01_rutaQueNoEsPestanaNoMarcaNinguna() {
        assertNull(selectedTab(routeOf<PetRoute>() + "/{petId}"))
        assertNull(selectedTab(null))
    }

    @Test
    fun NAV_CA01_barraVisibleEnPestanasYOcultaEnPerfilDeMascota() {
        assertTrue(shouldShowBottomBar(routeOf<FeedRoute>()))
        assertTrue(shouldShowBottomBar(routeOf<ProfileRoute>()))
        assertFalse(shouldShowBottomBar(routeOf<PetRoute>() + "/{petId}"))
    }

    @Test
    fun REP_CA01_elFormularioDeReportarEsPantallaCompletaSinBarraInferior() {
        // El botón central es una acción, no una pestaña: abre el formulario sin barra (igual que Publicar mascota).
        assertFalse(shouldShowBottomBar(routeOf<ReportRoute>()))
    }
}
