package com.adopty.app.data.repository

import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.testutil.T0
import com.adopty.app.testutil.conversation
import com.adopty.app.testutil.message
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/** Repositorio falso de mensajes (C1–C4 `PENDIENTE` en el backend): todo en memoria. */
class FakeConversationRepositoryTest {

    private var now: Instant = T0
    private val replyDelayMillis = 4_000L

    private fun repository(seed: List<SeedConversation> = FakeData.conversations) =
        FakeConversationRepository(seed = seed, delayMillis = 0, replyDelayMillis = replyDelayMillis, clock = { now })

    private suspend fun FakeConversationRepository.all() = (conversations() as ApiResult.Success).data
    private suspend fun FakeConversationRepository.thread(id: Long) = (messages(id) as ApiResult.Success).data

    @Test
    fun empiezaConTresConversacionesDeEjemplo() = runTest {
        assertEquals(3, repository().all().size)
    }

    @Test
    fun cadaConversacionDeEjemploTieneSusMensajes() = runTest {
        val repository = repository()
        repository.all().forEach { assertTrue("sin mensajes en ${it.id}", repository.thread(it.id).isNotEmpty()) }
    }

    @Test
    fun iniciarConUnaMascotaNuevaCreaLaConversacionConSuPrimerMensaje() = runTest {
        val repository = repository(emptyList())

        val id = (repository.start(petId = 77, petName = "Toby", message = "Hola, ¿sigue disponible?") as ApiResult.Success).data

        val created = repository.all().single()
        assertEquals(id, created.id)
        assertEquals(77L, created.petId)
        assertEquals("Toby", created.petName)
        assertEquals("Hola, ¿sigue disponible?", created.lastMessage)
        val thread = repository.thread(id)
        assertEquals(listOf("Hola, ¿sigue disponible?"), thread.map { it.text })
        assertTrue(thread.single().mine)
    }

    @Test
    fun iniciarOtraVezConLaMismaMascotaReutilizaLaConversacion() = runTest {
        val repository = repository(emptyList())
        val first = (repository.start(77, "Toby", "Hola") as ApiResult.Success).data

        val second = (repository.start(77, "Toby", "¿Y una visita?") as ApiResult.Success).data

        assertEquals(first, second)
        assertEquals(1, repository.all().size)
        assertEquals(listOf("Hola", "¿Y una visita?"), repository.thread(first).map { it.text })
    }

    @Test
    fun enviarAgregaElMensajeYActualizaElUltimo() = runTest {
        val repository = repository(listOf(SeedConversation(conversation(1), listOf(message(1)))))
        now = now.plusSeconds(60)

        val sent = (repository.send(1, "Gracias") as ApiResult.Success).data

        assertTrue(sent.mine)
        assertEquals(now, sent.sentAt)
        assertEquals(listOf("Mensaje 1", "Gracias"), repository.thread(1).map { it.text })
        assertEquals("Gracias", repository.all().single().lastMessage)
    }

    @Test
    fun cadaMensajeTieneUnIdDistinto() = runTest {
        val repository = repository(listOf(SeedConversation(conversation(1), listOf(message(1)))))

        val a = (repository.send(1, "a") as ApiResult.Success).data.id
        val b = (repository.send(1, "b") as ApiResult.Success).data.id

        assertEquals(3, setOf(1L, a, b).size)
    }

    @Test
    fun elAlbergueResponde_recienPasadoElRetraso() = runTest {
        val repository = repository(listOf(SeedConversation(conversation(1), listOf(message(1)))))
        repository.send(1, "Hola")

        now = now.plusMillis(replyDelayMillis - 1)
        assertEquals("todavía no responde", 2, repository.thread(1).size)

        now = now.plusMillis(1)
        val thread = repository.thread(1)
        assertEquals(3, thread.size)
        assertFalse("la respuesta es del albergue", thread.last().mine)
    }

    @Test
    fun laRespuestaLlegaUnaSolaVez() = runTest {
        val repository = repository(listOf(SeedConversation(conversation(1), listOf(message(1)))))
        repository.send(1, "Hola")
        now = now.plusSeconds(60)

        repository.thread(1)

        assertEquals(3, repository.thread(1).size)
    }

    @Test
    fun laRespuestaSinLeerSumaAlContadorYAbrirElChatLoLimpia() = runTest {
        val repository = repository(listOf(SeedConversation(conversation(1), listOf(message(1)))))
        repository.send(1, "Hola")
        now = now.plusSeconds(60)

        assertEquals("llega sin que el chat esté abierto", 1, repository.all().single().unreadCount)

        repository.thread(1) // abrir el chat
        assertEquals(0, repository.all().single().unreadCount)
    }

    @Test
    fun abrirElChatMarcaLaConversacionComoLeida() = runTest {
        val repository = repository(listOf(SeedConversation(conversation(1, unread = 3), listOf(message(1)))))

        repository.thread(1)

        assertEquals(0, repository.all().single().unreadCount)
    }

    @Test
    fun unaConversacionQueNoExisteDevuelve404() = runTest {
        val repository = repository(emptyList())

        listOf(repository.messages(99), repository.send(99, "x"), repository.conversation(99)).forEach {
            assertEquals(404, ((it as ApiResult.Failure).error as ApiError.Http).status)
        }
    }

    @Test
    fun unErrorForzadoHaceFallarTodasLasOperaciones() = runTest {
        val repository = repository()
        repository.forcedError = ApiError.Network

        listOf(repository.conversations(), repository.messages(1), repository.send(1, "x"), repository.start(1, "a", "b"))
            .forEach { assertEquals(ApiResult.Failure(ApiError.Network), it) }
    }

    @Test
    fun elEnvioPuedeFallarSoloUnaVez() = runTest {
        val repository = repository(listOf(SeedConversation(conversation(1), listOf(message(1)))))
        repository.failNextSend = true

        assertTrue(repository.send(1, "x") is ApiResult.Failure)
        assertTrue(repository.send(1, "x") is ApiResult.Success)
    }
}
