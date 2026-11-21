package com.adopty.app.data.remote

import com.adopty.app.data.remote.dto.PublicationResponseDto
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.PartMap

interface PublicationApi {

    /**
     * PC1. Solo rol `SHELTER`. [fields] son campos de formulario planos (`title`, `pet.name`, …) y cada foto va en
     * una parte `photos` (backend `162aa4f`: ya no hay parte JSON `data`).
     */
    @Multipart
    @POST("api/publications/creation")
    suspend fun create(
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part photos: List<MultipartBody.Part>,
    ): PublicationResponseDto
}
