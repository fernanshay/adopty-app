package com.adopty.app.feature.auth

import androidx.lifecycle.ViewModel
import com.adopty.app.core.session.SessionEvents
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharedFlow
import javax.inject.Inject

/** Expone a la navegación el aviso de sesión vencida (AUTH_CA06). */
@HiltViewModel
class SessionExpiredViewModel @Inject constructor(
    events: SessionEvents,
) : ViewModel() {
    val expired: SharedFlow<Unit> = events.expired
}
