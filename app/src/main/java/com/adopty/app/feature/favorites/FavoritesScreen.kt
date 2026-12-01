package com.adopty.app.feature.favorites

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.adopty.app.R
import com.adopty.app.core.ui.EmptyState
import com.adopty.app.core.ui.ErrorState
import com.adopty.app.core.ui.LoadingState
import com.adopty.app.ui.theme.Shapes
import com.adopty.app.ui.theme.Sizes
import com.adopty.app.ui.theme.Spacing

/** Lista de favoritos (HU-16, spec 11). */
@Composable
fun FavoritesScreen(
    onOpenPet: (petId: Long) -> Unit = {},
    viewModel: FavoritesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    FavoritesContent(state, viewModel::load, viewModel::remove, onOpenPet)
}

@Composable
private fun FavoritesContent(
    state: FavoritesUiState,
    onRetry: () -> Unit,
    onRemove: (FavoriteItem) -> Unit,
    onOpenPet: (Long) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Text(
            text = stringResource(R.string.favorites_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(Spacing.screen),
        )
        when (state) {
            FavoritesUiState.Loading -> LoadingState()
            FavoritesUiState.Empty -> EmptyState(message = stringResource(R.string.favorites_empty))
            FavoritesUiState.Error -> ErrorState(onRetry = onRetry)
            is FavoritesUiState.Success -> LazyColumn(
                contentPadding = PaddingValues(Spacing.l),
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                if (state.removeFailed) {
                    item(key = "error") {
                        Text(
                            text = stringResource(R.string.favorites_remove_error),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                items(state.items, key = { it.publicationId }) { item ->
                    FavoriteRow(item, onRemove, onOpenPet)
                }
            }
        }
    }
}

@Composable
private fun FavoriteRow(item: FavoriteItem, onRemove: (FavoriteItem) -> Unit, onOpenPet: (Long) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Shapes.card)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(enabled = item.available) { onOpenPet(item.petId) }
            .padding(Spacing.cardPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = item.photoUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(Sizes.avatar)
                .clip(Shapes.tag)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        )
        Column(Modifier.weight(1f).padding(start = Spacing.m)) {
            Text(item.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            val detail = if (item.available) item.location else stringResource(R.string.favorites_unavailable)
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        TextButton(onClick = { onRemove(item) }) {
            Text(stringResource(R.string.favorites_remove), style = MaterialTheme.typography.labelLarge)
        }
    }
}
