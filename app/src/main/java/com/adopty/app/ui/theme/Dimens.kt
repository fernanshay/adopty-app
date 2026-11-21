package com.adopty.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Espacios del prototipo (múltiplos usados en Figma). */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val s = 6.dp
    val m = 8.dp
    val l = 12.dp
    val cardPadding = 14.dp
    val xl = 16.dp
    val screen = 20.dp
    val xxl = 24.dp
}

/** Tamaños fijos de componentes. */
object Sizes {
    val authLogo = 72.dp
    val photoThumb = 96.dp
    val photoRemove = 24.dp
    val iconButton = 36.dp
    val optionsButton = 32.dp
    val headerButton = 40.dp
    val scoreCircle = 48.dp
    val pageDot = 8.dp
    val pageDotActive = 24.dp
    val miniMapHeight = 112.dp
    val mapPin = 32.dp
    val similarCardWidth = 144.dp
    val similarPhotoHeight = 112.dp
    val bottomActionHeight = 48.dp
    val avatar = 44.dp
    val reportButton = 56.dp
    val searchHeight = 34.dp
    val statusDot = 8.dp
    val icon = 18.dp
    val iconSmall = 14.dp
    val hairline = 1.dp
    val stateIcon = 48.dp
    val stateMaxWidth = 320.dp
}

/** Radios de esquina. */
object Shapes {
    val card = RoundedCornerShape(24.dp)
    val tag = RoundedCornerShape(6.dp)
    val small = RoundedCornerShape(8.dp)
    val bottomSheet = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val item = RoundedCornerShape(12.dp)
    val panel = RoundedCornerShape(16.dp)
    val gallery = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
    val pill = RoundedCornerShape(percent = 50)
}
