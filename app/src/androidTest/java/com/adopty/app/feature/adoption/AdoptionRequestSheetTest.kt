package com.adopty.app.feature.adoption

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.adopty.app.R
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.HousingType
import com.adopty.app.domain.model.UserProfile
import com.adopty.app.ui.theme.AdoptyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Solicitud de adopción (spec 07). Requiere emulador. */
class AdoptionRequestSheetTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val ana = UserProfile(
        fullName = "Ana Torres", phone = "987654321", housingType = HousingType.APARTMENT, hoursAwayPerDay = 4,
        hasChildren = false, hasOtherPets = true, activityLevel = ActivityLevel.MEDIUM,
    )

    private var submitted = 0
    private var cancelled = 0
    private var retried = 0

    private fun show(state: AdoptionRequestUiState) {
        composeRule.setContent {
            AdoptyTheme {
                AdoptionRequestSheet(
                    petName = "Canela",
                    petPhotoUrl = null,
                    state = state,
                    onRetryProfile = { retried++ },
                    onSubmit = { submitted++ },
                    onCancel = { cancelled++ },
                )
            }
        }
    }

    @Test
    fun ADP_CA01_muestraElResumenYElContactoDelUsuario() {
        show(AdoptionRequestUiState(profile = ProfileContent.Success(ana)))

        composeRule.onNodeWithText("Ana Torres", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("987654321", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.housing_apartment)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.adoption_hours_value, 4)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.activity_medium)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.adoption_share_note)).assertIsDisplayed()
    }

    @Test
    fun ADP_CA01_sinTelefonoLoDiceEnVezDeDejarUnHueco() {
        show(AdoptionRequestUiState(profile = ProfileContent.Success(ana.copy(phone = null))))

        composeRule.onNodeWithText(context.getString(R.string.adoption_phone_missing), substring = true).assertIsDisplayed()
    }

    @Test
    fun ADP_CA02_siElPerfilFallaOfreceReintentarYSigueDejandoEnviar() {
        show(AdoptionRequestUiState(profile = ProfileContent.Error))

        composeRule.onNodeWithText(context.getString(R.string.adoption_profile_error)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.state_retry)).performClick()
        assertEquals(1, retried)
        composeRule.onNodeWithTag(ADOPTION_SEND_TAG).assertIsEnabled().performClick()
        assertEquals(1, submitted)
    }

    @Test
    fun ADP_CA04_mientrasSeEnviaNoSePuedeVolverAPulsar() {
        show(AdoptionRequestUiState(profile = ProfileContent.Success(ana), sending = true))

        composeRule.onNodeWithTag(ADOPTION_SEND_TAG).assertIsNotEnabled()
        composeRule.onNodeWithText(context.getString(R.string.adoption_cancel)).assertIsNotEnabled()
    }

    private fun assertErrorShown(error: AdoptionError, message: Int) {
        show(AdoptionRequestUiState(profile = ProfileContent.Success(ana), error = error))
        composeRule.onNodeWithText(context.getString(message)).assertIsDisplayed()
        composeRule.onNodeWithTag(ADOPTION_SEND_TAG).assertIsEnabled() // el modal sigue abierto y se puede reintentar
    }

    @Test
    fun ADP_CA06_sinPublicacionActivaDiceQueYaNoEstaDisponible() =
        assertErrorShown(AdoptionError.PET_UNAVAILABLE, R.string.adoption_error_unavailable)

    @Test
    fun ADP_CA06_unaCuentaQueNoEsDeUsuarioNoPuedeSolicitar() =
        assertErrorShown(AdoptionError.NOT_ALLOWED, R.string.adoption_error_not_allowed)

    @Test
    fun ADP_CA06_sinConexionPideRevisarLaConexion() =
        assertErrorShown(AdoptionError.FAILED, R.string.adoption_error_failed)

    @Test
    fun ADP_CA03_cancelarCierraSinEnviar() {
        show(AdoptionRequestUiState(profile = ProfileContent.Success(ana)))

        composeRule.onNodeWithText(context.getString(R.string.adoption_cancel)).performClick()

        assertEquals(1, cancelled)
        assertEquals(0, submitted)
    }
}
