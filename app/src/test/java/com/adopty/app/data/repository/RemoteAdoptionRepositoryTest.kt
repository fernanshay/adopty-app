package com.adopty.app.data.repository

import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.data.remote.AdoptionApi
import com.adopty.app.data.remote.UserApi
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.AdoptionRequest
import com.adopty.app.domain.model.AdoptionStatus
import com.adopty.app.domain.model.HousingType
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/** Solicitudes de adopción y perfil del usuario contra un servidor simulado (spec 07). */
class RemoteAdoptionRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var adoptions: RemoteAdoptionRepository
    private lateinit var users: RemoteUserRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(Json { ignoreUnknownKeys = true }.asConverterFactory("application/json".toMediaType()))
            .build()
        adoptions = RemoteAdoptionRepository(retrofit.create(AdoptionApi::class.java))
        users = RemoteUserRepository(retrofit.create(UserApi::class.java))
    }

    @After
    fun tearDown() = server.close()

    private fun reply(code: Int, body: String) =
        server.enqueue(MockResponse.Builder().code(code).body(body).addHeader("Content-Type", "application/json").build())

    private val created =
        """{"idAdoptionRequest":12,"adoptionRequestStatus":"PENDING","requestDate":"2026-11-20T10:00:00","idPet":5}"""

    @Test
    fun ADP_CA03_enviarHaceUnPostConSoloElIdDeLaMascota() = runTest {
        reply(201, created)

        val result = adoptions.send(5)

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/adoption-requests", request.target)
        assertEquals("""{"idPet":5}""", request.body?.utf8())
        assertEquals(ApiResult.Success(AdoptionRequest(12, 5, AdoptionStatus.PENDING)), result)
    }

    @Test
    fun ADP_CA05_unConflictoLlegaConSuMensaje() = runTest {
        reply(409, """{"status":409,"error":"Conflict","message":"Ya existe una solicitud de adopción para esta mascota y publicación"}""")

        val result = adoptions.send(5) as ApiResult.Failure

        assertEquals(409, (result.error as ApiError.Http).status)
    }

    @Test
    fun ADP_CA06_sinPublicacionActivaLlegaUn404() = runTest {
        reply(404, """{"status":404,"error":"Not Found","message":"La mascota no tiene publicación activa"}""")

        assertEquals(404, ((adoptions.send(5) as ApiResult.Failure).error as ApiError.Http).status)
    }

    @Test
    fun ADP_CA06_unAlbergueRecibeUn403() = runTest {
        reply(403, """{"status":403,"error":"Forbidden","message":"Acceso denegado"}""")

        assertEquals(403, ((adoptions.send(5) as ApiResult.Failure).error as ApiError.Http).status)
    }

    @Test
    fun ADP_CA07_misSolicitudesSePidenConGetMine() = runTest {
        reply(
            200,
            """[$created,{"idAdoptionRequest":13,"adoptionRequestStatus":"REJECTED","requestDate":"2026-11-19T09:00:00","idPet":8}]""",
        )

        val result = adoptions.mine()

        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/adoption-requests/mine", request.target)
        assertEquals(
            ApiResult.Success(
                listOf(AdoptionRequest(12, 5, AdoptionStatus.PENDING), AdoptionRequest(13, 8, AdoptionStatus.REJECTED)),
            ),
            result,
        )
    }

    @Test
    fun ADP_CA07_sinSolicitudesEsUnaListaVacia() = runTest {
        reply(200, "[]")

        assertEquals(ApiResult.Success(emptyList<AdoptionRequest>()), adoptions.mine())
    }

    @Test
    fun ADP_CA03_unaRespuestaSinFormatoEsInesperada() = runTest {
        reply(201, """{"idAdoptionRequest":12}""")

        assertEquals(ApiResult.Failure(ApiError.Unexpected), adoptions.send(5))
    }

    @Test
    fun ADP_CA01_elPerfilSePideConGetUsersMe() = runTest {
        reply(
            200,
            """{"firstName":"Ana","lastName":"Torres","email":"ana@mail.com","phone":"987654321","hoursAwayPerDay":4,
               "hasChildren":false,"hasOtherPets":true,"housingType":"APARTMENT","activityLevel":"MEDIUM",
               "registrationDate":"2026-11-01T00:00:00"}""",
        )

        val result = users.me() as ApiResult.Success

        assertEquals("/api/users/me", server.takeRequest().target)
        assertEquals("Ana Torres", result.data.fullName)
        assertEquals(HousingType.APARTMENT, result.data.housingType)
        assertEquals(ActivityLevel.MEDIUM, result.data.activityLevel)
        assertTrue(result.data.hasOtherPets)
    }

    @Test
    fun ADP_CA02_siElPerfilFallaSeDevuelveElError() = runTest {
        reply(401, """{"status":401,"error":"Unauthorized","message":"Token inválido"}""")

        assertEquals(401, ((users.me() as ApiResult.Failure).error as ApiError.Http).status)
    }
}
