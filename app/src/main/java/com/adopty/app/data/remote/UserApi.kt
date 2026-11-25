package com.adopty.app.data.remote

import com.adopty.app.data.remote.dto.UserMeResponseDto
import com.adopty.app.data.remote.dto.UserUpdateRequestDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT

/** Perfil del usuario con sesión (U1 y U2). */
interface UserApi {

    @GET("api/users/me")
    suspend fun me(): UserMeResponseDto

    /** U2. */
    @PUT("api/users/me")
    suspend fun update(@Body body: UserUpdateRequestDto): UserMeResponseDto
}
