package com.adopty.app.navigation

import androidx.navigation.NavHostController

/**
 * Navega a [route] vaciando toda la pila: no se puede volver atrás al Login ni a la pantalla inicial.
 * También borra lo guardado de cada pestaña, para que otra cuenta no vea datos de la anterior (NAV_CA04).
 */
internal fun NavHostController.navigateClearingStack(route: Any) {
    navigate(route) { popUpTo(graph.id) { inclusive = true } }
    TopLevelDestination.entries.forEach { clearBackStack(it.route) }
}

/**
 * Navega a una pestaña sin apilar pantallas (NAV_CA01 a CA03): vuelve a Inicio, guarda el estado de la pestaña
 * que se deja y restaura el de la elegida. Se usa [FeedRoute] y no el destino inicial del grafo porque ese
 * (`StartRoute`) ya salió de la pila al entrar a la app.
 */
internal fun NavHostController.navigateToTab(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo<FeedRoute> { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
