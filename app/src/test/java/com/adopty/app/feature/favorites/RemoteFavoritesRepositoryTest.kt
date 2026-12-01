package com.adopty.app.feature.favorites

import com.adopty.app.core.network.ApiResult
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.MediaType.Companion.toMediaType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class RemoteFavoritesRepositoryTest {

    private val server = MockWebServer()
    private lateinit var repository: RemoteFavoritesRepository
    private val responses = mutableMapOf<String, MockResponse>()

    @Before
    fun setUp() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse =
                responses["${request.method} ${request.target}"] ?: MockResponse.Builder().code(500).build()
        }
        server.start()
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(Json { ignoreUnknownKeys = true }.asConverterFactory("application/json".toMediaType()))
            .build()
        repository = RemoteFavoritesRepository(retrofit.create(FavoritesApi::class.java))
    }

    @After
    fun tearDown() = server.close()

    private fun respond(request: String, body: String = "", code: Int = 200) {
        responses[request] = MockResponse.Builder().code(code).body(body).build()
    }

    @Test
    fun FAV_CA02_y_CA03_combinaActivasYCerradas() = runTest {
        respond(
            "GET /api/favorites/mine",
            """[{"idFavorite":1,"idPublication":7,"publicationStatus":true},
                {"idFavorite":2,"idPublication":8,"publicationStatus":false}]""",
        )
        respond(
            "GET /api/publications/type?publicationType=ADOPTION",
            """[{"idPublication":7,"petId":2,"petName":"Canela","location":"Surco","primaryPhotoUrl":"http://f/1.jpg"}]""",
        )
        respond("GET /api/publications/8", """{"idPublication":8,"petId":3,"petName":"Rocky"}""")

        val result = repository.getFavorites() as ApiResult.Success

        assertEquals(
            listOf(
                FavoriteItem(7, 2, "Canela", "Surco", "http://f/1.jpg", available = true),
                FavoriteItem(8, 3, "Rocky", null, null, available = false),
            ),
            result.data,
        )
    }

    @Test
    fun FAV_CA01_guardarYQuitarToleranLoYaHecho() = runTest {
        respond("POST /api/favorites/7", code = 409)
        respond("DELETE /api/favorites/7", code = 204)

        assertTrue(repository.setSaved(7, true) is ApiResult.Success)
        assertTrue(repository.setSaved(7, false) is ApiResult.Success)
    }

    @Test
    fun FAV_CA05_resuelveLaPublicacionDeLaMascota() = runTest {
        respond("GET /api/favorites/mine", """[{"idPublication":7,"publicationStatus":true}]""")
        respond("GET /api/publications/type?publicationType=ADOPTION", """[{"idPublication":7,"petId":2}]""")
        respond("POST /api/favorites/7", code = 201)

        assertEquals(ApiResult.Success(true), repository.isPetSaved(2))
        assertEquals(ApiResult.Success(false), repository.isPetSaved(3))
        assertTrue(repository.setPetSaved(2, true) is ApiResult.Success)
        assertTrue(repository.setPetSaved(3, true) is ApiResult.Failure)
    }

    @Test
    fun FAV_CA01_unErrorDelServidorEsFallo() = runTest {
        assertTrue(repository.setSaved(9, true) is ApiResult.Failure)
    }
}
