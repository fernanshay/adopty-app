package com.adopty.app.feature.messages

import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.core.session.Session
import com.adopty.app.core.session.SessionRepository
import com.adopty.app.domain.model.Role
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
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Base64
import java.util.concurrent.CopyOnWriteArrayList

/** Mensajería contra un servidor simulado (docs/specs/11-messaging-notifications.md). */
class RemoteConversationRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var repository: RemoteConversationRepository

    private val replies = HashMap<String, Pair<Int, String>>()
    private val requests = CopyOnWriteArrayList<String>()
    private val bodies = CopyOnWriteArrayList<String>()

    @Before
    fun setUp() {
        server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val key = "${request.method} ${request.url.encodedPath}"
                requests += key
                request.body?.takeIf { it.size > 0 }?.let { bodies += it.utf8() }
                val (code, body) = replies[key] ?: (404 to "")
                return MockResponse.Builder().code(code).body(body).addHeader("Content-Type", "application/json").build()
            }
        }
        server.start()
        repository = repositoryWith(tokenFor("3"))
    }

    @After
    fun tearDown() = server.close()

    private fun repositoryWith(token: String?): RemoteConversationRepository {
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(Json { ignoreUnknownKeys = true }.asConverterFactory("application/json".toMediaType()))
            .build()
        return RemoteConversationRepository(retrofit.create(MessagingApi::class.java), FixedSession(token))
    }

    private fun reply(key: String, body: String, code: Int = 200) {
        replies[key] = code to body
    }

    private fun <T> ApiResult<T>.data(): T = (this as ApiResult.Success<T>).data

    private fun instant(local: String): Instant = LocalDateTime.parse(local).atZone(ZoneId.systemDefault()).toInstant()

    private val mine = """[{"idConversation":7,"userId":9,"userName":"Ana Torres","lastMessage":"Hola","lastMessageDate":"2026-11-30T10:00:00"}]"""
    private val thread = """[
        {"idMessage":1,"senderId":3,"content":"Buenas","sentAt":"2026-11-30T09:00:00","read":false},
        {"idMessage":2,"senderId":9,"content":"Ya leído","sentAt":"2026-11-30T09:30:00","read":true},
        {"idMessage":3,"senderId":9,"content":"Hola","sentAt":"2026-11-30T10:00:00","read":false}]"""
    private val saved = """{"idMessage":4,"senderId":3,"content":"Voy","sentAt":"2026-11-30T11:00:00","read":false}"""

    @Test
    fun MSG_CA10_elIdPropioEsElSubDelToken() {
        assertEquals(3L, userIdOf(tokenFor("3")))
        assertEquals(null, userIdOf("no-es-un-jwt"))
        assertEquals(null, userIdOf(tokenFor("ana")))
    }

    @Test
    fun MSG_CA10_sinSesionNoSeAdivinaDeQuienEsCadaMensaje() = runTest {
        val result = repositoryWith(null).messages(7)

        assertEquals(401, ((result as ApiResult.Failure).error as ApiError.Http).status)
    }

    @Test
    fun MSG_CA11_laListaTraeNombreUltimoMensajeYCuentaSoloLosNoLeidosAjenos() = runTest {
        reply("GET /api/conversations/mine", mine)
        reply("GET /api/conversations/7/messages", thread)

        val conversation = repository.conversations().data().single()

        assertEquals(7L, conversation.id)
        assertEquals("Ana Torres", conversation.title)
        assertEquals("Hola", conversation.lastMessage)
        assertEquals(instant("2026-11-30T10:00:00"), conversation.lastMessageAt)
        assertEquals(1, conversation.unreadCount)
        assertTrue("listar no marca como leído", requests.none { it.startsWith("PATCH") })
    }

    @Test
    fun MSG_CA11_unaConversacionSinMensajesNoFalla() = runTest {
        reply("GET /api/conversations/mine", """[{"idConversation":8,"userId":9,"userName":"Ana","lastMessage":null,"lastMessageDate":null}]""")
        reply("GET /api/conversations/8/messages", "[]")

        val conversation = repository.conversations().data().single()

        assertEquals("", conversation.lastMessage)
        assertEquals(Instant.EPOCH, conversation.lastMessageAt)
    }

    @Test
    fun MSG_CA12_alPedirLosMensajesSeDistinguenLosPropiosYSeMarcanLeidosLosAjenos() = runTest {
        reply("GET /api/conversations/7/messages", thread)
        reply("PATCH /api/messages/3/read", "", code = 204)

        val messages = repository.messages(7).data()

        assertEquals(listOf(true, false, false), messages.map { it.mine })
        assertEquals(listOf("PATCH /api/messages/3/read"), requests.filter { it.startsWith("PATCH") })
    }

    @Test
    fun MSG_CA12_siMarcarLeidoFallaLosMensajesIgualSeMuestran() = runTest {
        reply("GET /api/conversations/7/messages", thread)

        assertEquals(3, repository.messages(7).data().size)
    }

    @Test
    fun MSG_CA13_enviarMandaElContenidoYDevuelveElMensajeGuardado() = runTest {
        reply("POST /api/conversations/7/messages", saved, code = 201)

        val message = repository.send(7, "Voy").data()

        assertEquals(4L, message.id)
        assertTrue(message.mine)
        assertEquals("""{"content":"Voy"}""", bodies.single())
    }

    @Test
    fun CON_CA06_siLaPublicacionTraeUserIdSeCreaLaConversacionYSeEnvia() = runTest {
        reply("GET /api/publications/type", """[{"petId":4},{"petId":5,"userId":9}]""")
        reply("POST /api/conversations/9", """{"idConversation":7,"userId":9,"userName":"Ana"}""")
        reply("POST /api/conversations/7/messages", saved, code = 201)

        assertEquals(7L, repository.start(5, "Canela", "Voy").data())
        assertEquals("""{"content":"Voy"}""", bodies.last())
    }

    @Test
    fun CON_CA07_siLaPublicacionNoTraeUserIdElContactoNoEstaDisponible() = runTest {
        reply("GET /api/publications/type", """[{"petId":5}]""")

        val result = repository.start(5, "Canela", "Hola")

        assertEquals(ApiResult.Failure(CONTACT_UNAVAILABLE), result)
        assertTrue(requests.none { it.startsWith("POST") })
    }

    @Test
    fun CON_CA07_siLaPublicacionEsPropiaElContactoNoEstaDisponible() = runTest {
        reply("GET /api/publications/type", """[{"petId":5,"userId":3}]""")
        reply("POST /api/conversations/3", """{"status":409,"message":"No puedes conversar contigo"}""", code = 409)

        assertEquals(ApiResult.Failure(CONTACT_UNAVAILABLE), repository.start(5, "Canela", "Hola"))
    }

    private class FixedSession(private val token: String?) : SessionRepository {
        override suspend fun current(): Session? = token?.let { Session(it, Role.USER, Long.MAX_VALUE) }
        override suspend fun save(session: Session, email: String) = Unit
        override suspend fun saveLastEmail(email: String) = Unit
        override suspend fun clear() = Unit
        override suspend fun lastEmail(): String? = null
    }

    private fun tokenFor(sub: String): String {
        val payload = Base64.getUrlEncoder().withoutPadding().encodeToString("""{"sub":"$sub"}""".toByteArray())
        return "header.$payload.signature"
    }
}
