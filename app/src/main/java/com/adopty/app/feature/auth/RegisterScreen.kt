package com.adopty.app.feature.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adopty.app.R
import com.adopty.app.core.ui.ChoiceChips
import com.adopty.app.core.ui.PrimaryGradientButton
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.HousingType
import com.adopty.app.ui.theme.AdoptyTheme
import com.adopty.app.ui.theme.Spacing
import com.adopty.app.core.ui.FormCard
import com.adopty.app.core.ui.FormTextField
import com.adopty.app.core.ui.asText

private const val MAX_HOURS = 24
private const val HOURS_MAX_DIGITS = 2
private const val STEPS = 2f

/** Registro con estado (spec 00). "Atrás" del sistema vuelve del paso 2 al paso 1 sin perder datos. */
@Composable
fun RegisterScreen(
    onSignedIn: () -> Unit,
    onAccountCreated: () -> Unit,
    onLogin: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RegisterViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.events.collect {
            when (it) {
                AuthEvent.SignedIn -> onSignedIn()
                AuthEvent.AccountCreated -> onAccountCreated()
                AuthEvent.SignedOut -> Unit
            }
        }
    }
    BackHandler(enabled = state.step == 2) { viewModel.onBack() }
    RegisterScreen(
        state = state,
        onFormChange = viewModel::onFormChange,
        onContinue = viewModel::onContinue,
        onBack = viewModel::onBack,
        onSubmit = viewModel::submit,
        onLogin = onLogin,
        modifier = modifier,
    )
}

/** Registro sin estado: solo dibuja lo que recibe. */
@Composable
fun RegisterScreen(
    state: RegisterUiState,
    onFormChange: ((RegisterForm) -> RegisterForm) -> Unit,
    onContinue: () -> Unit,
    onBack: () -> Unit,
    onSubmit: () -> Unit,
    onLogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screen, vertical = Spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(Spacing.xl),
    ) {
        BrandHeader(
            title = stringResource(R.string.register_title),
            subtitle = stringResource(R.string.register_step, state.step),
        )
        LinearProgressIndicator(
            progress = { state.step / STEPS },
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )

        if (state.step == 1) {
            AccountStep(state, onFormChange, onContinue)
        } else {
            LifestyleStep(state, onFormChange)
        }

        state.error?.let { AuthErrorText(it.asText()) }

        if (state.step == 1) {
            PrimaryGradientButton(
                text = stringResource(R.string.register_continue),
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth(),
                enabled = state.canContinue,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.auth_have_account),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onLogin) {
                    Text(stringResource(R.string.auth_login_link), style = MaterialTheme.typography.labelLarge)
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onBack, enabled = !state.isLoading) {
                    Text(stringResource(R.string.register_back), style = MaterialTheme.typography.labelLarge)
                }
                PrimaryGradientButton(
                    text = stringResource(R.string.register_submit),
                    onClick = onSubmit,
                    modifier = Modifier.weight(1f),
                    enabled = state.canSubmit || state.isLoading,
                    loading = state.isLoading,
                )
            }
        }
    }
}

@Composable
private fun AccountStep(
    state: RegisterUiState,
    onFormChange: ((RegisterForm) -> RegisterForm) -> Unit,
    onContinue: () -> Unit,
) {
    val form = state.form

    FormCard {
        SectionTitle(stringResource(R.string.register_step1_title))
        FieldWithError(
            state, RegisterField.FIRST_NAME, stringResource(R.string.register_first_name), form.firstName,
            onChange = { value -> onFormChange { it.copy(firstName = value) } },
        )
        FieldWithError(
            state, RegisterField.LAST_NAME, stringResource(R.string.register_last_name), form.lastName,
            onChange = { value -> onFormChange { it.copy(lastName = value) } },
        )
        FieldWithError(
            state, RegisterField.EMAIL, stringResource(R.string.auth_email), form.email,
            keyboardType = KeyboardType.Email, contentType = ContentType.EmailAddress,
            onChange = { value -> onFormChange { it.copy(email = value) } },
        )
        FieldWithError(
            state, RegisterField.PHONE, stringResource(R.string.register_phone), form.phone,
            keyboardType = KeyboardType.Phone, contentType = ContentType.PhoneNumber,
            onChange = { value -> onFormChange { it.copy(phone = value) } },
        )
        PasswordTextField(
            value = form.password,
            onValueChange = { value -> onFormChange { it.copy(password = value) } },
            label = stringResource(R.string.auth_password),
            error = state.fieldErrors[RegisterField.PASSWORD]?.asText(),
            contentType = ContentType.NewPassword,
        )
        PasswordTextField(
            value = form.confirmPassword,
            onValueChange = { value -> onFormChange { it.copy(confirmPassword = value) } },
            label = stringResource(R.string.auth_confirm_password),
            error = state.fieldErrors[RegisterField.CONFIRM_PASSWORD]?.asText(),
            imeAction = ImeAction.Done,
            keyboardActions = KeyboardActions(onDone = { onContinue() }),
            contentType = ContentType.NewPassword,
        )
    }
}

