package com.adopty.app.testutil

import com.adopty.app.core.location.LocationProvider
import com.adopty.app.core.location.LocationResult
import com.adopty.app.domain.model.GeoPoint
import kotlinx.coroutines.CompletableDeferred

/** Proveedor de ubicación falso: devuelve [result] (por defecto, el parque Kennedy de Miraflores). */
class FakeLocationProvider(
    var result: LocationResult = LocationResult.Found(KENNEDY),
) : LocationProvider {
    var calls = 0

    /** Si se asigna, la búsqueda espera hasta que se complete (para probar "Obteniendo ubicación…"). */
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun currentLocation(): LocationResult {
        calls++
        gate?.await()
        return result
    }

    companion object {
        val KENNEDY = GeoPoint(latitude = -12.1211, longitude = -77.0297)
    }
}
