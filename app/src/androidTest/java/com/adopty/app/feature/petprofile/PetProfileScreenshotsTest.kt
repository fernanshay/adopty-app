package com.adopty.app.feature.petprofile

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.adopty.app.R
import com.adopty.app.data.repository.FakeData
import com.adopty.app.ui.theme.AdoptyTheme
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * No verifica nada: dibuja la tarjeta de compatibilidad (spec 02) en cada estado y guarda una captura en
 * `/sdcard/Android/data/com.adopty.app/files/capturas-perfil/` para aprobar el diseño nuevo, que ya no tiene el desglose por puntos.
 * Se trae con: `adb pull /sdcard/Android/data/com.adopty.app/files/capturas-perfil docs/specs/capturas/02-perfil`
 */
class PetProfileScreenshotsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val directory: File by lazy {
        File(context.getExternalFilesDir(null), "capturas-perfil").apply { mkdirs() }
    }
    private val canela = FakeData.pets.first { it.id == FakeData.CANELA_ID }
    private val compatibility = FakeData.compatibility.getValue(FakeData.CANELA_ID)

    private fun capture(name: String, content: CompatibilityContent, scrollToCompatibility: Boolean = true) {
        composeRule.setContent {
            AdoptyTheme {
                PetProfileScreen(
                    state = PetProfileUiState(pet = PetContent.Success(canela), compatibility = content),
                    onBack = {}, onFavoriteClick = {}, onRetry = {}, onOpenAdoptionTest = {}, onOpenPet = {},
                )
            }
        }
        if (scrollToCompatibility) {
            val anchor = when (content) {
                is CompatibilityContent.Hidden -> R.string.pet_gender_female
                is CompatibilityContent.Error -> R.string.compat_error
                else -> R.string.compat_disclaimer
            }
            composeRule.onNodeWithText(context.getString(anchor)).performScrollTo()
        }
        composeRule.waitForIdle()
        val bitmap = composeRule.onRoot().captureToImage().asAndroidBitmap()
        File(directory, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun c01_con_compatibilidad() = capture("01-con-compatibilidad", CompatibilityContent.Success(compatibility))

    @Test
    fun c02_motivo_largo() = capture(
        "02-motivo-largo",
        CompatibilityContent.Success(
            compatibility.copy(
                reason = "Vives en departamento con paseos diarios cubiertos y Canela es tranquila, sociable y buena con niños. " +
                    "Además coincide con las cuatro horas que pasas fuera de casa y se lleva bien con tu otra mascota.",
            ),
        ),
    )

    @Test
    fun c03_error() = capture("03-error", CompatibilityContent.Error)

    @Test
    fun c04_oculta_para_albergue() = capture("04-oculta-para-albergue", CompatibilityContent.Hidden)
}
