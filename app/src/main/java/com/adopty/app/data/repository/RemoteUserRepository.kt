package com.adopty.app.data.repository

import com.adopty.app.core.network.ApiResult
import com.adopty.app.domain.model.ProfileUpdate
import com.adopty.app.core.network.safeApiCall
import com.adopty.app.data.mapper.toDto
import com.adopty.app.data.mapper.toUserProfile
import com.adopty.app.data.remote.UserApi
import com.adopty.app.domain.model.UserProfile
import javax.inject.Inject

class RemoteUserRepository @Inject constructor(
    private val api: UserApi,
) : UserRepository {

    override suspend fun me(): ApiResult<UserProfile> = safeApiCall { api.me().toUserProfile() }

    override suspend fun update(update: ProfileUpdate): ApiResult<UserProfile> =
        safeApiCall { api.update(update.toDto()).toUserProfile() }
}
