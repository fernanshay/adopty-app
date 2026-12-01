package com.adopty.app.feature.feed

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.AsyncImage
import com.adopty.app.R
import com.adopty.app.core.ui.StatusChip
import com.adopty.app.core.ui.StatusChipStyle
import com.adopty.app.data.repository.FakeData
import com.adopty.app.domain.model.FeedPost
import com.adopty.app.domain.model.PostType
import com.adopty.app.ui.theme.AdoptyTextStyles
import com.adopty.app.ui.theme.AdoptyTheme
import com.adopty.app.ui.theme.Shapes
import com.adopty.app.ui.theme.Sizes
import com.adopty.app.ui.theme.Spacing
import java.time.LocalDateTime

/**
 * Tarjeta del feed (spec 01, Figma 70:101 adopción y 70:170 reporte). Sin lógica: recibe la
 * publicación y avisa los clics. [now] se puede fijar en previews y tests.
 */
@Composable
fun PostCard(
    post: FeedPost,
    onLikeClick: () -> Unit,
    onDetailClick: () -> Unit,
    modifier: Modifier = Modifier,
    now: LocalDateTime = LocalDateTime.now(),
    onCommentClick: () -> Unit = {},
    onShareClick: () -> Unit = {},
    onSaveClick: () -> Unit = {},
    /** Falso en reportes (y si no cargó la parte social): solo se puede compartir. */
    interactive: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(Shapes.card)
            .background(colors.surface)
            .border(Sizes.hairline, colors.outline.copy(alpha = 0.5f), Shapes.card)
            // Tocar cualquier parte de la tarjeta (sobre todo la foto) abre lo mismo que "Ver ficha" o "Ver reporte".
            // Los botones de dentro (me gusta, comentar, compartir, guardar) consumen su propio toque.
            .clickable(onClick = onDetailClick),
    ) {
        PostHeader(post, now)
        PostPhoto(post)
        PostActions(post, interactive, onLikeClick, onCommentClick, onShareClick, onSaveClick)
        PostDescription(post)
        PostFooter(post, onDetailClick)
    }
}

