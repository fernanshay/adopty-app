package com.adopty.app.data.repository

import com.adopty.app.core.network.ApiResult
import com.adopty.app.core.network.safeApiCall
import com.adopty.app.data.remote.FeedApi
import javax.inject.Inject

/** Ubicación aproximada de una mascota (spec 02, HU-05). */
interface PublicationLocationRepository {

    /** Barrio o distrito de su publicación de adopción activa; `null` si no hay. */
    suspend fun locationOf(petId: Long): ApiResult<String?>
}

class RemotePublicationLocationRepository @Inject constructor(
    private val api: FeedApi,
) : PublicationLocationRepository {

    /** El backend no permite pedir la publicación de una mascota: se filtra la lista de activas. */
    override suspend fun locationOf(petId: Long): ApiResult<String?> = safeApiCall {
        api.getPublications().firstOrNull { it.petId == petId }?.location?.trim()?.takeIf { it.isNotEmpty() }
    }
}
