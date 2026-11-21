package com.adopty.app.data.repository

import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.core.session.Session
import com.adopty.app.data.remote.AuthApi
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.HousingType
import com.adopty.app.domain.model.NewAccount
import com.adopty.app.domain.model.RegisterOutcome
import com.adopty.app.domain.model.Role
import com.adopty.app.testutil.FakeSessionRepository
import com.adopty.app.testutil.fakeJwt
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/** A1 (`POST /api/users`) y A2 (`POST /api/auth/login`) con MockWebServer. `expiresIn` viene en segundos. */
class RemoteAuthRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var repository: RemoteAuthRepository
    private val sessions = FakeSessionRepository()
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
    private val clock = Clock.fixed(Instant.ofEpochSecond(1_000), ZoneOffset.UTC)
    private val token = fakeJwt("""{"sub":"7","role":"SHELTER"}""")

    private val account = NewAccount(
        firstName = "Mariana", lastName = "Gómez", email = "mariana@mail.com", phone = null,
        password = "secreta123", hoursAwayPerDay = 4, hasChildren = true, hasOtherPets = false,
        housingType = HousingType.HOUSE, activityLevel = ActivityLevel.LOW,
    )

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(AuthApi::class.java)
        repository = RemoteAuthRepository(api, sessions, clock)
    }

    @After
    fun tearDown() = server.close()

    private fun respond(code: Int, body: String = "") =
        server.enqueue(MockResponse.Builder().code(code).body(body).build())

    private fun loginOk() = respond(200, """{"tokenType":"Bearer","accessToken":"$token","expiresIn":900}""")

    @Test
    fun AUTH_CA02_loginGuardaTokenRolVencimientoYCorreo() = runTest {
        loginOk()

        val result = repository.login("mariana@mail.com", "secreta123")

        assertEquals(ApiResult.Success(Unit), result)
        // vence 900 s (no ms) después de "ahora" (1 000 s)
        assertEquals(Session(token, Role.SHELTER, expiresAtMillis = 1_900_000), sessions.session)
        assertEquals("mariana@mail.com", sessions.email)
        val body = json.parseToJsonElement(server.takeRequest().body!!.utf8()).jsonObject
        assertEquals("mariana@mail.com", body["email"]!!.jsonPrimitive.content)
        assertEquals("secreta123", body["password"]!!.jsonPrimitive.content)
    }

    @Test
    fun AUTH_CA03_loginConCredencialesIncorrectasDevuelve401SinGuardarSesion() = runTest {
        respond(401, """{"status":401,"error":"Unauthorized","message":"Credenciales inválidas o usuario deshabilitado"}""")

        val result = repository.login("mariana@mail.com", "mala")

        assertEquals(ApiResult.Failure(ApiError.Http(401, "Credenciales inválidas o usuario deshabilitado")), result)
        assertNull(sessions.session)
    }

    @Test
    fun AUTH_CA03_loginSinConexionDevuelveErrorDeRed() = runTest {
        server.close()

        assertEquals(ApiResult.Failure(ApiError.Network), repository.login("mariana@mail.com", "secreta123"))
    }

    @Test
    fun AUTH_CA09_registroCreaLaCuentaYLuegoIniciaSesionConLasMismasCredenciales() = runTest {
        respond(201, """{"firstName":"Mariana","email":"mariana@mail.com"}""")
        loginOk()

        val result = repository.register(account)

        assertEquals(ApiResult.Success(RegisterOutcome.SIGNED_IN), result)
        val register = server.takeRequest()
        assertEquals("/api/users", register.url.encodedPath)
        val body = json.parseToJsonElement(register.body!!.utf8()).jsonObject
        assertEquals("Mariana", body["firstName"]!!.jsonPrimitive.content)
        assertEquals("HOUSE", body["housingType"]!!.jsonPrimitive.content)
        assertEquals("LOW", body["activityLevel"]!!.jsonPrimitive.content)
        assertEquals("4", body["hoursAwayPerDay"]!!.jsonPrimitive.content)
        assertFalse("sin teléfono no se envía la clave", body.containsKey("phone"))
        val login = server.takeRequest()
        assertEquals("/api/auth/login", login.url.encodedPath)
        assertEquals("secreta123", json.parseToJsonElement(login.body!!.utf8()).jsonObject["password"]!!.jsonPrimitive.content)
        assertEquals(Role.SHELTER, sessions.session!!.role)
    }

    @Test
    fun AUTH_CA10_correoRepetidoDevuelve409YNoIntentaIniciarSesion() = runTest {
        respond(409, """{"status":409,"error":"Conflict","message":"El correo ya está registrado"}""")

        val result = repository.register(account)

        assertEquals(ApiResult.Failure(ApiError.Http(409, "El correo ya está registrado")), result)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun AUTH_CA10_erroresDeValidacionLlegaranPorCampo() = runTest {
        respond(
            400,
            """{"status":400,"error":"Bad Request","message":"Error de validación","validations":{"email":"Correo inválido","password":"Contraseña muy corta"}}""",
        )

        val result = repository.register(account) as ApiResult.Failure

        val error = result.error as ApiError.Http
        assertEquals(400, error.status)
        assertEquals(mapOf("email" to "Correo inválido", "password" to "Contraseña muy corta"), error.validations)
    }

    @Test
    fun AUTH_CA13_siLaCuentaSeCreaPeroElLoginFallaSeAvisaYSeGuardaElCorreo() = runTest {
        respond(201, """{"firstName":"Mariana","email":"mariana@mail.com"}""")
        respond(500, """{"status":500,"error":"Internal Server Error","message":"Error"}""")

        val result = repository.register(account)

        assertEquals(ApiResult.Success(RegisterOutcome.CREATED_BUT_NOT_SIGNED_IN), result)
        assertNull(sessions.session)
        assertEquals("mariana@mail.com", sessions.email)
    }
}
