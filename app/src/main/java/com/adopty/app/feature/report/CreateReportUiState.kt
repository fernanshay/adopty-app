package com.adopty.app.feature.report

import android.net.Uri
import com.adopty.app.core.form.FieldError
import com.adopty.app.core.image.PhotoList
import com.adopty.app.core.location.LocationStatus

/** En qué va el envío (spec 06): achicar fotos, crear el reporte, subir cada foto, o fotos que quedaron pendientes. */
sealed interface ReportPhase {
    data object Idle : ReportPhase
    data object CompressingPhotos : ReportPhase
    data object CreatingReport : ReportPhase

    /** "Subiendo foto [current] de [total]". */
    data class UploadingPhotos(val current: Int, val total: Int) : ReportPhase

    /** El reporte ya existe pero [failed] fotos no se pudieron subir (REP_CA08). */
    data class PhotosPending(val failed: Int) : ReportPhase
}

/** Error que no pertenece a un campo. Una sesión vencida (401) no es un error aquí: la navegación lleva al Login. */
sealed interface ReportError {
    /** Sin conexión o error del servidor (5xx). */
    data object Network : ReportError

    /** Una foto no se pudo leer; no se creó nada (REP_CA04). */
    data object InvalidPhoto : ReportError

    /** 403: la cuenta no puede crear reportes (por ejemplo, un albergue). */
    data object Forbidden : ReportError

    data object Generic : ReportError
}

data class CreateReportUiState(
    val form: ReportForm = ReportForm(),
    val photos: List<Uri> = emptyList(),
    val phase: ReportPhase = ReportPhase.Idle,
    /** Errores que devolvió el backend; se quitan al editar el campo. */
    val serverErrors: Map<ReportField, FieldError> = emptyMap(),
    val error: ReportError? = null,
    /** Borrador guardado que se ofrece recuperar al abrir la pantalla (REP_CA09); las fotos no se guardan. */
    val draftOffer: ReportForm? = null,
    /** En qué va "Usar mi ubicación actual" (REP_CA11). */
    val locationStatus: LocationStatus = LocationStatus.Idle,
) {
    val isSubmitting: Boolean
        get() = phase is ReportPhase.CompressingPhotos || phase is ReportPhase.CreatingReport ||
            phase is ReportPhase.UploadingPhotos

    /** Con un envío en curso o con fotos pendientes el formulario no se edita. */
    val isLocked: Boolean get() = phase != ReportPhase.Idle

    val remainingPhotos: Int get() = PhotoList.remaining(photos)

    /** REP_CA02: tipo elegido, textos válidos, coordenadas obtenidas (REP_CA11) y de 1 a 5 fotos. */
    val canSubmit: Boolean
        get() = !isLocked && form.type != null && ReportFormValidator.validate(form).isEmpty() &&
            form.point != null && photos.size in 1..PhotoList.MAX

    /**
     * Errores que se muestran. "Obligatorio" no aparece en campos vacíos (el botón ya está deshabilitado);
     * "demasiado largo" aparece mientras el campo tenga texto. Los del backend tienen prioridad.
     */
    val fieldErrors: Map<ReportField, FieldError>
        get() = ReportFormValidator.validate(form)
            .filter { (field, error) -> error != FieldError.Required && form.value(field).isNotEmpty() } + serverErrors

    /** REP_CA10: hay algo escrito o elegido que se perdería al salir. */
    val hasChanges: Boolean get() = form != ReportForm() || photos.isNotEmpty()
}

/** Eventos de una sola vez. */
sealed interface ReportEvent {
    /** REP_CA06: el reporte y todas sus fotos se publicaron. */
    data object Published : ReportEvent

    /** REP_CA08: "Ahora no": el reporte se publicó pero faltaron fotos. */
    data object PublishedWithoutSomePhotos : ReportEvent
}
