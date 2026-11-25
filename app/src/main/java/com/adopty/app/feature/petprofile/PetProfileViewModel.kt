package com.adopty.app.feature.petprofile

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.data.repository.PetRepository
import com.adopty.app.data.repository.PublicationLocationRepository
import com.adopty.app.feature.profile.ProfileChanges
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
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
    private val locations: PublicationLocationRepository,
    private val changes: ProfileChanges,
) : ViewModel() {

    private val petId: Long = checkNotNull(savedStateHandle["petId"]) { "PetRoute sin petId" }

    private val _uiState = MutableStateFlow(PetProfileUiState())
    val uiState: StateFlow<PetProfileUiState> = _uiState.asStateFlow()

    private var loadJobs: List<Job> = emptyList()
    private var compatibilityJob: Job? = null

    init {
        // Se mira antes de cargar: un guardado posterior a este punto obliga a volver a pedir (PROF_CA10).
        var seenLifestyle = changes.lifestyle.value
        load()
        viewModelScope.launch {
            changes.lifestyle.collect { version ->
                if (version != seenLifestyle) {
                    seenLifestyle = version
                    reloadCompatibility()
                }
            }
        }
    }

    /** "Reintentar" del error a pantalla completa (P1). */
    fun retry() = load()

    /** PET_CA04: el corazón cambia al instante y se revierte si la API falla. */
    fun onFavoriteClick() {
        val current = (_uiState.value.pet as? PetContent.Success)?.pet ?: return
        val favorite = !current.isFavorite
        setFavorite(favorite)
        viewModelScope.launch {
            if (repository.setFavorite(petId, favorite) is ApiResult.Failure) setFavorite(!favorite)
        }
    }

    private fun setFavorite(favorite: Boolean) = _uiState.update { state ->
        val content = state.pet as? PetContent.Success ?: return@update state
        state.copy(pet = PetContent.Success(content.pet.copy(isFavorite = favorite)))
    }

    /** Ficha, compatibilidad y similares se piden a la vez; cada una actualiza su parte (PET_CA02). */
    private fun load() {
        loadJobs.forEach { it.cancel() } // una respuesta de la carga anterior ya no sirve
        _uiState.value = PetProfileUiState()
        loadJobs = listOf(loadPet(), loadSimilarPets(), loadLocation())
        reloadCompatibility()
    }

    private fun reloadCompatibility() {
        compatibilityJob?.cancel()
        _uiState.update { it.copy(compatibility = CompatibilityContent.Loading) }
        compatibilityJob = loadCompatibility()
    }

    /** PET_CA08 y CA09: si no hay ubicación o falla, la línea simplemente no se muestra. */
    private fun loadLocation() = viewModelScope.launch {
        val location = (locations.locationOf(petId) as? ApiResult.Success)?.data
        _uiState.update { it.copy(location = location) }
    }

    private fun loadPet() = viewModelScope.launch {
        val pet = when (val result = repository.getPet(petId)) {
            is ApiResult.Success -> PetContent.Success(result.data)
            is ApiResult.Failure -> PetContent.Error(result.error)
        }
        _uiState.update { it.copy(pet = pet) }
    }

    private fun loadCompatibility() = viewModelScope.launch {
        val compatibility = when (val result = repository.getCompatibility(petId)) {
            is ApiResult.Success -> CompatibilityContent.Success(result.data)
            is ApiResult.Failure -> when ((result.error as? ApiError.Http)?.status) {
                HTTP_CONFLICT -> CompatibilityContent.TestRequired
                HTTP_FORBIDDEN -> CompatibilityContent.Hidden
                else -> CompatibilityContent.Error
            }
        }
        _uiState.update { it.copy(compatibility = compatibility) }
    }

    private fun loadSimilarPets() = viewModelScope.launch {
        // Si fallan, la sección simplemente no se muestra.
        val similar = (repository.getSimilarPets(petId) as? ApiResult.Success)?.data.orEmpty()
        _uiState.update { it.copy(similarPets = similar) }
    }
}

/** P2 responde 409 si el usuario no hizo el test de adopción (api-contract.md). */
private const val HTTP_CONFLICT = 409
private const val HTTP_FORBIDDEN = 403
