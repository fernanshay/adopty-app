package com.adopty.app.feature.contact

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.adopty.app.R
import com.adopty.app.ui.theme.AdoptyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Contacto rápido con el albergue (spec 08). Requiere emulador. */
class ContactShelterSheetTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private val selected = mutableListOf<String>()
    private var submitted = 0
    private var cancelled = 0

    private fun show(state: ContactUiState = ContactUiState()) {
        composeRule.setContent {
            AdoptyTheme {
                ContactShelterSheet(
                    petName = "Canela",
                    petPhotoUrl = null,
                    state = state,
                    onTextChange = {},
                    onSuggestionSelected = { selected += it },
                    onSubmit = { submitted++ },
                    onCancel = { cancelled++ },
                )
            }
        }
    }

    @Test
    fun CON_CA02_lasPreguntasRapidasLlevanElNombreDeLaMascota() {
        show()

        composeRule.onNodeWithText(context.getString(R.string.contact_suggestion_available, "Canela")).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.contact_suggestion_visit, "Canela")).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.contact_suggestion_walks, "Canela")).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun CON_CA01_tocarUnaPreguntaLaPasaAlCampoSinEnviarla() {
        show()
        val text = context.getString(R.string.contact_suggestion_visit, "Canela")

        composeRule.onNodeWithText(text).performClick()

        assertEquals(listOf(text), selected)
        assertEquals("no se envía al tocar", 0, submitted)
    }

    @Test
    fun CON_CA04_sinTextoNoSePuedeEnviar() {
        show(ContactUiState(text = ""))

        composeRule.onNodeWithTag(CONTACT_SEND_TAG).assertIsNotEnabled()
    }

    @Test
    fun CON_CA04_conTextoSePuedeEnviar() {
        show(ContactUiState(text = "Hola"))

        composeRule.onNodeWithTag(CONTACT_SEND_TAG).assertIsEnabled().performClick()
        assertEquals(1, submitted)
    }

    @Test
    fun CON_CA05_mientrasSeEnviaNoSePuedeVolverAPulsarNiCancelar() {
        show(ContactUiState(text = "Hola", sending = true))

        composeRule.onNodeWithTag(CONTACT_SEND_TAG).assertIsNotEnabled()
        composeRule.onNodeWithText(context.getString(R.string.contact_cancel)).assertIsNotEnabled()
    }

    @Test
    fun CON_CA05_siFallaMuestraElErrorYSigueDejandoReintentar() {
        show(ContactUiState(text = "Hola", error = true))

        composeRule.onNodeWithText(context.getString(R.string.contact_error)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag(CONTACT_SEND_TAG).assertIsEnabled()
    }

    @Test
    fun CON_CA03_cancelarCierraSinEnviar() {
        show(ContactUiState(text = "Hola"))

        composeRule.onNodeWithText(context.getString(R.string.contact_cancel)).performClick()

        assertEquals(1, cancelled)
        assertEquals(0, submitted)
    }
}
