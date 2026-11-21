package com.adopty.app.data.remote

import com.adopty.app.data.remote.dto.AdoptionRequestBodyDto
import com.adopty.app.data.remote.dto.AdoptionRequestResponseDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/** Solicitudes de adopción (AD1, AD2). Solo rol `USER`. */
interface AdoptionApi {

    @POST("api/adoption-requests")
    suspend fun create(@Body body: AdoptionRequestBodyDto): AdoptionRequestResponseDto

    @GET("api/adoption-requests/mine")
    suspend fun mine(): List<AdoptionRequestResponseDto>
}
