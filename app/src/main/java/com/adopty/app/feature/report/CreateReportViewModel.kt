package com.adopty.app.feature.report

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adopty.app.core.form.FieldError
import com.adopty.app.core.image.CompressedImage
import com.adopty.app.core.image.ImageCompressor
import com.adopty.app.core.image.ImageDecodeException
import com.adopty.app.core.image.PhotoList
import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.data.repository.ReportRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.adopty.app.core.draft.DraftKeeper
import com.adopty.app.core.draft.DraftStore
import com.adopty.app.core.location.LocationProvider
import com.adopty.app.core.location.LocationResult
import com.adopty.app.core.location.LocationStatus

/**
 * Reportar animal (spec 06): REP_CA02 a REP_CA10.
 *
 * Orden del envío: se comprimen **todas** las fotos (si una falla no se crea nada), se crea el reporte y se suben
 * las fotos una por una. Si alguna foto falla, el reporte ya existe y se reintentan solo esas fotos.
 */
@HiltViewModel
class CreateReportViewModel @Inject constructor(
    private val repository: ReportRepository,
    private val compressor: ImageCompressor,
    drafts: DraftStore<ReportForm>,
    private val location: LocationProvider,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateReportUiState())
    val uiState: StateFlow<CreateReportUiState> = _uiState.asStateFlow()

    private val _events = Channel<ReportEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val draftKeeper = DraftKeeper(drafts, ReportForm())

    init {
        // REP_CA09: si quedó un borrador, se ofrece recuperarlo (salvo que el usuario ya haya empezado a escribir).
        viewModelScope.launch {
            draftKeeper.load()?.let { offer ->
                _uiState.update { if (it.form == ReportForm()) it.copy(draftOffer = offer) else it }
            }
        }
    }

    /** Fotos que no se subieron, ya comprimidas, y el reporte al que pertenecen. Solo existe con [ReportPhase.PhotosPending]. */
    private var pending: PendingPhotos? = null

    private class PendingPhotos(val reportId: Long, val images: List<CompressedImage>)

    /**
     * Cambia el formulario y guarda el borrador (REP_CA09). Al editar un campo se quita el error que el backend había
     * dado para él, y la oferta de recuperar un borrador viejo (lo nuevo lo reemplaza).
     */
    fun onFormChange(transform: (ReportForm) -> ReportForm) {
        val state = _uiState.value
        if (state.isLocked) return
        val form = transform(state.form)
        _uiState.update {
            it.copy(
                form = form,
                serverErrors = it.serverErrors.filterKeys { field -> it.form.value(field) == form.value(field) },
                error = null,
                draftOffer = null,
            )
        }
        viewModelScope.launch { draftKeeper.save(form.forDraft()) }
    }

    /** "Recuperar": el borrador pasa al formulario. Las fotos hay que elegirlas de nuevo. */
    fun restoreDraft() {
        val offer = _uiState.value.draftOffer ?: return
        // Si ya se obtuvo la ubicación, se conserva: el borrador no guarda coordenadas.
        _uiState.update { it.copy(form = offer.copy(point = it.form.point), draftOffer = null, serverErrors = emptyMap(), error = null) }
    }

    /**
     * "Usar mi ubicación actual" (REP_CA11): busca las coordenadas. El permiso ya lo pidió la pantalla; si no se
     * concedió, [LocationProvider] responde [LocationResult.PermissionDenied]. Si una nueva búsqueda falla se conserva
     * la ubicación obtenida antes.
     */
    fun onLocationRequested() {
        if (_uiState.value.isLocked) return
        _uiState.update { it.copy(locationStatus = LocationStatus.Locating) }
        viewModelScope.launch {
            when (val result = location.currentLocation()) {
                is LocationResult.Found -> _uiState.update {
                    it.copy(form = it.form.copy(point = result.point), locationStatus = LocationStatus.Obtained)
                }
                LocationResult.PermissionDenied -> _uiState.update { it.copy(locationStatus = LocationStatus.PermissionDenied) }
                LocationResult.Unavailable -> _uiState.update { it.copy(locationStatus = LocationStatus.Unavailable) }
            }
        }
    }

    /** El usuario negó el permiso de ubicación en el diálogo del sistema: no hace falta buscar nada. */
    fun onLocationPermissionDenied() = _uiState.update { it.copy(locationStatus = LocationStatus.PermissionDenied) }

    /** "Descartar" el borrador guardado (también al confirmar que se descarta el formulario, REP_CA10). */
    fun discardDraft() {
        _uiState.update { it.copy(draftOffer = null) }
        viewModelScope.launch { draftKeeper.discard() }
    }

    fun onPhotosPicked(picked: List<Uri>) = _uiState.update {
        if (it.isLocked) it else it.copy(photos = PhotoList.add(it.photos, picked), error = null)
    }

    fun onPhotoRemoved(photo: Uri) = _uiState.update {
        if (it.isLocked) it else it.copy(photos = PhotoList.remove(it.photos, photo), error = null)
    }

    /** REP_CA05: un segundo toque mientras envía (o con fotos pendientes) no hace nada. */
    fun submit() {
        val state = _uiState.value
        if (!state.canSubmit) return
        val report = state.form.toNewReportOrNull() ?: return
        _uiState.update { it.copy(phase = ReportPhase.CompressingPhotos, error = null) }

        viewModelScope.launch {
            val images = try {
                state.photos.map { compressor.compress(it) }
            } catch (e: ImageDecodeException) {
                _uiState.update { it.copy(phase = ReportPhase.Idle, error = ReportError.InvalidPhoto) }
                return@launch
            }

            _uiState.update { it.copy(phase = ReportPhase.CreatingReport) }
            when (val created = repository.createReport(report)) {
                is ApiResult.Failure -> _uiState.update { it.withFailure(created.error) }
                is ApiResult.Success -> {
                    draftKeeper.finish() // los textos ya están publicados, aunque falle alguna foto
                    uploadPhotos(created.data, images)
                }
            }
        }
    }

    /** REP_CA08: vuelve a subir solo las fotos que fallaron, al mismo reporte y sin volver a comprimir. */
    fun retryPendingPhotos() {
        val photos = pending ?: return
        if (_uiState.value.phase !is ReportPhase.PhotosPending) return
        viewModelScope.launch { uploadPhotos(photos.reportId, photos.images) }
    }

    /** "Ahora no": el reporte se queda publicado sin esas fotos. */
    fun dismissPendingPhotos() {
        if (pending == null) return
        pending = null
        _uiState.update { it.copy(phase = ReportPhase.Idle) }
        viewModelScope.launch { _events.send(ReportEvent.PublishedWithoutSomePhotos) }
    }

    private suspend fun uploadPhotos(reportId: Long, images: List<CompressedImage>) {
        val failed = mutableListOf<CompressedImage>()
        images.forEachIndexed { index, image ->
            _uiState.update { it.copy(phase = ReportPhase.UploadingPhotos(current = index + 1, total = images.size)) }
            if (repository.uploadPhoto(reportId, image) is ApiResult.Failure) failed += image
        }

        if (failed.isEmpty()) {
            pending = null
            _uiState.update { it.copy(phase = ReportPhase.Idle) }
            _events.send(ReportEvent.Published)
        } else {
            pending = PendingPhotos(reportId, failed)
            _uiState.update { it.copy(phase = ReportPhase.PhotosPending(failed = failed.size)) }
        }
    }

    private fun CreateReportUiState.withFailure(error: ApiError): CreateReportUiState {
        val stopped = copy(phase = ReportPhase.Idle)
        return when {
            error is ApiError.Network -> stopped.copy(error = ReportError.Network)
            error !is ApiError.Http -> stopped.copy(error = ReportError.Generic)
            // Sesión vencida: la navegación ya lleva al Login (AUTH_CA06); no se muestra error aquí.
            error.isUnauthorized -> stopped
            error.status == HTTP_FORBIDDEN -> stopped.copy(error = ReportError.Forbidden)
            error.status >= HTTP_SERVER_ERROR -> stopped.copy(error = ReportError.Network)
            else -> stopped.withValidations(error.validations)
        }
    }

    /** 400 con `validations`: cada mensaje va en su campo; si ninguna clave se reconoce, error general. */
    private fun CreateReportUiState.withValidations(validations: Map<String, String>): CreateReportUiState {
        val byField = validations.mapNotNull { (key, message) ->
            BACKEND_FIELDS[key]?.let { it to FieldError.Server(message) }
        }.toMap()
        return if (byField.isNotEmpty()) copy(serverErrors = byField) else copy(error = ReportError.Generic)
    }

    private companion object {
        const val HTTP_FORBIDDEN = 403
        const val HTTP_SERVER_ERROR = 500

        /** Claves de `validations` del backend (`ReportRequestDTO`). */
        val BACKEND_FIELDS = mapOf(
            "title" to ReportField.TITLE,
            "description" to ReportField.DESCRIPTION,
            "location" to ReportField.LOCATION,
        )
    }
}
