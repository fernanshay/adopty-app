package com.adopty.app.data.repository

import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.data.remote.UserApi
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.HousingType
import com.adopty.app.domain.model.ProfileUpdate
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import org.junit.After
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/** U2 `PUT /api/users/me` contra un servidor simulado (spec 05). */
class RemoteUserRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var users: RemoteUserRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        // Igual que NetworkModule: los nulos no se envían.
        val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        users = RemoteUserRepository(retrofit.create(UserApi::class.java))
    }

    @After
    fun tearDown() = server.close()

    private fun reply(code: Int, body: String) =
        server.enqueue(MockResponse.Builder().code(code).body(body).addHeader("Content-Type", "application/json").build())

    private val update = ProfileUpdate(
        firstName = "Ana", lastName = "Torres", phone = null, hoursAwayPerDay = 0,
        hasChildren = false, hasOtherPets = false, housingType = HousingType.HOUSE, activityLevel = ActivityLevel.LOW,
    )

    @Test
    fun PROF_CA05_guardarHaceUnPutConElPerfilCompletoYDevuelveElResultado() = runTest {
        reply(
            200,
            """{"firstName":"Ana","lastName":"Torres","email":"ana@mail.com","hoursAwayPerDay":0,"hasChildren":false,
               "hasOtherPets":false,"housingType":"HOUSE","activityLevel":"LOW"}""",
        )

        val result = users.update(update)

        val request = server.takeRequest(1, TimeUnit.SECONDS)!!
        assertEquals("PUT", request.method)
        assertEquals("/api/users/me", request.target)
        // PROF_CA08: sin teléfono no se envía el campo; los `false` y el 0 sí viajan.
        assertEquals(
            """{"firstName":"Ana","lastName":"Torres","hoursAwayPerDay":0,"hasChildren":false,"hasOtherPets":false,"housingType":"HOUSE","activityLevel":"LOW"}""",
            request.body?.utf8(),
        )
        val profile = (result as ApiResult.Success).data
        assertEquals(HousingType.HOUSE, profile.housingType)
        assertEquals("ana@mail.com", profile.email)
    }

    @Test
    fun PROF_CA09_un400LlegaConSusValidaciones() = runTest {
        reply(400, """{"status":400,"error":"Bad Request","message":"Datos inválidos","validations":{"phone":"Teléfono inválido"}}""")

        val error = (users.update(update) as ApiResult.Failure).error as ApiError.Http

        assertEquals(mapOf("phone" to "Teléfono inválido"), error.validations)
    }

    @Test
    fun PROF_CA09_sinServidorEsErrorDeRed() = runTest {
        server.close()

        assertEquals(ApiResult.Failure(ApiError.Network), users.update(update))
    }
}
