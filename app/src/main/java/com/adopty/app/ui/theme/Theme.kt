package com.adopty.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

private val AdoptyColorScheme = lightColorScheme(
    primary = Terracotta,
    onPrimary = White,
    primaryContainer = TerracottaTint,
    onPrimaryContainer = Terracotta,
    secondary = Coral,
    onSecondary = White,
    background = Ivory,
    onBackground = Ink,
    surface = White,
    onSurface = Ink,
    surfaceVariant = Stone,
    onSurfaceVariant = Cocoa,
    surfaceContainer = Stone,
    surfaceContainerHigh = StoneDark,
    outline = Pebble,
    outlineVariant = Pebble.copy(alpha = 0.5f),
)

/** Colores propios de Adopty que Material 3 no tiene (estados y degradado de marca). */
@Immutable
data class AdoptyExtraColors(
    val adoptionContainer: Color,
    val onAdoptionContainer: Color,
    val sightedContainer: Color,
    val onSightedContainer: Color,
    val brandGradientStart: Color,
    val brandGradientEnd: Color,
) {
    /** Degradado de 135° de los botones principales (Terracota → Coral). */
    val brandGradient: Brush
        get() = Brush.linearGradient(
            colors = listOf(brandGradientStart, brandGradientEnd),
            start = Offset.Zero,
            end = Offset.Infinite,
        )
}

private val DefaultExtraColors = AdoptyExtraColors(
    adoptionContainer = AdoptionContainer,
    onAdoptionContainer = OnAdoptionContainer,
    sightedContainer = SightedContainer,
    onSightedContainer = OnSightedContainer,
    brandGradientStart = Terracotta,
    brandGradientEnd = Coral,
)

val LocalAdoptyColors = staticCompositionLocalOf { DefaultExtraColors }

/**
 * Tema de la app. El prototipo solo tiene modo claro, así que por ahora no hay tema oscuro
 * ni colores dinámicos (Material You): la marca se ve igual en todos los teléfonos.
 */
@Composable
fun AdoptyTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAdoptyColors provides DefaultExtraColors) {
        MaterialTheme(
            colorScheme = AdoptyColorScheme,
            typography = AdoptyTypography,
            content = content,
        )
    }
}

/** Acceso corto: `AdoptyTheme.colors.adoptionContainer`. */
object AdoptyTheme {
    val colors: AdoptyExtraColors
        @Composable get() = LocalAdoptyColors.current
}
