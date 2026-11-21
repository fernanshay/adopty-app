package com.adopty.app.core.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

/**
 * Prepara el Photo Picker del sistema y devuelve la función que lo abre (PUB_CA03, REP_CA03).
 * [remaining] es cuántas fotos se pueden agregar todavía. El selector múltiple exige al menos 2, así que con un
 * solo lugar libre se usa el de una foto.
 */
@Composable
fun rememberPhotoPickerLauncher(remaining: Int, onPicked: (List<Uri>) -> Unit): () -> Unit {
    val currentOnPicked by rememberUpdatedState(onPicked)
    val pickMany = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = remaining.coerceAtLeast(MIN_FOR_MULTIPLE)),
    ) { currentOnPicked(it) }
    val pickOne = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { currentOnPicked(listOf(it)) }
    }
    val imagesOnly = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
    return { if (remaining >= MIN_FOR_MULTIPLE) pickMany.launch(imagesOnly) else pickOne.launch(imagesOnly) }
}

private const val MIN_FOR_MULTIPLE = 2
