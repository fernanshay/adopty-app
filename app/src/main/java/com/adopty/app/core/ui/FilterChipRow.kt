package com.adopty.app.core.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.adopty.app.R
import com.adopty.app.ui.theme.AdoptyTheme
import com.adopty.app.ui.theme.Shapes
import com.adopty.app.ui.theme.Sizes
import com.adopty.app.ui.theme.Spacing

/** Un chip de la fila de filtros. */
data class FilterChipItem(val label: String, @DrawableRes val iconRes: Int)

/**
 * Fila horizontal de filtros con scroll (Figma 70:79). El chip activo es terracota con texto blanco;
 * los demás, gris claro con borde. Solo dibuja: la selección la decide quien la usa.
 */
@Composable
fun FilterChipRow(
    items: List<FilterChipItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = Spacing.xl),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        itemsIndexed(items) { index, item ->
            val selected = index == selectedIndex
            FilterChip(
                selected = selected,
                onClick = { onSelect(index) },
                label = { Text(item.label, style = MaterialTheme.typography.labelLarge) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(item.iconRes),
                        contentDescription = null,
                        modifier = Modifier.size(Sizes.iconSmall),
                    )
                },
                shape = Shapes.pill,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                ),
                border = if (selected) null else BorderStroke(Sizes.hairline, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun FilterChipRowPreview() {
    AdoptyTheme {
        FilterChipRow(
            items = listOf(
                FilterChipItem(stringResource(R.string.preview_filter_all), R.drawable.ic_chip_all),
                FilterChipItem(stringResource(R.string.preview_filter_adoption), R.drawable.ic_chip_adoption),
                FilterChipItem(stringResource(R.string.preview_filter_lost), R.drawable.ic_chip_lost),
                FilterChipItem(stringResource(R.string.preview_filter_rescued), R.drawable.ic_chip_rescued),
            ),
            selectedIndex = 0,
            onSelect = {},
        )
    }
}
