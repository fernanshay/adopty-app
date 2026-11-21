package com.adopty.app.feature.report

import android.net.Uri
import app.cash.turbine.test
import com.adopty.app.core.form.FieldError
import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.domain.model.ReportType
import com.adopty.app.testutil.FakeDraftStore
import com.adopty.app.testutil.FakeImageCompressor
import com.adopty.app.testutil.FakeReportRepository
import com.adopty.app.testutil.MainDispatcherRule
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import com.adopty.app.core.location.LocationResult
import com.adopty.app.testutil.FakeLocationProvider
import com.adopty.app.core.location.LocationStatus

/** Spec 06: REP_CA02 a REP_CA08 y REP_CA10 de la pantalla "Reportar animal". */
class CreateReportViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeReportRepository()
    private val drafts = FakeDraftStore<ReportForm>()
    private val compressor = FakeImageCompressor()
    private val location = FakeLocationProvider()
    private val photos = List(3) { mockk<Uri>() }

    private fun viewModel() = CreateReportViewModel(repository, compressor, drafts, location)

    private fun CreateReportViewModel.fillTexts() = onFormChange {
        it.copy(
            type = ReportType.LOST, title = " Perro perdido en Miraflores ",
            description = "Labrador dorado con collar rojo", location = "Parque Kennedy",
        )
    }

    /** Textos y también la ubicación obtenida con el botón (el backend exige latitud y longitud). */
    private fun CreateReportViewModel.fillValidForm() {
        fillTexts()
        onLocationRequested()
    }

    private fun CreateReportViewModel.readyToSubmit(photoCount: Int = 2) {
        fillValidForm()
        onPhotosPicked(photos.take(photoCount))
    }

    private val CreateReportViewModel.state get() = uiState.value

    // --- REP_CA02 ---

    @Test
    fun REP_CA02_publicarEstaDeshabilitadoConElFormularioVacio() {
        assertFalse(viewModel().state.canSubmit)
    }

    @Test
    fun REP_CA02_publicarSeHabilitaConTodoValidoYAlMenosUnaFoto() {
        val viewModel = viewModel()
        viewModel.fillValidForm()
        assertFalse("sin fotos", viewModel.state.canSubmit)

        viewModel.onPhotosPicked(photos.take(1))

        assertTrue(viewModel.state.canSubmit)
    }

    @Test
    fun REP_CA02_sinElegirPerdidoOEncontradoNoSePuedePublicar() {
        val viewModel = viewModel()
        viewModel.readyToSubmit()

        viewModel.onFormChange { it.copy(type = null) }

        assertFalse(viewModel.state.canSubmit)
    }

    @Test
    fun REP_CA02_muestraLosErroresDeTextoLargoPeroNoElObligatorioDeLosVacios() {
        val viewModel = viewModel()
        assertTrue(viewModel.state.fieldErrors.isEmpty())

        viewModel.onFormChange { it.copy(title = "a".repeat(151), location = "a".repeat(201)) }

        assertEquals(FieldError.TooLong(150), viewModel.state.fieldErrors[ReportField.TITLE])
        assertEquals(FieldError.TooLong(200), viewModel.state.fieldErrors[ReportField.LOCATION])
        assertNull(viewModel.state.fieldErrors[ReportField.DESCRIPTION])
    }

    // --- REP_CA03 ---

    @Test
    fun REP_CA03_agregaYQuitaFotosEnOrdenSinPasarDeCinco() {
        val viewModel = viewModel()

        viewModel.onPhotosPicked(photos)
        assertEquals(photos, viewModel.state.photos)

        viewModel.onPhotoRemoved(photos[1])
        assertEquals(listOf(photos[0], photos[2]), viewModel.state.photos)

        viewModel.onPhotosPicked(List(9) { mockk<Uri>() })
        assertEquals(5, viewModel.state.photos.size)
        assertEquals(0, viewModel.state.remainingPhotos)
    }

    // --- REP_CA04 ---

    @Test
    fun REP_CA04_unaFotoIlegibleCancelaTodoSinCrearElReporte() {
        val viewModel = CreateReportViewModel(repository, FakeImageCompressor(failOnCall = 2), drafts, location)
        viewModel.readyToSubmit(photoCount = 3)

        viewModel.submit()

        assertEquals(ReportError.InvalidPhoto, viewModel.state.error)
        assertTrue("no se crea el reporte", repository.created.isEmpty())
        assertTrue(repository.uploads.isEmpty())
        assertEquals(ReportPhase.Idle, viewModel.state.phase)
        assertEquals(3, viewModel.state.photos.size)
    }

    @Test
    fun REP_CA04_secomprimenTodasLasFotosAntesDeCrearElReporte() {
        compressor.gate = CompletableDeferred()
        val viewModel = viewModel()
        viewModel.readyToSubmit()

        viewModel.submit()

        assertEquals(ReportPhase.CompressingPhotos, viewModel.state.phase)
        assertTrue("todavía no se llama al backend", repository.created.isEmpty())
    }

    // --- REP_CA05 ---

    @Test
    fun REP_CA05_creaElReporteUnaVezConLosDatosLimpiosYSubeLasFotosEnOrden() = runTest {
        val viewModel = viewModel()
        viewModel.readyToSubmit(photoCount = 3)

        viewModel.events.test {
            viewModel.submit()
            awaitItem()
        }

        assertEquals(1, repository.created.size)
        assertEquals("Perro perdido en Miraflores", repository.created.single().title)
        assertEquals(ReportType.LOST, repository.created.single().type)
        assertEquals(listOf(7L, 7L, 7L), repository.uploads.map { it.first })
        assertEquals(listOf(1, 2, 3), repository.uploadedPhotoNumbers)
    }

    @Test
    fun REP_CA05_pasaPorCrearElReporteYLuegoSubirCadaFoto() {
        repository.createGate = CompletableDeferred()
        repository.uploadGate = CompletableDeferred()
        val viewModel = viewModel()
        viewModel.readyToSubmit()

        viewModel.submit()
        assertEquals(ReportPhase.CreatingReport, viewModel.state.phase)

        repository.createGate!!.complete(Unit)
        assertEquals(ReportPhase.UploadingPhotos(current = 1, total = 2), viewModel.state.phase)

        repository.uploadGate!!.complete(Unit)
        assertEquals(ReportPhase.Idle, viewModel.state.phase)
    }

    @Test
    fun REP_CA05_unSegundoToqueMientrasEnviaNoHaceNada() {
        repository.createGate = CompletableDeferred()
        val viewModel = viewModel()
        viewModel.readyToSubmit()

        viewModel.submit()
        assertTrue(viewModel.state.isSubmitting)
        assertFalse(viewModel.state.canSubmit)
        viewModel.submit()

        assertEquals(1, repository.created.size)
    }

    // --- REP_CA06 ---

    @Test
    fun REP_CA06_conTodasLasFotosSubidasAvisaQueSePublico() = runTest {
        val viewModel = viewModel()
        viewModel.readyToSubmit()

        viewModel.events.test {
            viewModel.submit()

            assertEquals(ReportEvent.Published, awaitItem())
        }
    }

    // --- REP_CA07 ---

    @Test
    fun REP_CA07_sinConexionOErrorDelServidorNoSubeFotosYConservaTodo() {
        repository.createResult = ApiResult.Failure(ApiError.Network)
        val viewModel = viewModel()
        viewModel.readyToSubmit()

        viewModel.submit()

        assertEquals(ReportError.Network, viewModel.state.error)
        assertTrue(repository.uploads.isEmpty())
        assertEquals(photos.take(2), viewModel.state.photos)
        assertEquals("Parque Kennedy", viewModel.state.form.location)
        assertTrue(viewModel.state.canSubmit)

        repository.createResult = ApiResult.Failure(ApiError.Http(503, "Error"))
        viewModel.submit()
        assertEquals(ReportError.Network, viewModel.state.error)
        assertEquals(2, repository.created.size)
    }

    @Test
    fun REP_CA07_laValidacionDelBackendSeMuestraDebajoDeCadaCampo() {
        repository.createResult = ApiResult.Failure(
            ApiError.Http(400, "Error", mapOf("title" to "Título inválido", "location" to "Ubicación inválida")),
        )
        val viewModel = viewModel()
        viewModel.readyToSubmit()

        viewModel.submit()

        assertEquals(FieldError.Server("Título inválido"), viewModel.state.fieldErrors[ReportField.TITLE])
        assertEquals(FieldError.Server("Ubicación inválida"), viewModel.state.fieldErrors[ReportField.LOCATION])
        assertNull(viewModel.state.error)
        assertTrue(repository.uploads.isEmpty())
    }

    @Test
    fun REP_CA07_unaClaveDesconocidaSeMuestraComoErrorGeneral() {
        repository.createResult = ApiResult.Failure(ApiError.Http(400, "Error", mapOf("type" to "Obligatorio")))
        val viewModel = viewModel()
        viewModel.readyToSubmit()

        viewModel.submit()

        assertEquals(ReportError.Generic, viewModel.state.error)
    }

    @Test
    fun REP_CA07_unaCuentaSinPermisoRecibe403() {
        repository.createResult = ApiResult.Failure(ApiError.Http(403, "Forbidden"))
        val viewModel = viewModel()
        viewModel.readyToSubmit()

        viewModel.submit()

        assertEquals(ReportError.Forbidden, viewModel.state.error)
    }

    @Test
    fun REP_CA07_unaSesionVencida401NoMuestraErrorPorqueLaNavegacionLlevaAlLogin() {
        repository.createResult = ApiResult.Failure(ApiError.Http(401, "Unauthorized"))
        val viewModel = viewModel()
        viewModel.readyToSubmit()

        viewModel.submit()

        assertNull(viewModel.state.error)
        assertEquals(ReportPhase.Idle, viewModel.state.phase)
    }

    @Test
    fun REP_CA07_alEditarSeQuitaElErrorYElErrorDelBackendDeEseCampo() {
        repository.createResult = ApiResult.Failure(ApiError.Http(400, "Error", mapOf("title" to "Título inválido")))
        val viewModel = viewModel()
        viewModel.readyToSubmit()
        viewModel.submit()

        viewModel.onFormChange { it.copy(title = "Otro título") }

        assertNull(viewModel.state.fieldErrors[ReportField.TITLE])
    }

    // --- REP_CA08 ---

    @Test
    fun REP_CA08_siFallaUnaFotoElReporteQuedaPublicadoConFotosPendientes() = runTest {
        repository.failUpload(2)
        val viewModel = viewModel()
        viewModel.readyToSubmit(photoCount = 3)

        viewModel.events.test {
            viewModel.submit()

            expectNoEvents()
        }
        assertEquals(ReportPhase.PhotosPending(failed = 1), viewModel.state.phase)
        assertEquals(1, repository.created.size)
        assertEquals("se intentaron las tres fotos", listOf(1, 2, 3), repository.uploadedPhotoNumbers)
    }

    @Test
    fun REP_CA08_reintentarSubeSoloLasFallidasAlMismoReporte() = runTest {
        repository.failUpload(2)
        val viewModel = viewModel()
        viewModel.readyToSubmit(photoCount = 3)
        viewModel.submit()
        repository.failUpload() // ya no falla ninguna

        viewModel.events.test {
            viewModel.retryPendingPhotos()

            assertEquals(ReportEvent.Published, awaitItem())
        }
        assertEquals("no se crea otro reporte", 1, repository.created.size)
        assertEquals(listOf(1, 2, 3, 2), repository.uploadedPhotoNumbers)
        assertEquals(listOf(7L, 7L, 7L, 7L), repository.uploads.map { it.first })
        assertEquals("no se vuelve a comprimir", 3, compressor.calls)
    }

    @Test
    fun REP_CA08_siElReintentoVuelveAFallarSiguenPendientesLasQueFaltan() {
        repository.failUpload(1, 3)
        val viewModel = viewModel()
        viewModel.readyToSubmit(photoCount = 3)
        viewModel.submit()
        assertEquals(ReportPhase.PhotosPending(failed = 2), viewModel.state.phase)

        repository.failUpload(4) // en el reintento: la primera pendiente falla otra vez y la segunda sube
        viewModel.retryPendingPhotos()

        assertEquals(ReportPhase.PhotosPending(failed = 1), viewModel.state.phase)
        assertEquals(listOf(1, 2, 3, 1, 3), repository.uploadedPhotoNumbers)
    }

    @Test
    fun REP_CA08_ahoraNoVuelveAlFeedAvisandoQueFaltaronFotos() = runTest {
        repository.failUpload(1)
        val viewModel = viewModel()
        viewModel.readyToSubmit()
        viewModel.submit()

        viewModel.events.test {
            viewModel.dismissPendingPhotos()

            assertEquals(ReportEvent.PublishedWithoutSomePhotos, awaitItem())
        }
    }

    @Test
    fun REP_CA08_conFotosPendientesNoSePuedeVolverAPublicarElMismoReporte() {
        repository.failUpload(1)
        val viewModel = viewModel()
        viewModel.readyToSubmit()
        viewModel.submit()

        viewModel.submit()

        assertEquals("sigue habiendo un solo reporte", 1, repository.created.size)
        assertFalse(viewModel.state.canSubmit)
    }

    // --- REP_CA10 ---

    @Test
    fun REP_CA10_hayCambiosSinGuardarSoloSiElUsuarioEscribioOEligioFotos() {
        val viewModel = viewModel()
        assertFalse(viewModel.state.hasChanges)

        viewModel.onFormChange { it.copy(type = ReportType.FOUND) }
        assertTrue(viewModel.state.hasChanges)

        val onlyPhotos = viewModel()
        onlyPhotos.onPhotosPicked(photos.take(1))
        assertTrue(onlyPhotos.state.hasChanges)
    }

    // --- REP_CA09 (v2): borrador de textos ---

    private val draft = ReportForm(type = ReportType.FOUND, title = "Gato encontrado", location = "Surco")

    @Test
    fun REP_CA09_alEditarSeGuardaElBorradorSinLasFotos() {
        val viewModel = viewModel()

        viewModel.onFormChange { it.copy(title = "Gato encontrado") }
        viewModel.onPhotosPicked(photos.take(1))

        assertEquals("Gato encontrado", drafts.stored!!.title)
        assertEquals("elegir fotos no guarda nada", 1, drafts.saves)
    }

    @Test
    fun REP_CA09_volverAVaciarElFormularioBorraElBorrador() {
        val viewModel = viewModel()
        viewModel.onFormChange { it.copy(title = "Gato") }

        viewModel.onFormChange { ReportForm() }

        assertNull(drafts.stored)
    }

    @Test
    fun REP_CA09_alVolverAEntrarSeOfreceRecuperarElBorrador() {
        drafts.stored = draft

        val viewModel = viewModel()

        assertEquals(draft, viewModel.state.draftOffer)
        assertEquals("todavía no se aplica", ReportForm(), viewModel.state.form)

        viewModel.restoreDraft()

        assertEquals(draft, viewModel.state.form)
        assertNull(viewModel.state.draftOffer)
    }

    @Test
    fun REP_CA09_descartarElBorradorLoBorraYQuitaLaOferta() {
        drafts.stored = draft
        val viewModel = viewModel()

        viewModel.discardDraft()

        assertNull(drafts.stored)
        assertNull(viewModel.state.draftOffer)
    }

    @Test
    fun REP_CA09_alEscribirSinRecuperarSeQuitaLaOfertaYSeReemplazaElBorrador() {
        drafts.stored = draft
        val viewModel = viewModel()

        viewModel.onFormChange { it.copy(title = "Otro") }

        assertNull(viewModel.state.draftOffer)
        assertEquals("Otro", drafts.stored!!.title)
    }

    @Test
    fun REP_CA09_alPublicarSeBorraElBorrador() = runTest {
        val viewModel = viewModel()
        viewModel.readyToSubmit()
        assertTrue(drafts.stored != null)

        viewModel.events.test {
            viewModel.submit()
            awaitItem()
        }

        assertNull(drafts.stored)
    }

    @Test
    fun REP_CA09_siElReporteSeCreoElBorradorSeBorraAunqueFallenFotos() {
        repository.failUpload(1)
        val viewModel = viewModel()
        viewModel.readyToSubmit()

        viewModel.submit()

        assertEquals(ReportPhase.PhotosPending(failed = 1), viewModel.state.phase)
        assertNull("los textos ya están publicados", drafts.stored)
    }

    @Test
    fun REP_CA09_unaSesionVencida401ConservaElBorrador() {
        repository.createResult = ApiResult.Failure(ApiError.Http(401, "Unauthorized"))
        val viewModel = viewModel()
        viewModel.readyToSubmit()

        viewModel.submit()

        assertEquals("Parque Kennedy", drafts.stored!!.location)
    }

    @Test
    fun REP_CA09_unErrorDeConexionConservaElBorrador() {
        repository.createResult = ApiResult.Failure(ApiError.Network)
        val viewModel = viewModel()
        viewModel.readyToSubmit()

        viewModel.submit()

        assertEquals("Parque Kennedy", drafts.stored!!.location)
    }

    // --- REP_CA11: ubicación con GPS ---

    @Test
    fun REP_CA11_sinCoordenadasNoSePuedePublicar() {
        val viewModel = viewModel()
        viewModel.fillTexts()
        viewModel.onPhotosPicked(photos.take(1))
        assertFalse(viewModel.state.canSubmit)

        viewModel.onLocationRequested()

        assertTrue(viewModel.state.canSubmit)
    }

    @Test
    fun REP_CA11_alPedirLaUbicacionPasaPorObteniendoYGuardaLasCoordenadas() {
        location.gate = CompletableDeferred()
        val viewModel = viewModel()

        viewModel.onLocationRequested()
        assertEquals(LocationStatus.Locating, viewModel.state.locationStatus)

        location.gate!!.complete(Unit)

        assertEquals(LocationStatus.Obtained, viewModel.state.locationStatus)
        assertEquals(FakeLocationProvider.KENNEDY, viewModel.state.form.point)
    }

    @Test
    fun REP_CA11_sinPermisoSeMuestraElMotivoYNoHayCoordenadas() {
        location.result = LocationResult.PermissionDenied
        val viewModel = viewModel()

        viewModel.onLocationRequested()

        assertEquals(LocationStatus.PermissionDenied, viewModel.state.locationStatus)
        assertNull(viewModel.state.form.point)
    }

    @Test
    fun REP_CA11_siElUsuarioNiegaElPermisoNiSiquieraSeBuscaLaUbicacion() {
        val viewModel = viewModel()

        viewModel.onLocationPermissionDenied()

        assertEquals(LocationStatus.PermissionDenied, viewModel.state.locationStatus)
        assertEquals(0, location.calls)
    }

    @Test
    fun REP_CA11_sinSenalOConElGpsApagadoSeMuestraElMotivo() {
        location.result = LocationResult.Unavailable
        val viewModel = viewModel()

        viewModel.onLocationRequested()

        assertEquals(LocationStatus.Unavailable, viewModel.state.locationStatus)
        assertNull(viewModel.state.form.point)
    }

    @Test
    fun REP_CA11_siUnaNuevaBusquedaFallaSeConservaLaUbicacionYaObtenida() {
        val viewModel = viewModel()
        viewModel.onLocationRequested()
        location.result = LocationResult.Unavailable

        viewModel.onLocationRequested()

        assertEquals(LocationStatus.Unavailable, viewModel.state.locationStatus)
        assertEquals("sigue la anterior", FakeLocationProvider.KENNEDY, viewModel.state.form.point)
    }

    @Test
    fun REP_CA11_alPublicarSeEnvianLasCoordenadas() = runTest {
        val viewModel = viewModel()
        viewModel.readyToSubmit()

        viewModel.events.test {
            viewModel.submit()
            awaitItem()
        }

        assertEquals(FakeLocationProvider.KENNEDY, repository.created.single().point)
    }

    @Test
    fun REP_CA11_elBorradorNoGuardaLasCoordenadas() {
        val viewModel = viewModel()
        viewModel.fillValidForm()

        assertNull(drafts.stored!!.point)
        assertEquals("Parque Kennedy", drafts.stored!!.location)
    }

    @Test
    fun REP_CA11_recuperarElBorradorConservaLasCoordenadasYaObtenidas() {
        drafts.stored = ReportForm(type = ReportType.FOUND, title = "Gato encontrado", location = "Surco")
        val viewModel = viewModel()
        viewModel.onLocationRequested()

        viewModel.restoreDraft()

        assertEquals("Gato encontrado", viewModel.state.form.title)
        assertEquals(FakeLocationProvider.KENNEDY, viewModel.state.form.point)
    }
}
