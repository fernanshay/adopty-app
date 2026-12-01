package com.adopty.app.data.repository

import com.adopty.app.core.network.ApiResult
import com.adopty.app.core.network.safeApiCall
import com.adopty.app.data.mapper.toPet
import com.adopty.app.data.remote.PetApi
import com.adopty.app.domain.model.Compatibility
import com.adopty.app.domain.model.Pet
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import com.adopty.app.data.mapper.toCompatibility
import com.adopty.app.data.remote.CompatibilityApi
import com.adopty.app.feature.favorites.FavoritesRepository

/**
 * Perfil de mascota con el backend real (spec 02). P1 es real; "similares" usa `GET /api/pets/status`
 * (disponibles de la misma especie) porque P3 no existe. Favoritos (P4) usa los de la publicación activa (spec 11).
 * Compatibilidad (P2) es real desde el backend `162aa4f` (solo rol `USER`; un albergue recibe 403). Nunca se delega al Fake:
 * sus ids se cruzan con los reales y mostraría el porcentaje de otra mascota.
 */
class RemotePetRepository(
    private val petApi: PetApi,
    private val compatibilityApi: CompatibilityApi,
    private val favorites: FavoritesRepository,
) : PetRepository {

    /** Si no se puede saber si es favorita, la ficha se muestra igual con el corazón vacío. */
    override suspend fun getPet(petId: Long): ApiResult<Pet> = safeApiCall {
        coroutineScope {
            val saved = async { favorites.isPetSaved(petId) }
            val pet = petApi.getPet(petId).toPet()
            pet.copy(isFavorite = (saved.await() as? ApiResult.Success)?.data == true)
        }
    }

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
        safeApiCall { compatibilityApi.get(petId).toCompatibility() }

    override suspend fun setFavorite(petId: Long, favorite: Boolean): ApiResult<Unit> =
        favorites.setPetSaved(petId, favorite)

    private companion object {
        const val AVAILABLE = "AVAILABLE"
        const val MAX_SIMILAR = 6
    }
}
