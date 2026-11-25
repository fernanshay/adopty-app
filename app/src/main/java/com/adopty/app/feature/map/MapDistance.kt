package com.adopty.app.feature.map

import com.adopty.app.domain.model.GeoPoint
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Distancia en línea recta lista para mostrar (MAP_CA10): metros redondeados o kilómetros con un decimal. */
sealed interface MapDistance {
    data class Meters(val value: Int) : MapDistance
    data class Kilometers(val value: String) : MapDistance
}

/** Fórmula del semiverseno sobre una Tierra esférica: suficiente para distancias dentro de una ciudad. */
fun distanceInMeters(from: GeoPoint, to: GeoPoint): Double {
    val latitude1 = Math.toRadians(from.latitude)
    val latitude2 = Math.toRadians(to.latitude)
    val halfLatitude = (latitude2 - latitude1) / 2
    val halfLongitude = Math.toRadians(to.longitude - from.longitude) / 2
    val h = sin(halfLatitude).pow(2) + cos(latitude1) * cos(latitude2) * sin(halfLongitude).pow(2)
    return 2 * EARTH_RADIUS_METERS * asin(sqrt(h))
}

fun mapDistanceOf(meters: Double): MapDistance {
    val rounded = (meters / 10).roundToInt() * 10
    return if (rounded < 1000) {
        MapDistance.Meters(rounded)
    } else {
        MapDistance.Kilometers(String.format(Locale.US, "%.1f", meters / 1000))
    }
}

private const val EARTH_RADIUS_METERS = 6_371_000.0