@Composable
private fun PostHeader(post: FeedPost, now: LocalDateTime) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(Spacing.cardPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(photoUrl = post.pet.photoUrls.firstOrNull())
        Column(
            modifier = Modifier.weight(1f).padding(start = Spacing.l - Spacing.xxs),
            verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                // Un título largo cede espacio y se recorta: la etiqueta de estado nunca se parte en varias líneas.
                Text(
                    text = post.pet.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                StatusChip(
                    text = stringResource(post.status.labelRes),
                    style = if (post.type == PostType.ADOPTION) StatusChipStyle.Adoption else StatusChipStyle.Report,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_post_location),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = post.district
                        ?.let { stringResource(R.string.post_location_time, it, relativeTimeText(post.createdAt, now)) }
                        ?: relativeTimeText(post.createdAt, now),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Box(modifier = Modifier.size(Sizes.optionsButton), contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(R.drawable.ic_post_more),
                contentDescription = stringResource(R.string.post_options),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Foto de la mascota dentro de un anillo con el degradado de marca. */
@Composable
private fun Avatar(photoUrl: String?) {
    Box(
        modifier = Modifier
            .size(Sizes.avatar)
            .clip(CircleShape)
            .background(AdoptyTheme.colors.brandGradient)
            .padding(Spacing.xxs),
    ) {
        AsyncImage(
            model = photoUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        )
    }
}

@Composable
private fun PostPhoto(post: FeedPost) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        val photo = post.pet.photoUrls.firstOrNull()
        if (photo == null) {
            Icon(
                painter = painterResource(R.drawable.ic_brand_paw),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.size(Sizes.stateIcon).align(Alignment.Center),
            )
        } else {
            AsyncImage(
                model = photo,
                contentDescription = stringResource(R.string.post_photo, post.pet.name),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Insignia superior: compatibilidad (adopción, a la derecha) o detección de IA (reporte, a la izquierda).
        if (post.showsCompatibilityBadge) {
            PhotoPill(
                icon = R.drawable.ic_post_sparkle,
                modifier = Modifier.align(Alignment.TopEnd).padding(Spacing.l),
            ) {
                Text(
                    text = stringResource(R.string.post_compatibility, post.compatibilityScore!!),
                    style = AdoptyTextStyles.photoBadge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        } else if (post.type == PostType.REPORT && post.aiBadge != null) {
            PhotoPill(
                icon = R.drawable.ic_post_ai,
                modifier = Modifier.align(Alignment.TopStart).padding(Spacing.l),
            ) {
                Text(
                    text = stringResource(R.string.post_ai_badge, post.aiBadge),
                    style = AdoptyTextStyles.photoBadge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        // Insignia inferior: edad y raza (adopción) o dónde se vio (reporte).
        val bottomText = when (post.type) {
            PostType.ADOPTION -> ageAndBreed(post)
            PostType.REPORT -> post.lastSeenText?.let { buildAnnotatedString { append(it) } }
        }
        if (bottomText != null) {
            PhotoPill(
                icon = if (post.type == PostType.ADOPTION) R.drawable.ic_post_calendar else R.drawable.ic_post_eye,
                modifier = Modifier.align(Alignment.BottomStart).padding(Spacing.l),
            ) {
                Text(
                    text = bottomText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ageAndBreed(post: FeedPost) = buildAnnotatedString {
    val age = post.pet.ageYears
    if (age != null) {
        append(
            if (age < 1) stringResource(R.string.pet_age_under_one_year)
            else pluralStringResource(R.plurals.pet_age_years, age, age),
        )
        withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))) {
            append(stringResource(R.string.post_age_breed_separator))
        }
    }
    append(post.pet.breed)
}

/** Píldora blanca translúcida sobre la foto. */
@Composable
private fun PhotoPill(
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Row(
        modifier = modifier
            .clip(Shapes.pill)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
            .border(Sizes.hairline, MaterialTheme.colorScheme.surface.copy(alpha = 0.4f), Shapes.pill)
            .padding(horizontal = Spacing.cardPadding - Sizes.hairline, vertical = Spacing.s + Sizes.hairline),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Icon(painter = painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        content()
    }
}

@Composable
private fun PostActions(
    post: FeedPost,
    interactive: Boolean,
    onLikeClick: () -> Unit,
    onCommentClick: () -> Unit,
    onShareClick: () -> Unit,
    onSaveClick: () -> Unit,
) {
    val iconTint = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Spacing.cardPadding, end = Spacing.cardPadding, top = Spacing.l, bottom = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xl),
        ) {
            if (interactive) {
                Counter(
                    icon = if (post.likedByMe) R.drawable.ic_post_like else R.drawable.ic_post_like_outline,
                    iconTint = if (post.likedByMe) MaterialTheme.colorScheme.primary else iconTint,
                    count = post.likeCount,
                    contentDescription = stringResource(if (post.likedByMe) R.string.post_liked else R.string.post_like),
                    modifier = Modifier.clickable(role = Role.Button, onClick = onLikeClick),
                )
                Counter(
                    icon = R.drawable.ic_post_comment,
                    iconTint = iconTint,
                    count = post.commentCount,
                    contentDescription = stringResource(R.string.post_comments),
                    modifier = Modifier.clickable(role = Role.Button, onClick = onCommentClick),
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_post_share),
                contentDescription = stringResource(R.string.post_share),
                tint = iconTint,
                modifier = Modifier.clickable(role = Role.Button, onClick = onShareClick),
            )
        }
        if (interactive) {
            // "Guardar" = favorito (spec 11); guardado se pinta con el color de marca.
            Icon(
                painter = painterResource(R.drawable.ic_post_bookmark),
                contentDescription = stringResource(if (post.savedByMe) R.string.post_saved else R.string.post_save),
                tint = if (post.savedByMe) MaterialTheme.colorScheme.primary else iconTint,
                modifier = Modifier.clickable(role = Role.Button, onClick = onSaveClick),
            )
        }
    }
}

@Composable
private fun Counter(
    @DrawableRes icon: Int,
    iconTint: Color,
    count: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Icon(painter = painterResource(icon), contentDescription = contentDescription, tint = iconTint)
        Text(text = count.toString(), style = AdoptyTextStyles.counter, color = MaterialTheme.colorScheme.onSurface)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PostDescription(post: FeedPost) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(start = Spacing.cardPadding, end = Spacing.cardPadding, bottom = Spacing.m),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Text(
            text = buildAnnotatedString {
                withStyle(MaterialTheme.typography.titleSmall.toSpanStyle()) { append(post.pet.name) }
                append(" ")
                append(post.description)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (post.hashtags.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                post.hashtags.forEach { hashtag ->
                    Text(
                        text = stringResource(R.string.post_hashtag, hashtag),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun PostFooter(post: FeedPost, onDetailClick: () -> Unit) {
    val divider = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.cardPadding)
            .drawBehind { drawLine(divider, Offset.Zero, Offset(size.width, 0f), Sizes.hairline.toPx()) }
            .padding(top = Spacing.l - Sizes.hairline, bottom = Spacing.l - Spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            post.tags.forEachIndexed { index, tag ->
                // En los reportes la primera etiqueta (rasgo principal) va resaltada, como en el Figma.
                Tag(text = tag, highlighted = post.type == PostType.REPORT && index == 0)
            }
        }
        Row(
            modifier = Modifier
                .padding(start = Spacing.m)
                .clickable(role = Role.Button, onClick = onDetailClick),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(if (post.type == PostType.ADOPTION) R.string.post_view_pet else R.string.post_view_report),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Icon(
                painter = painterResource(R.drawable.ic_post_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun Tag(text: String, highlighted: Boolean) {
    val (container, content) = if (highlighted) {
        AdoptyTheme.colors.reportContainer to AdoptyTheme.colors.onReportContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Text(
        text = text,
        style = AdoptyTextStyles.tag,
        color = content,
        modifier = Modifier
            .background(container, Shapes.tag)
            .padding(horizontal = Spacing.m, vertical = Spacing.xxs),
    )
}

private val PostStatus.labelRes: Int
    get() = when (this) {
        PostStatus.ADOPTION -> R.string.post_status_adoption
        PostStatus.LOST -> R.string.post_status_lost
        PostStatus.FOUND -> R.string.post_status_found
    }

@Composable
private fun relativeTimeText(createdAt: LocalDateTime, now: LocalDateTime): String =
    when (val time = relativeTime(createdAt, now)) {
        RelativeTime.JustNow -> stringResource(R.string.time_just_now)
        is RelativeTime.Minutes -> pluralStringResource(R.plurals.time_minutes_ago, time.value, time.value)
        is RelativeTime.Hours -> pluralStringResource(R.plurals.time_hours_ago, time.value, time.value)
        is RelativeTime.Days -> pluralStringResource(R.plurals.time_days_ago, time.value, time.value)
        is RelativeTime.Weeks -> pluralStringResource(R.plurals.time_weeks_ago, time.value, time.value)
    }

// --- Previews (las fotos no cargan en el panel de preview; se ven en el emulador) ---

private val previewNow = LocalDateTime.of(2026, 11, 10, 18, 0)

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun PostCardAdoptionPreview() {
    AdoptyTheme {
        PostCard(
            post = FakeData.posts[0].copy(createdAt = previewNow.minusHours(2)),
            onLikeClick = {}, onDetailClick = {},
            modifier = Modifier.padding(Spacing.l), now = previewNow,
        )
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun PostCardReportPreview() {
    AdoptyTheme {
        PostCard(
            post = FakeData.posts[1].copy(createdAt = previewNow.minusHours(3), likedByMe = true),
            onLikeClick = {}, onDetailClick = {},
            modifier = Modifier.padding(Spacing.l), now = previewNow,
        )
    }
}
