package com.adopty.app.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.adopty.app.R
import com.adopty.app.ui.theme.AdoptyTheme
import com.adopty.app.ui.theme.Shapes
import com.adopty.app.ui.theme.Spacing

/**
 * Aviso de que quedó un borrador sin publicar (PUB_CA10, REP_CA09), con "Recuperar" y "Descartar". El borrador solo
 * guarda textos: el aviso recuerda que las fotos hay que elegirlas de nuevo.
 */
@Composable
fun DraftBanner(
    onRestore: () -> Unit,
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = Shapes.item,
        color = AdoptyTheme.colors.reportContainer,
    ) {
        Column(
            modifier = Modifier.padding(Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(
                text = stringResource(R.string.draft_found),
                style = MaterialTheme.typography.bodyMedium,
                color = AdoptyTheme.colors.onReportContainer,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onDiscard) {
                    Text(stringResource(R.string.draft_discard), style = MaterialTheme.typography.labelLarge)
                }
                TextButton(onClick = onRestore) {
                    Text(stringResource(R.string.draft_restore), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DraftBannerPreview() = AdoptyTheme {
    DraftBanner(onRestore = {}, onDiscard = {}, modifier = Modifier.padding(Spacing.xl))
}
