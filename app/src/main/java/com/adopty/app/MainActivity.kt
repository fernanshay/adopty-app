package com.adopty.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import com.adopty.app.navigation.AdoptyNavHost
import com.adopty.app.ui.theme.AdoptyTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    /** Se muestra la app con o sin permiso: si se niega, el Feed mostrará su estado de error con "Reintentar". */
    private val requestLocalNetwork =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { showApp() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null && needsLocalNetworkPermission()) {
            // Se pide antes de mostrar la app para que la primera carga del Feed ya tenga acceso al backend.
            requestLocalNetwork.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
        } else {
            showApp()
        }
    }

    private fun showApp() {
        setContent {
            AdoptyTheme {
                AdoptyNavHost()
            }
        }
    }

    /**
     * Solo en debug y desde Android 17 (API 37): el backend de desarrollo está en la red local (10.0.2.2 o la IP
     * de la PC) y el sistema bloquea esas conexiones sin ACCESS_LOCAL_NETWORK. Ver `src/debug/AndroidManifest.xml`.
     */
    private fun needsLocalNetworkPermission(): Boolean =
        BuildConfig.DEBUG &&
            Build.VERSION.SDK_INT >= API_ANDROID_17 &&
            checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED

    private companion object {
        const val API_ANDROID_17 = 37
    }
}
