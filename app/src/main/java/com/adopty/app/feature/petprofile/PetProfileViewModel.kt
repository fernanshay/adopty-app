package com.adopty.app.feature.petprofile

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adopty.app.core.network.ApiResult
import com.adopty.app.data.repository.PetRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Perfil de mascota (spec 02). El `petId` llega por la ruta de navegación (PetRoute). */
@HiltViewModel
class PetProfileViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: PetRepository,
) : ViewModel() {

    private val petId: Long = checkNotNull(savedStateHandle["petId"]) { "PetRoute sin petId" }

    private val _uiState = MutableStateFlow(PetProfileUiState())
    val uiState: StateFlow<PetProfileUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    /** "Reintentar" del error a pantalla completa (P1). */
    fun retry() = load()

    private fun load() {
        _uiState.value = PetProfileUiState()
        viewModelScope.launch {
            val pet = when (val result = repository.getPet(petId)) {
                is ApiResult.Success -> PetContent.Success(result.data)
                is ApiResult.Failure -> PetContent.Error(result.error)
            }
            _uiState.update { it.copy(pet = pet) }
        }
        viewModelScope.launch {
            val compatibility = when (val result = repository.getCompatibility(petId)) {
                is ApiResult.Success -> CompatibilityContent.Success(result.data)
                is ApiResult.Failure -> CompatibilityContent.Error
            }
            _uiState.update { it.copy(compatibility = compatibility) }
        }
    }
}
