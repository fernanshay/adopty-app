package com.adopty.app.feature.adoption

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.data.repository.AdoptionRepository
import com.adopty.app.data.repository.UserRepository
import com.adopty.app.feature.profile.ProfileChanges
import com.adopty.app.domain.model.AdoptionStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Solicitud de adopción (spec 07). Vive en el perfil de la mascota: lee el `petId` de la ruta (PetRoute) y, al crearse,
 * busca si el usuario ya pidió esta mascota (ADP_CA07). El resumen del usuario se pide recién al abrir el modal.
 */
@HiltViewModel
class AdoptionRequestViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val adoptions: AdoptionRepository,
    private val users: UserRepository,
    private val changes: ProfileChanges,
) : ViewModel() {

    private val petId: Long = checkNotNull(savedStateHandle["petId"]) { "PetRoute sin petId" }

    private val _uiState = MutableStateFlow(AdoptionRequestUiState())
    val uiState: StateFlow<AdoptionRequestUiState> = _uiState.asStateFlow()

    /** Versión del perfil del usuario que se pidió; `null` si todavía no se pidió. */
    private var requestedProfileVersion: Int? = null

    init {
        loadExistingRequest()
    }

    /** ADP_CA01: pide el perfil la primera vez que se abre el modal, y otra vez si el usuario lo cambió (PROF_CA10). */
    fun onSheetOpened() {
        if (requestedProfileVersion == changes.profile.value) return
        loadProfile()
    }

    /** ADP_CA02: "Reintentar" cuando el resumen no cargó. */
    fun retryProfile() = loadProfile()

    /** ADP_CA03 a CA06. */
    fun submit() {
        val state = _uiState.value
        // CA04 (doble envío) y CA08 (ya existe una solicitud, aunque haya sido rechazada)
        if (state.sending || state.status != null) return
        _uiState.update { it.copy(sending = true, error = null) }
        viewModelScope.launch {
            when (val result = adoptions.send(petId)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(sending = false, status = result.data.status, notice = AdoptionNotice.SENT)
                }
                is ApiResult.Failure -> onSendFailed(result.error)
            }
        }
    }

    fun consumeNotice() = _uiState.update { it.copy(notice = null) }

    private suspend fun onSendFailed(error: ApiError) {
        when ((error as? ApiError.Http)?.status) {
            HTTP_CONFLICT -> {
                // CA05: ya había una solicitud; hasta saber cuál es su estado real se muestra como enviada.
                _uiState.update { it.copy(sending = false, status = AdoptionStatus.PENDING, notice = AdoptionNotice.ALREADY_SENT) }
                loadExistingRequest()
            }
            HTTP_NOT_FOUND -> fail(AdoptionError.PET_UNAVAILABLE)
            HTTP_FORBIDDEN -> fail(AdoptionError.NOT_ALLOWED)
            else -> fail(AdoptionError.FAILED)
        }
    }

    private fun fail(error: AdoptionError) = _uiState.update { it.copy(sending = false, error = error) }

    private fun loadProfile() {
        requestedProfileVersion = changes.profile.value
        _uiState.update { it.copy(profile = ProfileContent.Loading) }
        viewModelScope.launch {
            val profile = when (val result = users.me()) {
                is ApiResult.Success -> ProfileContent.Success(result.data)
                is ApiResult.Failure -> ProfileContent.Error
            }
            _uiState.update { it.copy(profile = profile) }
        }
    }

    /** ADP_CA07: si la consulta falla (por ejemplo 403 de un albergue) se ignora y el botón queda normal. */
    private fun loadExistingRequest() = viewModelScope.launch {
        val existing = (adoptions.mine() as? ApiResult.Success)?.data?.firstOrNull { it.petId == petId } ?: return@launch
        _uiState.update { it.copy(status = existing.status) }
    }
}

private const val HTTP_CONFLICT = 409
private const val HTTP_NOT_FOUND = 404
private const val HTTP_FORBIDDEN = 403
