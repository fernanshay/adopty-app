package com.adopty.app.feature.auth

import app.cash.turbine.test
import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.HousingType
import com.adopty.app.domain.model.NewAccount
import com.adopty.app.domain.model.RegisterOutcome
import com.adopty.app.testutil.FakeAuthRepository
import com.adopty.app.testutil.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import com.adopty.app.core.form.FieldError

/** Spec 00: registro en 2 pasos (AUTH_CA04, CA09, CA10 y CA13). */
class RegisterViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val auth = FakeAuthRepository()
    private val viewModel = RegisterViewModel(auth)
    private val state get() = viewModel.uiState.value

    private fun fillStep1() = viewModel.onFormChange {
        it.copy(
            firstName = " Mariana ", lastName = "Gómez", email = " mariana@mail.com ", phone = "",
            password = "secreta123", confirmPassword = "secreta123",
        )
    }

    private fun fillStep2() = viewModel.onFormChange {
        it.copy(
            hoursAwayPerDay = 4, hasChildren = true, hasOtherPets = false,
            housingType = HousingType.HOUSE, activityLevel = ActivityLevel.LOW,
        )
    }

    private fun goToStep2() {
        fillStep1()
        viewModel.onContinue()
    }

    // --- Paso 1 ---

    @Test
    fun AUTH_CA04_empiezaEnElPaso1ConContinuarDeshabilitado() {
        assertEquals(1, state.step)
        assertFalse(state.canContinue)
    }

    @Test
    fun AUTH_CA04_continuarSeHabilitaConElPaso1Valido() {
        fillStep1()

        assertTrue(state.canContinue)
    }

    @Test
    fun AUTH_CA04_noPasaAlPaso2SiElPaso1EsInvalido() {
        viewModel.onFormChange { it.copy(firstName = "Mariana") }

        viewModel.onContinue()

        assertEquals(1, state.step)
    }

    @Test
    fun AUTH_CA04_muestraLosErroresMientrasEscribeSinMostrarObligatorioEnCamposVacios() {
        assertTrue(state.fieldErrors.isEmpty())

        viewModel.onFormChange { it.copy(password = "1234567", confirmPassword = "otra") }

        assertEquals(FieldError.PasswordLength, state.fieldErrors[RegisterField.PASSWORD])
        assertEquals(FieldError.PasswordMismatch, state.fieldErrors[RegisterField.CONFIRM_PASSWORD])
        assertNull(state.fieldErrors[RegisterField.FIRST_NAME])
    }

    @Test
    fun AUTH_CA09_atrasVuelveAlPaso1SinPerderLosDatos() {
        goToStep2()
        fillStep2()

        viewModel.onBack()

        assertEquals(1, state.step)
        assertEquals(" Mariana ", state.form.firstName)
        assertEquals(HousingType.HOUSE, state.form.housingType)
    }

    // --- Paso 2 ---

    @Test
    fun AUTH_CA09_crearCuentaSeHabilitaSoloConLosCincoDatos() {
        goToStep2()
        assertEquals(2, state.step)
        assertFalse(state.canSubmit)

        fillStep2()
        assertTrue(state.canSubmit)

        viewModel.onFormChange { it.copy(activityLevel = null) }
        assertFalse(state.canSubmit)
    }

    @Test
    fun AUTH_CA09_alCrearLaCuentaEnviaLosDatosLimpiosYNavegaAlFeed() = runTest {
        goToStep2()
        fillStep2()

        viewModel.events.test {
            viewModel.submit()

            assertEquals(AuthEvent.SignedIn, awaitItem())
        }
        assertEquals(
            NewAccount(
                firstName = "Mariana", lastName = "Gómez", email = "mariana@mail.com", phone = null,
                password = "secreta123", hoursAwayPerDay = 4, hasChildren = true, hasOtherPets = false,
                housingType = HousingType.HOUSE, activityLevel = ActivityLevel.LOW,
            ),
            auth.registrations.single(),
        )
    }

    @Test
    fun AUTH_CA09_elTelefonoSeEnviaSinEspacios() {
        goToStep2()
        viewModel.onFormChange { it.copy(phone = "+51987654321") }
        fillStep2()

        viewModel.submit()

        assertEquals("+51987654321", auth.registrations.single().phone)
    }

    @Test
    fun AUTH_CA09_mientrasCargaUnSegundoToqueNoEnviaNada() {
        auth.gate = CompletableDeferred()
        goToStep2()
        fillStep2()

        viewModel.submit()
        assertTrue(state.isLoading)
        viewModel.submit()

        assertEquals(1, auth.registrations.size)
    }

    @Test
    fun AUTH_CA09_noEnviaSiFaltanDatosDelPaso2() {
        goToStep2()

        viewModel.submit()

        assertTrue(auth.registrations.isEmpty())
    }

    // --- Errores del backend ---

    @Test
    fun AUTH_CA10_correoRepetidoVuelveAlPaso1ConErrorEnCorreo() {
        auth.registerResult = ApiResult.Failure(ApiError.Http(409, "El correo ya está registrado"))
        goToStep2()
        fillStep2()

        viewModel.submit()

        assertEquals(1, state.step)
        assertEquals(FieldError.EmailTaken, state.fieldErrors[RegisterField.EMAIL])
        assertFalse(state.isLoading)
        assertEquals(HousingType.HOUSE, state.form.housingType)
    }

    @Test
    fun AUTH_CA10_laValidacionDelBackendSeMuestraEnSuCampoYVuelveAlPaso1() {
        auth.registerResult = ApiResult.Failure(
            ApiError.Http(400, "Error de validación", mapOf("lastName" to "Apellido inválido")),
        )
        goToStep2()
        fillStep2()

        viewModel.submit()

        assertEquals(1, state.step)
        assertEquals(FieldError.Server("Apellido inválido"), state.fieldErrors[RegisterField.LAST_NAME])
    }

    @Test
    fun AUTH_CA10_unaValidacionDelPaso2SeQuedaEnElPaso2ConErrorGeneral() {
        auth.registerResult = ApiResult.Failure(
            ApiError.Http(400, "Error de validación", mapOf("hoursAwayPerDay" to "Máximo 24")),
        )
        goToStep2()
        fillStep2()

        viewModel.submit()

        assertEquals(2, state.step)
        assertEquals(RegisterError.Generic, state.error)
    }

    @Test
    fun AUTH_CA10_alEditarElCampoConErrorDelBackendSeQuitaEseError() {
        auth.registerResult = ApiResult.Failure(ApiError.Http(409, "El correo ya está registrado"))
        goToStep2()
        fillStep2()
        viewModel.submit()

        viewModel.onFormChange { it.copy(email = "otro@mail.com") }

        assertNull(state.fieldErrors[RegisterField.EMAIL])
    }

    @Test
    fun sinConexionMuestraErrorDeRedYConservaLosDatos() {
        auth.registerResult = ApiResult.Failure(ApiError.Network)
        goToStep2()
        fillStep2()

        viewModel.submit()

        assertEquals(RegisterError.Network, state.error)
        assertEquals(2, state.step)
        assertFalse(state.isLoading)
    }

    @Test
    fun otroErrorDelServidorMuestraErrorGeneral() {
        auth.registerResult = ApiResult.Failure(ApiError.Http(500, null))
        goToStep2()
        fillStep2()

        viewModel.submit()

        assertEquals(RegisterError.Generic, state.error)
    }

    @Test
    fun AUTH_CA13_siLaCuentaSeCreaPeroNoSeInicioSesionAvisaYVaAlLogin() = runTest {
        auth.registerResult = ApiResult.Success(RegisterOutcome.CREATED_BUT_NOT_SIGNED_IN)
        goToStep2()
        fillStep2()

        viewModel.events.test {
            viewModel.submit()

            assertEquals(AuthEvent.AccountCreated, awaitItem())
        }
    }
}
