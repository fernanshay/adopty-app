package com.adopty.app.feature.feed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.adopty.app.R
import com.adopty.app.ui.theme.Spacing

/** Hoja de comentarios (spec 11). Sin lógica. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsSheet(
    state: CommentsUiState,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().imePadding().padding(Spacing.screen),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Text(stringResource(R.string.comments_title), style = MaterialTheme.typography.titleMedium)
            when (val list = state.list) {
                CommentList.Loading -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
                CommentList.Empty -> Message(stringResource(R.string.comments_empty))
                CommentList.Error -> {
                    Message(stringResource(R.string.comments_load_error))
                    TextButton(onClick = onRetry) { Text(stringResource(R.string.state_retry)) }
                }
                is CommentList.Success -> LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(Spacing.m),
                ) {
                    items(list.comments, key = { it.id }) { comment ->
                        Column {
                            Text(comment.author, style = MaterialTheme.typography.titleSmall)
                            Text(comment.content, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            if (state.sendFailed) {
                Text(
                    text = stringResource(R.string.comments_send_error),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = state.draft,
                    onValueChange = onDraftChange,
                    placeholder = { Text(stringResource(R.string.comments_hint)) },
                    enabled = !state.sending,
                    maxLines = 3,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onSend, enabled = state.canSend) {
                    Text(stringResource(R.string.comments_send), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun Message(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
