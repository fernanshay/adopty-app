package com.adopty.app.data.remote

import com.adopty.app.data.remote.dto.CompatibilityResponseDto
import retrofit2.http.GET
import retrofit2.http.Path

/** Compatibilidad del usuario con una mascota (P2). Solo rol `USER`; la calcula una IA externa del backend. */
interface CompatibilityApi {

    @GET("api/compatibility/{idPet}")
    suspend fun get(@Path("idPet") idPet: Long): CompatibilityResponseDto
}
