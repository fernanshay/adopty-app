package com.adopty.app.feature.auth

import app.cash.turbine.test
import com.adopty.app.core.session.Session
import com.adopty.app.domain.model.Role
import com.adopty.app.feature.profile.AccountViewModel
import com.adopty.app.testutil.FakeSessionRepository
import com.adopty.app.testutil.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** AUTH_CA08 (qué pantalla abre la app) y AUTH_CA07 (cerrar sesión). */
class StartAndAccountViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val sessions = FakeSessionRepository()
    private val session = Session("tok", Role.USER, expiresAtMillis = Long.MAX_VALUE)

    @Test
    fun AUTH_CA08_conSesionVigenteAbreElFeed() {
        sessions.session = session

        assertEquals(StartDestination.FEED, StartViewModel(sessions).destination.value)
    }

    @Test
    fun AUTH_CA08_sinSesionOConSesionVencidaAbreElLogin() {
        // El repositorio real devuelve null cuando la sesión venció (SessionRepositoryTest).
        sessions.session = null

        assertEquals(StartDestination.LOGIN, StartViewModel(sessions).destination.value)
    }

    @Test
    fun AUTH_CA07_cerrarSesionBorraLaSesionYVaAlLogin() = runTest {
        sessions.session = session
        sessions.email = "mariana@mail.com"
        val viewModel = AccountViewModel(sessions)
        assertEquals("mariana@mail.com", viewModel.uiState.value.email)

        viewModel.events.test {
            viewModel.signOut()

            assertEquals(AuthEvent.SignedOut, awaitItem())
        }
        assertEquals(1, sessions.clearCalls)
        assertEquals(null, sessions.session)
        assertEquals("mariana@mail.com", sessions.email)
    }
}
