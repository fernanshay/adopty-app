package com.adopty.app.feature.assistant

import android.net.Uri
import com.adopty.app.core.location.LocationProvider
import com.adopty.app.core.location.LocationResult
import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.testutil.FakeImageCompressor
import com.adopty.app.testutil.MainDispatcherRule
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** HU-09: la foto elegida en el asistente se analiza con IA y el resultado se revisa antes de usarlo. */
class PhotoAnalysisTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private var result: ApiResult<PhotoTraits> =
        ApiResult.Success(PhotoTraits("Perro", "Adulto", "Grande", "Dorado", "Se ve saludable", "No"))
    private var calls = 0

    private fun viewModel(compressor: FakeImageCompressor = FakeImageCompressor()) = ReportAssistantViewModel(
        object : LocationProvider {
            override suspend fun currentLocation(): LocationResult = LocationResult.Unavailable
        },
        object : PhotoAnalysisRepository {
            override suspend fun analyze(photo: ByteArray, mimeType: String): ApiResult<PhotoTraits> {
                calls++
                return result
            }
        },
        compressor,
    )

    @Test
    fun IA_CA01_alElegirLaFotoSeAnaliza() = runTest {
        val viewModel = viewModel()

        viewModel.onPhotosPicked(listOf(mockk<Uri>()))

        assertEquals(PhotoAnalysis.Done((result as ApiResult.Success).data), viewModel.uiState.value.analysis)
        assertEquals(1, calls)
    }

    @Test
    fun IA_CA02_siElAnalisisFallaSeAvisaYSePuedeSeguir() = runTest {
        result = ApiResult.Failure(ApiError.Network)
        val viewModel = viewModel()

        viewModel.onPhotosPicked(listOf(mockk<Uri>()))

        assertEquals(PhotoAnalysis.Failed, viewModel.uiState.value.analysis)
        assertEquals(1, viewModel.uiState.value.photos.size)
    }

    @Test
    fun IA_CA02_unaFotoIlegibleNoRompeElAsistente() = runTest {
        val viewModel = viewModel(FakeImageCompressor(failOnCall = 1))

        viewModel.onPhotosPicked(listOf(mockk<Uri>()))

        assertEquals(PhotoAnalysis.Failed, viewModel.uiState.value.analysis)
        assertEquals(0, calls)
    }

    @Test
    fun IA_CA03_quitarLaFotoBorraSuAnalisis() = runTest {
        val viewModel = viewModel()
        val photo = mockk<Uri>()
        viewModel.onPhotosPicked(listOf(photo))

        viewModel.onPhotoRemoved(photo)

        assertEquals(PhotoAnalysis.None, viewModel.uiState.value.analysis)
    }

    @Test
    fun IA_CA04_losValoresDelBackendSeMuestranEnEspanol() {
        val traits = PhotoAnalysisDto("DOG", "ADULT", "LARGE", "BLACK_AND_WHITE", "HEALTHY", false).toTraits()

        assertEquals(PhotoTraits("Perro", "Adulto", "Grande", "Negro y blanco", "Se ve saludable", "No"), traits)
    }

    @Test
    fun IA_CA04_loQueLaIaNoPudoDeterminarSeOmite() {
        val traits = PhotoAnalysisDto("UNKNOWN", "UNKNOWN", "UNKNOWN", "UNKNOWN", null, null).toTraits()

        assertEquals(PhotoTraits(null, null, null, null, null, null), traits)
    }
}
