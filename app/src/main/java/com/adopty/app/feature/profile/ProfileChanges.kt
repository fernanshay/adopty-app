package com.adopty.app.feature.profile

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Avisa a las pantallas que siguen abiertas de que el usuario guardó su perfil (PROF_CA10).
 * Son contadores: quien los lee compara con el valor que vio al cargar sus datos.
 */
@Singleton
class ProfileChanges @Inject constructor() {

    private val _profile = MutableStateFlow(0)

    /** Sube con cada guardado. */
    val profile: StateFlow<Int> = _profile.asStateFlow()

    private val _lifestyle = MutableStateFlow(0)

    /** Sube solo si cambió algo que interviene en la compatibilidad. */
    val lifestyle: StateFlow<Int> = _lifestyle.asStateFlow()

    fun onSaved(lifestyleChanged: Boolean) {
        _profile.update { it + 1 }
        if (lifestyleChanged) _lifestyle.update { it + 1 }
    }
}
