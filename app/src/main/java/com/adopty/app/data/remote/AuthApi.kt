package com.adopty.app.data.remote

import com.adopty.app.data.remote.dto.LoginRequestDto
import com.adopty.app.data.remote.dto.LoginResponseDto
import com.adopty.app.data.remote.dto.UserRequestDto
import com.adopty.app.data.remote.dto.UserResponseDto
import retrofit2.http.Body
import retrofit2.http.POST

/** Endpoints públicos de cuenta (A1, A2). */
interface AuthApi {

    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequestDto): LoginResponseDto

    /** Siempre crea un usuario con rol `USER` y no devuelve token. */
    @POST("api/users")
    suspend fun register(@Body body: UserRequestDto): UserResponseDto
}
