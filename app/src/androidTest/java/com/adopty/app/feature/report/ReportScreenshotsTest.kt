package com.adopty.app.feature.report

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.platform.app.InstrumentationRegistry
import com.adopty.app.domain.model.ReportType
import com.adopty.app.ui.theme.AdoptyTheme
import org.junit.Rule
import org.junit.Test
import java.io.File
import com.adopty.app.core.location.LocationStatus
import com.adopty.app.domain.model.GeoPoint

/**
 * No verifica nada: dibuja cada estado de "Reportar animal" y guarda una captura en
 * `/sdcard/Android/data/com.adopty.app/files/capturas-reporte/` para aprobar el diseño (spec 06, sin Figma).
 * Se trae con: `adb pull /sdcard/Android/data/com.adopty.app/files/capturas-reporte docs/specs/capturas/06-reporte`
 * (Gradle borra la app al terminar `connectedDebugAndroidTest`: correr con `adb shell am instrument` y traerlas antes.)
 */
class ReportScreenshotsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val directory: File by lazy {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        File(context.getExternalFilesDir(null), "capturas-reporte").apply { mkdirs() }
    }

    private val photos = List(3) { Uri.parse("content://preview/$it") }
    private val form = ReportForm(
        type = ReportType.LOST, title = "Perro perdido en Miraflores",
        description = "Labrador dorado con collar rojo, responde al nombre de Rocky.", location = "Parque Kennedy, Miraflores",
        point = GeoPoint(-12.1211, -77.0297),
    )

    private fun capture(name: String, state: CreateReportUiState) {
        composeRule.setContent {
            AdoptyTheme {
                CreateReportScreen(
                    state, onFormChange = {}, onAddPhotos = {}, onRemovePhoto = {}, onSubmit = {}, onRetryPhotos = {},
                    onDismissPending = {}, onBack = {},
                )
            }
        }
        composeRule.waitForIdle()
        val bitmap = composeRule.onRoot().captureToImage().asAndroidBitmap()
        File(directory, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun r01_vacio() = capture("01-vacio", CreateReportUiState())

    @Test
    fun r02_listo() = capture("02-listo", CreateReportUiState(form, photos))

    @Test
    fun r03_con_errores() = capture(
        "03-con-errores",
        CreateReportUiState(form.copy(title = "a".repeat(151), location = "a".repeat(201)), photos.take(1)),
    )

    @Test
    fun r04_subiendo_foto() =
        capture("04-subiendo-foto", CreateReportUiState(form, photos, phase = ReportPhase.UploadingPhotos(current = 2, total = 3)))

    @Test
    fun r05_fotos_pendientes() =
        capture("05-fotos-pendientes", CreateReportUiState(form, photos, phase = ReportPhase.PhotosPending(failed = 2)))

    @Test
    fun r06_error_de_conexion() =
        capture("06-error-de-conexion", CreateReportUiState(form, photos, error = ReportError.Network))

    @Test
    fun r07_con_borrador() = capture("07-con-borrador", CreateReportUiState(draftOffer = form))

    @Test
    fun r08_ubicacion_obteniendo() =
        capture("08-ubicacion-obteniendo", CreateReportUiState(form.copy(point = null), photos, locationStatus = LocationStatus.Locating))

    @Test
    fun r09_ubicacion_sin_permiso() =
        capture("09-ubicacion-sin-permiso", CreateReportUiState(form.copy(point = null), photos, locationStatus = LocationStatus.PermissionDenied))

    @Test
    fun r10_ubicacion_obtenida() =
        capture("10-ubicacion-obtenida", CreateReportUiState(form, photos, locationStatus = LocationStatus.Obtained))
}
