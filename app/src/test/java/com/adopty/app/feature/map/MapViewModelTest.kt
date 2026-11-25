package com.adopty.app.feature.map

import com.adopty.app.core.location.LocationResult
import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.domain.model.GeoPoint
import com.adopty.app.testutil.FakeLocationProvider
import com.adopty.app.testutil.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MapViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeMapCasesRepository()
    private val location = FakeLocationProvider()
    private fun viewModel() = MapViewModel(repository, location)
    private fun loaded() = viewModel().apply { loadCases() }
    private val MapViewModel.state get() = uiState.value

    // --- CA01 y CA06: ubicación ---

    @Test
    fun MAP_CA01_abreEnLimaYPideElPermisoUnaSolaVez() {
        val viewModel = viewModel()
        assertEquals(LIMA_CENTER, viewModel.state.camera.point)
        assertTrue(viewModel.state.askLocationPermission)

        viewModel.onPermissionAsked()

        assertFalse(viewModel.state.askLocationPermission)
    }

    @Test
    fun MAP_CA01_conPermisoSeCentraEnElUsuario() {
        val viewModel = viewModel()

        viewModel.onPermissionGranted()

        assertEquals(FakeLocationProvider.KENNEDY, viewModel.state.camera.point)
        assertEquals(FakeLocationProvider.KENNEDY, viewModel.state.userLocation)
        assertNull(viewModel.state.locationNotice)
    }

    @Test
    fun MAP_CA01_sinPermisoSeQuedaEnLimaYAvisa() {
        val viewModel = viewModel()

        viewModel.onPermissionDenied()

        assertEquals(LIMA_CENTER, viewModel.state.camera.point)
        assertNull(viewModel.state.userLocation)
        assertEquals(MapLocationNotice.PermissionDenied, viewModel.state.locationNotice)
    }

    @Test
    fun MAP_CA01_siNoSePuedeObtenerLaPosicionSeQuedaEnLimaYAvisa() {
        location.result = LocationResult.Unavailable
        val viewModel = viewModel()

        viewModel.onPermissionGranted()

        assertEquals(LIMA_CENTER, viewModel.state.camera.point)
        assertEquals(MapLocationNotice.Unavailable, viewModel.state.locationNotice)
    }

    @Test
    fun MAP_CA06_miUbicacionVuelveACentrarAunEnElMismoPunto() {
        val viewModel = viewModel()
        viewModel.onPermissionGranted()
        val first = viewModel.state.camera

        viewModel.onPermissionGranted()

        assertEquals(first.point, viewModel.state.camera.point)
        assertTrue(viewModel.state.camera.requestId > first.requestId)
    }

    @Test
    fun MAP_CA06_noBuscaDosVecesALaVez() {
        location.gate = CompletableDeferred()
        val viewModel = viewModel()

        viewModel.onPermissionGranted()
        viewModel.onPermissionGranted()

        assertEquals(1, location.calls)
    }

    // --- CA12: dibujo del mapa ---

    @Test
    fun MAP_CA12_siElDibujoDelMapaFallaSeAvisaYReintentarLoVuelveACargar() {
        val viewModel = viewModel()
        viewModel.onMapLoadFailed()
        assertTrue(viewModel.state.mapFailed)

        viewModel.retryMap()

        assertFalse(viewModel.state.mapFailed)
        assertEquals(1, viewModel.state.mapAttempt)
    }

    @Test
    fun MAP_CA12_alVolverALaPestanaOlvidaElFalloDelDibujoAnterior() {
        val viewModel = loaded()
        viewModel.onMapLoadFailed()

        viewModel.onScreenShown() // la pestaña conserva el ViewModel, pero crea el mapa de nuevo

        assertFalse(viewModel.state.mapFailed)
    }

    // --- Volver a la pestaña ---

    @Test
    fun MAP_CA02_alVolverALaPestanaPideLosCasosYConservaChipYVistaPrevia() {
        val viewModel = viewModel()
        viewModel.onScreenShown()
        val lost = viewModel.state.cases.first { it.type == MapCaseType.LOST }
        viewModel.onFilterSelected(MapCaseFilter.LOST)
        viewModel.onMarkerClick(lost.key)
        repository.casesGate = CompletableDeferred()

        viewModel.onScreenShown()

        assertEquals(MapLoad.Loading, viewModel.state.load)
        assertTrue(viewModel.state.cases.isNotEmpty())
        assertEquals(MapCaseFilter.LOST, viewModel.state.filter)
        assertEquals(lost.key, viewModel.state.preview?.case?.key)
    }

    // --- CA02, CA03, CA07, CA08: casos ---

    @Test
    fun MAP_CA07_antesDeLaRespuestaEstaCargando() {
        repository.casesGate = CompletableDeferred()

        assertEquals(MapLoad.Loading, loaded().state.load)
    }

    @Test
    fun MAP_CA02_muestraTodosLosCasos() {
        val state = loaded().state

        assertEquals(MapLoad.Ready(partial = false), state.load)
        assertEquals(3, state.visibleCases.size)
    }

    @Test
    fun MAP_CA03_elChipFiltraSinVolverAPedir() {
        val viewModel = loaded()

        viewModel.onFilterSelected(MapCaseFilter.LOST)

        assertEquals(listOf("LOST-2"), viewModel.state.visibleCases.map { it.key })
        assertEquals(1, repository.casesCalls)
    }

    @Test
    fun MAP_CA03_cambiarDeChipCierraLaVistaPreviaSiSuMarcadorDejaDeVerse() {
        val viewModel = loaded()
        viewModel.onMarkerClick("LOST-2")

        viewModel.onFilterSelected(MapCaseFilter.LOST)
        assertNotNull(viewModel.state.preview)

        viewModel.onFilterSelected(MapCaseFilter.FOUND)
        assertNull(viewModel.state.preview)
    }

    @Test
    fun MAP_CA08_siTodoFallaMuestraElErrorYReintentarVuelveAPedir() {
        repository.casesResult = ApiResult.Failure(ApiError.Network)
        val viewModel = loaded()
        assertEquals(MapLoad.Failed(ApiError.Network), viewModel.state.load)

        repository.casesResult = ApiResult.Success(MapCaseList(CASES, partial = false))
        viewModel.loadCases()

        assertEquals(MapLoad.Ready(partial = false), viewModel.state.load)
        assertEquals(3, viewModel.state.cases.size)
    }

    @Test
    fun MAP_CA08_siFallaUnaParteMuestraLoQueLlegoYLoIndica() {
        repository.casesResult = ApiResult.Success(MapCaseList(listOf(LOST), partial = true))

        val state = loaded().state

        assertEquals(MapLoad.Ready(partial = true), state.load)
        assertEquals(listOf(LOST), state.cases)
    }

    @Test
    fun MAP_CA08_alVolverAEntrarConservaLosMarcadoresSiFalla() {
        val viewModel = loaded()
        repository.casesResult = ApiResult.Failure(ApiError.Network)

        viewModel.loadCases()

        assertEquals(3, viewModel.state.cases.size)
        assertEquals(MapLoad.Failed(ApiError.Network), viewModel.state.load)
    }

    @Test
    fun MAP_CA02_alVolverAEntrarCierraLaVistaPreviaDeUnCasoQueYaNoExiste() {
        val viewModel = loaded()
        viewModel.onMarkerClick("LOST-2")
        repository.casesResult = ApiResult.Success(MapCaseList(listOf(FOUND), partial = false))

        viewModel.loadCases()

        assertNull(viewModel.state.preview)
    }

    // --- CA04, CA05, CA09, CA10: vista previa ---

    @Test
    fun MAP_CA05_laVistaPreviaDeUnReporteNoPideNada() {
        val viewModel = loaded()

        viewModel.onMarkerClick("LOST-2")

        assertEquals(MapPreview(LOST, MapPreviewDetail.Report), viewModel.state.preview)
        assertTrue(repository.petCalls.isEmpty())
    }

    @Test
    fun MAP_CA04_laVistaPreviaDeAdopcionPideLaMascotaAlTocar() {
        val gate = CompletableDeferred<Unit>()
        repository.petGates[1L] = gate
        val viewModel = loaded()
        assertTrue(repository.petCalls.isEmpty())

        viewModel.onMarkerClick("ADOPTION-1")
        assertEquals(MapPreviewDetail.LoadingPet, viewModel.state.preview?.detail)

        gate.complete(Unit)
        assertEquals(MapPreviewDetail.Pet(pet("Mascota 1")), viewModel.state.preview?.detail)
        assertEquals(listOf(1L), repository.petCalls)
    }

    @Test
    fun MAP_CA04_tocarElMapaCierraLaVistaPrevia() {
        val viewModel = loaded()
        viewModel.onMarkerClick("LOST-2")

        viewModel.onMapClick()

        assertNull(viewModel.state.preview)
    }

    @Test
    fun MAP_CA09_siFallaLaMascotaSePuedeReintentarEnLaTarjeta() {
        repository.petFails = true
        val viewModel = loaded()
        viewModel.onMarkerClick("ADOPTION-1")
        assertEquals(MapPreviewDetail.PetFailed, viewModel.state.preview?.detail)

        repository.petFails = false
        viewModel.retryPetPreview()

        assertEquals(MapPreviewDetail.Pet(pet("Mascota 1")), viewModel.state.preview?.detail)
    }

    @Test
    fun MAP_CA09_unaRespuestaTardiaNoReemplazaLaVistaDeOtroMarcador() {
        val gate = CompletableDeferred<Unit>()
        repository.petGates[1L] = gate
        val viewModel = loaded()
        viewModel.onMarkerClick("ADOPTION-1")
        viewModel.onMarkerClick("LOST-2")

        gate.complete(Unit)

        assertEquals(MapPreview(LOST, MapPreviewDetail.Report), viewModel.state.preview)
    }

    @Test
    fun MAP_CA10_laDistanciaSoloApareceSiHayUbicacion() {
        val viewModel = loaded()
        viewModel.onMarkerClick("LOST-2")
        assertNull(viewModel.state.previewDistance)

        viewModel.onPermissionGranted()

        assertNotNull(viewModel.state.previewDistance)
    }

    private companion object {
        val ADOPTION = case(1, MapCaseType.ADOPTION)
        val LOST = case(2, MapCaseType.LOST)
        val FOUND = case(3, MapCaseType.FOUND)
        val CASES = listOf(ADOPTION, LOST, FOUND)

        fun case(id: Long, type: MapCaseType) =
            MapCase(id, type, GeoPoint(-12.1 - id / 100.0, -77.03), "Caso $id", "Lima", "Detalle", null)

        fun pet(name: String) = MapPetPreview(name, "Mestiza", 10.0, null)
    }

    private class FakeMapCasesRepository : MapCasesRepository {
        var casesResult: ApiResult<MapCaseList> = ApiResult.Success(MapCaseList(CASES, partial = false))
        var casesGate: CompletableDeferred<Unit>? = null
        var casesCalls = 0
        val petCalls = mutableListOf<Long>()
        val petGates = mutableMapOf<Long, CompletableDeferred<Unit>>()
        var petFails = false

        override suspend fun getCases(): ApiResult<MapCaseList> {
            casesCalls++
            casesGate?.await()
            return casesResult
        }

        override suspend fun getPetPreview(petId: Long): ApiResult<MapPetPreview> {
            petCalls += petId
            petGates[petId]?.await()
            return if (petFails) ApiResult.Failure(ApiError.Network) else ApiResult.Success(pet("Mascota $petId"))
        }
    }
}
