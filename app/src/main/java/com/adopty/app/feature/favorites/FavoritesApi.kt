package com.adopty.app.feature.favorites

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
data class FavoriteDto(val idPublication: Long, val publicationStatus: Boolean = true)

/** Lo que la lista de favoritos muestra de PublicationResponseDTO. */
@Serializable
data class FavoritePublicationDto(
    val idPublication: Long,
    val petId: Long,
    val title: String? = null,
    val petName: String? = null,
    val location: String? = null,
    val primaryPhotoUrl: String? = null,
)

/** Favoritos del usuario (HU-16, spec 11). */
interface FavoritesApi {
    @GET("api/favorites/mine")
    suspend fun getMine(): List<FavoriteDto>

    @POST("api/favorites/{id}")
    suspend fun add(@Path("id") publicationId: Long): Response<Unit>

    @DELETE("api/favorites/{id}")
    suspend fun remove(@Path("id") publicationId: Long): Response<Unit>

    @GET("api/publications/type")
    suspend fun getActivePublications(@Query("publicationType") type: String = "ADOPTION"): List<FavoritePublicationDto>

    @GET("api/publications/{id}")
    suspend fun getPublication(@Path("id") publicationId: Long): FavoritePublicationDto
}
