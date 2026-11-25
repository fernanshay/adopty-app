package com.adopty.app.feature.profile

import androidx.compose.runtime.Composable

/**
 * Pestaña Perfil (HU-03, spec 05). Punto de entrada de la funcionalidad: hoy solo muestra la cuenta (spec 00); la sesión de
 * perfil la reemplaza sin tocar la navegación.
 */
@Composable
fun ProfileScreen(onSignedOut: () -> Unit) {
    AccountScreen(onSignedOut = onSignedOut)
}
