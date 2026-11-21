package com.adopty.app.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.adopty.app.R
import kotlinx.serialization.KSerializer
import kotlinx.serialization.serializer

/** Pestañas de la barra inferior, en el orden del Figma (70:3). */
enum class TopLevelDestination(
    val route: Any,
    internal val serializer: KSerializer<*>,
    @param:StringRes val labelRes: Int,
    @param:DrawableRes val iconRes: Int,
) {
    FEED(FeedRoute, serializer<FeedRoute>(), R.string.nav_feed, R.drawable.ic_nav_home),
    MAP(MapRoute, serializer<MapRoute>(), R.string.nav_map, R.drawable.ic_nav_map),
    REPORT(ReportRoute, serializer<ReportRoute>(), R.string.nav_report, R.drawable.ic_nav_add),
    MESSAGES(MessagesRoute, serializer<MessagesRoute>(), R.string.nav_messages, R.drawable.ic_nav_messages),
    PROFILE(ProfileRoute, serializer<ProfileRoute>(), R.string.nav_profile, R.drawable.ic_nav_profile),
    ;

    /** Nombre con el que Navigation Compose registra la ruta. */
    internal val routeName: String get() = serializer.descriptor.serialName
}

/** Pestaña que debe marcarse para la ruta actual (null si la ruta no es una pestaña). */
fun selectedTab(currentRoute: String?): TopLevelDestination? {
    if (currentRoute == null) return null
    // La ruta puede traer argumentos: "Nombre/{arg}" o "Nombre?arg={arg}".
    val routeName = currentRoute.substringBefore('/').substringBefore('?')
    return TopLevelDestination.entries.firstOrNull { it.routeName == routeName }
}

/**
 * La barra inferior solo se muestra en las pantallas principales (no en el perfil de mascota). El botón central
 * "Reportar" es una acción: abre un formulario de pantalla completa sin barra, igual que Publicar mascota.
 */
fun shouldShowBottomBar(currentRoute: String?): Boolean {
    val tab = selectedTab(currentRoute)
    return tab != null && tab != TopLevelDestination.REPORT
}
