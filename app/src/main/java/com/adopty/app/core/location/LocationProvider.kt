package com.adopty.app.core.location

import com.adopty.app.domain.model.GeoPoint

/** Resultado de buscar la ubicación actual del usuario. */
sealed interface LocationResult {
    data class Found(val point: GeoPoint) : LocationResult

    /** El usuario no concedió el permiso de ubicación. */
    data object PermissionDenied : LocationResult

    /** Hay permiso pero no se pudo obtener una ubicación: GPS apagado, sin señal o tiempo agotado. */
    data object Unavailable : LocationResult
}

/** En qué va el botón "Usar mi ubicación actual" de los formularios (PUB_CA12, REP_CA11). */
enum class LocationStatus { Idle, Locating, Obtained, PermissionDenied, Unavailable }

/** Obtiene la ubicación actual (una sola vez). El permiso lo pide la pantalla antes de llamar. */
interface LocationProvider {
    suspend fun currentLocation(): LocationResult
}
