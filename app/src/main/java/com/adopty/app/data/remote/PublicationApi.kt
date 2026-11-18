package com.adopty.app.data.remote

import com.adopty.app.data.remote.dto.PublicationResponseDto
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

interface PublicationApi {

    /** PC1. Solo rol `SHELTER`. [data] es JSON; cada foto va en una parte `photos`. */
    @Multipart
    @POST("api/publications/creation")
    suspend fun create(
        @Part("data") data: RequestBody,
        @Part photos: List<MultipartBody.Part>,
    ): PublicationResponseDto
}
