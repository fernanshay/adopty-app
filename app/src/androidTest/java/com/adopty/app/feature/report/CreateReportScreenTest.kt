package com.adopty.app.feature.report

import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.adopty.app.R
import com.adopty.app.domain.model.ReportType
import com.adopty.app.ui.theme.AdoptyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import com.adopty.app.core.location.LocationStatus
import com.adopty.app.domain.model.GeoPoint

/** Pantalla "Reportar animal" (spec 06) en Compose: tipo, fotos, fases de envío, errores y fotos pendientes. */
class CreateReportScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private fun text(id: Int) = context.getString(id)

    private val photos = listOf(Uri.parse("content://preview/1"), Uri.parse("content://preview/2"))
    private val form = ReportForm(
        type = ReportType.LOST, title = "Perro perdido en Miraflores",
        description = "Labrador dorado con collar rojo", location = "Parque Kennedy",
        point = GeoPoint(-12.1211, -77.0297),
    )

    private var submits = 0
    private var addClicks = 0
    private var retries = 0
    private var dismissals = 0
    private var restores = 0
    private var discards = 0
    private var locationClicks = 0
    private val removed = mutableListOf<Uri>()
    private val transforms = mutableListOf<(ReportForm) -> ReportForm>()

    private fun show(state: CreateReportUiState) {
        composeRule.setContent {
            AdoptyTheme {
                CreateReportScreen(
                    state = state,
                    onFormChange = { transforms += it },
                    onAddPhotos = { addClicks++ },
                    onRemovePhoto = { removed += it },
                    onSubmit = { submits++ },
                    onRetryPhotos = { retries++ },
                    onDismissPending = { dismissals++ },
                    onBack = {},
                    onRestoreDraft = { restores++ },
                    onDiscardDraft = { discards++ },
                    onUseLocation = { locationClicks++ },
                )
            }
        }
    }

    @Test
    fun REP_CA02_publicarEstaDeshabilitadoConElFormularioVacio() {
        show(CreateReportUiState())

        composeRule.onNodeWithText(text(R.string.report_submit)).assertIsNotEnabled()
    }

    @Test
    fun REP_CA02_publicarSeHabilitaYEnviaConTodoValido() {
        show(CreateReportUiState(form, photos))

        composeRule.onNodeWithText(text(R.string.report_submit)).assertIsEnabled().performClick()

        assertEquals(1, submits)
    }

    @Test
    fun REP_CA02_elTipoNoTieneValorPorDefectoYSeEligeConLosChips() {
        show(CreateReportUiState(form.copy(type = null), photos))
        composeRule.onNodeWithText(text(R.string.report_submit)).assertIsNotEnabled()

        composeRule.onNodeWithText(text(R.string.report_type_found)).performClick()

        assertEquals(ReportType.FOUND, transforms.single()(ReportForm()).type)
    }

    @Test
    fun REP_CA02_muestraMaximoDeCaracteresEnLosCamposLargos() {
        show(CreateReportUiState(form.copy(title = "a".repeat(151), location = "a".repeat(201)), photos))

        composeRule.onNodeWithText(context.getString(R.string.field_error_too_long, 150)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.field_error_too_long, 200)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.report_submit)).assertIsNotEnabled()
    }

    @Test
    fun REP_CA03_losReportesNoTienenFotoPrincipal() {
        show(CreateReportUiState(form, photos))

        composeRule.onNodeWithText(text(R.string.photos_primary)).assertDoesNotExist()
        composeRule.onNodeWithText(text(R.string.photos_make_primary)).assertDoesNotExist()
    }

    @Test
    fun REP_CA03_sePuedenAgregarYQuitarFotos() {
        show(CreateReportUiState(form, photos.take(1)))

        composeRule.onNodeWithText(text(R.string.photos_add)).performClick()
        composeRule.onNodeWithContentDescription(text(R.string.photos_remove)).performClick()

        assertEquals(1, addClicks)
        assertEquals(listOf(photos[0]), removed)
    }

    @Test
    fun REP_CA05_muestraElProgresoDeCadaFase() {
        show(CreateReportUiState(form, photos, phase = ReportPhase.CompressingPhotos))
        composeRule.onNodeWithText(text(R.string.report_preparing)).assertIsDisplayed()
    }

    @Test
    fun REP_CA05_muestraPublicandoReporte() {
        show(CreateReportUiState(form, photos, phase = ReportPhase.CreatingReport))
        composeRule.onNodeWithText(text(R.string.report_creating)).assertIsDisplayed()
    }

    @Test
    fun REP_CA05_muestraQueFotoSeEstaSubiendo() {
        show(CreateReportUiState(form, photos, phase = ReportPhase.UploadingPhotos(current = 2, total = 3)))

        composeRule.onNodeWithText(context.getString(R.string.report_uploading, 2, 3)).assertIsDisplayed()
    }

    @Test
    fun REP_CA07_muestraElErrorDeConexionYConservaElBoton() {
        show(CreateReportUiState(form, photos, error = ReportError.Network))

        composeRule.onNodeWithText(text(R.string.publication_error_network)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.report_submit)).assertIsEnabled()
    }

    @Test
    fun REP_CA07_muestraElErrorDeCuentaSinPermiso() {
        show(CreateReportUiState(form, photos, error = ReportError.Forbidden))

        composeRule.onNodeWithText(text(R.string.report_error_forbidden)).assertIsDisplayed()
    }

    @Test
    fun REP_CA04_muestraElErrorDeFotoIlegible() {
        show(CreateReportUiState(form, photos, error = ReportError.InvalidPhoto))

        composeRule.onNodeWithText(text(R.string.photo_error_unreadable)).assertIsDisplayed()
    }

    @Test
    fun REP_CA08_conFotosPendientesOfreceReintentarSoloEsasFotos() {
        show(CreateReportUiState(form, photos, phase = ReportPhase.PhotosPending(failed = 2)))

        composeRule.onNodeWithText(context.resources.getQuantityString(R.plurals.report_pending_photos, 2, 2)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.report_submit)).assertDoesNotExist()
        composeRule.onNodeWithText(text(R.string.report_retry_photos)).performClick()

        assertEquals(1, retries)
    }

    @Test
    fun REP_CA08_conUnaFotoPendienteElTextoVaEnSingular() {
        show(CreateReportUiState(form, photos, phase = ReportPhase.PhotosPending(failed = 1)))

        composeRule.onNodeWithText(context.resources.getQuantityString(R.plurals.report_pending_photos, 1, 1)).assertIsDisplayed()
    }

    @Test
    fun REP_CA08_ahoraNoDejaElReporteSinEsasFotos() {
        show(CreateReportUiState(form, photos, phase = ReportPhase.PhotosPending(failed = 1)))

        composeRule.onNodeWithText(text(R.string.report_not_now)).performClick()

        assertEquals(1, dismissals)
    }

    @Test
    fun REP_CA08_conFotosPendientesElFormularioQuedaBloqueado() {
        show(CreateReportUiState(form, photos, phase = ReportPhase.PhotosPending(failed = 1)))

        composeRule.onNodeWithText(text(R.string.report_type_lost)).assertIsNotEnabled()
    }

    @Test
    fun REP_CA09_conBorradorGuardadoOfreceRecuperarloODescartarlo() {
        show(CreateReportUiState(draftOffer = form))

        composeRule.onNodeWithText(text(R.string.draft_found)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.draft_restore)).performClick()
        composeRule.onNodeWithText(text(R.string.draft_discard)).performClick()

        assertEquals(1, restores)
        assertEquals(1, discards)
    }

    @Test
    fun REP_CA09_sinBorradorNoSeMuestraElAviso() {
        show(CreateReportUiState())

        composeRule.onNodeWithText(text(R.string.draft_found)).assertDoesNotExist()
    }

    @Test
    fun REP_CA11_elBotonDeUbicacionAvisaAlTocarlo() {
        show(CreateReportUiState(form.copy(point = null), photos))

        composeRule.onNodeWithText(text(R.string.location_use_current)).performClick()

        assertEquals(1, locationClicks)
    }

    @Test
    fun REP_CA11_sinCoordenadasNoSePuedePublicarYSeExplicaPorQue() {
        show(CreateReportUiState(form.copy(point = null), photos))

        composeRule.onNodeWithText(text(R.string.report_submit)).assertIsNotEnabled()
        composeRule.onNodeWithText(text(R.string.location_required_hint)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun REP_CA11_conCoordenadasMuestraUbicacionObtenida() {
        show(CreateReportUiState(form, photos, locationStatus = LocationStatus.Obtained))

        composeRule.onNodeWithText(context.getString(R.string.location_obtained, "-12.12110, -77.02970"))
            .performScrollTo().assertIsDisplayed()
    }

    @Test
    fun REP_CA11_muestraObteniendoUbicacionMientrasBusca() {
        show(CreateReportUiState(form.copy(point = null), photos, locationStatus = LocationStatus.Locating))

        composeRule.onNodeWithText(text(R.string.location_locating)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun REP_CA11_sinPermisoMuestraElMotivoYUnAtajoALosAjustes() {
        show(CreateReportUiState(form.copy(point = null), photos, locationStatus = LocationStatus.PermissionDenied))

        composeRule.onNodeWithText(text(R.string.location_permission_denied)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.location_open_settings)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun REP_CA11_sinSenalMuestraElMotivo() {
        show(CreateReportUiState(form.copy(point = null), photos, locationStatus = LocationStatus.Unavailable))

        composeRule.onNodeWithText(text(R.string.location_unavailable)).performScrollTo().assertIsDisplayed()
    }
}
