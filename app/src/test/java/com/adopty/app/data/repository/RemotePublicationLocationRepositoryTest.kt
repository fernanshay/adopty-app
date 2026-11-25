package com.adopty.app.data.repository

import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.data.remote.FeedApi
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import org.junit.After
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/** La ubicación sale de las publicaciones de adopción activas (spec 02, PET_CA08 y CA09). */
class RemotePublicationLocationRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var repository: RemotePublicationLocationRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(Json { ignoreUnknownKeys = true }.asConverterFactory("application/json".toMediaType()))
            .build()
        repository = RemotePublicationLocationRepository(retrofit.create(FeedApi::class.java))
    }

    @After
    fun tearDown() = server.close()

    private fun reply(code: Int, body: String) =
        server.enqueue(MockResponse.Builder().code(code).body(body).addHeader("Content-Type", "application/json").build())

    private val list =
        """[{"petId":1,"location":"Surco"},{"petId":5,"location":"  Miraflores  "},{"petId":6,"location":"  "}]"""

    @Test
    fun PET_CA08_devuelveElTextoRecortadoDeLaPublicacionDeEsaMascota() = runTest {
        reply(200, list)

        val result = repository.locationOf(5)

        assertEquals("/api/publications/type?publicationType=ADOPTION", server.takeRequest(1, TimeUnit.SECONDS)!!.target)
        assertEquals(ApiResult.Success("Miraflores"), result)
    }

    @Test
    fun PET_CA09_sinPublicacionOConTextoVacioNoHayUbicacion() = runTest {
        reply(200, list)
        reply(200, list)

        assertEquals(ApiResult.Success(null), repository.locationOf(99))
        assertEquals(ApiResult.Success(null), repository.locationOf(6))
    }

    @Test
    fun PET_CA09_unErrorDelServidorSeDevuelveComoFallo() = runTest {
        reply(500, "{}")

        val error = (repository.locationOf(5) as ApiResult.Failure).error

        assertTrue(error is ApiError.Http)
    }
}
