package com.adopty.app.data.repository

import com.adopty.app.core.network.ApiResult
import com.adopty.app.core.network.safeApiCall
import com.adopty.app.data.mapper.toAdoptionRequest
import com.adopty.app.data.remote.AdoptionApi
import com.adopty.app.data.remote.dto.AdoptionRequestBodyDto
import com.adopty.app.domain.model.AdoptionRequest
import javax.inject.Inject

class RemoteAdoptionRepository @Inject constructor(
    private val api: AdoptionApi,
) : AdoptionRepository {

    override suspend fun send(petId: Long): ApiResult<AdoptionRequest> =
        safeApiCall { api.create(AdoptionRequestBodyDto(petId)).toAdoptionRequest() }

    override suspend fun mine(): ApiResult<List<AdoptionRequest>> =
        safeApiCall { api.mine().map { it.toAdoptionRequest() } }
}
