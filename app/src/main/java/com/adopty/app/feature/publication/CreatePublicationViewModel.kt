package com.adopty.app.feature.publication

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adopty.app.core.form.FieldError
import com.adopty.app.core.image.PhotoList
import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.data.repository.PublicationRepository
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

/** Publicar mascota (spec 10): PUB_CA02 a PUB_CA11. */
@HiltViewModel
class CreatePublicationViewModel @Inject constructor(
    private val repository: PublicationRepository,
    drafts: DraftStore<PublicationForm>,
    private val location: LocationProvider,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreatePublicationUiState())
    val uiState: StateFlow<CreatePublicationUiState> = _uiState.asStateFlow()

    private val _events = Channel<PublicationEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val draftKeeper = DraftKeeper(drafts, PublicationForm())

    init {
        // PUB_CA10: si quedó un borrador, se ofrece recuperarlo (salvo que el usuario ya haya empezado a escribir).
        viewModelScope.launch {
            draftKeeper.load()?.let { offer ->
                _uiState.update { if (it.form == PublicationForm()) it.copy(draftOffer = offer) else it }
            }
        }
    }

    /**
     * Cambia el formulario y guarda el borrador (PUB_CA10). Al editar un campo se quita el error que el backend había
     * dado para él, y la oferta de recuperar un borrador viejo (lo nuevo lo reemplaza). Durante el envío no se edita.
     */
    fun onFormChange(transform: (PublicationForm) -> PublicationForm) {
        val state = _uiState.value
        if (state.isSubmitting) return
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
     * "Usar mi ubicación actual" (PUB_CA12): busca las coordenadas. El permiso ya lo pidió la pantalla; si no se
     * concedió, [LocationProvider] responde [LocationResult.PermissionDenied]. Si una nueva búsqueda falla se conserva
     * la ubicación obtenida antes.
     */
    fun onLocationRequested() {
        if (_uiState.value.isSubmitting) return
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

    /** "Descartar" el borrador guardado (también al confirmar que se descarta el formulario, PUB_CA11). */
    fun discardDraft() {
        _uiState.update { it.copy(draftOffer = null) }
        viewModelScope.launch { draftKeeper.discard() }
    }

    fun onPhotosPicked(picked: List<Uri>) =
        _uiState.update { it.copy(photos = PhotoList.add(it.photos, picked), error = null) }

    fun onPhotoRemoved(photo: Uri) = _uiState.update { it.copy(photos = PhotoList.remove(it.photos, photo), error = null) }

    fun onPhotoMadePrimary(photo: Uri) =
        _uiState.update { it.copy(photos = PhotoList.makePrimary(it.photos, photo)) }

    /** PUB_CA04: un segundo toque mientras envía no hace nada. */
    fun submit() {
        val state = _uiState.value
        if (!state.canSubmit) return
        val publication = state.form.toNewPublicationOrNull() ?: return
        _uiState.update { it.copy(phase = PublishPhase.CompressingPhotos, error = null) }

        viewModelScope.launch {
            val result = repository.createPublication(
                publication = publication,
                photos = state.photos,
                onPhotosPrepared = { _uiState.update { it.copy(phase = PublishPhase.Publishing) } },
            )
            when (result) {
                is ApiResult.Success -> {
                    draftKeeper.finish() // lo escrito ya está publicado
                    _uiState.update { it.copy(phase = PublishPhase.Idle) }
                    _events.send(PublicationEvent.Published(petId = result.data, petName = publication.pet.name))
                }
                is ApiResult.Failure -> _uiState.update { it.withFailure(result.error) }
            }
        }
    }

    private fun CreatePublicationUiState.withFailure(error: ApiError): CreatePublicationUiState {
        val stopped = copy(phase = PublishPhase.Idle)
        return when {
            error is ApiError.InvalidImage -> stopped.copy(error = PublishError.InvalidPhoto)
            error is ApiError.Network -> stopped.copy(error = PublishError.Network)
            error !is ApiError.Http -> stopped.copy(error = PublishError.Generic)
            // Sesión vencida: la navegación ya lleva al Login (AUTH_CA06); no se muestra error aquí.
            error.isUnauthorized -> stopped
            error.status == HTTP_FORBIDDEN -> stopped.copy(error = PublishError.Forbidden)
            error.status >= HTTP_SERVER_ERROR -> stopped.copy(error = PublishError.Network)
            else -> stopped.withValidations(error.validations)
        }
    }

    /** 400 con `validations`: cada mensaje va en su campo; si ninguna clave se reconoce, error general. */
    private fun CreatePublicationUiState.withValidations(validations: Map<String, String>): CreatePublicationUiState {
        val byField = validations.mapNotNull { (key, message) ->
            BACKEND_FIELDS[key]?.let { it to FieldError.Server(message) }
        }.toMap()
        return if (byField.isNotEmpty()) copy(serverErrors = byField) else copy(error = PublishError.Generic)
    }

    private companion object {
        const val HTTP_FORBIDDEN = 403
        const val HTTP_SERVER_ERROR = 500

        /** Claves de `validations` del backend (`PublicationCreationRequestDTO` y `PetRequestDTO`). */
        val BACKEND_FIELDS = mapOf(
            "title" to PublicationField.TITLE,
            "detail" to PublicationField.DETAIL,
            "location" to PublicationField.LOCATION,
            "pet.name" to PublicationField.NAME,
            "pet.breed" to PublicationField.BREED,
            "pet.age" to PublicationField.AGE,
            "pet.weight" to PublicationField.WEIGHT,
            "pet.description" to PublicationField.DESCRIPTION,
            "pet.healthCondition" to PublicationField.HEALTH_CONDITION,
        )
    }
}
