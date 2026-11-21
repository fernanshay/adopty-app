package com.adopty.app.testutil

import com.adopty.app.core.network.ApiResult
import com.adopty.app.core.session.Session
import com.adopty.app.core.session.SessionRepository
import com.adopty.app.data.repository.AuthRepository
import com.adopty.app.domain.model.NewAccount
import com.adopty.app.domain.model.RegisterOutcome
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.util.Base64

/** Reloj de prueba que se puede adelantar. */
class MutableClock(var millis: Long) : Clock() {
    override fun getZone(): ZoneId = ZoneId.of("UTC")
    override fun withZone(zone: ZoneId): Clock = this
    override fun instant(): Instant = Instant.ofEpochMilli(millis)
}

/** Sesión en memoria. Como la real, `clear` conserva el último correo. */
class FakeSessionRepository(
    var session: Session? = null,
    var email: String? = null,
) : SessionRepository {
    var clearCalls = 0

    override suspend fun current(): Session? = session
    override suspend fun save(session: Session, email: String) {
        this.session = session
        this.email = email
    }

    override suspend fun saveLastEmail(email: String) {
        this.email = email
    }

    override suspend fun clear() {
        clearCalls++
        session = null
    }

    override suspend fun lastEmail(): String? = email
}

/** Repositorio de autenticación falso: se le indica qué responder y guarda las llamadas. */
class FakeAuthRepository : AuthRepository {
    var loginResult: ApiResult<Unit> = ApiResult.Success(Unit)
    var registerResult: ApiResult<RegisterOutcome> = ApiResult.Success(RegisterOutcome.SIGNED_IN)

    /** Si se asigna, las llamadas esperan hasta que se complete (para probar "cargando"). */
    var gate: kotlinx.coroutines.CompletableDeferred<Unit>? = null

    val logins = mutableListOf<Pair<String, String>>()
    val registrations = mutableListOf<NewAccount>()

    override suspend fun login(email: String, password: String): ApiResult<Unit> {
        logins += email to password
        gate?.await()
        return loginResult
    }

    override suspend fun register(account: NewAccount): ApiResult<RegisterOutcome> {
        registrations += account
        gate?.await()
        return registerResult
    }
}

/** JWT de mentira (sin firma real) con el payload indicado, para probar la lectura del rol. */
fun fakeJwt(payloadJson: String): String {
    val encoder = Base64.getUrlEncoder().withoutPadding()
    fun enc(text: String) = encoder.encodeToString(text.toByteArray())
    return "${enc("""{"alg":"HS256","typ":"JWT"}""")}.${enc(payloadJson)}.firma"
}
