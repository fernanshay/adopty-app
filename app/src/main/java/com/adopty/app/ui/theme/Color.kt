package com.adopty.app.ui.theme

import androidx.compose.ui.graphics.Color

// Paleta extraída del prototipo de Figma (nodo 70:2). Figma no define variables,
// así que estos valores se leyeron de los nodos. No usar colores fuera de ui/theme.

// Marca
val Terracotta = Color(0xFFAC3509)          // primario: textos de marca, chip activo, enlaces
val Coral = Color(0xFFFF7043)               // final del degradado de botones principales
val TerracottaTint = Color(0x1AAC3509)      // fondo del ícono de marca (10 %)

// Superficies y texto
val Ivory = Color(0xFFFAFAF5)               // fondo de pantalla y barras
val Stone = Color(0xFFF4F4EF)               // buscador, chips inactivos, etiquetas
val StoneDark = Color(0xFFEDECE8)           // contenedor más oscuro
val Pebble = Color(0xFFDADAD5)              // bordes y divisores (se usa con alfa)
val Ink = Color(0xFF1A1C19)                 // texto principal
val Cocoa = Color(0xFF59413A)               // texto secundario e íconos
val White = Color(0xFFFFFFFF)

// Estados de publicación
val AdoptionContainer = Color(0xFFD1FAE5)   // chip "En adopción"
val OnAdoptionContainer = Color(0xFF065F46)
val ReportContainer = Color(0xFFFEF3C7)    // chip "Reporte: Encontrado/Perdido" y etiquetas de reporte
val OnReportContainer = Color(0xFF78350F)

// Perfil de mascota (Figma 71:2)
val Peach = Color(0xFFFDAA90)               // chip de sexo (fondo al 35 %, borde) y tarjeta de compatibilidad (25 %)
val OnPeach = Color(0xFF783C28)             // texto del chip de sexo
val Blush = Color(0xFFFFDBCE)               // fondo del botón de favorito (50 %)
val WarmBorder = Color(0xFFE0BFB6)          // bordes cálidos (se usa con alfa)
val Taupe = Color(0xFF8D7169)               // viñetas "•" y texto apagado
val Rust = Color(0xFF8D4D38)                // distrito en el perfil
val Mist = Color(0xFFE3E3DE)                // fondo de la galería y borde de chips de rasgos
val AdoptionBorder = Color(0xFFA7F3D0)      // borde del chip "En adopción" del perfil
val Scrim = Color(0xFF000000)               // velos sobre fotos (se usa con alfa)
val MapLand = Color(0xFFF7F3EC)              // fondo del mini mapa del albergue
val MapWater = Color(0xFFE2F1F8)             // agua en el mini mapa
