package com.adopty.app.feature.notifications

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adopty.app.R
import com.adopty.app.core.ui.EmptyState
import com.adopty.app.core.ui.ErrorState
import com.adopty.app.core.ui.LoadingState
import com.adopty.app.core.ui.UnreadDot
import com.adopty.app.feature.messages.MessageTime
import com.adopty.app.feature.messages.messageTime
import com.adopty.app.ui.theme.AdoptyTextStyles
import com.adopty.app.ui.theme.AdoptyTheme
import com.adopty.app.ui.theme.Peach
import com.adopty.app.ui.theme.Shapes
import com.adopty.app.ui.theme.Sizes
import com.adopty.app.ui.theme.Spacing
import com.adopty.app.ui.theme.WarmBorder
import java.time.Instant
import java.time.ZoneId

/** Notificaciones dentro de la app (HU-14, spec 12) conectadas a su ViewModel. */
@Composable
fun NotificationsScreen(viewModel: NotificationsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val back = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.refresh() }
    NotificationsScreen(
        state = state,
        onBack = { back?.onBackPressed() },
        onRetry = viewModel::retry,
        onMarkRead = viewModel::markRead,
        onMarkAllRead = viewModel::markAllRead,
    )
}

/** Versión sin lógica: dibuja [state] y avisa los eventos. */
@Composable
fun NotificationsScreen(
    state: NotificationsUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onMarkRead: (Long) -> Unit,
    onMarkAllRead: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.m, vertical = Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    painterResource(R.drawable.ic_pet_back),
                    contentDescription = stringResource(R.string.notifications_back),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                stringResource(R.string.notifications_title),
                style = AdoptyTextStyles.sectionTitle,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (state.unreadCount > 0) {
                TextButton(onClick = onMarkAllRead) {
                    Text(stringResource(R.string.notifications_mark_all), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        when (val content = state.content) {
            NotificationsContent.Loading -> LoadingState()
            NotificationsContent.Error -> ErrorState(onRetry = onRetry)
            NotificationsContent.Empty -> EmptyState(stringResource(R.string.notifications_empty))
            is NotificationsContent.Success -> LazyColumn(
                contentPadding = PaddingValues(horizontal = Spacing.screen, vertical = Spacing.m),
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                items(content.notifications, key = { it.id }) { NotificationRow(it) { onMarkRead(it.id) } }
            }
        }
    }
}

/** NOT_CA03: tocar una sin leer la marca como leída. */
@Composable
private fun NotificationRow(notification: AppNotification, onClick: () -> Unit) {
    val unread = !notification.read
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Shapes.panel)
            .background(if (unread) Peach.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface)
            .border(Sizes.hairline, WarmBorder.copy(alpha = 0.5f), Shapes.panel)
            .clickable(enabled = unread, onClick = onClick)
            .padding(Spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Text(
                notification.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = if (unread) FontWeight.Bold else FontWeight.Normal),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (unread) UnreadDot()
        }
        Text(notification.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(
            timeText(notification.createdAt),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun timeText(at: Instant): String = when (val time = messageTime(at, Instant.now(), ZoneId.systemDefault())) {
    is MessageTime.Hour -> time.text
    MessageTime.Yesterday -> stringResource(R.string.messages_yesterday)
    is MessageTime.Day -> time.text
}

@Preview(showBackground = true, widthDp = 390, heightDp = 600)
@Composable
private fun NotificationsScreenPreview() {
    AdoptyTheme {
        NotificationsScreen(
            state = NotificationsUiState(
                NotificationsContent.Success(
                    listOf(AppNotification(1, "Nuevo mensaje", "Ana te envió un mensaje", false, Instant.now())),
                ),
            ),
            onBack = {}, onRetry = {}, onMarkRead = {}, onMarkAllRead = {},
        )
    }
}
