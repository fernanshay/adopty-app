package com.adopty.app.core.session

import com.adopty.app.domain.model.Role

/** Sesión iniciada. [expiresAtMillis] es la hora (epoch, en ms) en que vence el token (dura 15 min). */
data class Session(
    val token: String,
    val role: Role,
    val expiresAtMillis: Long,
)
