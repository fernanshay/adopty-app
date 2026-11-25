package com.adopty.app.feature.auth

import androidx.compose.ui.test.junit4.createComposeRule
import com.adopty.app.core.network.ApiResult
import com.adopty.app.data.repository.AuthRepository
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.HousingType
import com.adopty.app.domain.model.NewAccount
import com.adopty.app.domain.model.RegisterOutcome
import com.adopty.app.ui.theme.AdoptyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * AUTH_CA14 a nivel de pantalla: el registro pide la navegación correcta. Que `AdoptyNavHost` lleve de ahí al Feed
 * se comprueba a mano (probar el grafo entero necesitaría las dependencias de pruebas de Hilt).
 */
class RegisterNavigationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var signedIn = 0
    private var accountCreated = 0

    private fun registerWith(outcome: RegisterOutcome) {
        val repository = object : AuthRepository {
            override suspend fun login(email: String, password: String): ApiResult<Unit> = ApiResult.Success(Unit)
            override suspend fun register(account: NewAccount): ApiResult<RegisterOutcome> = ApiResult.Success(outcome)
        }
        val viewModel = RegisterViewModel(repository)
        viewModel.onFormChange {
            RegisterForm(
                firstName = "Ana", lastName = "Torres", email = "ana@mail.com",
                password = "secreta123", confirmPassword = "secreta123", hoursAwayPerDay = 4,
                hasChildren = false, hasOtherPets = false,
                housingType = HousingType.HOUSE, activityLevel = ActivityLevel.LOW,
            )
        }
        viewModel.onContinue()
        composeRule.setContent {
            AdoptyTheme {
                RegisterScreen(
                    onSignedIn = { signedIn++ },
                    onAccountCreated = { accountCreated++ },
                    onLogin = {},
                    viewModel = viewModel,
                )
            }
        }
        composeRule.runOnIdle { viewModel.submit() }
        composeRule.waitForIdle()
    }

    @Test
    fun AUTH_CA14_conSesionIniciadaPideIrALaPantallaPrincipal() {
        registerWith(RegisterOutcome.SIGNED_IN)

        assertEquals(1, signedIn)
        assertEquals(0, accountCreated)
    }

    @Test
    fun AUTH_CA13_siElLoginAutomaticoFallaPideIrAlLogin() {
        registerWith(RegisterOutcome.CREATED_BUT_NOT_SIGNED_IN)

        assertEquals(0, signedIn)
        assertEquals(1, accountCreated)
    }
}
