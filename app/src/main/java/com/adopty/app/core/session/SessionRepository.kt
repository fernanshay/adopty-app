package com.adopty.app.core.session

/** Sesión guardada en el celular (spec 00). Nunca guarda la contraseña (AUTH_CA12). */
interface SessionRepository {

    /** La sesión si existe y no venció (AUTH_CA08). Si venció, la borra y devuelve `null`. */
    suspend fun current(): Session?

    /** Guarda la sesión y el correo usado (AUTH_CA02, CA12). */
    suspend fun save(session: Session, email: String)

    /** Guarda solo el correo, sin sesión (AUTH_CA13). */
    suspend fun saveLastEmail(email: String)

    /** Cierra la sesión (AUTH_CA06, CA07). Conserva el último correo para el Login. */
    suspend fun clear()

    suspend fun lastEmail(): String?
}
