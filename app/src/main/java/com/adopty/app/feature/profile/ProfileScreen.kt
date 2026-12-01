package com.adopty.app.feature.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adopty.app.R
import com.adopty.app.core.form.FieldError
import com.adopty.app.core.ui.ChoiceChips
import com.adopty.app.core.ui.ErrorState
import com.adopty.app.core.ui.FormCard
import com.adopty.app.core.ui.FormQuestion
import com.adopty.app.core.ui.FormSectionTitle
import com.adopty.app.core.ui.FormTextField
import com.adopty.app.core.ui.LoadingState
import com.adopty.app.core.ui.PrimaryGradientButton
import com.adopty.app.core.ui.asText
import com.adopty.app.core.ui.label
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.HousingType
import com.adopty.app.domain.model.UserProfile
import com.adopty.app.feature.auth.AuthErrorText
import com.adopty.app.feature.auth.AuthEvent
import com.adopty.app.feature.auth.AuthNotice
import com.adopty.app.ui.theme.AdoptyTheme
import com.adopty.app.ui.theme.Spacing
import kotlinx.coroutines.delay

private const val HOURS_MAX_DIGITS = 2
private const val SAVED_NOTICE_MILLIS = 4_000L

/** Pestaña Perfil con estado (spec 05, HU-03). */
@Composable
fun ProfileScreen(
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel(),
    onOpenFavorites: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.events.collect { if (it == AuthEvent.SignedOut) onSignedOut() }
    }
    LaunchedEffect(state.saved) {
        if (state.saved) {
            delay(SAVED_NOTICE_MILLIS)
            viewModel.consumeSaved()
        }
    }
    BackHandler(enabled = state.form != null) { viewModel.onCancel() }
    ProfileScreen(
        state = state,
        onRetry = viewModel::retry,
        onEdit = viewModel::onEdit,
        onCancel = viewModel::onCancel,
        onFormChange = viewModel::onFormChange,
        onSave = viewModel::save,
        onSignOut = viewModel::signOut,
        onOpenFavorites = onOpenFavorites,
        modifier = modifier,
    )
}

/** Pestaña Perfil sin estado: solo dibuja lo que recibe. */
@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onRetry: () -> Unit,
    onEdit: () -> Unit,
    onCancel: () -> Unit,
    onFormChange: ((ProfileForm) -> ProfileForm) -> Unit,
    onSave: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenFavorites: () -> Unit = {},
) {
    when (val load = state.load) {
        ProfileLoad.Loading -> Column(modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            LoadingState(Modifier.weight(1f))
            SignOutButton(onSignOut)
        }
        ProfileLoad.Error -> Column(modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            ErrorState(onRetry = onRetry, modifier = Modifier.weight(1f))
            SignOutButton(onSignOut)
        }
        is ProfileLoad.Success -> Column(
            modifier = modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(Spacing.screen),
            verticalArrangement = Arrangement.spacedBy(Spacing.xl),
        ) {
            Text(
                text = stringResource(if (state.form == null) R.string.profile_title else R.string.profile_edit_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (state.form == null) {
                if (state.saved) AuthNotice(stringResource(R.string.profile_saved), success = true)
                Summary(load.profile, state.showLifestyle)
                PrimaryGradientButton(
                    text = stringResource(R.string.profile_edit),
                    onClick = onEdit,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(onClick = onOpenFavorites, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.favorites_title), style = MaterialTheme.typography.labelLarge)
                }
                SignOutButton(onSignOut, Modifier.fillMaxWidth())
            } else {
                EditForm(load.profile.email, state, state.form, onFormChange)
                state.error?.let { AuthErrorText(it.asText()) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.m),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onCancel, enabled = !state.saving) {
                        Text(stringResource(R.string.profile_cancel), style = MaterialTheme.typography.labelLarge)
                    }
                    PrimaryGradientButton(
                        text = stringResource(R.string.profile_save),
                        onClick = onSave,
                        modifier = Modifier.weight(1f),
                        enabled = state.canSave || state.saving,
                        loading = state.saving,
                    )
                }
            }
        }
    }
}

