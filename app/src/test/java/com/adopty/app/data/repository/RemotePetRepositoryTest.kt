package com.adopty.app.data.repository

import com.adopty.app.feature.feed.FakeFavoritesRepository
import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.data.remote.CompatibilityApi
import com.adopty.app.data.remote.PetApi
import com.adopty.app.domain.model.Compatibility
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

/** Spec 02 en S2: P1 real; similares con `/api/pets/status`; P2 y P4 siguen en Fake. */
class RemotePetRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var repository: RemotePetRepository
    private val favorites = FakeFavoritesRepository()
    private val responses = mutableMapOf<String, MockResponse>()

    @Before
    fun setUp() {
        server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse =
                responses[request.target] ?: MockResponse.Builder().code(404)
                    .body("""{"status":404,"error":"Not Found","message":"Mascota no encontrada"}""").build()
        }
        server.start()
        val json = Json { ignoreUnknownKeys = true }
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        repository = RemotePetRepository(
            petApi = retrofit.create(PetApi::class.java),
            compatibilityApi = retrofit.create(CompatibilityApi::class.java),
            favorites = favorites,
        )

        respond("/api/pets/1", pet(1, "Canela", "DOG"))
        respond(
            "/api/pets/status?petStatus=AVAILABLE",
            "[" + listOf(
                pet(1, "Canela", "DOG"), pet(2, "Rocky", "DOG"), pet(3, "Pelusa", "CAT"),
                pet(4, "Buddy", "DOG"), pet(5, "Toby", "DOG"), pet(6, "Luna", "DOG"),
                pet(7, "Max", "DOG"), pet(8, "Kira", "DOG"),
            ).joinToString(",") + "]",
        )
    }

    @After
    fun tearDown() = server.close()

    @Test
    fun PET_CA01_obtieneLaMascotaDelBackend() = runTest {
        val pet = (repository.getPet(1) as ApiResult.Success).data

        assertEquals(1L, pet.id)
        assertEquals("Canela", pet.name)
    }

    @Test
    fun PET_CA01_mascotaInexistenteDevuelve404ConElMensajeDelBackend() = runTest {
        assertEquals(
            ApiResult.Failure(ApiError.Http(404, "Mascota no encontrada")),
            repository.getPet(99),
        )
    }

    @Test
    fun PET_CA07_similaresSonDisponiblesDeLaMismaEspecieSinLaActualYMaximo6() = runTest {
        val similar = (repository.getSimilarPets(1) as ApiResult.Success).data

        assertEquals(listOf(2L, 4L, 5L, 6L, 7L, 8L), similar.map { it.id })
    }

    @Test
    fun PET_CA02_laCompatibilidadSePideAlBackendConElIdDeLaMascota() = runTest {
        respond(
            "/api/compatibility/1",
            """{"score":87,"reason":"Vives en departamento y Canela es tranquila.","recommendation":"Pasea 2 veces al día."}""",
        )

        val result = repository.getCompatibility(1)

        assertEquals(
            ApiResult.Success(Compatibility(87, "Vives en departamento y Canela es tranquila.", "Pasea 2 veces al día.")),
            result,
        )
    }

    @Test
    fun PET_CA02_unAlbergueNoPuedeVerLaCompatibilidad() = runTest {
        respond("/api/compatibility/1", """{"status":403,"error":"Forbidden","message":"Acceso denegado"}""", code = 403)

        assertEquals(ApiResult.Failure(ApiError.Http(403, "Acceso denegado")), repository.getCompatibility(1))
    }

    @Test
    fun PET_CA02_siLaIaDelBackendFallaSeDevuelveElError() = runTest {
        respond(
            "/api/compatibility/1",
            """{"status":503,"error":"Service Unavailable","message":"El servicio de IA no esta disponible"}""",
            code = 503,
        )

        assertEquals(
            ApiResult.Failure(ApiError.Http(503, "El servicio de IA no esta disponible")),
            repository.getCompatibility(1),
        )
    }

    @Test
    fun PET_CA02_unaRespuestaSinPuntajeEsInesperada() = runTest {
        respond("/api/compatibility/1", """{"reason":"x","recommendation":"y"}""")

        assertEquals(ApiResult.Failure(ApiError.Unexpected), repository.getCompatibility(1))
    }

    @Test
    fun FAV_CA05_laFichaLeeYGuardaElFavorito() = runTest {
        assertEquals(ApiResult.Success(Unit), repository.setFavorite(1, favorite = true))
        assertEquals(true, (repository.getPet(1) as ApiResult.Success).data.isFavorite)
    }

    private fun respond(target: String, body: String, code: Int = 200) {
        responses[target] = MockResponse.Builder().code(code).body(body).build()
    }

    private fun pet(id: Int, name: String, specie: String) = """{"idPet":$id,"name":"$name","breed":"Mestiza",
        "age":3,"weight":10.0,"description":"x","vaccinated":true,"sterilized":false,"goodWithChildren":true,
        "goodWithOtherPets":true,"healthCondition":null,"specie":"$specie","gender":"MALE","petStatus":"AVAILABLE",
        "idealHousing":"HOUSE","energyLevel":"LOW","createdAt":"2026-11-01T00:00:00","photos":[]}"""
}
