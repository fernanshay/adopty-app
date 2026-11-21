package com.adopty.app.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.adopty.app.core.ui.PrimaryGradientButton
import com.adopty.app.ui.theme.AdoptyTheme
import com.adopty.app.ui.theme.Spacing
import com.adopty.app.core.ui.FormCard
import com.adopty.app.core.ui.FormTextField

/** Aviso que se muestra arriba del Login según cómo se llegó a él. */
enum class LoginNotice { SessionExpired, AccountCreated }

/** Login con estado (spec 00). Los eventos del ViewModel llevan a la navegación. */
@Composable
fun LoginScreen(
    notice: LoginNotice?,
    onSignedIn: () -> Unit,
    onCreateAccount: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LoginViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.events.collect { if (it == AuthEvent.SignedIn) onSignedIn() }
    }
    LoginScreen(
        state = state,
        notice = notice,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onSubmit = viewModel::submit,
        onCreateAccount = onCreateAccount,
        modifier = modifier,
    )
}

/** Login sin estado: solo dibuja lo que recibe. */
@Composable
fun LoginScreen(
    state: LoginUiState,
    notice: LoginNotice?,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onCreateAccount: () -> Unit,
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
            title = stringResource(R.string.auth_login_title),
            subtitle = stringResource(R.string.auth_login_subtitle),
        )

        when (notice) {
            LoginNotice.SessionExpired -> AuthNotice(stringResource(R.string.auth_notice_session_expired), success = false)
            LoginNotice.AccountCreated -> AuthNotice(stringResource(R.string.auth_notice_account_created), success = true)
            null -> Unit
        }

        FormCard {
            FormTextField(
                value = state.email,
                onValueChange = onEmailChange,
                label = stringResource(R.string.auth_email),
                enabled = !state.isLoading,
                keyboardType = KeyboardType.Email,
                contentType = ContentType.EmailAddress,
            )
            PasswordTextField(
                value = state.password,
                onValueChange = onPasswordChange,
                label = stringResource(R.string.auth_password),
                enabled = !state.isLoading,
                imeAction = ImeAction.Done,
                keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            )
        }

        PrimaryGradientButton(
            text = stringResource(R.string.auth_login_button),
            onClick = onSubmit,
            modifier = Modifier.fillMaxWidth(),
            enabled = state.canSubmit || state.isLoading,
            loading = state.isLoading,
        )

        state.error?.let { AuthErrorText(it.asText()) }

        Spacer(Modifier.height(Spacing.xs))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.auth_no_account),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onCreateAccount, enabled = !state.isLoading) {
                Text(stringResource(R.string.auth_create_account_link), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun LoginError.asText(): String = when (this) {
    LoginError.InvalidCredentials -> stringResource(R.string.auth_error_invalid_credentials)
    LoginError.Network -> stringResource(R.string.auth_error_network)
    LoginError.Generic -> stringResource(R.string.auth_error_generic)
}

// --- Previews de los estados (spec 00) ---

@Composable
private fun LoginPreview(state: LoginUiState, notice: LoginNotice? = null) = AdoptyTheme {
    LoginScreen(state, notice, onEmailChange = {}, onPasswordChange = {}, onSubmit = {}, onCreateAccount = {})
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun LoginEmptyPreview() = LoginPreview(LoginUiState())

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun LoginReadyPreview() =
    LoginPreview(LoginUiState(email = "mariana@mail.com", password = "secreta123"), LoginNotice.SessionExpired)

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun LoginLoadingPreview() =
    LoginPreview(LoginUiState(email = "mariana@mail.com", password = "secreta123", isLoading = true))

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun LoginErrorPreview() = LoginPreview(
    LoginUiState(email = "mariana@mail.com", password = "mala", error = LoginError.InvalidCredentials),
    LoginNotice.AccountCreated,
)