@Composable
private fun SignOutButton(onSignOut: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(onClick = onSignOut, modifier = modifier.padding(bottom = Spacing.m)) {
        Text(stringResource(R.string.account_sign_out), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun Summary(profile: UserProfile, showLifestyle: Boolean) {
    val noData = stringResource(R.string.profile_no_data)
    FormCard {
        FormSectionTitle(profile.fullName)
        Value(stringResource(R.string.auth_email), profile.email.ifEmpty { noData })
        Value(stringResource(R.string.register_phone), profile.phone ?: stringResource(R.string.adoption_phone_missing))
    }
    if (showLifestyle) {
        FormCard {
            FormSectionTitle(stringResource(R.string.profile_lifestyle_title))
            Value(stringResource(R.string.register_housing), profile.housingType?.label() ?: noData)
            Value(
                stringResource(R.string.adoption_summary_hours),
                stringResource(R.string.adoption_hours_value, profile.hoursAwayPerDay),
            )
            Value(stringResource(R.string.adoption_summary_children), yesNo(profile.hasChildren))
            Value(stringResource(R.string.adoption_summary_pets), yesNo(profile.hasOtherPets))
            Value(stringResource(R.string.profile_activity), profile.activityLevel?.label() ?: noData)
        }
    }
}

@Composable
private fun Value(label: String, value: String) {
    Column(modifier = Modifier.padding(top = Spacing.s)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun yesNo(value: Boolean) = stringResource(if (value) R.string.answer_yes else R.string.answer_no)

@Composable
private fun EditForm(
    email: String,
    state: ProfileUiState,
    form: ProfileForm,
    onFormChange: ((ProfileForm) -> ProfileForm) -> Unit,
) {
    val enabled = !state.saving
    val errors = state.fieldErrors
    FormCard {
        FormTextField(
            value = form.firstName,
            onValueChange = { value -> onFormChange { it.copy(firstName = value) } },
            label = stringResource(R.string.register_first_name),
            error = errors[ProfileField.FIRST_NAME]?.asText(),
            enabled = enabled,
        )
        FormTextField(
            value = form.lastName,
            onValueChange = { value -> onFormChange { it.copy(lastName = value) } },
            label = stringResource(R.string.register_last_name),
            error = errors[ProfileField.LAST_NAME]?.asText(),
            enabled = enabled,
        )
        FormTextField(
            value = email,
            onValueChange = {},
            label = stringResource(R.string.auth_email),
            supportingText = stringResource(R.string.profile_email_readonly),
            enabled = false,
        )
        FormTextField(
            value = form.phone,
            onValueChange = { value -> onFormChange { it.copy(phone = value) } },
            label = stringResource(R.string.register_phone),
            error = errors[ProfileField.PHONE]?.asText(),
            enabled = enabled,
            keyboardType = KeyboardType.Phone,
            imeAction = ImeAction.Done,
        )
    }
    if (!state.showLifestyle) return
    FormCard {
        FormSectionTitle(stringResource(R.string.profile_lifestyle_title))
        val hoursError = errors[ProfileField.HOURS]
        FormTextField(
            value = form.hours,
            onValueChange = { text ->
                if (text.length <= HOURS_MAX_DIGITS && text.all(Char::isDigit)) onFormChange { it.copy(hours = text) }
            },
            label = stringResource(R.string.register_hours_away),
            error = when (hoursError) {
                null -> null
                FieldError.Required -> stringResource(R.string.field_error_hours_away)
                else -> hoursError.asText()
            },
            enabled = enabled,
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Done,
        )
        FormQuestion(stringResource(R.string.register_has_children)) {
            YesNoChips(form.hasChildren, enabled) { value -> onFormChange { it.copy(hasChildren = value) } }
        }
        FormQuestion(stringResource(R.string.register_has_other_pets)) {
            YesNoChips(form.hasOtherPets, enabled) { value -> onFormChange { it.copy(hasOtherPets = value) } }
        }
        FormQuestion(stringResource(R.string.register_housing)) {
            ChoiceChips(
                options = HousingType.entries,
                selected = form.housingType,
                label = { it.label() },
                onSelect = { value -> onFormChange { it.copy(housingType = value) } },
                enabled = enabled,
            )
            errors[ProfileField.HOUSING]?.let { ChoiceError(it.asText()) }
        }
        FormQuestion(stringResource(R.string.register_activity)) {
            ChoiceChips(
                options = ActivityLevel.entries,
                selected = form.activityLevel,
                label = { it.label() },
                onSelect = { value -> onFormChange { it.copy(activityLevel = value) } },
                enabled = enabled,
            )
            errors[ProfileField.ACTIVITY]?.let { ChoiceError(it.asText()) }
        }
    }
}

@Composable
private fun ChoiceError(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
}

@Composable
private fun YesNoChips(selected: Boolean, enabled: Boolean, onSelect: (Boolean) -> Unit) {
    ChoiceChips(
        options = listOf(true, false),
        selected = selected,
        label = { yesNo(it) },
        onSelect = onSelect,
        enabled = enabled,
    )
}

@Composable
private fun ProfileSaveError.asText(): String = stringResource(
    when (this) {
        ProfileSaveError.NETWORK -> R.string.profile_error_network
        ProfileSaveError.GENERIC -> R.string.profile_error_generic
    },
)

// --- Previews de los estados (spec 05) ---

private val previewProfile = UserProfile(
    fullName = "Mariana Gómez", phone = "987654321", housingType = HousingType.APARTMENT, hoursAwayPerDay = 4,
    hasChildren = false, hasOtherPets = true, activityLevel = ActivityLevel.MEDIUM,
    firstName = "Mariana", lastName = "Gómez", email = "mariana@mail.com",
)

@Composable
private fun ProfilePreview(state: ProfileUiState) = AdoptyTheme {
    ProfileScreen(state, onRetry = {}, onEdit = {}, onCancel = {}, onFormChange = {}, onSave = {}, onSignOut = {})
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun ProfileViewPreview() = ProfilePreview(ProfileUiState(load = ProfileLoad.Success(previewProfile)))

@Preview(showBackground = true, heightDp = 1400)
@Composable
private fun ProfileEditPreview() = ProfilePreview(
    ProfileUiState(load = ProfileLoad.Success(previewProfile), form = ProfileFormValidator.formOf(previewProfile)),
)

@Preview(showBackground = true)
@Composable
private fun ProfileLoadingPreview() = ProfilePreview(ProfileUiState())

@Preview(showBackground = true)
@Composable
private fun ProfileErrorPreview() = ProfilePreview(ProfileUiState(load = ProfileLoad.Error))
