package com.adopty.app.feature.auth

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.adopty.app.R
import com.adopty.app.domain.model.HousingType
import com.adopty.app.ui.theme.AdoptyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import com.adopty.app.core.form.FieldError

/** Login y registro (spec 00) en Compose: botones, avisos y errores visibles. */
class AuthScreensTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private fun text(id: Int) = context.getString(id)

    private var submits = 0
    private var createAccountClicks = 0

    private fun showLogin(state: LoginUiState, notice: LoginNotice? = null) {
        composeRule.setContent {
            AdoptyTheme {
                LoginScreen(
                    state = state,
                    notice = notice,
                    onEmailChange = {},
                    onPasswordChange = {},
                    onSubmit = { submits++ },
                    onCreateAccount = { createAccountClicks++ },
                )
            }
        }
    }

    private fun showRegister(state: RegisterUiState, onContinue: () -> Unit = {}) {
        composeRule.setContent {
            AdoptyTheme {
                RegisterScreen(
                    state = state,
                    onFormChange = {},
                    onContinue = onContinue,
                    onBack = {},
                    onSubmit = { submits++ },
                    onLogin = {},
                )
            }
        }
    }

    private val step1 = RegisterForm(
        firstName = "Mariana", lastName = "Gómez", email = "mariana@mail.com",
        password = "secreta123", confirmPassword = "secreta123",
    )

    @Test
    fun AUTH_CA01_ingresarEstaDeshabilitadoConLosCamposVacios() {
        showLogin(LoginUiState())

        composeRule.onNodeWithText(text(R.string.auth_login_button)).assertIsNotEnabled()
    }

    @Test
    fun AUTH_CA01_ingresarSeHabilitaYEnviaConDatosValidos() {
        showLogin(LoginUiState(email = "mariana@mail.com", password = "secreta123"))

        composeRule.onNodeWithText(text(R.string.auth_login_button)).assertIsEnabled().performClick()

        assertEquals(1, submits)
    }

    @Test
    fun AUTH_CA03_muestraCorreoOContrasenaIncorrectos() {
        showLogin(LoginUiState(email = "mariana@mail.com", password = "mala", error = LoginError.InvalidCredentials))

        composeRule.onNodeWithText(text(R.string.auth_error_invalid_credentials)).assertIsDisplayed()
    }

    @Test
    fun AUTH_CA06_muestraElAvisoDeSesionExpirada() {
        showLogin(LoginUiState(), LoginNotice.SessionExpired)

        composeRule.onNodeWithText(text(R.string.auth_notice_session_expired)).assertIsDisplayed()
    }

    @Test
    fun AUTH_CA13_muestraElAvisoDeCuentaCreada() {
        showLogin(LoginUiState(), LoginNotice.AccountCreated)

        composeRule.onNodeWithText(text(R.string.auth_notice_account_created)).assertIsDisplayed()
    }

    @Test
    fun loginTieneEnlaceParaCrearCuenta() {
        showLogin(LoginUiState())

        composeRule.onNodeWithText(text(R.string.auth_create_account_link)).performClick()

        assertEquals(1, createAccountClicks)
    }

    @Test
    fun AUTH_CA04_registroPaso1DeshabilitaContinuarYMuestraErrores() {
        showRegister(RegisterUiState(form = step1.copy(email = "mariana@", password = "1234", confirmPassword = "12")))

        composeRule.onNodeWithText(text(R.string.register_continue)).assertIsNotEnabled()
        composeRule.onNodeWithText(text(R.string.field_error_invalid_email)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.field_error_password_length)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.field_error_password_mismatch)).assertIsDisplayed()
    }

    @Test
    fun AUTH_CA04_registroPaso1ValidoHabilitaContinuar() {
        var continued = 0
        showRegister(RegisterUiState(form = step1), onContinue = { continued++ })

        composeRule.onNodeWithText(text(R.string.register_continue)).assertIsEnabled().performClick()

        assertEquals(1, continued)
    }

    @Test
    fun AUTH_CA09_registroPaso2MuestraLasPreguntasYElBotonDeCrearCuenta() {
        showRegister(RegisterUiState(step = 2, form = step1.copy(housingType = HousingType.APARTMENT)))

        composeRule.onNodeWithText(text(R.string.register_step2_title)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.register_has_children)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.register_back)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.register_submit)).assertIsNotEnabled()
    }

    @Test
    fun AUTH_CA10_registroMuestraElErrorDeCorreoRepetido() {
        showRegister(RegisterUiState(form = step1, serverErrors = mapOf(RegisterField.EMAIL to FieldError.EmailTaken)))

        composeRule.onNodeWithText(text(R.string.field_error_email_taken)).assertIsDisplayed()
    }
}
