package com.adopty.app.core.session

import app.cash.turbine.test
import com.adopty.app.domain.model.Role
import com.adopty.app.testutil.FakeSessionRepository
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/** AUTH_CA05 (cabecera Bearer) y AUTH_CA06 (401 → se borra la sesión y se avisa). */
class AuthInterceptorTest {

    private lateinit var server: MockWebServer
    private lateinit var client: OkHttpClient
    private val sessions = FakeSessionRepository()
    private val events = SessionEvents()

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        client = OkHttpClient.Builder().addInterceptor(AuthInterceptor(sessions, events)).build()
    }

    @After
    fun tearDown() = server.close()

    private fun signIn() {
        sessions.session = Session(token = "tok123", role = Role.USER, expiresAtMillis = Long.MAX_VALUE)
    }

    private fun get(path: String): Int =
        client.newCall(Request.Builder().url(server.url(path)).build()).execute().use { it.code }

    private fun post(path: String): Int =
        client.newCall(
            Request.Builder().url(server.url(path))
                .post(ByteArray(0).toRequestBody()).build(),
        ).execute().use { it.code }

    private fun respond(code: Int) = server.enqueue(MockResponse.Builder().code(code).build())

    @Test
    fun AUTH_CA05_conSesionAgregaLaCabeceraBearer() {
        signIn()
        respond(200)

        get("/api/reports")

        assertEquals("Bearer tok123", server.takeRequest().headers["Authorization"])
    }

    @Test
    fun AUTH_CA05_sinSesionNoAgregaCabecera() {
        respond(200)

        get("/api/reports")

        assertNull(server.takeRequest().headers["Authorization"])
    }

    @Test
    fun AUTH_CA05_loginYRegistroNuncaLlevanElToken() {
        signIn()
        respond(200)
        respond(201)

        post("/api/auth/login")
        post("/api/users")

        assertNull(server.takeRequest().headers["Authorization"])
        assertNull(server.takeRequest().headers["Authorization"])
    }

    @Test
    fun AUTH_CA06_un401EnUnEndpointNormalBorraLaSesionYAvisa() = runTest {
        signIn()
        respond(401)

        events.expired.test {
            assertEquals(401, get("/api/adoption-requests/mine"))

            awaitItem()
            assertNull(sessions.session)
            assertEquals(1, sessions.clearCalls)
        }
    }

    @Test
    fun AUTH_CA06_un401SinSesionTambienPideIngresar() = runTest {
        respond(401)

        events.expired.test {
            get("/api/adoption-requests/mine")

            awaitItem()
        }
    }

    @Test
    fun AUTH_CA03_un401DelLoginSonCredencialesIncorrectasNoSesionVencida() = runTest {
        signIn()
        respond(401)

        events.expired.test {
            assertEquals(401, post("/api/auth/login"))

            expectNoEvents()
            assertNotNull(sessions.session)
            assertEquals(0, sessions.clearCalls)
        }
    }

    @Test
    fun AUTH_CA06_unaRespuestaExitosaNoTocaLaSesion() = runTest {
        signIn()
        respond(200)

        events.expired.test {
            get("/api/reports")

            expectNoEvents()
            assertNotNull(sessions.session)
        }
    }
}
