package com.adopty.app.feature.messages

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.adopty.app.domain.model.Conversation
import com.adopty.app.ui.theme.AdoptyTextStyles
import com.adopty.app.ui.theme.AdoptyTheme
import com.adopty.app.ui.theme.Peach
import com.adopty.app.ui.theme.Shapes
import com.adopty.app.ui.theme.Sizes
import com.adopty.app.ui.theme.Spacing
import com.adopty.app.ui.theme.WarmBorder
import java.time.Instant
import java.time.ZoneId

/** Pestaña Mensajes conectada a su ViewModel (spec 04, 4A). */
@Composable
fun ConversationsScreen(
    onOpenChat: (conversationId: Long) -> Unit,
    viewModel: ConversationsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Al volver del chat cambian los no leídos y el último mensaje.
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.refresh() }
    ConversationsScreen(
        state = state,
        onFilterSelected = viewModel::onFilterSelected,
        onRetry = viewModel::retry,
        onOpenChat = onOpenChat,
    )
}

/** Versión sin lógica: dibuja [state] y avisa los eventos. [now] y [zone] se reciben para poder probar la hora. */
@Composable
fun ConversationsScreen(
    state: ConversationsUiState,
    onFilterSelected: (ConversationFilter) -> Unit,
    onRetry: () -> Unit,
    onOpenChat: (Long) -> Unit,
    modifier: Modifier = Modifier,
    now: Instant = remember(state) { Instant.now() },
    zone: ZoneId = ZoneId.systemDefault(),
) {
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Text(
            stringResource(R.string.messages_title),
            style = AdoptyTextStyles.sectionTitle,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = Spacing.screen, end = Spacing.screen, top = Spacing.xl, bottom = Spacing.m),
        )
        when (val content = state.content) {
            ConversationsContent.Loading -> LoadingState()
            ConversationsContent.Error -> ErrorState(onRetry = onRetry)
            ConversationsContent.Empty -> EmptyState(stringResource(R.string.messages_empty))
            is ConversationsContent.Success -> {
                Filters(state, onFilterSelected)
                if (state.visible.isEmpty()) {
                    EmptyState(stringResource(R.string.messages_empty_unread))
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = Spacing.screen, vertical = Spacing.m),
                        verticalArrangement = Arrangement.spacedBy(Spacing.m),
                    ) {
                        items(state.visible, key = { it.id }) { ConversationRow(it, now, zone) { onOpenChat(it.id) } }
                        item { SafetyTip() }
                    }
                }
            }
        }
    }
}

@Composable
private fun Filters(state: ConversationsUiState, onSelected: (ConversationFilter) -> Unit) {
    val filters = listOf(
        ConversationFilter.ALL to stringResource(R.string.messages_filter_all),
        ConversationFilter.UNREAD to stringResource(R.string.messages_filter_unread, state.unreadConversations),
    )
    LazyRow(
        contentPadding = PaddingValues(horizontal = Spacing.screen),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        items(filters) { (filter, label) ->
            FilterChip(
                selected = state.filter == filter,
                onClick = { onSelected(filter) },
                label = { Text(label, style = MaterialTheme.typography.labelLarge) },
                shape = Shapes.pill,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
}

@Composable
private fun ConversationRow(conversation: Conversation, now: Instant, zone: ZoneId, onClick: () -> Unit) {
    val unread = conversation.unreadCount > 0
    val weight = if (unread) FontWeight.Bold else FontWeight.Normal
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Shapes.panel)
            .background(MaterialTheme.colorScheme.surface)
            .border(Sizes.hairline, WarmBorder.copy(alpha = 0.5f), Shapes.panel)
            .clickable(onClick = onClick)
            .padding(Spacing.cardPadding),
        horizontalArrangement = Arrangement.spacedBy(Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        InitialAvatar(conversation.title)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(
                    conversation.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (conversation.verified) {
                    Icon(
                        painterResource(R.drawable.ic_pet_verified),
                        contentDescription = stringResource(R.string.messages_verified),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(Sizes.icon),
                    )
                }
            }
            if (conversation.petName.isNotEmpty()) {
                Text(
                    stringResource(R.string.messages_pet, conversation.petName),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                conversation.lastMessage,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = weight),
                color = if (unread) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            // Una conversación sin mensajes no tiene hora.
            if (conversation.lastMessageAt != Instant.EPOCH) {
                Text(
                    messageTime(conversation.lastMessageAt, now, zone).asText(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (unread) {
                val description = stringResource(R.string.messages_unread_count, conversation.unreadCount)
                Text(
                    conversation.unreadCount.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .semantics { contentDescription = description }
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                        .padding(horizontal = Spacing.m, vertical = Spacing.xxs),
                )
            }
        }
    }
}

@Composable
private fun MessageTime.asText(): String = when (this) {
    is MessageTime.Hour -> text
    MessageTime.Yesterday -> stringResource(R.string.messages_yesterday)
    is MessageTime.Day -> text
}

@Composable
private fun SafetyTip() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Spacing.m)
            .clip(Shapes.panel)
            .background(Peach.copy(alpha = 0.25f))
            .border(Sizes.hairline, WarmBorder.copy(alpha = 0.6f), Shapes.panel)
            .padding(Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Text(stringResource(R.string.messages_tip_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        Text(stringResource(R.string.messages_tip_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 800)
@Composable
private fun ConversationsScreenPreview() {
    AdoptyTheme {
        ConversationsScreen(
            state = ConversationsUiState(ConversationsContent.Success(FakeData.conversations.map { it.conversation })),
            onFilterSelected = {}, onRetry = {}, onOpenChat = {},
        )
    }
}
