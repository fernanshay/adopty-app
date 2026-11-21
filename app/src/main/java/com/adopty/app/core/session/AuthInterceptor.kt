package com.adopty.app.core.session

import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import javax.inject.Inject

/**
 * AUTH_CA05: agrega `Authorization: Bearer <token>` cuando hay sesión vigente.
 * AUTH_CA06: un 401 en cualquier endpoint que no sea login o registro borra la sesión y avisa.
 * Un 401 del login son credenciales incorrectas (AUTH_CA03), no una sesión vencida.
 */
class AuthInterceptor @Inject constructor(
    private val sessions: SessionRepository,
    private val events: SessionEvents,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val isAuthCall = original.isAuthCall()

        val request = if (isAuthCall) {
            original
        } else {
            // OkHttp ya corre este código fuera del hilo principal.
            runBlocking { sessions.current() }
                ?.let { original.newBuilder().header(AUTHORIZATION, "$BEARER ${it.token}").build() }
                ?: original
        }

        val response = chain.proceed(request)
        if (response.code == HTTP_UNAUTHORIZED && !isAuthCall) {
            runBlocking { sessions.clear() }
            events.notifyExpired()
        }
        return response
    }

    private fun Request.isAuthCall(): Boolean {
        val path = url.encodedPath
        return path.startsWith(AUTH_PATH) || (method == "POST" && path == REGISTER_PATH)
    }

    private companion object {
        const val AUTHORIZATION = "Authorization"
        const val BEARER = "Bearer"
        const val AUTH_PATH = "/api/auth/"
        const val REGISTER_PATH = "/api/users"
        const val HTTP_UNAUTHORIZED = 401
    }
}
