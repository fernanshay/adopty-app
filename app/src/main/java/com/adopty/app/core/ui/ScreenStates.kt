package com.adopty.app.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.adopty.app.R
import com.adopty.app.ui.theme.AdoptyTheme
import com.adopty.app.ui.theme.Sizes
import com.adopty.app.ui.theme.Spacing

// Estados genéricos que toda pantalla debe poder mostrar (CLAUDE.md: Cargando / Vacío / Error).
// El prototipo no los dibuja, así que siguen el estilo general: huella de marca y botón principal.

/** Pantalla de carga: indicador circular centrado en color de marca. */
@Composable
fun LoadingState(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.state_loading)
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { contentDescription = description },
        )
    }
}

/** Sin resultados: huella + mensaje. */
@Composable
fun EmptyState(message: String, modifier: Modifier = Modifier) {
    StateMessage(modifier = modifier) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** Error: título, detalle y botón "Reintentar". */
@Composable
fun ErrorState(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    message: String = stringResource(R.string.state_error_default),
) {
    StateMessage(modifier = modifier) {
        Text(
            text = stringResource(R.string.state_error_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        PrimaryGradientButton(text = stringResource(R.string.state_retry), onClick = onRetry)
    }
}

@Composable
private fun StateMessage(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier = modifier.fillMaxSize().padding(Spacing.xxl), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.widthIn(max = Sizes.stateMaxWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.l),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_brand_paw),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(Sizes.stateIcon),
            )
            content()
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 400)
@Composable
private fun LoadingStatePreview() {
    AdoptyTheme { LoadingState() }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 400)
@Composable
private fun EmptyStatePreview() {
    AdoptyTheme { EmptyState(message = stringResource(R.string.preview_empty)) }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 400)
@Composable
private fun ErrorStatePreview() {
    AdoptyTheme { ErrorState(onRetry = {}) }
}
