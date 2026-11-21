package com.adopty.app.data.remote

import com.adopty.app.data.remote.dto.UserMeResponseDto
import retrofit2.http.GET

/** Perfil del usuario con sesión (U1). */
interface UserApi {

    @GET("api/users/me")
    suspend fun me(): UserMeResponseDto
}
