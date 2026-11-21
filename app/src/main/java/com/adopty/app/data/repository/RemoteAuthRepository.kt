package com.adopty.app.data.repository

import com.adopty.app.core.network.ApiResult
import com.adopty.app.core.network.safeApiCall
import com.adopty.app.core.session.JwtRoleParser
import com.adopty.app.core.session.Session
import com.adopty.app.core.session.SessionRepository
import com.adopty.app.data.mapper.toDto
import com.adopty.app.data.remote.AuthApi
import com.adopty.app.data.remote.dto.LoginRequestDto
import com.adopty.app.domain.model.NewAccount
import com.adopty.app.domain.model.RegisterOutcome
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RemoteAuthRepository @Inject constructor(
    private val api: AuthApi,
    private val sessions: SessionRepository,
    private val clock: Clock,
) : AuthRepository {

    override suspend fun login(email: String, password: String): ApiResult<Unit> = safeApiCall {
        val response = api.login(LoginRequestDto(email, password))
        val session = Session(
            token = response.accessToken,
            role = JwtRoleParser.roleOf(response.accessToken),
            expiresAtMillis = clock.millis() + response.expiresIn * MILLIS_PER_SECOND,
        )
        sessions.save(session, email)
    }

    override suspend fun register(account: NewAccount): ApiResult<RegisterOutcome> {
        val created = safeApiCall { api.register(account.toDto()) }
        if (created is ApiResult.Failure) return created

        return when (login(account.email, account.password)) {
            is ApiResult.Success -> ApiResult.Success(RegisterOutcome.SIGNED_IN)
            is ApiResult.Failure -> {
                // La cuenta ya existe: se deja el correo escrito en el Login para que solo ponga la contraseña.
                sessions.saveLastEmail(account.email)
                ApiResult.Success(RegisterOutcome.CREATED_BUT_NOT_SIGNED_IN)
            }
        }
    }

    private companion object {
        const val MILLIS_PER_SECOND = 1_000L
    }
}
