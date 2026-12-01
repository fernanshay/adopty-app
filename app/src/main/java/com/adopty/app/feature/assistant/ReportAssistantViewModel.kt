package com.adopty.app.feature.assistant

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adopty.app.core.image.PhotoList
import com.adopty.app.core.location.LocationProvider
import com.adopty.app.core.location.LocationResult
import com.adopty.app.core.location.LocationStatus
import com.adopty.app.domain.model.GeoPoint
import com.adopty.app.domain.model.ReportType
import com.adopty.app.feature.report.ReportForm
import com.adopty.app.feature.report.ReportFormValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Preguntas del asistente, en orden (spec 12). */
enum class AssistantStep { TYPE, HEALTH, COLLAR, TIME, URGENCY, LOCATION, PHOTO, DONE }

enum class Health { FINE, INJURED, SICK, UNKNOWN }
enum class Collar { YES, NO, UNKNOWN }
enum class SeenTime { NOW, TODAY, YESTERDAY, EARLIER }
enum class Urgency { LOW, MEDIUM, HIGH }

data class AssistantUiState(
    val step: AssistantStep = AssistantStep.TYPE,
    val type: ReportType? = null,
    val health: Health? = null,
    val collar: Collar? = null,
    val time: SeenTime? = null,
    val urgency: Urgency? = null,
    val place: String = "",
    val point: GeoPoint? = null,
    val locationStatus: LocationStatus = LocationStatus.Idle,
    val photos: List<Uri> = emptyList(),
) {
    val remainingPhotos: Int get() = PhotoList.remaining(photos)
}

/** Lo que Reportar recibe al pulsar "Visualizar reporte". */
data class ReportPrefill(val form: ReportForm, val photos: List<Uri>)

/** Asistente guiado con botones, sin IA (HU-08, spec 12). */
@HiltViewModel
class ReportAssistantViewModel @Inject constructor(
    private val location: LocationProvider,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AssistantUiState())
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    fun onType(value: ReportType) = answer(AssistantStep.TYPE) { copy(type = value) }
    fun onHealth(value: Health) = answer(AssistantStep.HEALTH) { copy(health = value) }
    fun onCollar(value: Collar) = answer(AssistantStep.COLLAR) { copy(collar = value) }
    fun onTime(value: SeenTime) = answer(AssistantStep.TIME) { copy(time = value) }
    fun onUrgency(value: Urgency) = answer(AssistantStep.URGENCY) { copy(urgency = value) }

    fun onPlaceChange(text: String) =
        _uiState.update { it.copy(place = text.take(ReportFormValidator.LOCATION_MAX)) }

    fun onPlaceConfirmed() {
        if (_uiState.value.place.isNotBlank()) answer(AssistantStep.LOCATION) { this }
    }

    fun onLocationRequested() {
        _uiState.update { it.copy(locationStatus = LocationStatus.Locating) }
        viewModelScope.launch {
            val result = location.currentLocation()
            _uiState.update {
                when (result) {
                    is LocationResult.Found -> it.copy(point = result.point, locationStatus = LocationStatus.Obtained)
                    LocationResult.PermissionDenied -> it.copy(locationStatus = LocationStatus.PermissionDenied)
                    LocationResult.Unavailable -> it.copy(locationStatus = LocationStatus.Unavailable)
                }
            }
        }
    }

    fun onLocationPermissionDenied() = _uiState.update { it.copy(locationStatus = LocationStatus.PermissionDenied) }

    fun onPhotosPicked(picked: List<Uri>) = _uiState.update { it.copy(photos = PhotoList.add(it.photos, picked)) }

    fun onPhotoRemoved(photo: Uri) = _uiState.update { it.copy(photos = PhotoList.remove(it.photos, photo)) }

    fun onPhotosConfirmed() {
        if (_uiState.value.photos.isNotEmpty()) answer(AssistantStep.PHOTO) { this }
    }

    fun restart() {
        _uiState.value = AssistantUiState()
    }

    /** La pantalla traduce las respuestas a [title] y [lines]; aquí se arma el formulario. */
    fun prefill(title: String, lines: List<String>): ReportPrefill {
        val state = _uiState.value
        return ReportPrefill(
            form = ReportForm(
                type = state.type,
                title = title.take(ReportFormValidator.TITLE_MAX),
                description = lines.joinToString("\n").take(ReportFormValidator.DESCRIPTION_MAX),
                location = state.place.trim(),
                point = state.point,
            ),
            photos = state.photos,
        )
    }

    /** Guarda la respuesta y avanza, solo si [step] es la pregunta actual. */
    private fun answer(step: AssistantStep, change: AssistantUiState.() -> AssistantUiState) = _uiState.update {
        if (it.step != step) it else it.change().copy(step = AssistantStep.entries[step.ordinal + 1])
    }
}