@Composable
private fun FieldWithError(
    state: RegisterUiState,
    field: RegisterField,
    label: String,
    value: String,
    onChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
    contentType: ContentType? = null,
) {
    FormTextField(
        value = value,
        onValueChange = onChange,
        label = label,
        error = state.fieldErrors[field]?.asText(),
        keyboardType = keyboardType,
        contentType = contentType,
    )
}

@Composable
private fun LifestyleStep(
    state: RegisterUiState,
    onFormChange: ((RegisterForm) -> RegisterForm) -> Unit,
) {
    val form = state.form
    var hoursText by rememberSaveable { mutableStateOf(form.hoursAwayPerDay?.toString().orEmpty()) }

    FormCard {
        SectionTitle(stringResource(R.string.register_step2_title))
        Text(
            text = stringResource(R.string.register_step2_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FormTextField(
            value = hoursText,
            onValueChange = { text ->
                if (text.length <= HOURS_MAX_DIGITS && text.all(Char::isDigit)) {
                    hoursText = text
                    val hours = text.toIntOrNull()?.takeIf { it in 0..MAX_HOURS }
                    onFormChange { it.copy(hoursAwayPerDay = hours) }
                }
            },
            label = stringResource(R.string.register_hours_away),
            error = if (hoursText.isNotEmpty() && form.hoursAwayPerDay == null) {
                stringResource(R.string.field_error_hours_away)
            } else {
                null
            },
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Done,
        )

        Question(stringResource(R.string.register_has_children)) {
            YesNoChips(form.hasChildren) { value -> onFormChange { it.copy(hasChildren = value) } }
        }
        Question(stringResource(R.string.register_has_other_pets)) {
            YesNoChips(form.hasOtherPets) { value -> onFormChange { it.copy(hasOtherPets = value) } }
        }
        Question(stringResource(R.string.register_housing)) {
            ChoiceChips(
                options = HousingType.entries,
                selected = form.housingType,
                label = { it.label() },
                onSelect = { value -> onFormChange { it.copy(housingType = value) } },
            )
        }
        Question(stringResource(R.string.register_activity)) {
            ChoiceChips(
                options = ActivityLevel.entries,
                selected = form.activityLevel,
                label = { it.label() },
                onSelect = { value -> onFormChange { it.copy(activityLevel = value) } },
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text = text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
}

@Composable
private fun Question(text: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.padding(top = Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Text(text = text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        content()
    }
}

@Composable
private fun YesNoChips(selected: Boolean?, onSelect: (Boolean) -> Unit) {
    ChoiceChips(
        options = listOf(true, false),
        selected = selected,
        label = { stringResource(if (it) R.string.answer_yes else R.string.answer_no) },
        onSelect = onSelect,
    )
}

@Composable
private fun HousingType.label(): String = stringResource(
    when (this) {
        HousingType.APARTMENT -> R.string.housing_apartment
        HousingType.HOUSE -> R.string.housing_house
        HousingType.HOUSE_WITH_GARDEN -> R.string.housing_house_with_garden
        HousingType.FARM -> R.string.housing_farm
        HousingType.SHELTER -> R.string.housing_shelter
        HousingType.OTHER -> R.string.housing_other
    },
)

@Composable
private fun ActivityLevel.label(): String = stringResource(
    when (this) {
        ActivityLevel.LOW -> R.string.activity_low
        ActivityLevel.MEDIUM -> R.string.activity_medium
        ActivityLevel.HIGH -> R.string.activity_high
    },
)

@Composable
private fun RegisterError.asText(): String = when (this) {
    RegisterError.Network -> stringResource(R.string.auth_error_network)
    RegisterError.Generic -> stringResource(R.string.auth_error_generic)
}

// --- Previews de los estados (spec 00) ---

@Composable
private fun RegisterPreview(state: RegisterUiState) = AdoptyTheme {
    RegisterScreen(state, onFormChange = {}, onContinue = {}, onBack = {}, onSubmit = {}, onLogin = {})
}

private val previewStep1 = RegisterForm(
    firstName = "Mariana", lastName = "Gómez", email = "mariana@mail.com",
    password = "secreta123", confirmPassword = "secreta123",
)

@Preview(showBackground = true, heightDp = 1100)
@Composable
private fun RegisterStep1EmptyPreview() = RegisterPreview(RegisterUiState())

@Preview(showBackground = true, heightDp = 1100)
@Composable
private fun RegisterStep1ErrorsPreview() = RegisterPreview(
    RegisterUiState(form = previewStep1.copy(email = "mariana@", password = "1234", confirmPassword = "12")),
)

@Preview(showBackground = true, heightDp = 1100)
@Composable
private fun RegisterStep2Preview() = RegisterPreview(
    RegisterUiState(step = 2, form = previewStep1.copy(hoursAwayPerDay = 6, hasChildren = false, housingType = HousingType.APARTMENT)),
)

@Preview(showBackground = true, heightDp = 1100)
@Composable
private fun RegisterLoadingPreview() = RegisterPreview(
    RegisterUiState(
        step = 2, isLoading = true,
        form = previewStep1.copy(
            hoursAwayPerDay = 6, hasChildren = false, hasOtherPets = true,
            housingType = HousingType.APARTMENT, activityLevel = ActivityLevel.MEDIUM,
        ),
    ),
)
