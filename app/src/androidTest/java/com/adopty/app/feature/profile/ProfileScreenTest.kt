package com.adopty.app.feature.profile

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.adopty.app.R
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.HousingType
import com.adopty.app.domain.model.UserProfile
import com.adopty.app.ui.theme.AdoptyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Pestaña Perfil (spec 05, HU-03) en Compose. */
class ProfileScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private fun text(id: Int) = context.getString(id)

    private var edits = 0
    private var saves = 0
    private var signOuts = 0

    private val profile = UserProfile(
        fullName = "Ana Torres", phone = "987654321", housingType = HousingType.APARTMENT, hoursAwayPerDay = 4,
        hasChildren = false, hasOtherPets = true, activityLevel = ActivityLevel.MEDIUM,
        firstName = "Ana", lastName = "Torres", email = "ana@mail.com",
    )

    private fun show(state: ProfileUiState) = composeRule.setContent {
        AdoptyTheme {
            ProfileScreen(
                state = state,
                onRetry = {},
                onEdit = { edits++ },
                onCancel = {},
                onFormChange = {},
                onSave = { saves++ },
                onSignOut = { signOuts++ },
            )
        }
    }

    @Test
    fun PROF_CA07_muestraLosDatosYPermiteEditarYCerrarSesion() {
        show(ProfileUiState(load = ProfileLoad.Success(profile)))

        composeRule.onNodeWithText("Ana Torres").assertIsDisplayed()
        composeRule.onNodeWithText("ana@mail.com").assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.profile_edit)).performScrollTo().performClick()
        composeRule.onNodeWithText(text(R.string.account_sign_out)).performScrollTo().performClick()

        assertEquals(1, edits)
        assertEquals(1, signOuts)
    }

    @Test
    fun PROF_CA07_conErrorSePuedeCerrarSesion() {
        show(ProfileUiState(load = ProfileLoad.Error))

        composeRule.onNodeWithText(text(R.string.state_retry)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.account_sign_out)).performClick()

        assertEquals(1, signOuts)
    }

    @Test
    fun PROF_CA05_alEditarSeGuardaConElBoton() {
        show(ProfileUiState(load = ProfileLoad.Success(profile), form = ProfileFormValidator.formOf(profile)))

        composeRule.onNodeWithText(text(R.string.profile_save)).performScrollTo().performClick()

        assertEquals(1, saves)
    }

    @Test
    fun PROF_CA08_conDatosInvalidosGuardarEstaDeshabilitado() {
        val form = ProfileFormValidator.formOf(profile).copy(firstName = "")
        show(ProfileUiState(load = ProfileLoad.Success(profile), form = form))

        composeRule.onNodeWithText(text(R.string.profile_save)).performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun PROF_CA11_sinEstiloDeVidaNoSeDibujaLaTarjeta() {
        show(ProfileUiState(load = ProfileLoad.Success(profile), showLifestyle = false))

        composeRule.onNodeWithText(text(R.string.profile_lifestyle_title)).assertDoesNotExist()
    }
}
