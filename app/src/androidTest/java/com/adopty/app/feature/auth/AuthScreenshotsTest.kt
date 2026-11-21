package com.adopty.app.feature.auth

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.platform.app.InstrumentationRegistry
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.HousingType
import com.adopty.app.feature.profile.AccountScreen
import com.adopty.app.feature.profile.AccountUiState
import com.adopty.app.ui.theme.AdoptyTheme
import org.junit.Rule
import org.junit.Test
import java.io.File
import com.adopty.app.core.form.FieldError

/**
 * No verifica nada: dibuja cada estado de las pantallas de acceso y guarda una captura en
 * `/sdcard/Android/data/com.adopty.app/files/capturas-auth/` para aprobar el diseño (spec 00, sin Figma).
 * Se trae con: `adb pull /sdcard/Android/data/com.adopty.app/files/capturas-auth docs/specs/capturas/00-auth`
 */
class AuthScreenshotsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val directory: File by lazy {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        File(context.getExternalFilesDir(null), "capturas-auth").apply { mkdirs() }
    }

    private val step1 = RegisterForm(
        firstName = "Mariana", lastName = "Gómez", email = "mariana@mail.com",
        phone = "987654321", password = "secreta123", confirmPassword = "secreta123",
    )
    private val step2 = step1.copy(
        hoursAwayPerDay = 6, hasChildren = false, hasOtherPets = true,
        housingType = HousingType.APARTMENT, activityLevel = ActivityLevel.MEDIUM,
    )

    private fun capture(name: String, content: @androidx.compose.runtime.Composable () -> Unit) {
        composeRule.setContent { AdoptyTheme { content() } }
        composeRule.waitForIdle()
        val bitmap = composeRule.onRoot().captureToImage().asAndroidBitmap()
        File(directory, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun login(name: String, state: LoginUiState, notice: LoginNotice? = null) = capture(name) {
        LoginScreen(state, notice, onEmailChange = {}, onPasswordChange = {}, onSubmit = {}, onCreateAccount = {})
    }

    private fun register(name: String, state: RegisterUiState) = capture(name) {
        RegisterScreen(state, onFormChange = {}, onContinue = {}, onBack = {}, onSubmit = {}, onLogin = {})
    }

    @Test
    fun login_01_vacio() = login("01-login-vacio", LoginUiState())

    @Test
    fun login_02_listo_con_sesion_expirada() = login(
        "02-login-sesion-expirada",
        LoginUiState(email = "mariana@mail.com", password = "secreta123"),
        LoginNotice.SessionExpired,
    )

    @Test
    fun login_03_cargando() = login(
        "03-login-cargando",
        LoginUiState(email = "mariana@mail.com", password = "secreta123", isLoading = true),
    )

    @Test
    fun login_04_error_credenciales() = login(
        "04-login-error-credenciales",
        LoginUiState(email = "mariana@mail.com", password = "mala", error = LoginError.InvalidCredentials),
    )

    @Test
    fun registro_05_paso1_vacio() = register("05-registro-paso1-vacio", RegisterUiState())

    @Test
    fun registro_06_paso1_con_errores() = register(
        "06-registro-paso1-errores",
        RegisterUiState(form = step1.copy(email = "mariana@", password = "1234", confirmPassword = "12")),
    )

    @Test
    fun registro_07_paso1_valido() = register("07-registro-paso1-valido", RegisterUiState(form = step1))

    @Test
    fun registro_08_paso2_parcial() = register(
        "08-registro-paso2-parcial",
        RegisterUiState(step = 2, form = step1.copy(hoursAwayPerDay = 6, hasChildren = false, housingType = HousingType.APARTMENT)),
    )

    @Test
    fun registro_09_paso2_completo() = register("09-registro-paso2-completo", RegisterUiState(step = 2, form = step2))

    @Test
    fun registro_10_cargando() = register("10-registro-cargando", RegisterUiState(step = 2, form = step2, isLoading = true))

    @Test
    fun registro_11_error_correo_repetido() = register(
        "11-registro-correo-repetido",
        RegisterUiState(form = step1, serverErrors = mapOf(RegisterField.EMAIL to FieldError.EmailTaken)),
    )

    @Test
    fun cuenta_12_cerrar_sesion() = capture("12-perfil-cerrar-sesion") {
        AccountScreen(AccountUiState(email = "mariana@mail.com"), onSignOut = {})
    }
}
