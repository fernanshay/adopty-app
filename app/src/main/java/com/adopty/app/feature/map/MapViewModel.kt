package com.adopty.app.feature.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adopty.app.core.location.LocationProvider
import com.adopty.app.core.location.LocationResult
import com.adopty.app.core.network.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Mapa comunitario (spec 03): ubicación, casos, chips y vista previa. */
@HiltViewModel
class MapViewModel @Inject constructor(
    private val repository: MapCasesRepository,
    private val locationProvider: LocationProvider,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MapUiState())
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    private var casesJob: Job? = null
    private var locationJob: Job? = null
    private var petJob: Job? = null

    /**
     * Cada vez que se muestra la pestaña. El ViewModel sobrevive al cambiar de pestaña, pero el dibujo del mapa se crea
     * de nuevo: un fallo anterior ya no vale (MAP_CA12).
     */
    fun onScreenShown() {
        _uiState.update { it.copy(mapFailed = false) }
        loadCases()
    }

    /** Al mostrar la pestaña y con "Reintentar": pide los casos sin borrar los que ya se ven. */
    fun loadCases() {
        casesJob?.cancel()
        _uiState.update { it.copy(load = MapLoad.Loading) }
        casesJob = viewModelScope.launch {
            when (val result = repository.getCases()) {
                is ApiResult.Failure -> _uiState.update { it.copy(load = MapLoad.Failed(result.error)) }
                is ApiResult.Success -> showCases(result.data)
            }
        }
    }

    private fun showCases(list: MapCaseList) {
        _uiState.update { state ->
            // La vista previa sigue abierta solo si su caso todavía existe.
            val preview = state.preview?.let { open ->
                list.cases.firstOrNull { it.key == open.case.key }?.let { open.copy(case = it) }
            }
            state.copy(cases = list.cases, load = MapLoad.Ready(list.partial), preview = preview)
        }
        if (_uiState.value.preview == null) petJob?.cancel()
    }

    fun onPermissionAsked() = _uiState.update { it.copy(askLocationPermission = false) }

    /** MAP_CA01 y CA06: busca la posición y centra el mapa en ella. */
    fun onPermissionGranted() {
        if (locationJob?.isActive == true) return
        locationJob = viewModelScope.launch {
            when (val result = locationProvider.currentLocation()) {
                is LocationResult.Found -> _uiState.update {
                    it.copy(
                        userLocation = result.point,
                        locationNotice = null,
                        camera = MapCameraTarget(result.point, it.camera.requestId + 1),
                    )
                }
                LocationResult.PermissionDenied -> onPermissionDenied()
                LocationResult.Unavailable ->
                    _uiState.update { it.copy(locationNotice = MapLocationNotice.Unavailable) }
            }
        }
    }

    fun onPermissionDenied() =
        _uiState.update { it.copy(userLocation = null, locationNotice = MapLocationNotice.PermissionDenied) }

    fun onMapLoadFailed() = _uiState.update { it.copy(mapFailed = true) }

    fun retryMap() = _uiState.update { it.copy(mapFailed = false, mapAttempt = it.mapAttempt + 1) }

    /** MAP_CA03: filtra lo ya cargado. */
    fun onFilterSelected(filter: MapCaseFilter) {
        _uiState.update { state ->
            val preview = state.preview?.takeIf { filter.type == null || it.case.type == filter.type }
            state.copy(filter = filter, preview = preview)
        }
        if (_uiState.value.preview == null) petJob?.cancel()
    }

    fun onMarkerClick(key: String) {
        val case = _uiState.value.visibleCases.firstOrNull { it.key == key } ?: return
        petJob?.cancel()
        if (case.type == MapCaseType.ADOPTION) {
            loadPet(case)
        } else {
            _uiState.update { it.copy(preview = MapPreview(case, MapPreviewDetail.Report)) }
        }
    }

    fun onMapClick() {
        petJob?.cancel()
        _uiState.update { it.copy(preview = null) }
    }

    fun retryPetPreview() {
        val preview = _uiState.value.preview ?: return
        if (preview.detail != MapPreviewDetail.PetFailed) return
        loadPet(preview.case)
    }

    /** MAP_CA04 y CA09: la mascota se pide al tocar; cancelar el pedido anterior evita respuestas tardías. */
    private fun loadPet(case: MapCase) {
        petJob?.cancel()
        _uiState.update { it.copy(preview = MapPreview(case, MapPreviewDetail.LoadingPet)) }
        petJob = viewModelScope.launch {
            val detail = when (val result = repository.getPetPreview(case.id)) {
                is ApiResult.Failure -> MapPreviewDetail.PetFailed
                is ApiResult.Success -> MapPreviewDetail.Pet(result.data)
            }
            _uiState.update { state ->
                val open = state.preview?.takeIf { it.case.key == case.key } ?: return@update state
                state.copy(preview = open.copy(detail = detail))
            }
        }
    }
}
