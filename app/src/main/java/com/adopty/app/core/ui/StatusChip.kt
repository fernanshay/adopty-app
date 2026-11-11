package com.adopty.app.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.adopty.app.R
import com.adopty.app.ui.theme.AdoptyTheme
import com.adopty.app.ui.theme.Shapes
import com.adopty.app.ui.theme.Spacing
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement

/** Variantes de color del chip de estado (Figma 70:110 y 70:179). */
enum class StatusChipStyle { Adoption, Sighted }

/** Chip pequeño junto al nombre de la publicación: "En adopción", "Reporte: Avistado". */
@Composable
fun StatusChip(text: String, style: StatusChipStyle, modifier: Modifier = Modifier) {
    val colors = AdoptyTheme.colors
    val (container, content) = when (style) {
        StatusChipStyle.Adoption -> colors.adoptionContainer to colors.onAdoptionContainer
        StatusChipStyle.Sighted -> colors.sightedContainer to colors.onSightedContainer
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = content,
        modifier = modifier
            .background(container, Shapes.pill)
            .padding(horizontal = Spacing.m, vertical = Spacing.xxs),
    )
}

@Preview(showBackground = true)
@Composable
private fun StatusChipPreview() {
    AdoptyTheme {
        Column(modifier = Modifier.padding(Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            StatusChip(stringResource(R.string.preview_status_adoption), StatusChipStyle.Adoption)
            StatusChip(stringResource(R.string.preview_status_sighted), StatusChipStyle.Sighted)
        }
    }
}
