package com.adopty.app.feature.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adopty.app.core.ui.LoadingState

/** Pantalla inicial (AUTH_CA08): mientras se lee la sesión guardada muestra "cargando" y luego navega. */
@Composable
fun StartScreen(
    onDestination: (StartDestination) -> Unit,
    viewModel: StartViewModel = hiltViewModel(),
) {
    val destination by viewModel.destination.collectAsStateWithLifecycle()
    LaunchedEffect(destination) { destination?.let(onDestination) }
    LoadingState()
}
