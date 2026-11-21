package com.adopty.app.feature.publication

import android.net.Uri
import com.adopty.app.core.form.FieldError
import com.adopty.app.core.image.PhotoList
import com.adopty.app.core.location.LocationStatus

/** En qué va el envío: primero se achican las fotos y luego se espera al backend (spec 09 y 10). */
enum class PublishPhase { Idle, CompressingPhotos, Publishing }

/** Error que no pertenece a un campo. Una sesión vencida (401) no es un error aquí: la navegación lleva al Login. */
sealed interface PublishError {
    /** Sin conexión o error del servidor (5xx): PUB_CA07. */
    data object Network : PublishError

    /** Una foto no se pudo leer: PUB_CA08. */
    data object InvalidPhoto : PublishError

    /** 403: la cuenta no es de albergue: PUB_CA09. */
    data object Forbidden : PublishError

    data object Generic : PublishError
}

data class CreatePublicationUiState(
    val form: PublicationForm = PublicationForm(),
    /** La primera es la principal (PUB_CA03). */
    val photos: List<Uri> = emptyList(),
    val phase: PublishPhase = PublishPhase.Idle,
    /** Errores que devolvió el backend; se quitan al editar el campo. */
    val serverErrors: Map<PublicationField, FieldError> = emptyMap(),
    val error: PublishError? = null,
    /** Borrador guardado que se ofrece recuperar al abrir la pantalla (PUB_CA10); las fotos no se guardan. */
    val draftOffer: PublicationForm? = null,
    /** En qué va "Usar mi ubicación actual" (PUB_CA12). */
    val locationStatus: LocationStatus = LocationStatus.Idle,
) {
    val isSubmitting: Boolean get() = phase != PublishPhase.Idle

    val remainingPhotos: Int get() = PhotoList.remaining(photos)

    /** PUB_CA02: todo válido, las cuatro elecciones hechas, coordenadas obtenidas (PUB_CA12) y de 1 a 5 fotos. */
    val canSubmit: Boolean
        get() = !isSubmitting && PublicationFormValidator.validate(form).isEmpty() && form.hasAllChoices &&
            form.point != null && photos.size in 1..PhotoList.MAX

    /**
     * Errores que se muestran. "Obligatorio" no aparece en campos vacíos (el botón ya está deshabilitado);
     * los demás aparecen mientras el campo tenga texto. Los del backend tienen prioridad.
     */
    val fieldErrors: Map<PublicationField, FieldError>
        get() = PublicationFormValidator.validate(form)
            .filter { (field, error) -> error != FieldError.Required && form.value(field).isNotEmpty() } + serverErrors

    /** PUB_CA11: hay algo escrito o elegido que se perdería al salir. */
    val hasChanges: Boolean get() = form != PublicationForm() || photos.isNotEmpty()
}

/** Eventos de una sola vez. */
sealed interface PublicationEvent {
    /** PUB_CA05: la publicación se creó; [petId] sirve para "Ver ficha". */
    data class Published(val petId: Long, val petName: String) : PublicationEvent
}
