package com.adopty.app.feature.map

import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.data.remote.FeedApi
import com.adopty.app.data.remote.PetApi
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.MediaType.Companion.toMediaType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class RemoteMapCasesRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var repository: RemoteMapCasesRepository
    private val responses = mutableMapOf<String, MockResponse>()

    @Before
    fun setUp() {
        server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse =
                responses[request.target] ?: MockResponse.Builder().code(404).build()
        }
        server.start()
        val json = Json { ignoreUnknownKeys = true }
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        repository = RemoteMapCasesRepository(retrofit.create(FeedApi::class.java), retrofit.create(PetApi::class.java))

        respond(PUBLICATIONS, """[{"title":"Canela","latitude":-12.12,"longitude":-77.03,"petId":1}]""")
        respond(LOST, "[${report(9, "LOST", "OPEN")},${report(10, "LOST", "CLOSED")}]")
        respond(FOUND, "[${report(11, "FOUND", "OPEN")}]")
    }

    @After
    fun tearDown() = server.close()

    @Test
    fun MAP_CA02_juntaAdopcionesYReportesAbiertos() = runTest {
        val list = (repository.getCases() as ApiResult.Success).data

        assertEquals(setOf("ADOPTION-1", "LOST-9", "FOUND-11"), list.cases.map { it.key }.toSet())
        assertFalse(list.partial)
    }

    @Test
    fun MAP_CA08_siFallaUnaParteDevuelveElRestoYLoMarca() = runTest {
        respond(PUBLICATIONS, "{}", code = 500)

        val list = (repository.getCases() as ApiResult.Success).data

        assertEquals(setOf("LOST-9", "FOUND-11"), list.cases.map { it.key }.toSet())
        assertTrue(list.partial)
    }

    @Test
    fun MAP_CA08_siFallanTodasEsUnError() = runTest {
        listOf(PUBLICATIONS, LOST, FOUND).forEach { respond(it, "{}", code = 500) }

        val error = (repository.getCases() as ApiResult.Failure).error

        assertEquals(500, (error as ApiError.Http).status)
    }

    @Test
    fun MAP_CA04_pideLaMascotaDeLaVistaPrevia() = runTest {
        respond("/api/pets/1", """{"idPet":1,"name":"Canela","breed":"Mestiza","weight":12.5}""")

        val pet = (repository.getPetPreview(1) as ApiResult.Success).data

        assertEquals(MapPetPreview("Canela", "Mestiza", 12.5, null), pet)
    }

    @Test
    fun MAP_CA09_siLaMascotaFallaDevuelveElError() = runTest {
        val result = repository.getPetPreview(99)

        assertEquals(404, ((result as ApiResult.Failure).error as ApiError.Http).status)
    }

    private fun respond(target: String, body: String, code: Int = 200) {
        responses[target] = MockResponse.Builder()
            .code(code)
            .addHeader("Content-Type", "application/json")
            .body(body)
            .build()
    }

    private fun report(id: Int, type: String, status: String) =
        """{"idReport":$id,"title":"R$id","type":"$type","status":"$status","latitude":-12.1,"longitude":-77.0}"""

    private companion object {
        const val PUBLICATIONS = "/api/publications/type?publicationType=ADOPTION"
        const val LOST = "/api/reports/type?type=LOST"
        const val FOUND = "/api/reports/type?type=FOUND"
    }
}
