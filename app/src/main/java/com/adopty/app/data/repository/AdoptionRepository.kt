package com.adopty.app.data.repository

import com.adopty.app.core.network.ApiResult
import com.adopty.app.domain.model.AdoptionRequest

/** Solicitudes de adopción del usuario (spec 07). */
interface AdoptionRepository {

    /** AD1: envía la solicitud. 409 si ya existe una para esa mascota, 404 si no tiene publicación activa. */
    suspend fun send(petId: Long): ApiResult<AdoptionRequest>

    /** AD2: todas las solicitudes del usuario. */
    suspend fun mine(): ApiResult<List<AdoptionRequest>>
}
