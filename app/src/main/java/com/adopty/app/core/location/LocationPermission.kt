package com.adopty.app.core.location

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

/**
 * Prepara el pedido del permiso de ubicación del sistema y devuelve la función que lo lanza. Si ya estaba concedido,
 * el sistema responde sin mostrar el diálogo. Basta con uno de los dos permisos (aproximada o precisa).
 */
@Composable
fun rememberLocationPermissionRequester(onGranted: () -> Unit, onDenied: () -> Unit): () -> Unit {
    val currentOnGranted by rememberUpdatedState(onGranted)
    val currentOnDenied by rememberUpdatedState(onDenied)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.any { it }) currentOnGranted() else currentOnDenied()
    }
    return {
        launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }
}
