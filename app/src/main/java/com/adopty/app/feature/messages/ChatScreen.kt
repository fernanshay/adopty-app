package com.adopty.app.feature.messages

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adopty.app.R
import com.adopty.app.core.ui.EmptyState
import com.adopty.app.core.ui.ErrorState
import com.adopty.app.core.ui.LoadingState
import com.adopty.app.data.repository.FakeData
import com.adopty.app.ui.theme.AdoptyTextStyles
import com.adopty.app.ui.theme.AdoptyTheme
import com.adopty.app.ui.theme.Peach
import com.adopty.app.ui.theme.Shapes
import com.adopty.app.ui.theme.Sizes
import com.adopty.app.ui.theme.Spacing
import com.adopty.app.ui.theme.WarmBorder
import java.time.Instant
import java.time.ZoneId

const val CHAT_INPUT_TAG = "chat_input"
const val CHAT_SEND_TAG = "chat_send"

/** Chat conectado a su ViewModel (spec 04, 4B). El sondeo corre solo mientras la pantalla está a la vista. */
@Composable
fun ChatScreen(
    onBack: () -> Unit,
    onOpenPet: (petId: Long) -> Unit,
    viewModel: ChatViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.onStart() } // MSG_CA06
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.onStop() }
    ChatScreen(
        state = state,
        onBack = onBack,
        onOpenPet = onOpenPet,
        onDraftChange = viewModel::onDraftChange,
        onSend = viewModel::send,
        onRetryMessage = viewModel::retry,
        onQuickReply = viewModel::onQuickReply,
        onRetryLoad = viewModel::retryLoad,
    )
}

/** Versión sin lógica: dibuja [state] y avisa los eventos. */
@Composable
fun ChatScreen(
    state: ChatUiState,
    onBack: () -> Unit,
    onOpenPet: (Long) -> Unit,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onRetryMessage: (String) -> Unit,
    onQuickReply: (String) -> Unit,
    onRetryLoad: () -> Unit,
    modifier: Modifier = Modifier,
    zone: ZoneId = ZoneId.systemDefault(),
) {
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        Header(state, onBack)
        state.conversation?.takeIf { it.petName.isNotEmpty() }?.let { RequestCard(it.petName) { onOpenPet(it.petId) } }
        Box(Modifier.weight(1f)) {
            when (state.content) {
                ChatContent.Loading -> LoadingState()
                ChatContent.Error -> ErrorState(onRetry = onRetryLoad)
                ChatContent.Success -> MessageList(state.messages, zone, onRetryMessage)
            }
        }
        if (state.content == ChatContent.Success) {
            QuickReplies(onQuickReply)
            Composer(state, onDraftChange, onSend)
        }
    }
}

@Composable
private fun Header(state: ChatUiState, onBack: () -> Unit) {
    val divider = WarmBorder.copy(alpha = 0.4f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.95f))
            .border(Sizes.hairline, divider, androidx.compose.ui.graphics.RectangleShape)
            .padding(horizontal = Spacing.xl, vertical = Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(Sizes.headerButton).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
        ) {
            Icon(
                painterResource(R.drawable.ic_pet_back),
                contentDescription = stringResource(R.string.chat_back),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        val title = state.conversation?.title.orEmpty()
        InitialAvatar(title, size = Sizes.headerButton)
        Text(
            title,
            style = AdoptyTextStyles.cardTitle,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun RequestCard(petName: String, onOpenPet: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.xl, vertical = Spacing.m)
            .clip(Shapes.item)
            .background(Peach.copy(alpha = 0.25f))
            .border(Sizes.hairline, WarmBorder.copy(alpha = 0.6f), Shapes.item)
            .padding(start = Spacing.xl, top = Spacing.xs, bottom = Spacing.xs, end = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.chat_request_card, petName),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onOpenPet) {
            Text(stringResource(R.string.chat_see_pet), style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
private fun MessageList(messages: List<ChatMessage>, zone: ZoneId, onRetry: (String) -> Unit) {
    if (messages.isEmpty()) {
        EmptyState(stringResource(R.string.chat_empty))
        return
    }
    val listState = rememberLazyListState()
    // MSG_CA03: la vista queda al final y baja cuando llega o se envía un mensaje.
    LaunchedEffect(messages.size) { listState.scrollToItem(messages.lastIndex) }
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(horizontal = Spacing.xl, vertical = Spacing.l),
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(messages, key = { it.key }) { Bubble(it, zone, onRetry) }
    }
}

@Composable
private fun Bubble(message: ChatMessage, zone: ZoneId, onRetry: (String) -> Unit) {
    val mine = message.mine
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
    ) {
        Text(
            message.text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (mine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .widthIn(max = Sizes.stateMaxWidth)
                .clip(Shapes.panel)
                .background(if (mine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = Spacing.l, vertical = Spacing.m),
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            when (message.status) {
                DeliveryStatus.SENT -> Caption(hourText(message.sentAt, zone))
                DeliveryStatus.SENDING -> Caption(stringResource(R.string.chat_sending))
                DeliveryStatus.FAILED -> {
                    Text(
                        stringResource(R.string.chat_failed),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                    TextButton(onClick = { onRetry(message.key) }) {
                        Text(stringResource(R.string.chat_retry), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun Caption(text: String) =
    Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun QuickReplies(onQuickReply: (String) -> Unit) {
    val replies = listOf(
        stringResource(R.string.chat_quick_visit),
        stringResource(R.string.chat_quick_requirements),
        stringResource(R.string.chat_quick_thanks),
    )
    LazyRow(
        contentPadding = PaddingValues(horizontal = Spacing.xl),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        modifier = Modifier.padding(vertical = Spacing.s),
    ) {
        items(replies) { reply ->
            AssistChip(onClick = { onQuickReply(reply) }, label = { Text(reply, style = MaterialTheme.typography.labelLarge) }, shape = Shapes.pill)
        }
    }
}

@Composable
private fun Composer(state: ChatUiState, onDraftChange: (String) -> Unit, onSend: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = Spacing.xl, vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        OutlinedTextField(
            value = state.draft,
            onValueChange = onDraftChange,
            placeholder = { Text(stringResource(R.string.chat_hint)) },
            shape = Shapes.pill,
            maxLines = 4,
            modifier = Modifier.weight(1f).testTag(CHAT_INPUT_TAG),
        )
        val sendDescription = stringResource(R.string.chat_send)
        IconButton(
            onClick = onSend,
            enabled = state.canSend,
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
            modifier = Modifier.size(Sizes.reportButton - Spacing.m).testTag(CHAT_SEND_TAG),
        ) {
            Icon(painterResource(R.drawable.ic_send), contentDescription = sendDescription)
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 800)
@Composable
private fun ChatScreenPreview() {
    val seed = FakeData.conversations.first()
    AdoptyTheme {
        ChatScreen(
            state = ChatUiState(
                conversation = seed.conversation,
                content = ChatContent.Success,
                messages = seed.messages.map { ChatMessage("m${it.id}", it.text, it.mine, it.sentAt, DeliveryStatus.SENT) } +
                    ChatMessage("p1", "¿Podemos ir el sábado?", true, Instant.now(), DeliveryStatus.FAILED),
            ),
            onBack = {}, onOpenPet = {}, onDraftChange = {}, onSend = {}, onRetryMessage = {}, onQuickReply = {}, onRetryLoad = {},
        )
    }
}
