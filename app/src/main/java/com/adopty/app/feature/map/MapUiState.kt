package com.adopty.app.feature.map

import com.adopty.app.core.network.ApiError
import com.adopty.app.domain.model.GeoPoint

/** Centro de Lima: donde abre el mapa si no hay ubicación (MAP_CA01). */
val LIMA_CENTER = GeoPoint(latitude = -12.0464, longitude = -77.0428)

/** Carga de los casos (MAP_CA07 y CA08). Los marcadores ya cargados se conservan mientras se vuelve a pedir. */
sealed interface MapLoad {
    data object Loading : MapLoad
    data class Ready(val partial: Boolean) : MapLoad
    data class Failed(val error: ApiError) : MapLoad
}

enum class MapLocationNotice { PermissionDenied, Unavailable }

/** Adónde mover la cámara. [requestId] cambia en cada pedido, para poder volver a centrar en el mismo punto. */
data class MapCameraTarget(val point: GeoPoint = LIMA_CENTER, val requestId: Int = 0)

/** Contenido de la tarjeta de vista previa. Un reporte no pide nada más. */
sealed interface MapPreviewDetail {
    data object Report : MapPreviewDetail
    data object LoadingPet : MapPreviewDetail
    data class Pet(val pet: MapPetPreview) : MapPreviewDetail
    data object PetFailed : MapPreviewDetail
}

data class MapPreview(val case: MapCase, val detail: MapPreviewDetail)

data class MapUiState(
    val cases: List<MapCase> = emptyList(),
    val filter: MapCaseFilter = MapCaseFilter.ALL,
    val load: MapLoad = MapLoad.Loading,
    val userLocation: GeoPoint? = null,
    val locationNotice: MapLocationNotice? = null,
    val camera: MapCameraTarget = MapCameraTarget(),
    val preview: MapPreview? = null,
    /** MAP_CA01: el permiso se pide una vez al entrar; después, solo con "Mi ubicación". */
    val askLocationPermission: Boolean = true,
    /** MAP_CA12: no se pudo cargar el dibujo del mapa. */
    val mapFailed: Boolean = false,
    /** Cambia al reintentar, para crear el mapa de nuevo. */
    val mapAttempt: Int = 0,
) {
    val visibleCases: List<MapCase>
        get() = cases.filter { filter.type == null || it.type == filter.type }

    /** MAP_CA10: solo si se conoce la ubicación. */
    val previewDistance: MapDistance?
        get() {
            val from = userLocation ?: return null
            val to = preview?.case?.point ?: return null
            return mapDistanceOf(distanceInMeters(from, to))
        }
}
