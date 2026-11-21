package com.adopty.app.core.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.adopty.app.R
import com.adopty.app.core.location.LocationStatus
import com.adopty.app.domain.model.GeoPoint
import com.adopty.app.ui.theme.AdoptyTheme
import com.adopty.app.ui.theme.Shapes
import com.adopty.app.ui.theme.Sizes
import com.adopty.app.ui.theme.Spacing
import java.util.Locale

/**
 * Botón "Usar mi ubicación actual" con su estado (PUB_CA12, REP_CA11): buscando, obtenida (con las coordenadas), sin
 * permiso o sin señal. No pide el permiso ni busca nada: avisa con [onUseLocation]. Se comparte entre Publicar y Reportar.
 */
@Composable
fun LocationSection(
    status: LocationStatus,
    point: GeoPoint?,
    onUseLocation: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        OutlinedButton(
            onClick = onUseLocation,
            enabled = enabled && status != LocationStatus.Locating,
            shape = Shapes.pill,
        ) {
            Text(stringResource(R.string.location_use_current), style = MaterialTheme.typography.labelLarge)
        }

        when {
            status == LocationStatus.Locating -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(Sizes.icon), strokeWidth = Spacing.xxs)
                Text(
                    text = stringResource(R.string.location_locating),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            status == LocationStatus.PermissionDenied -> {
                Text(
                    text = stringResource(R.string.location_permission_denied),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                OpenSettingsButton()
            }
            status == LocationStatus.Unavailable -> Text(
                text = stringResource(R.string.location_unavailable),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
            point != null -> Text(
                text = stringResource(R.string.location_obtained, point.format()),
                style = MaterialTheme.typography.bodySmall,
                color = AdoptyTheme.colors.onAdoptionContainer,
            )
            else -> Text(
                text = stringResource(R.string.location_required_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Lleva a los ajustes de la app, donde se puede conceder el permiso que se negó. */
@Composable
private fun OpenSettingsButton() {
    val context = LocalContext.current
    TextButton(
        onClick = {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            context.startActivity(intent)
        },
    ) {
        Text(stringResource(R.string.location_open_settings), style = MaterialTheme.typography.labelLarge)
    }
}

/** `-12.12110, -77.02970` (siempre con punto decimal). */
internal fun GeoPoint.format(): String = String.format(Locale.US, "%.5f, %.5f", latitude, longitude)

@Preview(showBackground = true)
@Composable
private fun LocationSectionPreview() = AdoptyTheme {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xl)) {
        LocationSection(LocationStatus.Idle, null, onUseLocation = {})
        LocationSection(LocationStatus.Locating, null, onUseLocation = {})
        LocationSection(LocationStatus.Obtained, GeoPoint(-12.1211, -77.0297), onUseLocation = {})
        LocationSection(LocationStatus.PermissionDenied, null, onUseLocation = {})
        LocationSection(LocationStatus.Unavailable, null, onUseLocation = {})
    }
}
