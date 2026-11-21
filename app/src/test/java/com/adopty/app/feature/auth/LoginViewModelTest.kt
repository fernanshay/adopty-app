package com.adopty.app.feature.auth

import app.cash.turbine.test
import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.testutil.FakeAuthRepository
import com.adopty.app.testutil.FakeSessionRepository
import com.adopty.app.testutil.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Spec 00: AUTH_CA01, CA02, CA03 y CA12 del login. */
class LoginViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val auth = FakeAuthRepository()
    private val sessions = FakeSessionRepository()

    private fun viewModel() = LoginViewModel(auth, sessions)

    private fun LoginViewModel.fill(email: String = "mariana@mail.com", password: String = "secreta123") {
        onEmailChange(email)
        onPasswordChange(password)
    }

    @Test
    fun AUTH_CA01_ingresarEstaDeshabilitadoHastaTenerCorreoValidoYContrasena() {
        val viewModel = viewModel()
        assertFalse(viewModel.uiState.value.canSubmit)

        viewModel.onEmailChange("mariana")
        viewModel.onPasswordChange("secreta123")
        assertFalse(viewModel.uiState.value.canSubmit)

        viewModel.onEmailChange("mariana@mail.com")
        assertTrue(viewModel.uiState.value.canSubmit)

        viewModel.onPasswordChange("")
        assertFalse(viewModel.uiState.value.canSubmit)
    }

    @Test
    fun AUTH_CA12_muestraEscritoElUltimoCorreoUsado() {
        sessions.email = "mariana@mail.com"

        assertEquals("mariana@mail.com", viewModel().uiState.value.email)
    }

    @Test
    fun AUTH_CA12_sinCorreoGuardadoElCampoEmpiezaVacio() {
        assertEquals("", viewModel().uiState.value.email)
    }

    @Test
    fun AUTH_CA02_conCredencialesCorrectasNavegaAlFeed() = runTest {
        val viewModel = viewModel()
        viewModel.fill()

        viewModel.events.test {
            viewModel.submit()

            assertEquals(AuthEvent.SignedIn, awaitItem())
        }
        assertEquals(listOf("mariana@mail.com" to "secreta123"), auth.logins)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun AUTH_CA02_elCorreoSeEnviaSinEspaciosAlRededor() {
        val viewModel = viewModel()
        viewModel.fill(email = "  mariana@mail.com ")

        viewModel.submit()

        assertEquals("mariana@mail.com", auth.logins.single().first)
    }

    @Test
    fun AUTH_CA03_con401MuestraCorreoOContrasenaIncorrectosYConservaElCorreo() = runTest {
        auth.loginResult = ApiResult.Failure(ApiError.Http(401, "Credenciales inválidas"))
        val viewModel = viewModel()
        viewModel.fill()

        viewModel.events.test {
            viewModel.submit()

            expectNoEvents()
        }
        assertEquals(LoginError.InvalidCredentials, viewModel.uiState.value.error)
        assertEquals("mariana@mail.com", viewModel.uiState.value.email)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun AUTH_CA03_sinConexionMuestraErrorDeRed() {
        auth.loginResult = ApiResult.Failure(ApiError.Network)
        val viewModel = viewModel()
        viewModel.fill()

        viewModel.submit()

        assertEquals(LoginError.Network, viewModel.uiState.value.error)
    }

    @Test
    fun AUTH_CA03_otroErrorDelServidorMuestraErrorGeneral() {
        auth.loginResult = ApiResult.Failure(ApiError.Http(500, "Error"))
        val viewModel = viewModel()
        viewModel.fill()

        viewModel.submit()

        assertEquals(LoginError.Generic, viewModel.uiState.value.error)
    }

    @Test
    fun alEscribirDeNuevoSeQuitaElError() {
        auth.loginResult = ApiResult.Failure(ApiError.Http(401, null))
        val viewModel = viewModel()
        viewModel.fill()
        viewModel.submit()

        viewModel.onPasswordChange("otra")

        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun mientrasCargaUnSegundoToqueNoEnviaNada() {
        auth.gate = CompletableDeferred()
        val viewModel = viewModel()
        viewModel.fill()

        viewModel.submit()
        assertTrue(viewModel.uiState.value.isLoading)
        assertFalse(viewModel.uiState.value.canSubmit)
        viewModel.submit()

        assertEquals(1, auth.logins.size)
    }

    @Test
    fun noEnviaSiLosDatosNoSonValidos() {
        val viewModel = viewModel()
        viewModel.fill(email = "mariana", password = "")

        viewModel.submit()

        assertTrue(auth.logins.isEmpty())
    }
}
