package com.adopty.app.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.adopty.app.R
import com.adopty.app.ui.theme.AdoptyTheme
import com.adopty.app.ui.theme.Sizes
import com.adopty.app.ui.theme.Spacing

/**
 * Cabecera de marca (Figma 70:48): ícono de huella, "Adopty", selector de ubicación,
 * botón de filtros y campana con indicador de no leídas.
 */
@Composable
fun AdoptyTopBar(
    hasUnreadNotifications: Boolean,
    onLocationClick: () -> Unit,
    onFiltersClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(start = Spacing.xl, end = Spacing.xl, top = Spacing.xs, bottom = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            Box(
                modifier = Modifier
                    .size(Sizes.iconButton)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_brand_paw),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(
                    modifier = Modifier.padding(top = Spacing.xxs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xxs),
                ) {
                    Text(
                        text = stringResource(R.string.top_bar_location),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    IconButton(onClick = onLocationClick, modifier = Modifier.size(Sizes.iconSmall)) {
                        Icon(
                            painter = painterResource(R.drawable.ic_chevron_down),
                            contentDescription = stringResource(R.string.top_bar_change_location),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            IconButton(onClick = onFiltersClick, modifier = Modifier.size(Sizes.iconButton)) {
                Icon(
                    painter = painterResource(R.drawable.ic_filters),
                    contentDescription = stringResource(R.string.top_bar_filters),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onNotificationsClick, modifier = Modifier.size(Sizes.iconButton)) {
                Box {
                    Icon(
                        painter = painterResource(R.drawable.ic_bell),
                        contentDescription = stringResource(
                            if (hasUnreadNotifications) R.string.top_bar_unread_notifications
                            else R.string.top_bar_notifications,
                        ),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (hasUnreadNotifications) {
                        UnreadDot(modifier = Modifier.align(Alignment.TopEnd))
                    }
                }
            }
        }
    }
}

/** Punto de "sin leer" con aro del color de fondo (Figma 70:69). */
@Composable
fun UnreadDot(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(Sizes.statusDot)
            .border(Spacing.xxs, MaterialTheme.colorScheme.background, CircleShape)
            .background(MaterialTheme.colorScheme.primary, CircleShape),
    )
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun AdoptyTopBarPreview() {
    AdoptyTheme {
        AdoptyTopBar(hasUnreadNotifications = true, onLocationClick = {}, onFiltersClick = {}, onNotificationsClick = {})
    }
}
