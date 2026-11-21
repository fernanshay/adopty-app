package com.adopty.app.data.repository

import com.adopty.app.core.network.ApiResult
import com.adopty.app.domain.model.NewAccount
import com.adopty.app.domain.model.RegisterOutcome

/** Cuenta y sesión (spec 00). */
interface AuthRepository {

    /** A2. Con éxito guarda la sesión (token, rol, vencimiento) y el correo (AUTH_CA02, CA12). */
    suspend fun login(email: String, password: String): ApiResult<Unit>

    /** A1 y luego A2 con las mismas credenciales (AUTH_CA09). Ver [RegisterOutcome]. */
    suspend fun register(account: NewAccount): ApiResult<RegisterOutcome>
}
