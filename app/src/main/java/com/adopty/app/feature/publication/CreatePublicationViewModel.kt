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

/** Publicar mascota (spec 10): PUB_CA02 a PUB_CA09 y PUB_CA11. El borrador (PUB_CA10) llega en otra tarea. */
@HiltViewModel
class CreatePublicationViewModel @Inject constructor(
    private val repository: PublicationRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreatePublicationUiState())
    val uiState: StateFlow<CreatePublicationUiState> = _uiState.asStateFlow()

    private val _events = Channel<PublicationEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    /** Cambia el formulario. Al editar un campo se quita el error que el backend había dado para él. */
    fun onFormChange(transform: (PublicationForm) -> PublicationForm) = _uiState.update { state ->
        val form = transform(state.form)
        state.copy(
            form = form,
            serverErrors = state.serverErrors.filterKeys { state.form.value(it) == form.value(it) },
            error = null,
        )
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
            "pet.name" to PublicationField.NAME,
            "pet.breed" to PublicationField.BREED,
            "pet.age" to PublicationField.AGE,
            "pet.weight" to PublicationField.WEIGHT,
            "pet.description" to PublicationField.DESCRIPTION,
            "pet.healthCondition" to PublicationField.HEALTH_CONDITION,
        )
    }
}
