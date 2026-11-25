package com.adopty.app.data.repository

import com.adopty.app.core.network.ApiResult
import com.adopty.app.domain.model.ProfileUpdate
import com.adopty.app.domain.model.UserProfile

interface UserRepository {

    /** U1: datos del usuario con sesión. */
    suspend fun me(): ApiResult<UserProfile>

    /** U2: guarda el perfil completo y devuelve cómo quedó. */
    suspend fun update(update: ProfileUpdate): ApiResult<UserProfile>
}
