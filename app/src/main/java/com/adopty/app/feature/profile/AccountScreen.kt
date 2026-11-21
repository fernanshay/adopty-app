package com.adopty.app.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adopty.app.R
import com.adopty.app.core.ui.PrimaryGradientButton
import com.adopty.app.feature.auth.AuthEvent
import com.adopty.app.ui.theme.AdoptyTheme
import com.adopty.app.ui.theme.Spacing

/** **Provisional** (spec 00, AUTH_CA07): la spec 05 reemplaza esta pestaña por el perfil completo. */
@Composable
fun AccountScreen(
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AccountViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.events.collect { if (it == AuthEvent.SignedOut) onSignedOut() }
    }
    AccountScreen(state = state, onSignOut = viewModel::signOut, modifier = modifier)
}

@Composable
fun AccountScreen(state: AccountUiState, onSignOut: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(Spacing.screen),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterVertically),
    ) {
        Text(
            text = stringResource(R.string.account_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        state.email?.let { email ->
            Text(
                text = stringResource(R.string.account_signed_in_as),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = email,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
        }
        PrimaryGradientButton(
            text = stringResource(R.string.account_sign_out),
            onClick = onSignOut,
            modifier = Modifier.padding(top = Spacing.xl),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AccountPreview() = AdoptyTheme {
    AccountScreen(AccountUiState(email = "mariana@mail.com"), onSignOut = {})
}
