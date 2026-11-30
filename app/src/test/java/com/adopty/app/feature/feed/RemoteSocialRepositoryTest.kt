package com.adopty.app.feature.feed

import com.adopty.app.core.network.ApiError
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
import java.util.concurrent.CopyOnWriteArrayList

class RemoteSocialRepositoryTest {

    private val server = MockWebServer()
    private lateinit var repository: RemoteSocialRepository
    private val requests = CopyOnWriteArrayList<String>()
    private val responses = mutableMapOf<String, MockResponse>()

    @Before
    fun setUp() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val key = "${request.method} ${request.target}"
                requests += key
                return responses[key] ?: MockResponse.Builder().code(500).build()
            }
        }
        server.start()
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(Json { ignoreUnknownKeys = true }.asConverterFactory("application/json".toMediaType()))
            .build()
        repository = RemoteSocialRepository(retrofit.create(SocialApi::class.java))
    }

    @After
    fun tearDown() = server.close()

    private fun respond(request: String, body: String = "", code: Int = 200) {
        responses[request] = MockResponse.Builder().code(code).body(body).build()
    }

    @Test
    fun SOC_CA01_mapeaLosContadoresPorMascota() = runTest {
        respond(
            "GET /api/publications/type?publicationType=ADOPTION",
            """[{"idPublication":7,"petId":2,"likesCount":3,"commentsCount":1,"likedByCurrentUser":true,"title":"x"}]""",
        )

        val result = repository.getSocialByPet() as ApiResult.Success

        assertEquals(mapOf(2L to PostSocial(7, 3, 1, true)), result.data)
    }

    @Test
    fun SOC_CA02_usaPostYDeleteYToleraLoYaHecho() = runTest {
        respond("POST /api/publications/7/like", code = 409)
        respond("DELETE /api/publications/7/like", code = 204)

        assertTrue(repository.setLiked(7, true) is ApiResult.Success)
        assertTrue(repository.setLiked(7, false) is ApiResult.Success)
        assertEquals(listOf("POST /api/publications/7/like", "DELETE /api/publications/7/like"), requests.toList())
    }

    @Test
    fun SOC_CA02_otroErrorEsFallo() = runTest {
        respond("POST /api/publications/7/like", code = 403)

        val result = repository.setLiked(7, true) as ApiResult.Failure

        assertEquals(403, (result.error as ApiError.Http).status)
    }

    @Test
    fun SOC_CA03_y_CA04_listaYCreaComentarios() = runTest {
        val comment = """{"idComment":1,"userId":4,"firstName":"Ana","lastName":"Ruiz","content":"Hola"}"""
        respond("GET /api/publications/7/comments", "[$comment]")
        respond("POST /api/publications/7/comments", comment, code = 201)

        val expected = Comment(1, "Ana Ruiz", "Hola")
        assertEquals(ApiResult.Success(listOf(expected)), repository.getComments(7))
        assertEquals(ApiResult.Success(expected), repository.addComment(7, "Hola"))
    }
}
