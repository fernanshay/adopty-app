package com.adopty.app.feature.feed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adopty.app.R
import com.adopty.app.core.network.ApiError
import com.adopty.app.core.ui.AdoptyTopBar
import com.adopty.app.core.ui.EmptyState
import com.adopty.app.core.ui.ErrorState
import com.adopty.app.core.ui.FilterChipItem
import com.adopty.app.core.ui.FilterChipRow
import com.adopty.app.core.ui.LoadingState
import com.adopty.app.core.ui.SearchField
import com.adopty.app.data.repository.FakeData
import com.adopty.app.domain.model.FeedFilter
import com.adopty.app.domain.model.FeedPost
import com.adopty.app.domain.model.PostType
import com.adopty.app.ui.theme.AdoptyTheme
import com.adopty.app.ui.theme.Spacing
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult

/** Pantalla de inicio conectada a su ViewModel (spec 01, Figma 70:2). */
@Composable
fun FeedScreen(
    onOpenPet: (petId: Long) -> Unit,
    onOpenReport: (reportId: Long) -> Unit,
    onOpenNotifications: () -> Unit = {},
    viewModel: FeedViewModel = hiltViewModel(),
    commentsViewModel: CommentsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val comments by commentsViewModel.uiState.collectAsStateWithLifecycle()
    // Publicación con la hoja de comentarios abierta (su FeedPost.key).
    var commentsFor by rememberSaveable { mutableStateOf<String?>(null) }
    val openId = commentsFor?.let { (state.content as? FeedContent.Success)?.publicationIds?.get(it) }
    LaunchedEffect(openId) { openId?.let(commentsViewModel::open) }
    LaunchedEffect(Unit) { viewModel.refreshSocial() }

    val context = LocalContext.current
    val adoptionHeadline = stringResource(R.string.share_headline)
    val reportHeadline = stringResource(R.string.share_report_headline)
    val chooserTitle = stringResource(R.string.share_chooser)
    FeedScreen(
        state = state,
        onFilterSelected = viewModel::onFilterSelected,
        onRetry = viewModel::retry,
        onLoadMore = viewModel::loadNextPage,
        onLikeClick = viewModel::onLikeClick,
        onOpenPost = { post -> post.openWith(onOpenPet, onOpenReport) },
        onNoticeShown = viewModel::onNoticeShown,
        onOpenNoticePet = onOpenPet,
        onNotificationsClick = onOpenNotifications,
        onCommentClick = { post -> commentsFor = post.key },
        onShareClick = { post ->
            val headline = if (post.type == PostType.ADOPTION) adoptionHeadline else reportHeadline
            val text = shareText(headline.format(post.pet.name), post.description, post.district ?: post.lastSeenText)
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
            context.startActivity(Intent.createChooser(send, chooserTitle))
        },
        onSaveClick = viewModel::onSaveClick,
        onActionErrorShown = viewModel::onActionErrorShown,
    )
    val key = commentsFor
    if (key != null && openId != null) {
        CommentsSheet(
            state = comments,
            onDraftChange = commentsViewModel::onDraftChange,
            onSend = { commentsViewModel.send { viewModel.onCommentAdded(key) } },
            onRetry = commentsViewModel::load,
            onDismiss = { commentsFor = null },
        )
    }
}

/** FEED_CA09: "Ver ficha" abre el perfil de la mascota y "Ver reporte" el detalle del reporte. */
internal fun FeedPost.openWith(onOpenPet: (Long) -> Unit, onOpenReport: (Long) -> Unit) {
    when (type) {
        PostType.ADOPTION -> pet.id?.let(onOpenPet)
        PostType.REPORT -> onOpenReport(id)
    }
}

/** Versión sin lógica: dibuja [state] y avisa los eventos. Es la que usan previews y tests. */
@Composable
fun FeedScreen(
    state: FeedUiState,
    onFilterSelected: (FeedFilter) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onLikeClick: (FeedPost) -> Unit,
    onOpenPost: (FeedPost) -> Unit,
    modifier: Modifier = Modifier,
    onNoticeShown: () -> Unit = {},
    onOpenNoticePet: (petId: Long) -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onCommentClick: (FeedPost) -> Unit = {},
    onShareClick: (FeedPost) -> Unit = {},
    onSaveClick: (FeedPost) -> Unit = {},
    onActionErrorShown: () -> Unit = {},
) {
    Box(modifier = modifier.fillMaxSize()) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Cabecera fija: marca, buscador y chips (no se desplaza con la lista).
        AdoptyTopBar(
            hasUnreadNotifications = true, // se conecta con notificaciones más adelante
            onLocationClick = {},
            onFiltersClick = {},
            onNotificationsClick = onNotificationsClick,
        )
        SearchField(
            placeholder = stringResource(R.string.feed_search_placeholder),
            onClick = {},
            modifier = Modifier.padding(horizontal = Spacing.xl),
        )
        FilterChipRow(
            items = filterChips(),
            selectedIndex = FeedFilter.entries.indexOf(state.selectedFilter),
            onSelect = { index -> onFilterSelected(FeedFilter.entries[index]) },
            modifier = Modifier.padding(vertical = Spacing.m),
        )

        when (val content = state.content) {
            FeedContent.Loading -> LoadingState()
            FeedContent.Empty -> EmptyState(message = stringResource(R.string.feed_empty))
            is FeedContent.Error -> ErrorState(onRetry = onRetry, message = errorMessage(content.error))
            is FeedContent.Success -> PostList(content, onLoadMore, onLikeClick, onOpenPost, onCommentClick, onShareClick, onSaveClick)
        }
    }
    ActionErrorHost(state.actionFailed, onActionErrorShown, Modifier.align(Alignment.BottomCenter))
    FeedNoticeHost(state.notice, onNoticeShown, onOpenNoticePet, Modifier.align(Alignment.BottomCenter))
    }
}

