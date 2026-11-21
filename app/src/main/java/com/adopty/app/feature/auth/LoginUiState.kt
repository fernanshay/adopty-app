package com.adopty.app.feature.auth

sealed interface LoginError {
    /** 401: correo o contraseña incorrectos (AUTH_CA03). */
    data object InvalidCredentials : LoginError
    data object Network : LoginError
    data object Generic : LoginError
}

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: LoginError? = null,
) {
    /** AUTH_CA01. */
    val canSubmit: Boolean get() = !isLoading && CredentialsValidator.canLogin(email, password)
}
