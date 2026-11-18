package com.adopty.app.data.repository

import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.core.network.safeApiCall
import com.adopty.app.data.mapper.toPet
import com.adopty.app.data.remote.PetApi
import com.adopty.app.domain.model.Compatibility
import com.adopty.app.domain.model.Pet
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/**
 * Perfil de mascota con el backend real (spec 02). P1 es real; "similares" usa `GET /api/pets/status`
 * (disponibles de la misma especie) porque P3 no existe. Favoritos (P4) no existe y sigue en [fallback].
 * Compatibilidad (P2) tampoco existe, pero **no** se delega al Fake: sus ids se cruzan con los reales y
 * mostraría el porcentaje de otra mascota. Se responde error y la tarjeta muestra "No pudimos calcular…".
 */
class RemotePetRepository(
    private val petApi: PetApi,
    private val fallback: PetRepository,
) : PetRepository {

    override suspend fun getPet(petId: Long): ApiResult<Pet> = safeApiCall { petApi.getPet(petId).toPet() }

    override suspend fun getSimilarPets(petId: Long): ApiResult<List<Pet>> = safeApiCall {
        coroutineScope {
            val current = async { petApi.getPet(petId) }
            val available = async { petApi.getPetsByStatus(AVAILABLE) }
            val specie = current.await().specie
            available.await()
                .filter { it.idPet != petId && it.specie == specie }
                .take(MAX_SIMILAR)
                .map { it.toPet() }
        }
    }

    override suspend fun getCompatibility(petId: Long): ApiResult<Compatibility> =
        ApiResult.Failure(ApiError.Http(HTTP_NOT_IMPLEMENTED, message = null)) // P2 PENDIENTE en el backend

    override suspend fun setFavorite(petId: Long, favorite: Boolean): ApiResult<Unit> =
        fallback.setFavorite(petId, favorite)

    private companion object {
        const val AVAILABLE = "AVAILABLE"
        const val MAX_SIMILAR = 6
        const val HTTP_NOT_IMPLEMENTED = 501
    }
}
