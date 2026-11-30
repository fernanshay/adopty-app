package com.adopty.app.feature.messages

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adopty.app.core.network.ApiResult
import com.adopty.app.data.repository.ConversationRepository
import com.adopty.app.domain.model.Message
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject

/**
 * Chat con un albergue (spec 04, 4B). Lee el `conversationId` de la ruta. El sondeo de mensajes nuevos (MSG_CA06) corre solo
 * entre [onStart] y [onStop], que la pantalla llama al llegar al primer plano y al salir de él.
 */
@HiltViewModel
class ChatViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    @RemoteMessaging private val repository: ConversationRepository,
    private val clock: Clock,
) : ViewModel() {

    private val conversationId: Long = checkNotNull(savedStateHandle["conversationId"]) { "ChatRoute sin conversationId" }

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private var pollJob: Job? = null

    // Lo último que dijo el servidor, los mensajes propios ya confirmados que el servidor todavía no devolvió y los que aún
    // se envían o fallaron. La pantalla ve la unión de los tres, así un mensaje nunca desaparece entre dos sondeos.
    private var remote: List<Message> = emptyList()
    private val confirmedLocally = LinkedHashMap<Long, Message>()
    private val unsent = mutableListOf<ChatMessage>()
    private var nextLocalKey = 0

    /** Llega al primer plano: carga los mensajes y empieza el sondeo. Llamarlo dos veces no duplica el sondeo. */
    fun onStart() {
        if (pollJob?.isActive == true) return
        pollJob = viewModelScope.launch {
            load()
            while (true) {
                delay(POLL_MILLIS)
                load()
            }
        }
    }

    /** Sale del primer plano o de la pantalla: el sondeo se detiene. */
    fun onStop() {
        pollJob?.cancel()
        pollJob = null
    }

    /** "Reintentar" del error a pantalla completa. */
    fun retryLoad() {
        _uiState.update { it.copy(content = ChatContent.Loading) }
        viewModelScope.launch { load() }
    }

    /** MSG_CA14: el backend rechaza más de [MAX_LENGTH] caracteres. */
    fun onDraftChange(text: String) = _uiState.update { it.copy(draft = text.take(MAX_LENGTH)) }

    /** Una respuesta rápida pasa al campo, donde se puede editar. */
    fun onQuickReply(text: String) = onDraftChange(text)

    /** MSG_CA04: el mensaje aparece de inmediato como "enviando". */
    fun send() {
        val text = _uiState.value.draft.trim()
        if (text.isEmpty()) return
        val message = ChatMessage("local-${nextLocalKey++}", text, mine = true, sentAt = clock.instant(), status = DeliveryStatus.SENDING)
        unsent += message
        _uiState.update { it.copy(draft = "") }
        publish()
        viewModelScope.launch { deliver(message.key, text) }
    }

    /** "Reintentar" de un mensaje que falló. */
    fun retry(key: String) {
        val index = unsent.indexOfFirst { it.key == key && it.status == DeliveryStatus.FAILED }
        if (index < 0) return
        val message = unsent[index].copy(status = DeliveryStatus.SENDING)
        unsent[index] = message
        publish()
        viewModelScope.launch { deliver(key, message.text) }
    }

    private suspend fun deliver(key: String, text: String) {
        when (val result = repository.send(conversationId, text)) {
            is ApiResult.Success -> {
                unsent.removeAll { it.key == key }
                if (remote.none { it.id == result.data.id }) confirmedLocally[result.data.id] = result.data
            }
            is ApiResult.Failure -> {
                val index = unsent.indexOfFirst { it.key == key }
                if (index >= 0) unsent[index] = unsent[index].copy(status = DeliveryStatus.FAILED)
            }
        }
        publish()
    }

    /** Pide la conversación (una vez) y los mensajes. Un fallo del sondeo no tapa un chat que ya se estaba mostrando. */
    private suspend fun load() {
        var conversation = _uiState.value.conversation
        if (conversation == null) {
            when (val result = repository.conversation(conversationId)) {
                is ApiResult.Success -> conversation = result.data
                is ApiResult.Failure -> return showErrorIfEmpty()
            }
        }
        when (val result = repository.messages(conversationId)) {
            is ApiResult.Success -> {
                remote = result.data
                confirmedLocally.keys.removeAll(result.data.map { it.id }.toSet())
                _uiState.update { it.copy(conversation = conversation, content = ChatContent.Success) }
                publish()
            }
            is ApiResult.Failure -> showErrorIfEmpty()
        }
    }

    private fun showErrorIfEmpty() = _uiState.update {
        if (it.content == ChatContent.Success) it else it.copy(content = ChatContent.Error)
    }

    private fun publish() {
        val confirmed = (remote + confirmedLocally.values).map {
            ChatMessage("m${it.id}", it.text, it.mine, it.sentAt, DeliveryStatus.SENT)
        }
        _uiState.update { it.copy(messages = (confirmed + unsent).sortedBy { message -> message.sentAt }) }
    }

    private companion object {
        const val POLL_MILLIS = 5_000L
        const val MAX_LENGTH = 2_000
    }
}
