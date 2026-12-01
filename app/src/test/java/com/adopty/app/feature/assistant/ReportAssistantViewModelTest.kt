package com.adopty.app.feature.assistant

import com.adopty.app.core.location.LocationProvider
import com.adopty.app.core.location.LocationResult
import com.adopty.app.core.location.LocationStatus
import com.adopty.app.domain.model.GeoPoint
import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.domain.model.ReportType
import com.adopty.app.testutil.FakeImageCompressor
import com.adopty.app.testutil.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ReportAssistantViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val point = GeoPoint(-12.1, -77.0)
    private var locationResult: LocationResult = LocationResult.Found(point)
    private val viewModel = ReportAssistantViewModel(
        object : LocationProvider {
            override suspend fun currentLocation() = locationResult
        },
        object : PhotoAnalysisRepository {
            override suspend fun analyze(photo: ByteArray, mimeType: String) = ApiResult.Failure(ApiError.Network)
        },
        FakeImageCompressor(),
    )

    private val state get() = viewModel.uiState.value

    private fun answerUpToLocation() {
        viewModel.onType(ReportType.FOUND)
        viewModel.onHealth(Health.INJURED)
        viewModel.onCollar(Collar.NO)
        viewModel.onTime(SeenTime.TODAY)
        viewModel.onUrgency(Urgency.HIGH)
    }

    @Test
    fun ASIS_CA01_cadaRespuestaAvanzaALaSiguientePregunta() {
        assertEquals(AssistantStep.TYPE, state.step)
        viewModel.onCollar(Collar.YES) // no es la pregunta actual
        assertEquals(AssistantStep.TYPE, state.step)

        answerUpToLocation()

        assertEquals(AssistantStep.LOCATION, state.step)
        assertEquals(Health.INJURED, state.health)
        assertEquals(Urgency.HIGH, state.urgency)
    }

    @Test
    fun ASIS_CA02_laUbicacionPideUnaReferencia() = runTest {
        answerUpToLocation()
        viewModel.onPlaceConfirmed()
        assertEquals(AssistantStep.LOCATION, state.step)

        viewModel.onLocationRequested()
        viewModel.onPlaceChange("Parque Kennedy")
        viewModel.onPlaceConfirmed()

        assertEquals(point, state.point)
        assertEquals(LocationStatus.Obtained, state.locationStatus)
        assertEquals(AssistantStep.PHOTO, state.step)
    }

    @Test
    fun ASIS_CA02_siNoHayUbicacionSeInforma() = runTest {
        locationResult = LocationResult.Unavailable

        viewModel.onLocationRequested()

        assertEquals(LocationStatus.Unavailable, state.locationStatus)
    }

    @Test
    fun ASIS_CA03_sinFotoNoTermina() {
        answerUpToLocation()
        viewModel.onPlaceChange("Parque")
        viewModel.onPlaceConfirmed()

        viewModel.onPhotosConfirmed()

        assertEquals(AssistantStep.PHOTO, state.step)
    }

    @Test
    fun ASIS_CA04_precargaElFormularioConLasRespuestas() = runTest {
        answerUpToLocation()
        viewModel.onLocationRequested()
        viewModel.onPlaceChange("  Parque Kennedy ")

        val form = viewModel.prefill("Mascota encontrada", listOf("Salud: Herida", "Collar: No")).form

        assertEquals(ReportType.FOUND, form.type)
        assertEquals("Mascota encontrada", form.title)
        assertEquals("Salud: Herida\nCollar: No", form.description)
        assertEquals("Parque Kennedy", form.location)
        assertEquals(point, form.point)
    }

    @Test
    fun ASIS_CA05_empezarDeNuevoBorraLasRespuestas() {
        answerUpToLocation()

        viewModel.restart()

        assertEquals(AssistantUiState(), state)
    }
}
