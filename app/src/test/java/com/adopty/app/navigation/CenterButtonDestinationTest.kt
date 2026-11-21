package com.adopty.app.navigation

import com.adopty.app.domain.model.Role
import org.junit.Assert.assertEquals
import org.junit.Test

/** PUB_CA01 y REP_CA01: a dónde lleva el botón central según el rol (el backend solo deja reportar a USER y ADMIN). */
class CenterButtonDestinationTest {

    @Test
    fun PUB_CA01_unAlbergueVaDirectoAPublicarMascota() {
        assertEquals(PublicationNewRoute, centerButtonRoute(Role.SHELTER))
    }

    @Test
    fun REP_CA01_unAdoptanteOUnAdminVanAReportar() {
        assertEquals(ReportRoute, centerButtonRoute(Role.USER))
        assertEquals(ReportRoute, centerButtonRoute(Role.ADMIN))
    }

    @Test
    fun sinSesionElBotonLlevaAReportar() {
        assertEquals(ReportRoute, centerButtonRoute(null))
    }
}
