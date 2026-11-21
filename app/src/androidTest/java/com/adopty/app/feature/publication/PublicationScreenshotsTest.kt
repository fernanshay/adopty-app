package com.adopty.app.feature.publication

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.Gender
import com.adopty.app.domain.model.HousingType
import com.adopty.app.domain.model.Specie
import com.adopty.app.ui.theme.AdoptyTheme
import org.junit.Rule
import org.junit.Test
import java.io.File
import com.adopty.app.core.location.LocationStatus
import com.adopty.app.domain.model.GeoPoint

/**
 * No verifica nada: dibuja cada estado de "Publicar mascota" y guarda una captura en
 * `/sdcard/Android/data/com.adopty.app/files/capturas-publicacion/` para aprobar el diseño (spec 10, sin Figma).
 * Se trae con: `adb pull /sdcard/Android/data/com.adopty.app/files/capturas-publicacion docs/specs/capturas/10-publicacion`
 * (Gradle borra la app al terminar `connectedDebugAndroidTest`: correr con `adb shell am instrument` y traerlas antes.)
 */
class PublicationScreenshotsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val directory: File by lazy {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        File(context.getExternalFilesDir(null), "capturas-publicacion").apply { mkdirs() }
    }

    private val photos = List(3) { Uri.parse("content://preview/$it") }
    private val form = PublicationForm(
        title = "Canela busca hogar", detail = "Rescatada en Miraflores, muy cariñosa con niños.", name = "Canela",
        breed = "Mestiza", age = "2", weight = "12,5", description = "Juguetona, sociable y muy tranquila en casa.",
        specie = Specie.DOG, gender = Gender.FEMALE, idealHousing = HousingType.HOUSE, energyLevel = ActivityLevel.MEDIUM,
        vaccinated = true, goodWithChildren = true,
        location = "Miraflores, Lima", point = GeoPoint(-12.1211, -77.0297),
    )

    private fun capture(name: String, state: CreatePublicationUiState, scrollTo: String? = null) {
        composeRule.setContent {
            AdoptyTheme {
                CreatePublicationScreen(
                    state, onFormChange = {}, onAddPhotos = {}, onRemovePhoto = {}, onMakePrimary = {}, onSubmit = {}, onBack = {},
                )
            }
        }
        scrollTo?.let { composeRule.onNodeWithText(it).performScrollTo() }
        composeRule.waitForIdle()
        val bitmap = composeRule.onRoot().captureToImage().asAndroidBitmap()
        File(directory, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun p01_vacio() = capture("01-vacio", CreatePublicationUiState())

    @Test
    fun p02_listo_arriba() = capture("02-listo-arriba", CreatePublicationUiState(form, photos))

    @Test
    fun p03_listo_abajo() = capture("03-listo-abajo", CreatePublicationUiState(form, photos), scrollTo = "Nivel de energía")

    @Test
    fun p04_con_errores() = capture(
        "04-con-errores",
        CreatePublicationUiState(form.copy(age = "60", weight = "-2", title = "a".repeat(151)), photos.take(1)),
        scrollTo = "Peso (kg)",
    )

    @Test
    fun p05_preparando_fotos() =
        capture("05-preparando-fotos", CreatePublicationUiState(form, photos, phase = PublishPhase.CompressingPhotos))

    @Test
    fun p06_publicando() =
        capture("06-publicando", CreatePublicationUiState(form, photos, phase = PublishPhase.Publishing))

    @Test
    fun p07_error_de_conexion() =
        capture("07-error-de-conexion", CreatePublicationUiState(form, photos, error = PublishError.Network))

    @Test
    fun p08_con_borrador() = capture("08-con-borrador", CreatePublicationUiState(draftOffer = form))

    @Test
    fun p09_ubicacion_obtenida() = capture(
        "09-ubicacion-obtenida", CreatePublicationUiState(form, photos, locationStatus = LocationStatus.Obtained),
        scrollTo = "Usar mi ubicación actual",
    )

    @Test
    fun p10_ubicacion_sin_permiso() = capture(
        "10-ubicacion-sin-permiso",
        CreatePublicationUiState(form.copy(point = null), photos, locationStatus = LocationStatus.PermissionDenied),
        scrollTo = "Usar mi ubicación actual",
    )
}
