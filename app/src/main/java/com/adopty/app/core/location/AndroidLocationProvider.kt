package com.adopty.app.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.adopty.app.domain.model.GeoPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import kotlin.coroutines.resume

/**
 * [LocationProvider] con `LocationManager` (sin Play Services). Prueba los proveedores activos en orden
 * (combinado, red, GPS) y, si ninguno responde a tiempo, usa la última ubicación conocida. Con solo el permiso de
 * ubicación aproximada no usa el GPS, que exige la precisa.
 */
class AndroidLocationProvider @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : LocationProvider {

    override suspend fun currentLocation(): LocationResult {
        val fine = isGranted(Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = isGranted(Manifest.permission.ACCESS_COARSE_LOCATION)
        if (!fine && !coarse) return LocationResult.PermissionDenied

        val manager = context.getSystemService(LocationManager::class.java) ?: return LocationResult.Unavailable
        for (provider in providers(manager, fine)) {
            val location = try {
                withTimeoutOrNull(TIMEOUT_MS) { current(manager, provider) } ?: lastKnown(manager, provider)
            } catch (e: SecurityException) {
                null // este proveedor exige un permiso que no se concedió
            }
            if (location != null) return LocationResult.Found(GeoPoint(location.latitude, location.longitude))
        }
        return LocationResult.Unavailable
    }

    private fun providers(manager: LocationManager, fine: Boolean): List<String> = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
        add(LocationManager.NETWORK_PROVIDER)
        if (fine) add(LocationManager.GPS_PROVIDER)
    }.filter { manager.isProviderEnabled(it) }

    @SuppressLint("MissingPermission") // el permiso se verificó en currentLocation
    private suspend fun current(manager: LocationManager, provider: String): Location? =
        suspendCancellableCoroutine { continuation ->
            val signal = CancellationSignal()
            continuation.invokeOnCancellation { signal.cancel() }
            LocationManagerCompat.getCurrentLocation(manager, provider, signal, ContextCompat.getMainExecutor(context)) {
                continuation.resume(it)
            }
        }

    @SuppressLint("MissingPermission") // el permiso se verificó en currentLocation
    private fun lastKnown(manager: LocationManager, provider: String): Location? = manager.getLastKnownLocation(provider)

    private fun isGranted(permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
