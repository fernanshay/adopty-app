package com.adopty.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.adopty.app.R

// Fuentes del prototipo (Google Fonts, licencia OFL), incluidas como fuentes variables en res/font.
@OptIn(ExperimentalTextApi::class)
private fun variableFont(resId: Int, weight: FontWeight) = Font(
    resId = resId,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

/** Títulos, botones y chips. */
val Quicksand = FontFamily(
    variableFont(R.font.quicksand, FontWeight.Medium),
    variableFont(R.font.quicksand, FontWeight.SemiBold),
    variableFont(R.font.quicksand, FontWeight.Bold),
)

/** Texto corrido, metadatos y etiquetas. */
val PlusJakartaSans = FontFamily(
    variableFont(R.font.plus_jakarta_sans, FontWeight.Normal),
    variableFont(R.font.plus_jakarta_sans, FontWeight.Medium),
    variableFont(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    variableFont(R.font.plus_jakarta_sans, FontWeight.Bold),
)

// Escala tipográfica tomada del Figma (tamaños en px de diseño a 390 de ancho = sp).
val AdoptyTypography = Typography(
    // "Adopty" en la cabecera y títulos de pantalla
    headlineSmall = TextStyle(fontFamily = Quicksand, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 28.sp, letterSpacing = (-0.025).em),
    // Nombre de la mascota en su perfil
    titleLarge = TextStyle(fontFamily = Quicksand, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
    // Nombre en la tarjeta del feed
    titleMedium = TextStyle(fontFamily = Quicksand, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 18.75.sp),
    // Enlaces de acción ("Ver ficha") y botones pequeños
    titleSmall = TextStyle(fontFamily = Quicksand, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 16.sp),
    bodyLarge = TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp),
    // Descripción de la publicación
    bodyMedium = TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 19.5.sp),
    // Distrito y tiempo, buscador
    bodySmall = TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 16.5.sp),
    // Texto de chips de filtro
    labelLarge = TextStyle(fontFamily = Quicksand, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp),
    // Píldoras sobre la foto, hashtags
    labelMedium = TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp),
    // Chips de estado, etiquetas y barra inferior
    labelSmall = TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, lineHeight = 15.sp),
)

/** Estilos del prototipo que no tienen un lugar en la escala de Material 3. */
object AdoptyTextStyles {
    // Insignia sobre la foto: "96% compatible contigo", "IA: Con collar detectado"
    val photoBadge = TextStyle(fontFamily = Quicksand, fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 16.5.sp)
    // Contadores de me gusta y comentarios
    val counter = TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp)
    // Nombre grande en el perfil de mascota
    val petName = TextStyle(fontFamily = Quicksand, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.025).em)
    // "Mestiza (Golden Retriever mix) • 2 años • …"
    val petAttributes = TextStyle(fontFamily = Quicksand, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 17.5.sp)
    // Título de tarjetas del perfil ("96% compatible contigo") y puntaje del círculo
    val cardTitle = TextStyle(fontFamily = Quicksand, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 20.sp)
    // Títulos de sección del perfil ("Conoce a Canela")
    val sectionTitle = TextStyle(fontFamily = Quicksand, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 28.sp)
    // Nombre del albergue y texto de botones grandes ("Contactar", "Solicitar adopción")
    val itemTitle = TextStyle(fontFamily = Quicksand, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp)
    // Etiqueta del marcador en el mini mapa
    val mapLabel = TextStyle(fontFamily = Quicksand, fontWeight = FontWeight.Bold, fontSize = 10.sp, lineHeight = 15.sp)
    // Insignia "Adopción" en las tarjetas de mascotas similares
    val miniBadge = TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight.Bold, fontSize = 9.sp, lineHeight = 13.5.sp)
    // Etiquetas al pie de la tarjeta ("Esterilizada", "Collar celeste")
    val tag = TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 16.sp)
}
