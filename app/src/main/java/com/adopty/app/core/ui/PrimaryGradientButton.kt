package com.adopty.app.core.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.adopty.app.R
import com.adopty.app.ui.theme.AdoptyTheme
import com.adopty.app.ui.theme.Shapes
import com.adopty.app.ui.theme.Sizes
import com.adopty.app.ui.theme.Spacing
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement

private const val DisabledAlpha = 0.5f

/**
 * Botón principal con degradado terracota → coral (Figma: "Solicitar adopción", "Publicar Reporte").
 * Con [loading] muestra un indicador y no acepta clics (evita envíos dobles). [icon] es opcional.
 */
@Composable
fun PrimaryGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    @DrawableRes icon: Int? = null,
) {
    val clickable = enabled && !loading
    Button(
        onClick = onClick,
        enabled = clickable,
        shape = Shapes.pill,
        contentPadding = ButtonDefaults.ContentPadding,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        modifier = modifier
            .heightIn(min = Sizes.reportButton - Spacing.s)
            .alpha(if (enabled) 1f else DisabledAlpha)
            .background(AdoptyTheme.colors.brandGradient, Shapes.pill),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(Sizes.icon),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = Spacing.xxs,
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    if (icon != null) Icon(painterResource(icon), contentDescription = null)
                    Text(text = text, style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun PrimaryGradientButtonPreview() {
    AdoptyTheme {
        Column(modifier = Modifier.padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
            val label = stringResource(R.string.preview_button)
            PrimaryGradientButton(label, onClick = {}, modifier = Modifier.fillMaxWidth())
            PrimaryGradientButton(label, onClick = {}, modifier = Modifier.fillMaxWidth(), enabled = false)
            PrimaryGradientButton(label, onClick = {}, modifier = Modifier.fillMaxWidth(), loading = true)
        }
    }
}
