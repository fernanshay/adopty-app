package com.adopty.app.data.repository

import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.data.remote.FeedApi
import com.adopty.app.data.remote.PetApi
import com.adopty.app.domain.model.FeedFilter
import com.adopty.app.domain.model.FeedPage
import com.adopty.app.domain.model.PostType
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
import java.util.concurrent.CopyOnWriteArrayList

/** Spec 01 en S2 (F1): combina publicaciones + mascotas + reportes del backend real. */
class RemoteFeedRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var repository: RemoteFeedRepository
    private val paths = CopyOnWriteArrayList<String>()
    private val responses = mutableMapOf<String, MockResponse>()

    @Before
    fun setUp() {
        server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val target = request.target
                paths += target
                return responses[target] ?: MockResponse.Builder().code(404).build()
            }
        }
        server.start()
        val json = Json { ignoreUnknownKeys = true }
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        repository = RemoteFeedRepository(retrofit.create(FeedApi::class.java), retrofit.create(PetApi::class.java))

        respond("/api/publications/type?publicationType=ADOPTION", """[
            {"title":"Canela","detail":"Cariñosa","publicationDate":"2026-11-15T10:00:00","publicationType":"ADOPTION","petId":1},
            {"title":"Rocky","detail":"Tranquilo","publicationDate":"2026-11-17T10:00:00","publicationType":"ADOPTION","petId":2}
        ]""")
        respond("/api/pets/1", pet(1, "Canela"))
        respond("/api/pets/2", pet(2, "Rocky"))
        val reports = """[
            {"idReport":9,"title":"Perdido","description":"Collar rojo","location":"Surco","type":"LOST","reportDate":"2026-11-16T10:00:00","photos":[]}
        ]"""
        respond("/api/reports/type?type=LOST", reports)
        respond("/api/reports/type?type=FOUND", "[]")
    }

    @After
    fun tearDown() = server.close()

    @Test
    fun FEED_CA01_todosCombinaPublicacionesYReportesOrdenadosDelMasReciente() = runTest {
        val page = (repository.getFeed(FeedFilter.ALL, page = 0) as ApiResult.Success).data

        assertEquals(listOf("ADOPTION-2", "REPORT-9", "ADOPTION-1"), page.posts.map { it.key })
        assertEquals("Rocky", page.posts[0].pet.name)
        assertEquals(0, page.page)
        assertFalse(page.hasMore) // el backend no pagina: una sola página
    }

    @Test
    fun FEED_CA05_enAdopcionSoloPideLasPublicacionesYSusMascotas() = runTest {
        val page = (repository.getFeed(FeedFilter.ADOPTION, page = 0) as ApiResult.Success).data

        assertTrue(page.posts.all { it.type == PostType.ADOPTION })
        assertEquals(2, page.posts.size)
        assertFalse(paths.any { it.startsWith("/api/reports") })
    }

    @Test
    fun FEED_CA05_perdidosYRescatadosUsanElFiltroDeReportesDelBackend() = runTest {
        val lost = (repository.getFeed(FeedFilter.LOST, page = 0) as ApiResult.Success).data
        val found = (repository.getFeed(FeedFilter.FOUND, page = 0) as ApiResult.Success).data

        assertEquals(listOf("REPORT-9"), lost.posts.map { it.key })
        assertTrue(found.posts.isEmpty())
        assertFalse(paths.any { it.startsWith("/api/publications") })
    }

    @Test
    fun FEED_CA07_paginasSiguientesVienenVacias() = runTest {
        assertEquals(
            ApiResult.Success(FeedPage(emptyList(), page = 1, hasMore = false)),
            repository.getFeed(FeedFilter.ALL, page = 1),
        )
    }

    @Test
    fun publicacionCuyaMascotaYaNoExiste_seOmite() = runTest {
        responses.remove("/api/pets/1") // el dispatcher responde 404

        val page = (repository.getFeed(FeedFilter.ADOPTION, page = 0) as ApiResult.Success).data

        assertEquals(listOf("ADOPTION-2"), page.posts.map { it.key })
    }

    @Test
    fun FEED_CA03_errorDelServidorDevuelveFailure() = runTest {
        respond("/api/reports/type?type=LOST", "", code = 500)

        val result = repository.getFeed(FeedFilter.ALL, page = 0)

        assertTrue(result is ApiResult.Failure && result.error is ApiError.Http)
    }

    @Test
    fun FEED_CA06_elMeGustaSeRecuerdaEnMemoriaHastaQueExistaF2() = runTest {
        val post = (repository.getFeed(FeedFilter.ALL, page = 0) as ApiResult.Success).data.posts.first()

        assertEquals(ApiResult.Success(Unit), repository.setLiked(post, liked = true))

        val again = (repository.getFeed(FeedFilter.ALL, page = 0) as ApiResult.Success).data.posts.first()
        assertTrue(again.likedByMe)
        assertEquals(1, again.likeCount)
    }

    private fun respond(target: String, body: String, code: Int = 200) {
        responses[target] = MockResponse.Builder().code(code).body(body).build()
    }

    private fun pet(id: Int, name: String) = """{"idPet":$id,"name":"$name","breed":"Mestiza","age":3,"weight":10.0,
        "description":"x","vaccinated":true,"sterilized":false,"goodWithChildren":true,"goodWithOtherPets":true,
        "healthCondition":null,"specie":"DOG","gender":"MALE","petStatus":"AVAILABLE","idealHousing":"HOUSE",
        "energyLevel":"LOW","createdAt":"2026-11-01T00:00:00","photos":[]}"""

    @Test
    fun FEED_CA01_todosPideReportesPerdidosYEncontradosPorqueYaNoExisteLaListaCompleta() = runTest {
        repository.getFeed(FeedFilter.ALL, page = 0)

        assertTrue(paths.contains("/api/reports/type?type=LOST"))
        assertTrue(paths.contains("/api/reports/type?type=FOUND"))
        assertFalse("`GET /api/reports` ya no existe en el backend", paths.contains("/api/reports"))
    }

    @Test
    fun FEED_CA01_todosMezclaReportesPerdidosYEncontradosOrdenadosPorFecha() = runTest {
        respond(
            "/api/reports/type?type=FOUND",
            """[{"idReport":12,"title":"Gato encontrado","description":"Siamés","location":"Surco","type":"FOUND","status":"OPEN","reportDate":"2026-11-18T10:00:00","photos":[]}]""",
        )

        val page = (repository.getFeed(FeedFilter.ALL, page = 0) as ApiResult.Success).data

        // 18 nov (reporte 12) > 17 nov (adopción 2) > 16 nov (reporte 9) > 15 nov (adopción 1)
        assertEquals(listOf("REPORT-12", "ADOPTION-2", "REPORT-9", "ADOPTION-1"), page.posts.map { it.key })
    }

    @Test
    fun FEED_CA01_losReportesCerradosYaNoSeMuestran() = runTest {
        respond(
            "/api/reports/type?type=LOST",
            """[
                {"idReport":9,"title":"Perdido","description":"x","location":"Surco","type":"LOST","status":"OPEN","reportDate":"2026-11-16T10:00:00","photos":[]},
                {"idReport":11,"title":"Ya apareció","description":"x","location":"Surco","type":"LOST","status":"CLOSED","reportDate":"2026-11-17T10:00:00","photos":[]}
            ]""",
        )

        val page = (repository.getFeed(FeedFilter.LOST, page = 0) as ApiResult.Success).data

        assertEquals(listOf("REPORT-9"), page.posts.map { it.key })
    }

    @Test
    fun FEED_CA01_unReporteSinEstadoDeUnBackendAnteriorSeConsideraAbierto() = runTest {
        // El `setUp` responde un reporte sin `status`.
        val page = (repository.getFeed(FeedFilter.LOST, page = 0) as ApiResult.Success).data

        assertEquals(listOf("REPORT-9"), page.posts.map { it.key })
    }

    @Test
    fun FEED_CA01_laUbicacionDeLaPublicacionSeMuestraComoDistrito() = runTest {
        respond(
            "/api/publications/type?publicationType=ADOPTION",
            """[{"title":"Canela","detail":"Cariñosa","location":"Miraflores","latitude":-12.12,"longitude":-77.03,
                "publicationDate":"2026-11-15T10:00:00","publicationType":"ADOPTION","petId":1}]""",
        )

        val post = (repository.getFeed(FeedFilter.ADOPTION, page = 0) as ApiResult.Success).data.posts.single()

        assertEquals("Miraflores", post.district)
    }
}
