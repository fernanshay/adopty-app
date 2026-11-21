package com.adopty.app.data.repository

import android.net.Uri
import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.data.remote.PublicationApi
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.Gender
import com.adopty.app.domain.model.HousingType
import com.adopty.app.domain.model.NewPet
import com.adopty.app.domain.model.NewPublication
import com.adopty.app.domain.model.Specie
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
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
import com.adopty.app.testutil.FakeImageCompressor
import com.adopty.app.domain.model.GeoPoint
import org.junit.Assert.assertFalse

/** Spec 09: IMG_CA09 (multipart con fotos comprimidas) e IMG_CA08 (foto ilegible no llega al backend). */
class RemotePublicationRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var api: PublicationApi
    private val json = Json { ignoreUnknownKeys = true }

    private val publication = NewPublication(
        title = "Canela busca hogar",
        detail = "Rescatada en Miraflores",
        location = "Miraflores, Lima",
        point = GeoPoint(-12.1211, -77.0297),
        pet = NewPet(
            name = "Canela", breed = "Mestiza", age = 2, weight = 12.5, description = "Juguetona",
            vaccinated = true, sterilized = false, goodWithChildren = true, goodWithOtherPets = true,
            healthCondition = null, specie = Specie.DOG, gender = Gender.FEMALE,
            idealHousing = HousingType.HOUSE, energyLevel = ActivityLevel.MEDIUM,
        ),
    )

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(PublicationApi::class.java)
    }

    @After
    fun tearDown() = server.close()

    @Test
    fun PUB_CA13_enviaCamposPlanosYUnaPartePhotosJpegComprimidaPorFoto() = runTest {
        server.enqueue(
            MockResponse.Builder().code(201).body(
                """{"title":"Canela busca hogar","detail":"Rescatada en Miraflores",
                   "publicationDate":"2026-11-17T10:00:00","publicationType":"ADOPTION","petId":42}""",
            ).build(),
        )
        val compressor = FakeImageCompressor()
        val repository = RemotePublicationRepository(api, compressor)

        val result = repository.createPublication(publication, listOf(mockk<Uri>(), mockk<Uri>()))

        assertEquals(ApiResult.Success(42L), result)
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/publications/creation", request.url.encodedPath)
        val contentType = request.headers["Content-Type"]!!
        assertTrue(contentType.startsWith("multipart/form-data"))

        val parts = readParts(request.body!!.toByteArray(), contentType)
        assertFalse("ya no se envía la parte JSON `data`", parts.any { it.name == "data" })
        val fields = parts.filter { it.fileName == null }.associate { it.name to it.body.decodeToString() }
        assertEquals("Canela busca hogar", fields["title"])
        assertEquals("Miraflores, Lima", fields["location"])
        assertEquals("-12.1211", fields["latitude"])
        assertEquals("-77.0297", fields["longitude"])
        assertEquals("Canela", fields["pet.name"])
        assertEquals("DOG", fields["pet.specie"])
        assertEquals("2", fields["pet.age"])
        assertEquals("12.5", fields["pet.weight"])
        assertEquals("true", fields["pet.vaccinated"])
        assertEquals(false, fields.containsKey("pet.healthCondition"))

        val photos = parts.filter { it.name == "photos" }
        assertEquals(2, photos.size)
        photos.forEachIndexed { index, photo ->
            assertEquals("image/jpeg", photo.contentType)
            assertEquals("foto_${index + 1}.jpg", photo.fileName)
            assertArrayEquals(FakeImageCompressor.bytesFor(index + 1), photo.body)
        }
    }

    @Test
    fun IMG_CA08_siUnaFotoNoSePuedeLeerNoSeLlamaAlBackend() = runTest {
        val repository = RemotePublicationRepository(api, FakeImageCompressor(failOnCall = 2))

        val result = repository.createPublication(publication, listOf(mockk<Uri>(), mockk<Uri>()))

        assertEquals(ApiResult.Failure(ApiError.InvalidImage), result)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun createPublication_devuelveErrorHttpDelBackend() = runTest {
        server.enqueue(
            MockResponse.Builder().code(403).body(
                """{"timestamp":"2026-11-17T10:00:00","status":403,"error":"Forbidden","message":"Solo albergues"}""",
            ).build(),
        )
        val repository = RemotePublicationRepository(api, FakeImageCompressor())

        val result = repository.createPublication(publication, listOf(mockk<Uri>()))

        assertEquals(ApiResult.Failure(ApiError.Http(403, "Solo albergues")), result)
    }

    @Test
    fun PUB_CA04_avisaQueLasFotosEstanListasAntesDeLlamarAlBackend() = runTest {
        server.enqueue(MockResponse.Builder().code(201).body("""{"petId":42}""").build())
        var prepared = 0
        var requestsWhenPrepared = -1

        RemotePublicationRepository(api, FakeImageCompressor()).createPublication(
            publication,
            listOf(mockk<Uri>(), mockk<Uri>()),
            onPhotosPrepared = {
                prepared++
                requestsWhenPrepared = server.requestCount
            },
        )

        assertEquals(1, prepared)
        assertEquals("el aviso llega antes de la petición", 0, requestsWhenPrepared)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun PUB_CA08_siUnaFotoNoSePuedeLeerNoAvisaQueEstanListas() = runTest {
        var prepared = 0

        RemotePublicationRepository(api, FakeImageCompressor(failOnCall = 1)).createPublication(
            publication,
            listOf(mockk<Uri>()),
            onPhotosPrepared = { prepared++ },
        )

        assertEquals(0, prepared)
    }

    private class Part(val name: String?, val fileName: String?, val contentType: String?, val body: ByteArray)

    private fun readParts(body: ByteArray, contentType: String): List<Part> {
        val reader = MultipartReader(body.toResponseBody(contentType.toMediaType()))
        val parts = mutableListOf<Part>()
        reader.use {
            while (true) {
                val part = it.nextPart() ?: break
                val disposition = part.headers["Content-Disposition"].orEmpty()
                parts += Part(
                    name = Regex("""name="([^"]*)"""").find(disposition)?.groupValues?.get(1),
                    fileName = Regex("""filename="([^"]*)"""").find(disposition)?.groupValues?.get(1),
                    contentType = part.headers["Content-Type"],
                    body = part.body.readByteArray(),
                )
            }
        }
        return parts
    }

}
