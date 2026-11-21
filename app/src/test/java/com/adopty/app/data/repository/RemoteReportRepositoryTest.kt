package com.adopty.app.data.repository

import com.adopty.app.core.image.CompressedImage
import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.data.mapper.toDto
import com.adopty.app.data.remote.ReportApi
import com.adopty.app.data.remote.dto.ReportRequestDto
import com.adopty.app.domain.model.NewReport
import com.adopty.app.domain.model.ReportType
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartReader
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.adopty.app.domain.model.GeoPoint
import kotlinx.serialization.json.double

/** R2 en 2 llamadas: `POST /api/reports` (JSON) y `POST /api/reports/{id}/photos` (multipart, campo `file`). */
class RemoteReportRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var repository: RemoteReportRepository
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    private val report = NewReport(
        type = ReportType.LOST, title = "Perro perdido en Miraflores",
        description = "Labrador dorado con collar rojo", location = "Parque Kennedy, Miraflores",
        point = GeoPoint(-12.1211, -77.0297),
    )

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(ReportApi::class.java)
        repository = RemoteReportRepository(api)
    }

    @After
    fun tearDown() = server.close()

    private fun respond(code: Int, body: String = "") =
        server.enqueue(MockResponse.Builder().code(code).body(body).build())

    // --- Crear el reporte ---

    @Test
    fun REP_CA05_creaElReporteConJsonYDevuelveSuId() = runTest {
        respond(
            201,
            """{"idReport":9,"title":"Perro perdido en Miraflores","description":"x","location":"y","type":"LOST","reportDate":"2026-11-21T10:00:00","photos":[]}""",
        )

        val result = repository.createReport(report)

        assertEquals(ApiResult.Success(9L), result)
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/reports", request.url.encodedPath)
        assertTrue(request.headers["Content-Type"]!!.startsWith("application/json"))
        val body = json.parseToJsonElement(request.body!!.utf8()).jsonObject
        assertEquals("Perro perdido en Miraflores", body["title"]!!.jsonPrimitive.content)
        assertEquals("Labrador dorado con collar rojo", body["description"]!!.jsonPrimitive.content)
        assertEquals("Parque Kennedy, Miraflores", body["location"]!!.jsonPrimitive.content)
        assertEquals("LOST", body["type"]!!.jsonPrimitive.content)
        assertEquals(-12.1211, body["latitude"]!!.jsonPrimitive.double, 0.0)
        assertEquals(-77.0297, body["longitude"]!!.jsonPrimitive.double, 0.0)
    }

    @Test
    fun REP_CA07_laValidacionDelBackendLlegaPorCampo() = runTest {
        respond(
            400,
            """{"status":400,"error":"Bad Request","message":"Error de validacion","validations":{"title":"El título es obligatorio","location":"Máximo 200"}}""",
        )

        val result = repository.createReport(report) as ApiResult.Failure

        val error = result.error as ApiError.Http
        assertEquals(400, error.status)
        assertEquals(mapOf("title" to "El título es obligatorio", "location" to "Máximo 200"), error.validations)
    }

    @Test
    fun REP_CA07_unAlbergueRecibe403() = runTest {
        respond(403, """{"status":403,"error":"Forbidden","message":"Acceso denegado"}""")

        assertEquals(ApiResult.Failure(ApiError.Http(403, "Acceso denegado")), repository.createReport(report))
    }

    @Test
    fun REP_CA07_sinConexionDevuelveErrorDeRed() = runTest {
        server.close()

        assertEquals(ApiResult.Failure(ApiError.Network), repository.createReport(report))
    }

    // --- Subir una foto ---

    @Test
    fun REP_CA05_subeCadaFotoComoJpegEnElCampoFileDelReporte() = runTest {
        respond(201, """{"idReportPhoto":3,"imageUrl":"https://img/r3.jpg"}""")
        val photo = CompressedImage(bytes = ByteArray(32) { it.toByte() }, width = 1080, height = 810, quality = 80)

        val result = repository.uploadPhoto(reportId = 9, photo = photo)

        assertEquals(ApiResult.Success(Unit), result)
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/reports/9/photos", request.url.encodedPath)
        val contentType = request.headers["Content-Type"]!!
        assertTrue(contentType.startsWith("multipart/form-data"))

        val reader = MultipartReader(request.body!!.toByteArray().toResponseBody(contentType.toMediaType()))
        reader.use {
            val part = it.nextPart()!!
            val disposition = part.headers["Content-Disposition"].orEmpty()
            assertTrue(disposition, disposition.contains("""name="file""""))
            assertTrue(disposition, disposition.contains("""filename="foto.jpg""""))
            assertEquals("image/jpeg", part.headers["Content-Type"])
            assertArrayEquals(photo.bytes, part.body.readByteArray())
        }
    }

    @Test
    fun REP_CA08_unaFotoQueFallaDevuelveElErrorSinAfectarElReporte() = runTest {
        respond(500, """{"status":500,"error":"Internal Server Error","message":"No se pudo subir la imagen"}""")
        val photo = CompressedImage(bytes = ByteArray(4), width = 10, height = 10, quality = 80)

        val result = repository.uploadPhoto(9, photo)

        assertEquals(ApiResult.Failure(ApiError.Http(500, "No se pudo subir la imagen")), result)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun toDto_usaLosNombresDelBackendYElTipoComoTexto() {
        assertEquals(
            ReportRequestDto(title = "T", description = "D", location = "L", latitude = -12.5, longitude = -77.5, type = "FOUND"),
            NewReport(ReportType.FOUND, "T", "D", "L", GeoPoint(-12.5, -77.5)).toDto(),
        )
    }
}
