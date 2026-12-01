package com.adopty.app.feature.contact

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.AsyncImage
import com.adopty.app.R
import com.adopty.app.core.ui.PrimaryGradientButton
import com.adopty.app.ui.theme.AdoptyTextStyles
import com.adopty.app.ui.theme.AdoptyTheme
import com.adopty.app.ui.theme.Peach
import com.adopty.app.ui.theme.Shapes
import com.adopty.app.ui.theme.Sizes
import com.adopty.app.ui.theme.Spacing
import com.adopty.app.ui.theme.WarmBorder

const val CONTACT_INPUT_TAG = "contact_input"
const val CONTACT_SEND_TAG = "contact_send"

/**
 * Contacto rápido con el albergue (spec 08). Sin lógica: dibuja [state] y avisa los eventos. Las preguntas rápidas se arman
 * con el nombre real de la mascota (CON_CA02).
 */
@Composable
fun ContactShelterSheet(
    petName: String,
    petPhotoUrl: String?,
    state: ContactUiState,
    onTextChange: (String) -> Unit,
    onSuggestionSelected: (String) -> Unit,
    onSubmit: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Los botones quedan fijos abajo; lo demás se desplaza si no cabe (por ejemplo con el teclado abierto).
    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = Spacing.xxl)
            .padding(bottom = Spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        Column(
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.l),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.l), verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = petPhotoUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(Sizes.scoreCircle).clip(CircleShape).background(Peach),
                )
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                    Text(stringResource(R.string.contact_shelter_title), style = AdoptyTextStyles.sectionTitle, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        stringResource(R.string.contact_about_pet, petName),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(stringResource(R.string.contact_suggestions_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            listOf(
                stringResource(R.string.contact_suggestion_available, petName),
                stringResource(R.string.contact_suggestion_visit, petName),
                stringResource(R.string.contact_suggestion_walks, petName),
            ).forEach { suggestion ->
                Text(
                    suggestion,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(Shapes.item)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .border(Sizes.hairline, WarmBorder.copy(alpha = 0.5f), Shapes.item)
                        .clickable { onSuggestionSelected(suggestion) }
                        .padding(Spacing.l),
                )
            }
            Text(stringResource(R.string.contact_own_message), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(
                value = state.text,
                onValueChange = onTextChange,
                placeholder = { Text(stringResource(R.string.contact_message_hint)) },
                shape = Shapes.item,
                minLines = 3,
                maxLines = 5,
                isError = state.error,
                modifier = Modifier.fillMaxWidth().testTag(CONTACT_INPUT_TAG),
            )
            if (state.unavailable) {
                Text(stringResource(R.string.contact_unavailable), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }
            if (state.error) {
                Text(stringResource(R.string.contact_error), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.l), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                onClick = onCancel,
                enabled = !state.sending,
                shape = Shapes.pill,
                modifier = Modifier.weight(1f).height(Sizes.bottomActionHeight),
            ) {
                Text(stringResource(R.string.contact_cancel), style = MaterialTheme.typography.titleSmall)
            }
            PrimaryGradientButton(
                text = stringResource(R.string.contact_start),
                onClick = onSubmit,
                enabled = state.canSend || state.sending,
                loading = state.sending,
                icon = R.drawable.ic_contact_chat,
                modifier = Modifier.weight(1.6f).testTag(CONTACT_SEND_TAG),
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ContactShelterSheetPreview() {
    AdoptyTheme {
        ContactShelterSheet("Canela", null, ContactUiState(text = "¡Hola! Me encantó Canela."), {}, {}, {}, {})
    }
}
