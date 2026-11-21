package com.adopty.app.core.ui

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import coil3.compose.AsyncImage
import com.adopty.app.R
import com.adopty.app.ui.theme.Shapes
import com.adopty.app.ui.theme.Sizes
import com.adopty.app.ui.theme.Spacing

/**
 * Fotos elegidas (PUB_CA03, REP_CA03): miniaturas en fila con ✕ para quitar, insignia "Principal" en la primera
 * y "Hacer principal" en las demás, más el botón "Agregar fotos" mientras queden lugares. No abre el selector:
 * avisa con [onAdd] y quien la usa lanza el Photo Picker. Se comparte entre Publicar y Reportar.
 */
@Composable
fun PhotoPickerSection(
    photos: List<Uri>,
    remaining: Int,
    onAdd: () -> Unit,
    onRemove: (Uri) -> Unit,
    onMakePrimary: (Uri) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showPrimary: Boolean = true,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Text(
            text = stringResource(if (showPrimary) R.string.photos_hint else R.string.photos_hint_simple),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(Spacing.l),
        ) {
            photos.forEachIndexed { index, photo ->
                PhotoThumb(
                    photo = photo,
                    isPrimary = showPrimary && index == 0,
                    showPrimary = showPrimary,
                    enabled = enabled,
                    onRemove = { onRemove(photo) },
                    onMakePrimary = { onMakePrimary(photo) },
                )
            }
            if (remaining > 0) AddPhotoTile(enabled = enabled, onClick = onAdd)
        }
    }
}

@Composable
private fun PhotoThumb(
    photo: Uri,
    isPrimary: Boolean,
    showPrimary: Boolean,
    enabled: Boolean,
    onRemove: () -> Unit,
    onMakePrimary: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box {
            AsyncImage(
                model = photo,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(Sizes.photoThumb)
                    .clip(Shapes.item)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            )
            val removeLabel = stringResource(R.string.photos_remove)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(Spacing.xs)
                    .alpha(if (enabled) 1f else DISABLED_ALPHA)
                    .size(Sizes.photoRemove)
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f), CircleShape)
                    .clickable(enabled = enabled, onClick = onRemove)
                    .semantics { contentDescription = removeLabel },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.size(Sizes.icon),
                )
            }
            if (isPrimary) {
                Text(
                    text = stringResource(R.string.photos_primary),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(Spacing.xs)
                        .background(MaterialTheme.colorScheme.primary, Shapes.pill)
                        .padding(horizontal = Spacing.m, vertical = Spacing.xxs),
                )
            }
        }
        if (showPrimary && !isPrimary) {
            TextButton(onClick = onMakePrimary, enabled = enabled) {
                Text(stringResource(R.string.photos_make_primary), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun AddPhotoTile(enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(Sizes.photoThumb)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .clip(Shapes.item)
            .border(BorderStroke(Sizes.hairline, MaterialTheme.colorScheme.primary), Shapes.item)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Icon(
                painter = painterResource(R.drawable.ic_nav_add),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(R.string.photos_add),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = Spacing.s),
            )
        }
    }
}

/** Con el formulario bloqueado (enviando o con fotos pendientes) los controles se ven apagados. */
private const val DISABLED_ALPHA = 0.4f
