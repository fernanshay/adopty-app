package com.adopty.app.navigation

import kotlinx.serialization.serializer
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Las pantallas de acceso (inicio, login, registro) no son pestañas ni muestran la barra inferior. */
class AuthRoutesTest {

    private inline fun <reified T> routeOf(): String = serializer<T>().descriptor.serialName

    @Test
    fun inicioLoginYRegistroSonRutasDeAcceso() {
        assertTrue(isAuthRoute(routeOf<StartRoute>()))
        assertTrue(isAuthRoute(routeOf<RegisterRoute>()))
        // Navigation Compose agrega los argumentos a la ruta del login.
        assertTrue(isAuthRoute(routeOf<LoginRoute>() + "?sessionExpired={sessionExpired}&accountCreated={accountCreated}"))
    }

    @Test
    fun lasDemasRutasNoSonDeAcceso() {
        assertFalse(isAuthRoute(routeOf<FeedRoute>()))
        assertFalse(isAuthRoute(routeOf<ProfileRoute>()))
        assertFalse(isAuthRoute(routeOf<PetRoute>() + "/{petId}"))
        assertFalse(isAuthRoute(null))
    }

    @Test
    fun NAV_CA01_laBarraInferiorNoApareceEnLasPantallasDeAcceso() {
        assertFalse(shouldShowBottomBar(routeOf<StartRoute>()))
        assertFalse(shouldShowBottomBar(routeOf<LoginRoute>() + "?sessionExpired={sessionExpired}"))
        assertFalse(shouldShowBottomBar(routeOf<RegisterRoute>()))
    }
}
