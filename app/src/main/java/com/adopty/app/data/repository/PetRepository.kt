package com.adopty.app.data.repository

import com.adopty.app.core.network.ApiResult
import com.adopty.app.domain.model.Compatibility
import com.adopty.app.domain.model.Pet

/** Datos del perfil de mascota (spec 02). */
interface PetRepository {
    /** P1. */
    suspend fun getPet(petId: Long): ApiResult<Pet>

    /** P2. Si el usuario no hizo el test de adopción responde `ApiError.Http(409)` (PET_CA02). */
    suspend fun getCompatibility(petId: Long): ApiResult<Compatibility>

    /** P3. */
    suspend fun getSimilarPets(petId: Long): ApiResult<List<Pet>>

    /** P4. */
    suspend fun setFavorite(petId: Long, favorite: Boolean): ApiResult<Unit>
}
