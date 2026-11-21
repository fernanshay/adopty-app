package com.adopty.app.feature.publication

import android.net.Uri
import app.cash.turbine.test
import com.adopty.app.core.form.FieldError
import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.Gender
import com.adopty.app.domain.model.HousingType
import com.adopty.app.domain.model.Specie
import com.adopty.app.testutil.FakeDraftStore
import com.adopty.app.testutil.FakePublicationRepository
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

/** Spec 10: PUB_CA02 a PUB_CA09 y PUB_CA11 de la pantalla "Publicar mascota". */
class CreatePublicationViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakePublicationRepository()
    private val drafts = FakeDraftStore<PublicationForm>()
    private val location = FakeLocationProvider()
    private val photo1 = mockk<Uri>()
    private val photo2 = mockk<Uri>()
    private val photo3 = mockk<Uri>()

    private fun viewModel() = CreatePublicationViewModel(repository, drafts, location)

    private fun CreatePublicationViewModel.fillTexts() = onFormChange {
        it.copy(
            title = " Canela busca hogar ", detail = "Rescatada en Miraflores", name = "Canela", breed = "Mestiza",
            age = "2", weight = "12,5", description = "Juguetona", location = " Miraflores, Lima ",
            specie = Specie.DOG, gender = Gender.FEMALE, idealHousing = HousingType.HOUSE, energyLevel = ActivityLevel.MEDIUM,
        )
    }

    /** Textos y también la ubicación obtenida con el botón (el backend exige latitud y longitud). */
    private fun CreatePublicationViewModel.fillValidForm() {
        fillTexts()
        onLocationRequested()
    }

    private fun CreatePublicationViewModel.readyToSubmit() {
        fillValidForm()
        onPhotosPicked(listOf(photo1, photo2))
    }

    // --- PUB_CA02 ---

    @Test
    fun PUB_CA02_publicarEstaDeshabilitadoConElFormularioVacio() {
        assertFalse(viewModel().uiState.value.canSubmit)
    }

    @Test
    fun PUB_CA02_publicarSeHabilitaConTodoValidoYAlMenosUnaFoto() {
        val viewModel = viewModel()
        viewModel.fillValidForm()
        assertFalse("sin fotos", viewModel.uiState.value.canSubmit)

        viewModel.onPhotosPicked(listOf(photo1))

        assertTrue(viewModel.uiState.value.canSubmit)
    }

    @Test
    fun PUB_CA02_sinUnaDeLasCuatroEleccionesNoSePuedePublicar() {
        val viewModel = viewModel()
        viewModel.readyToSubmit()

        viewModel.onFormChange { it.copy(energyLevel = null) }

        assertFalse(viewModel.uiState.value.canSubmit)
    }

    @Test
    fun PUB_CA02_muestraElErrorDeUnCampoConTextoInvalidoPeroNoElObligatorioDeLosVacios() {
        val viewModel = viewModel()
        assertTrue(viewModel.uiState.value.fieldErrors.isEmpty())

        viewModel.onFormChange { it.copy(age = "60", title = "a".repeat(151)) }

        val errors = viewModel.uiState.value.fieldErrors
        assertEquals(FieldError.InvalidAge, errors[PublicationField.AGE])
        assertEquals(FieldError.TooLong(150), errors[PublicationField.TITLE])
        assertNull(errors[PublicationField.NAME])
    }

    // --- PUB_CA03 ---

    @Test
    fun PUB_CA03_agregaQuitaYMarcaLaFotoPrincipal() {
        val viewModel = viewModel()

        viewModel.onPhotosPicked(listOf(photo1, photo2, photo3))
        assertEquals(listOf(photo1, photo2, photo3), viewModel.uiState.value.photos)

        viewModel.onPhotoMadePrimary(photo3)
        assertEquals(listOf(photo3, photo1, photo2), viewModel.uiState.value.photos)

        viewModel.onPhotoRemoved(photo1)
        assertEquals(listOf(photo3, photo2), viewModel.uiState.value.photos)
    }

    @Test
    fun PUB_CA03_noPermiteMasDeCincoFotos() {
        val viewModel = viewModel()

        viewModel.onPhotosPicked(List(7) { mockk<Uri>() })

        assertEquals(5, viewModel.uiState.value.photos.size)
        assertEquals(0, viewModel.uiState.value.remainingPhotos)
    }

    // --- PUB_CA04 ---

    @Test
    fun PUB_CA04_alPublicarEnviaUnaVezLosDatosLimpiosYLasFotosEnOrden() = runTest {
        val viewModel = viewModel()
        viewModel.readyToSubmit()

        viewModel.events.test {
            viewModel.submit()
            awaitItem()
        }

        assertEquals(1, repository.calls.size)
        val (publication, photos) = repository.calls.single()
        assertEquals("Canela busca hogar", publication.title)
        assertEquals(12.5, publication.pet.weight, 0.0)
        assertEquals(listOf(photo1, photo2), photos)
    }

    @Test
    fun PUB_CA04_pasaPorPreparandoFotosYLuegoPublicando() {
        repository.compressGate = CompletableDeferred()
        repository.publishGate = CompletableDeferred()
        val viewModel = viewModel()
        viewModel.readyToSubmit()
        assertEquals(PublishPhase.Idle, viewModel.uiState.value.phase)

        viewModel.submit()
        assertEquals(PublishPhase.CompressingPhotos, viewModel.uiState.value.phase)

        repository.compressGate!!.complete(Unit)
        assertEquals(PublishPhase.Publishing, viewModel.uiState.value.phase)

        repository.publishGate!!.complete(Unit)
        assertEquals(PublishPhase.Idle, viewModel.uiState.value.phase)
    }

    @Test
    fun PUB_CA04_unSegundoToqueMientrasEnviaNoHaceNada() {
        repository.compressGate = CompletableDeferred()
        val viewModel = viewModel()
        viewModel.readyToSubmit()

        viewModel.submit()
        assertTrue(viewModel.uiState.value.isSubmitting)
        assertFalse(viewModel.uiState.value.canSubmit)
        viewModel.submit()

        assertEquals(1, repository.calls.size)
    }

    @Test
    fun PUB_CA04_noEnviaSiElFormularioNoEsValido() {
        val viewModel = viewModel()
        viewModel.fillValidForm() // sin fotos

        viewModel.submit()

        assertTrue(repository.calls.isEmpty())
    }

    // --- PUB_CA05 ---

    @Test
    fun PUB_CA05_conExitoAvisaConElIdYElNombreDeLaMascota() = runTest {
        repository.result = ApiResult.Success(77L)
        val viewModel = viewModel()
        viewModel.readyToSubmit()

        viewModel.events.test {
            viewModel.submit()

            assertEquals(PublicationEvent.Published(petId = 77L, petName = "Canela"), awaitItem())
        }
    }

    // --- PUB_CA06 ---

    @Test
    fun PUB_CA06_laValidacionDelBackendSeMuestraEnCadaCampoConSuClaveDelDto() {
        repository.result = ApiResult.Failure(
            ApiError.Http(
                400, "Error de validacion",
                mapOf("title" to "Título inválido", "pet.name" to "Nombre inválido", "pet.weight" to "Peso inválido"),
            ),
        )
        val viewModel = viewModel()
        viewModel.readyToSubmit()

        viewModel.submit()

        val errors = viewModel.uiState.value.fieldErrors
        assertEquals(FieldError.Server("Título inválido"), errors[PublicationField.TITLE])
        assertEquals(FieldError.Server("Nombre inválido"), errors[PublicationField.NAME])
        assertEquals(FieldError.Server("Peso inválido"), errors[PublicationField.WEIGHT])
        assertNull(viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isSubmitting)
    }

    @Test
    fun PUB_CA06_unaClaveDesconocidaSeMuestraComoErrorGeneral() {
        repository.result = ApiResult.Failure(ApiError.Http(400, "Error", mapOf("pet.specie" to "Obligatoria")))
        val viewModel = viewModel()
        viewModel.readyToSubmit()

        viewModel.submit()

        assertEquals(PublishError.Generic, viewModel.uiState.value.error)
    }

    @Test
    fun PUB_CA06_alEditarUnCampoSeQuitaSuErrorDelBackend() {
        repository.result = ApiResult.Failure(ApiError.Http(400, "Error", mapOf("title" to "Título inválido")))
        val viewModel = viewModel()
        viewModel.readyToSubmit()
        viewModel.submit()

        viewModel.onFormChange { it.copy(title = "Otro título") }

        assertNull(viewModel.uiState.value.fieldErrors[PublicationField.TITLE])
    }

    // --- PUB_CA07, CA08, CA09 ---

    @Test
    fun PUB_CA07_sinConexionOErrorDelServidorConservaLosDatosYSePuedeReintentar() {
        repository.result = ApiResult.Failure(ApiError.Network)
        val viewModel = viewModel()
        viewModel.readyToSubmit()

        viewModel.submit()

        assertEquals(PublishError.Network, viewModel.uiState.value.error)
        assertEquals(listOf(photo1, photo2), viewModel.uiState.value.photos)
        assertEquals("Canela", viewModel.uiState.value.form.name)
        assertTrue(viewModel.uiState.value.canSubmit)

        repository.result = ApiResult.Failure(ApiError.Http(500, "Error"))
        viewModel.submit()
        assertEquals(PublishError.Network, viewModel.uiState.value.error)
        assertEquals(2, repository.calls.size)
    }

    @Test
    fun PUB_CA08_unaFotoIlegibleMuestraSuMensajeYNoPierdeDatos() {
        repository.result = ApiResult.Failure(ApiError.InvalidImage)
        val viewModel = viewModel()
        viewModel.readyToSubmit()

        viewModel.submit()

        assertEquals(PublishError.InvalidPhoto, viewModel.uiState.value.error)
        assertEquals(listOf(photo1, photo2), viewModel.uiState.value.photos)
    }

    @Test
    fun PUB_CA09_un403SoloLoVeUnaCuentaSinPermiso() {
        repository.result = ApiResult.Failure(ApiError.Http(403, "Forbidden"))
        val viewModel = viewModel()
        viewModel.readyToSubmit()

        viewModel.submit()

        assertEquals(PublishError.Forbidden, viewModel.uiState.value.error)
    }

    @Test
    fun PUB_CA10_unSesionVencida401NoMuestraErrorPorqueLaNavegacionLlevaAlLogin() {
        repository.result = ApiResult.Failure(ApiError.Http(401, "Unauthorized"))
        val viewModel = viewModel()
        viewModel.readyToSubmit()

        viewModel.submit()

        assertNull(viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isSubmitting)
    }

    @Test
    fun alEditarDespuesDeUnErrorSeQuitaElMensaje() {
        repository.result = ApiResult.Failure(ApiError.Network)
        val viewModel = viewModel()
        viewModel.readyToSubmit()
        viewModel.submit()

        viewModel.onFormChange { it.copy(name = "Canelita") }

        assertNull(viewModel.uiState.value.error)
    }

    // --- PUB_CA11 ---

    @Test
    fun PUB_CA11_hayCambiosSinGuardarSoloSiElUsuarioEscribioOEligioFotos() {
        val viewModel = viewModel()
        assertFalse(viewModel.uiState.value.hasChanges)

        viewModel.onFormChange { it.copy(name = "Canela") }
        assertTrue(viewModel.uiState.value.hasChanges)

        val onlyPhotos = viewModel()
        onlyPhotos.onPhotosPicked(listOf(photo1))
        assertTrue(onlyPhotos.uiState.value.hasChanges)
    }

    // --- PUB_CA10 (v2): borrador de textos ---

    private val draft = PublicationForm(title = "Canela busca hogar", name = "Canela", specie = Specie.DOG)

    @Test
    fun PUB_CA10_alEditarSeGuardaElBorradorSinLasFotos() {
        val viewModel = viewModel()

        viewModel.onFormChange { it.copy(name = "Canela") }
        viewModel.onPhotosPicked(listOf(photo1))

        assertEquals("Canela", drafts.stored!!.name)
        assertEquals("elegir fotos no guarda nada", 1, drafts.saves)
    }

    @Test
    fun PUB_CA10_volverAVaciarElFormularioBorraElBorrador() {
        val viewModel = viewModel()
        viewModel.onFormChange { it.copy(name = "Canela") }

        viewModel.onFormChange { PublicationForm() }

        assertNull(drafts.stored)
    }

    @Test
    fun PUB_CA10_alVolverAEntrarSeOfreceRecuperarElBorrador() {
        drafts.stored = draft

        val viewModel = viewModel()

        assertEquals(draft, viewModel.uiState.value.draftOffer)
        assertEquals("todavía no se aplica", PublicationForm(), viewModel.uiState.value.form)

        viewModel.restoreDraft()

        assertEquals(draft, viewModel.uiState.value.form)
        assertNull(viewModel.uiState.value.draftOffer)
    }

    @Test
    fun PUB_CA10_descartarElBorradorLoBorraYQuitaLaOferta() {
        drafts.stored = draft
        val viewModel = viewModel()

        viewModel.discardDraft()

        assertNull(drafts.stored)
        assertNull(viewModel.uiState.value.draftOffer)
        assertEquals(PublicationForm(), viewModel.uiState.value.form)
    }

    @Test
    fun PUB_CA10_unBorradorVacioNoSeOfrece() {
        drafts.stored = PublicationForm()

        assertNull(viewModel().uiState.value.draftOffer)
    }

    @Test
    fun PUB_CA10_alEscribirSinRecuperarSeQuitaLaOfertaYSeReemplazaElBorrador() {
        drafts.stored = draft
        val viewModel = viewModel()

        viewModel.onFormChange { it.copy(name = "Rocky") }

        assertNull(viewModel.uiState.value.draftOffer)
        assertEquals("Rocky", drafts.stored!!.name)
    }

    @Test
    fun PUB_CA10_alPublicarSeBorraElBorradorYYaNoSeVuelveAGuardar() = runTest {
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
    fun PUB_CA10_unaSesionVencida401ConservaElBorrador() {
        repository.result = ApiResult.Failure(ApiError.Http(401, "Unauthorized"))
        val viewModel = viewModel()
        viewModel.readyToSubmit()

        viewModel.submit()

        assertEquals("Canela", drafts.stored!!.name)
    }

    @Test
    fun PUB_CA10_unErrorDeConexionConservaElBorrador() {
        repository.result = ApiResult.Failure(ApiError.Network)
        val viewModel = viewModel()
        viewModel.readyToSubmit()

        viewModel.submit()

        assertEquals("Canela", drafts.stored!!.name)
    }

    @Test
    fun PUB_CA10_conElEnvioEnCursoLosCambiosNoSeGuardan() {
        repository.compressGate = CompletableDeferred()
        val viewModel = viewModel()
        viewModel.readyToSubmit()
        viewModel.submit()
        val savesBefore = drafts.saves

        viewModel.onFormChange { it.copy(name = "Otro") }

        assertEquals(savesBefore, drafts.saves)
    }

    // --- PUB_CA12: ubicación con GPS ---

    @Test
    fun PUB_CA12_sinCoordenadasNoSePuedePublicar() {
        val viewModel = viewModel()
        viewModel.fillTexts()
        viewModel.onPhotosPicked(listOf(photo1))
        assertFalse(viewModel.uiState.value.canSubmit)

        viewModel.onLocationRequested()

        assertTrue(viewModel.uiState.value.canSubmit)
    }

    @Test
    fun PUB_CA12_alPedirLaUbicacionPasaPorObteniendoYGuardaLasCoordenadas() {
        location.gate = CompletableDeferred()
        val viewModel = viewModel()

        viewModel.onLocationRequested()
        assertEquals(LocationStatus.Locating, viewModel.uiState.value.locationStatus)

        location.gate!!.complete(Unit)

        assertEquals(LocationStatus.Obtained, viewModel.uiState.value.locationStatus)
        assertEquals(FakeLocationProvider.KENNEDY, viewModel.uiState.value.form.point)
    }

    @Test
    fun PUB_CA12_sinPermisoOSinSenalSeMuestraElMotivo() {
        val viewModel = viewModel()
        location.result = LocationResult.PermissionDenied
        viewModel.onLocationRequested()
        assertEquals(LocationStatus.PermissionDenied, viewModel.uiState.value.locationStatus)

        location.result = LocationResult.Unavailable
        viewModel.onLocationRequested()
        assertEquals(LocationStatus.Unavailable, viewModel.uiState.value.locationStatus)
        assertNull(viewModel.uiState.value.form.point)
    }

    @Test
    fun PUB_CA12_siElUsuarioNiegaElPermisoNiSiquieraSeBuscaLaUbicacion() {
        val viewModel = viewModel()

        viewModel.onLocationPermissionDenied()

        assertEquals(LocationStatus.PermissionDenied, viewModel.uiState.value.locationStatus)
        assertEquals(0, location.calls)
    }

    @Test
    fun PUB_CA12_alPublicarSeEnvianLaUbicacionYLasCoordenadas() = runTest {
        val viewModel = viewModel()
        viewModel.readyToSubmit()

        viewModel.events.test {
            viewModel.submit()
            awaitItem()
        }

        val (publication, _) = repository.calls.single()
        assertEquals("Miraflores, Lima", publication.location)
        assertEquals(FakeLocationProvider.KENNEDY, publication.point)
    }

    @Test
    fun PUB_CA12_laValidacionDelBackendParaLaUbicacionSeMuestraEnSuCampo() {
        repository.result = ApiResult.Failure(ApiError.Http(400, "Error", mapOf("location" to "La ubicacion es obligatoria")))
        val viewModel = viewModel()
        viewModel.readyToSubmit()

        viewModel.submit()

        assertEquals(FieldError.Server("La ubicacion es obligatoria"), viewModel.uiState.value.fieldErrors[PublicationField.LOCATION])
    }

    @Test
    fun PUB_CA12_elBorradorNoGuardaLasCoordenadas() {
        val viewModel = viewModel()
        viewModel.fillValidForm()

        assertNull(drafts.stored!!.point)
        assertEquals(" Miraflores, Lima ", drafts.stored!!.location)
    }
}
