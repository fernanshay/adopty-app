package com.adopty.app.feature.auth

/** Eventos de una sola vez que la navegación atiende (no son estado de pantalla). */
sealed interface AuthEvent {
    /** Sesión iniciada: ir al Feed sin poder volver atrás (AUTH_CA02, CA09). */
    data object SignedIn : AuthEvent

    /** La cuenta se creó pero no se pudo iniciar sesión: ir al Login con aviso (AUTH_CA13). */
    data object AccountCreated : AuthEvent

    /** Sesión cerrada: ir al Login (AUTH_CA07). */
    data object SignedOut : AuthEvent
}
