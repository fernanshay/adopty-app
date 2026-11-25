package com.adopty.app.feature.map

import com.adopty.app.core.network.ApiResult
import com.adopty.app.domain.model.GeoPoint

/** Tipo de caso que se marca en el mapa (spec 03). */
enum class MapCaseType { ADOPTION, LOST, FOUND }

/** Chips del mapa (MAP_CA03). [type] nulo significa "Todos". */
enum class MapCaseFilter(val type: MapCaseType?) {
    ALL(null),
    ADOPTION(MapCaseType.ADOPTION),
    LOST(MapCaseType.LOST),
    FOUND(MapCaseType.FOUND),
}

/**
 * Un marcador del mapa. [id] es el del reporte, o el de la mascota en las adopciones (el backend no envía id de
 * publicación); como salen de tablas distintas, la clave única es [key].
 */
data class MapCase(
    val id: Long,
    val type: MapCaseType,
    val point: GeoPoint,
    val title: String,
    val place: String?,
    val description: String?,
    /** Solo en reportes: la foto de una adopción se pide al tocar el marcador. */
    val photoUrl: String?,
) {
    val key: String get() = "$type-$id"
}

/** [partial]: alguna de las peticiones falló y faltan casos (MAP_CA08). */
data class MapCaseList(val cases: List<MapCase>, val partial: Boolean)

/** Datos de la mascota para la vista previa de una adopción (MAP_CA04). */
data class MapPetPreview(
    val name: String,
    val breed: String,
    val weightKg: Double?,
    val photoUrl: String?,
)

/** Casos del mapa comunitario. */
interface MapCasesRepository {

    /** Reportes abiertos y publicaciones en adopción con coordenadas. Solo falla si fallan todas las peticiones. */
    suspend fun getCases(): ApiResult<MapCaseList>

    suspend fun getPetPreview(petId: Long): ApiResult<MapPetPreview>
}