/** Un "me gusta" o "guardar" que falló. */
@Composable
private fun ActionErrorHost(failed: Boolean, onShown: () -> Unit, modifier: Modifier = Modifier) {
    val hostState = remember { SnackbarHostState() }
    val message = stringResource(R.string.social_action_error)
    LaunchedEffect(failed) {
        if (failed) {
            hostState.showSnackbar(message)
            onShown()
        }
    }
    SnackbarHost(hostState = hostState, modifier = modifier)
}

/** Aviso al volver de otra pantalla: "¡Canela ya está publicada!" con "Ver ficha" (PUB_CA05) o "Reporte publicado" (REP_CA06). */
@Composable
private fun FeedNoticeHost(
    notice: FeedNotice?,
    onShown: () -> Unit,
    onOpenPet: (petId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hostState = remember { SnackbarHostState() }
    val message = when (notice) {
        is FeedNotice.PetPublished -> stringResource(R.string.publication_published, notice.petName)
        FeedNotice.ReportPublished -> stringResource(R.string.report_published)
        FeedNotice.ReportPublishedWithoutPhotos -> stringResource(R.string.report_published_without_photos)
        null -> null
    }
    // Solo la mascota publicada tiene acción: "Ver ficha".
    val action = if (notice is FeedNotice.PetPublished) stringResource(R.string.publication_view_pet) else null
    LaunchedEffect(notice) {
        if (notice != null && message != null) {
            val result = hostState.showSnackbar(message = message, actionLabel = action, duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed && notice is FeedNotice.PetPublished) onOpenPet(notice.petId)
            onShown()
        }
    }
    SnackbarHost(hostState = hostState, modifier = modifier)
}

@Composable
private fun PostList(
    content: FeedContent.Success,
    onLoadMore: () -> Unit,
    onLikeClick: (FeedPost) -> Unit,
    onOpenPost: (FeedPost) -> Unit,
    onCommentClick: (FeedPost) -> Unit,
    onShareClick: (FeedPost) -> Unit,
    onSaveClick: (FeedPost) -> Unit,
    listState: LazyListState = rememberLazyListState(),
) {
    // FEED_CA07 y CA10: al acercarse al final se pide la página siguiente. El ViewModel ignora el pedido
    // si no hay más páginas o ya hay una carga en curso.
    val currentOnLoadMore by rememberUpdatedState(onLoadMore)
    val postCount = content.posts.size
    LaunchedEffect(listState, postCount) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .distinctUntilChanged()
            .filter { last -> shouldLoadMore(last, postCount) }
            .collect { currentOnLoadMore() }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Spacing.l),
        verticalArrangement = Arrangement.spacedBy(Spacing.xl),
    ) {
        items(content.posts, key = { it.key }) { post ->
            PostCard(
                post = post,
                onLikeClick = { onLikeClick(post) },
                onDetailClick = { onOpenPost(post) },
                onCommentClick = { onCommentClick(post) },
                onShareClick = { onShareClick(post) },
                onSaveClick = { onSaveClick(post) },
                interactive = post.key in content.publicationIds,
            )
        }
        if (content.isLoadingMore) {
            item(key = "loading-more") {
                Box(Modifier.fillMaxWidth().padding(Spacing.l), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        if (content.loadMoreFailed) {
            // FEED_CA10: se conserva la lista y se ofrece reintentar la página siguiente.
            item(key = "load-more-error") {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.feed_load_more_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = onLoadMore) {
                        Text(stringResource(R.string.state_retry), style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun filterChips(): List<FilterChipItem> = FeedFilter.entries.map { filter ->
    when (filter) {
        FeedFilter.ALL -> FilterChipItem(stringResource(R.string.feed_filter_all), R.drawable.ic_chip_all)
        FeedFilter.ADOPTION -> FilterChipItem(stringResource(R.string.feed_filter_adoption), R.drawable.ic_chip_adoption)
        FeedFilter.LOST -> FilterChipItem(stringResource(R.string.feed_filter_lost), R.drawable.ic_chip_lost)
        FeedFilter.FOUND -> FilterChipItem(stringResource(R.string.feed_filter_rescued), R.drawable.ic_chip_rescued)
    }
}

@Composable
private fun errorMessage(error: ApiError): String = when (error) {
    is ApiError.Http -> error.message ?: stringResource(R.string.state_error_default)
    ApiError.Network, ApiError.Unexpected -> stringResource(R.string.state_error_default)
    ApiError.InvalidImage -> stringResource(R.string.photo_error_unreadable)
}

// --- Previews de los 4 estados (DoD) ---

@Composable
private fun FeedPreview(content: FeedContent) {
    AdoptyTheme {
        FeedScreen(
            state = FeedUiState(content = content),
            onFilterSelected = {}, onRetry = {}, onLoadMore = {}, onLikeClick = {}, onOpenPost = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844, name = "Éxito")
@Composable
private fun FeedSuccessPreview() = FeedPreview(FeedContent.Success(FakeData.posts.take(2), hasMore = true))

@Preview(showBackground = true, widthDp = 390, heightDp = 844, name = "Cargando")
@Composable
private fun FeedLoadingPreview() = FeedPreview(FeedContent.Loading)

@Preview(showBackground = true, widthDp = 390, heightDp = 844, name = "Vacío")
@Composable
private fun FeedEmptyPreview() = FeedPreview(FeedContent.Empty)

@Preview(showBackground = true, widthDp = 390, heightDp = 844, name = "Error")
@Composable
private fun FeedErrorPreview() = FeedPreview(FeedContent.Error(ApiError.Network))
