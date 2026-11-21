package com.adopty.app.data.repository

import android.net.Uri
import com.adopty.app.core.image.CompressedImage
import com.adopty.app.core.image.ImageCompressor
import com.adopty.app.core.image.ImageDecodeException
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

/** Spec 09: IMG_CA09 (multipart con fotos comprimidas) e IMG_CA08 (foto ilegible no llega al backend). */
class RemotePublicationRepositoryTest {

    /** Compresor falso: devuelve bytes "comprimidos" conocidos, o falla si se le indica. */
    private class FakeImageCompressor(private val failOnCall: Int? = null) : ImageCompressor {
        var calls = 0
        override suspend fun compress(uri: Uri): CompressedImage {
            calls++
            if (calls == failOnCall) throw ImageDecodeException("ilegible")
            return CompressedImage(bytes = compressedBytes(calls), width = 1080, height = 810, quality = 80)
        }
    }

    private lateinit var server: MockWebServer
    private lateinit var api: PublicationApi
    private val json = Json { ignoreUnknownKeys = true }

    private val publication = NewPublication(
        title = "Canela busca hogar",
        detail = "Rescatada en Miraflores",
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
    fun IMG_CA09_enviaDataJsonYUnaPartePhotosJpegComprimidaPorFoto() = runTest {
        server.enqueue(
            MockResponse.Builder().code(201).body(
                """{"title":"Canela busca hogar","detail":"Rescatada en Miraflores",
                   "publicationDate":"2026-11-17T10:00:00","publicationType":"ADOPTION","petId":42}""",
            ).build(),
        )
        val compressor = FakeImageCompressor()
        val repository = RemotePublicationRepository(api, compressor, json)

        val result = repository.createPublication(publication, listOf(mockk<Uri>(), mockk<Uri>()))

        assertEquals(ApiResult.Success(42L), result)
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/publications/creation", request.url.encodedPath)
        val contentType = request.headers["Content-Type"]!!
        assertTrue(contentType.startsWith("multipart/form-data"))

        val parts = readParts(request.body!!.toByteArray(), contentType)
        val data = parts.single { it.name == "data" }
        assertTrue(data.contentType!!.startsWith("application/json"))
        val dataJson = json.parseToJsonElement(data.body.decodeToString()).jsonObject
        assertEquals("Canela busca hogar", dataJson["title"]!!.jsonPrimitive.content)
        val pet = dataJson["pet"]!!.jsonObject
        assertEquals("DOG", pet["specie"]!!.jsonPrimitive.content)
        assertEquals(2, pet["age"]!!.jsonPrimitive.int)
        assertEquals(true, pet["vaccinated"]!!.jsonPrimitive.boolean)

        val photos = parts.filter { it.name == "photos" }
        assertEquals(2, photos.size)
        photos.forEachIndexed { index, photo ->
            assertEquals("image/jpeg", photo.contentType)
            assertEquals("foto_${index + 1}.jpg", photo.fileName)
            assertArrayEquals(compressedBytes(index + 1), photo.body)
        }
    }

    @Test
    fun IMG_CA08_siUnaFotoNoSePuedeLeerNoSeLlamaAlBackend() = runTest {
        val repository = RemotePublicationRepository(api, FakeImageCompressor(failOnCall = 2), json)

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
        val repository = RemotePublicationRepository(api, FakeImageCompressor(), json)

        val result = repository.createPublication(publication, listOf(mockk<Uri>()))

        assertEquals(ApiResult.Failure(ApiError.Http(403, "Solo albergues")), result)
    }

    @Test
    fun PUB_CA04_avisaQueLasFotosEstanListasAntesDeLlamarAlBackend() = runTest {
        server.enqueue(MockResponse.Builder().code(201).body("""{"petId":42}""").build())
        var prepared = 0
        var requestsWhenPrepared = -1

        RemotePublicationRepository(api, FakeImageCompressor(), json).createPublication(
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

        RemotePublicationRepository(api, FakeImageCompressor(failOnCall = 1), json).createPublication(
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

    private companion object {
        fun compressedBytes(n: Int) = ByteArray(16) { (it + n).toByte() }
    }
}
