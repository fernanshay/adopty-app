package com.adopty.app.navigation

import androidx.lifecycle.ViewModel
import com.adopty.app.core.session.SessionRepository
import com.adopty.app.domain.model.Role
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** Entrega el rol actual para decidir a dónde lleva el botón central (ver [centerButtonRoute]). */
@HiltViewModel
class CenterButtonViewModel @Inject constructor(
    private val sessions: SessionRepository,
) : ViewModel() {

    /** Se pregunta en cada toque: el rol cambia si el usuario cierra sesión y entra con otra cuenta. */
    suspend fun currentRole(): Role? = sessions.current()?.role
}
