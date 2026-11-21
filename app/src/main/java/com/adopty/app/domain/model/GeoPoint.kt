package com.adopty.app.domain.model

import kotlinx.serialization.Serializable

/** Un punto del mapa en grados decimales. El backend lo exige en reportes y publicaciones (latitud -90..90, longitud -180..180). */
@Serializable
data class GeoPoint(val latitude: Double, val longitude: Double)
