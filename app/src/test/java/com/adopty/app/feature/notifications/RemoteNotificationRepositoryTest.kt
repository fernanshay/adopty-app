package com.adopty.app.feature.notifications

import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.time.LocalDateTime
import java.time.ZoneId

/** Notificaciones contra un servidor simulado (docs/specs/12-messaging-notifications.md). */
class RemoteNotificationRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var repository: RemoteNotificationRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(Json { ignoreUnknownKeys = true }.asConverterFactory("application/json".toMediaType()))
            .build()
        repository = RemoteNotificationRepository(retrofit.create(NotificationsApi::class.java))
    }

    @After
    fun tearDown() = server.close()

    private fun reply(code: Int, body: String = "") =
        server.enqueue(MockResponse.Builder().code(code).body(body).addHeader("Content-Type", "application/json").build())

    private fun requestLine() = server.takeRequest().let { "${it.method} ${it.url.encodedPath}" }

    @Test
    fun NOT_CA01_lasNotificacionesSeLeenDelBackend() = runTest {
        reply(200, """[{"idNotification":1,"title":"Nuevo mensaje","message":"Ana te escribió","type":"NEW_MESSAGE","read":false,"createdAt":"2026-11-30T10:00:00"}]""")

        val result = repository.notifications()

        val at = LocalDateTime.parse("2026-11-30T10:00:00").atZone(ZoneId.systemDefault()).toInstant()
        assertEquals(ApiResult.Success(listOf(AppNotification(1, "Nuevo mensaje", "Ana te escribió", false, at))), result)
        assertEquals("GET /api/notifications", requestLine())
    }

    @Test
    fun NOT_CA03_marcarUnaHaceUnPatch() = runTest {
        reply(204)

        assertEquals(ApiResult.Success(Unit), repository.markRead(5))
        assertEquals("PATCH /api/notifications/5/read", requestLine())
    }

    @Test
    fun NOT_CA04_marcarTodasHaceUnPatch() = runTest {
        reply(204)

        assertEquals(ApiResult.Success(Unit), repository.markAllRead())
        assertEquals("PATCH /api/notifications/read-all", requestLine())
    }

    @Test
    fun NOT_CA03_unErrorDelServidorEsUnFallo() = runTest {
        reply(404)

        val result = repository.markRead(5)

        assertEquals(404, ((result as ApiResult.Failure).error as ApiError.Http).status)
    }
}
