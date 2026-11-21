package com.adopty.app.feature.adoption

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.platform.app.InstrumentationRegistry
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.HousingType
import com.adopty.app.domain.model.UserProfile
import com.adopty.app.ui.theme.AdoptyTheme
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * No verifica nada: dibuja el modal de solicitud (spec 07) en cada estado y guarda una captura en
 * `/sdcard/Android/data/com.adopty.app/files/capturas-solicitud/` para aprobar el diseño.
 * Se trae con: `adb pull /sdcard/Android/data/com.adopty.app/files/capturas-solicitud docs/specs/capturas/07-solicitud`
 */
class AdoptionScreenshotsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val directory: File by lazy { File(context.getExternalFilesDir(null), "capturas-solicitud").apply { mkdirs() } }
    private val ana = UserProfile(
        fullName = "Ana Torres", phone = "987654321", housingType = HousingType.APARTMENT, hoursAwayPerDay = 4,
        hasChildren = false, hasOtherPets = true, activityLevel = ActivityLevel.MEDIUM,
    )

    private fun capture(name: String, state: AdoptionRequestUiState) {
        composeRule.setContent {
            AdoptyTheme {
                Column(Modifier.background(MaterialTheme.colorScheme.surface), verticalArrangement = Arrangement.Bottom) {
                    AdoptionRequestSheet("Canela", null, state, onRetryProfile = {}, onSubmit = {}, onCancel = {})
                }
            }
        }
        composeRule.waitForIdle()
        val bitmap = composeRule.onRoot().captureToImage().asAndroidBitmap()
        File(directory, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun s01_con_datos() = capture("01-con-datos", AdoptionRequestUiState(profile = ProfileContent.Success(ana)))

    @Test
    fun s02_cargando_datos() = capture("02-cargando-datos", AdoptionRequestUiState(profile = ProfileContent.Loading))

    @Test
    fun s03_datos_no_cargaron() = capture("03-datos-no-cargaron", AdoptionRequestUiState(profile = ProfileContent.Error))

    @Test
    fun s04_enviando() = capture("04-enviando", AdoptionRequestUiState(profile = ProfileContent.Success(ana), sending = true))

    @Test
    fun s05_mascota_no_disponible() =
        capture("05-mascota-no-disponible", AdoptionRequestUiState(profile = ProfileContent.Success(ana), error = AdoptionError.PET_UNAVAILABLE))

    @Test
    fun s06_sin_conexion() =
        capture("06-sin-conexion", AdoptionRequestUiState(profile = ProfileContent.Success(ana.copy(phone = null, housingType = null)), error = AdoptionError.FAILED))
}
