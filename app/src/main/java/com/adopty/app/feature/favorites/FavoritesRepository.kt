package com.adopty.app.feature.favorites

import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.core.network.safeApiCall
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import retrofit2.HttpException
import retrofit2.Response
import javax.inject.Inject

data class FavoriteItem(
    val publicationId: Long,
    val petId: Long,
    val name: String,
    val location: String?,
    val photoUrl: String?,
    /** Falso si la publicación se cerró (FAV_CA03). */
    val available: Boolean,
)

interface FavoritesRepository {
    suspend fun getSavedIds(): ApiResult<Set<Long>>
    suspend fun getFavorites(): ApiResult<List<FavoriteItem>>
    suspend fun setSaved(publicationId: Long, saved: Boolean): ApiResult<Unit>

    /** La ficha conoce la mascota, no la publicación (FAV_CA05). */
    suspend fun isPetSaved(petId: Long): ApiResult<Boolean>
    suspend fun setPetSaved(petId: Long, saved: Boolean): ApiResult<Unit>
}

class RemoteFavoritesRepository @Inject constructor(private val api: FavoritesApi) : FavoritesRepository {

    override suspend fun getSavedIds(): ApiResult<Set<Long>> =
        safeApiCall { api.getMine().map { it.idPublication }.toSet() }

    override suspend fun getFavorites(): ApiResult<List<FavoriteItem>> = safeApiCall {
        coroutineScope {
            val favorites = api.getMine()
            if (favorites.isEmpty()) return@coroutineScope emptyList()
            val active = api.getActivePublications().associateBy { it.idPublication }
            favorites.map { favorite ->
                async {
                    // Las cerradas no vienen en la lista de activas: se piden una por una.
                    val publication = active[favorite.idPublication] ?: publicationOrNull(favorite.idPublication)
                    publication?.toItem(available = favorite.publicationStatus)
                }
            }.awaitAll().filterNotNull()
        }
    }

    /** Un 409 al guardar o un 404 al quitar significan que ya estaba como se pedía. */
    override suspend fun setSaved(publicationId: Long, saved: Boolean): ApiResult<Unit> = safeApiCall {
        if (saved) {
            api.add(publicationId).orThrow(alreadyDone = 409)
        } else {
            api.remove(publicationId).orThrow(alreadyDone = 404)
        }
    }

    override suspend fun isPetSaved(petId: Long): ApiResult<Boolean> = safeApiCall {
        val savedIds = api.getMine().map { it.idPublication }.toSet()
        savedIds.isNotEmpty() && activePublicationId(petId) in savedIds
    }

    /** Sin publicación activa no se puede guardar: es un fallo y el corazón vuelve atrás. */
    override suspend fun setPetSaved(petId: Long, saved: Boolean): ApiResult<Unit> =
        when (val id = safeApiCall { activePublicationId(petId) }) {
            is ApiResult.Failure -> id
            is ApiResult.Success -> id.data?.let { setSaved(it, saved) } ?: ApiResult.Failure(ApiError.Unexpected)
        }

    private suspend fun activePublicationId(petId: Long): Long? =
        api.getActivePublications().firstOrNull { it.petId == petId }?.idPublication

    private suspend fun publicationOrNull(id: Long): FavoritePublicationDto? = try {
        api.getPublication(id)
    } catch (e: HttpException) {
        if (e.code() == 404) null else throw e
    }

    private fun FavoritePublicationDto.toItem(available: Boolean) = FavoriteItem(
        publicationId = idPublication,
        petId = petId,
        name = petName?.takeIf { it.isNotBlank() } ?: title.orEmpty(),
        location = location?.takeIf { it.isNotBlank() },
        photoUrl = primaryPhotoUrl,
        available = available,
    )

    private fun Response<Unit>.orThrow(alreadyDone: Int) {
        if (!isSuccessful && code() != alreadyDone) throw HttpException(this)
    }
}
