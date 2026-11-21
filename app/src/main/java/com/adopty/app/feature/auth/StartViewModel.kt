package com.adopty.app.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adopty.app.core.session.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class StartDestination { FEED, LOGIN }

/** AUTH_CA08: al abrir la app decide a dónde ir. `null` mientras lee la sesión guardada. */
@HiltViewModel
class StartViewModel @Inject constructor(
    sessions: SessionRepository,
) : ViewModel() {

    private val _destination = MutableStateFlow<StartDestination?>(null)
    val destination: StateFlow<StartDestination?> = _destination.asStateFlow()

    init {
        viewModelScope.launch {
            // `current()` ya descarta (y borra) una sesión vencida.
            _destination.value = if (sessions.current() != null) StartDestination.FEED else StartDestination.LOGIN
        }
    }
}
