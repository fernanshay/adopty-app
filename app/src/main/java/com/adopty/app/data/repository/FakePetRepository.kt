package com.adopty.app.data.repository

import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.domain.model.Compatibility
import com.adopty.app.domain.model.Pet
import com.adopty.app.domain.model.PetStatus
import kotlinx.coroutines.delay

/**
 * Mascotas en memoria (S1). [testCompleted] en `false` simula al usuario sin test de adopción
 * (P2 responde 409); [forcedError] fuerza un fallo en todas las llamadas.
 */
class FakePetRepository(
    private val delayMillis: Long = 800,
    private val pets: List<Pet> = FakeData.pets,
    private val compatibility: Map<Long, Compatibility> = FakeData.compatibility,
) : PetRepository {

    var forcedError: ApiError? = null
    var testCompleted: Boolean = true

    /** Si se asigna, solo la compatibilidad falla con este error (por ejemplo, 403 para un albergue). */
    var compatibilityError: ApiError? = null

    private val favorites = mutableSetOf<Long>()

    override suspend fun getPet(petId: Long): ApiResult<Pet> = respond {
        val pet = pets.find { it.id == petId } ?: return@respond notFound()
        ApiResult.Success(pet.copy(isFavorite = petId in favorites))
    }

    override suspend fun getCompatibility(petId: Long): ApiResult<Compatibility> = respond {
        compatibilityError?.let { return@respond ApiResult.Failure(it) }
        if (!testCompleted) {
            return@respond ApiResult.Failure(ApiError.Http(409, "Completa el test de adopción para ver tu compatibilidad"))
        }
        compatibility[petId]?.let { ApiResult.Success(it) } ?: notFound()
    }

    override suspend fun getSimilarPets(petId: Long): ApiResult<List<Pet>> = respond {
        ApiResult.Success(pets.filter { it.id != petId && it.status == PetStatus.AVAILABLE })
    }

    override suspend fun setFavorite(petId: Long, favorite: Boolean): ApiResult<Unit> = respond {
        if (favorite) favorites += petId else favorites -= petId
        ApiResult.Success(Unit)
    }

    private suspend fun <T> respond(block: () -> ApiResult<T>): ApiResult<T> {
        delay(delayMillis)
        forcedError?.let { return ApiResult.Failure(it) }
        return block()
    }

    private fun notFound() = ApiResult.Failure(ApiError.Http(404, "Mascota no encontrada"))
}
