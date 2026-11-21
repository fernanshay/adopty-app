package com.adopty.app.feature.messages

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.adopty.app.ui.theme.Peach
import com.adopty.app.ui.theme.Sizes

/** Círculo con la inicial del albergue: el backend no tiene avatares. */
@Composable
fun InitialAvatar(name: String, modifier: Modifier = Modifier, size: Dp = Sizes.avatar) {
    Box(modifier.size(size).background(Peach, CircleShape), contentAlignment = Alignment.Center) {
        Text(
            name.firstOrNull { it.isLetter() }?.uppercase().orEmpty(),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
