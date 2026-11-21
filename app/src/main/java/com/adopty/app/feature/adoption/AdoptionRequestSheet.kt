package com.adopty.app.feature.adoption

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.adopty.app.core.ui.label
import com.adopty.app.domain.model.UserProfile
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.HousingType
import com.adopty.app.ui.theme.AdoptyTextStyles
import com.adopty.app.ui.theme.AdoptyTheme
import com.adopty.app.ui.theme.Peach
import com.adopty.app.ui.theme.Shapes
import com.adopty.app.ui.theme.Sizes
import com.adopty.app.ui.theme.Spacing
import com.adopty.app.ui.theme.WarmBorder

/** Etiqueta de prueba del botón "Enviar solicitud" (su texto se reemplaza por el progreso al enviar). */
const val ADOPTION_SEND_TAG = "adoption_send"

/**
 * Solicitud de adopción (spec 07). Sin lógica: dibuja [state] y avisa los eventos. El backend solo recibe la mascota, así
 * que el modal enseña los datos del usuario que verá el albergue en lugar de hacer preguntas que no se guardarían.
 */
@Composable
fun AdoptionRequestSheet(
    petName: String,
    petPhotoUrl: String?,
    state: AdoptionRequestUiState,
    onRetryProfile: () -> Unit,
    onSubmit: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = Spacing.xxl).padding(bottom = Spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        Header(petName, petPhotoUrl)
        Summary(state.profile, onRetryProfile)
        Text(
            stringResource(R.string.adoption_share_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        state.error?.let {
            Text(
                stringResource(it.message()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.l), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f).height(Sizes.bottomActionHeight),
                shape = Shapes.pill,
                enabled = !state.sending,
            ) {
                Text(stringResource(R.string.adoption_cancel), style = MaterialTheme.typography.titleSmall)
            }
            PrimaryGradientButton(
                text = stringResource(R.string.adoption_send),
                onClick = onSubmit,
                loading = state.sending,
                icon = R.drawable.ic_adoption_heart,
                modifier = Modifier.weight(1.6f).testTag(ADOPTION_SEND_TAG),
            )
        }
    }
}

private fun AdoptionError.message() = when (this) {
    AdoptionError.PET_UNAVAILABLE -> R.string.adoption_error_unavailable
    AdoptionError.NOT_ALLOWED -> R.string.adoption_error_not_allowed
    AdoptionError.FAILED -> R.string.adoption_error_failed
}

@Composable
private fun Header(petName: String, petPhotoUrl: String?) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.l), verticalAlignment = Alignment.CenterVertically) {
        AsyncImage(
            model = petPhotoUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(Sizes.scoreCircle).clip(CircleShape).background(Peach),
        )
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
            Text(
                stringResource(R.string.adoption_request_title),
                style = AdoptyTextStyles.sectionTitle,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                stringResource(R.string.adoption_request_for, petName),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Summary(profile: ProfileContent, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Shapes.item)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .border(Sizes.hairline, WarmBorder.copy(alpha = 0.5f), Shapes.item)
            .padding(Spacing.l),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Text(
            stringResource(R.string.adoption_summary_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        when (profile) {
            ProfileContent.Loading -> Box(Modifier.fillMaxWidth().padding(Spacing.m), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            is ProfileContent.Success -> ProfileRows(profile.profile)
            ProfileContent.Error -> {
                Text(
                    stringResource(R.string.adoption_profile_error),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onRetry) {
                    Text(stringResource(R.string.state_retry), style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

@Composable
private fun ProfileRows(profile: UserProfile) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            profile.fullName,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            " • " + (profile.phone ?: stringResource(R.string.adoption_phone_missing)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    profile.housingType?.let { SummaryRow(stringResource(R.string.register_housing), it.label()) }
    SummaryRow(stringResource(R.string.adoption_summary_hours), stringResource(R.string.adoption_hours_value, profile.hoursAwayPerDay))
    SummaryRow(stringResource(R.string.adoption_summary_pets), yesNo(profile.hasOtherPets))
    SummaryRow(stringResource(R.string.adoption_summary_children), yesNo(profile.hasChildren))
    profile.activityLevel?.let { SummaryRow(stringResource(R.string.register_activity), it.label()) }
}

@Composable
private fun yesNo(value: Boolean) = stringResource(if (value) R.string.answer_yes else R.string.answer_no)

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun AdoptionRequestSheetPreview() {
    AdoptyTheme {
        AdoptionRequestSheet(
            petName = "Canela",
            petPhotoUrl = null,
            state = AdoptionRequestUiState(profile = ProfileContent.Success(
                    UserProfile("Ana Torres", "987654321", HousingType.APARTMENT, 4, hasChildren = false, hasOtherPets = true, activityLevel = ActivityLevel.MEDIUM),
                )),
            onRetryProfile = {},
            onSubmit = {},
            onCancel = {},
        )
    }
}
