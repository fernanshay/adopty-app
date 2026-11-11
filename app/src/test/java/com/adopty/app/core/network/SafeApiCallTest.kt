package com.adopty.app.core.network

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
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
import retrofit2.http.GET

/**
 * Verifica que los errores del backend de Stefany se convierten en [ApiError].
 * Formato real (GlobalExceptionHandler): {timestamp, status, error, message, validations?}.
 */
class SafeApiCallTest {

    @Serializable
    private data class Saludo(val texto: String)

    private interface PruebaApi {
        @GET("saludo")
        suspend fun saludo(): Saludo
    }

    private lateinit var server: MockWebServer
    private lateinit var api: PruebaApi

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(Json { ignoreUnknownKeys = true }.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(PruebaApi::class.java)
    }

    @After
    fun tearDown() {
        server.close()
    }

    private fun responder(code: Int, body: String, contentType: String = "application/json") {
        server.enqueue(MockResponse.Builder().code(code).setHeader("Content-Type", contentType).body(body).build())
    }

    @Test
    fun respuestaCorrectaDevuelveSuccess() = runTest {
        responder(200, """{"texto":"hola"}""")

        val result = safeApiCall { api.saludo() }

        assertEquals(ApiResult.Success(Saludo("hola")), result)
    }

    @Test
    fun errorDeValidacionTraeMensajeYCampos() = runTest {
        responder(
            400,
            """{"timestamp":"2026-11-09T14:30:00","status":400,"error":"Bad Request",
               "message":"Error de validación","validations":{"email":"El correo no es válido"}}""",
        )

        val result = safeApiCall { api.saludo() }

        assertEquals(
            ApiResult.Failure(ApiError.Http(400, "Error de validación", mapOf("email" to "El correo no es válido"))),
            result,
        )
    }

    @Test
    fun error401SeMarcaComoNoAutorizado() = runTest {
        responder(401, """{"timestamp":"2026-11-09T14:30:00","status":401,"error":"Unauthorized","message":"Credenciales inválidas"}""")

        val error = (safeApiCall { api.saludo() } as ApiResult.Failure).error as ApiError.Http

        assertTrue(error.isUnauthorized)
        assertEquals("Credenciales inválidas", error.message)
    }

    @Test
    fun errorSinCuerpoJsonConservaElCodigo() = runTest {
        responder(502, "<html>Bad Gateway</html>", contentType = "text/html")

        val result = safeApiCall { api.saludo() }

        assertEquals(ApiResult.Failure(ApiError.Http(502, null)), result)
    }

    @Test
    fun servidorApagadoEsErrorDeRed() = runTest {
        server.close()

        val result = safeApiCall { api.saludo() }

        assertEquals(ApiResult.Failure(ApiError.Network), result)
    }

    @Test
    fun respuestaConJsonInesperadoEsUnexpected() = runTest {
        responder(200, """{"otraCosa":1}""")

        val result = safeApiCall { api.saludo() }

        assertEquals(ApiResult.Failure(ApiError.Unexpected), result)
    }
}
