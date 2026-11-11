package com.adopty.app.feature.adoption

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.adopty.app.R
import com.adopty.app.ui.theme.AdoptyTextStyles
import com.adopty.app.ui.theme.Spacing

/** Solicitud de adopción (spec 07). Provisional: el formulario se construye en el sprint 4. */
@Composable
fun AdoptionRequestSheet(petId: Long, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(Spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Text(stringResource(R.string.adoption_request_title), style = AdoptyTextStyles.sectionTitle, color = MaterialTheme.colorScheme.onSurface)
        Text(
            stringResource(R.string.sheet_coming_soon, petId),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
