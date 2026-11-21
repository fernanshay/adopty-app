package com.adopty.app.feature.report

import com.adopty.app.core.form.FieldError
import com.adopty.app.domain.model.NewReport
import com.adopty.app.domain.model.ReportType
import kotlinx.serialization.Serializable
import com.adopty.app.domain.model.GeoPoint

/** Campos de texto del formulario que pueden mostrar error. */
enum class ReportField { TITLE, DESCRIPTION, LOCATION }

/** Lo que el usuario escribe y elige (spec 06). Es serializable porque se guarda como borrador (REP_CA09). [type] es `null` hasta que elige Perdido o Encontrado. */
@Serializable
data class ReportForm(
    val type: ReportType? = null,
    val title: String = "",
    val description: String = "",
    val location: String = "",
    /** Coordenadas obtenidas con "Usar mi ubicación actual" (REP_CA11); el backend las exige. */
    val point: GeoPoint? = null,
) {
    fun value(field: ReportField): String = when (field) {
        ReportField.TITLE -> title
        ReportField.DESCRIPTION -> description
        ReportField.LOCATION -> location
    }

    /** Lo que se guarda como borrador: sin las coordenadas, que se vuelven a obtener (REP_CA11). */
    fun forDraft(): ReportForm = copy(point = null)

    /** Datos limpios para el backend, o `null` si falta el tipo, las coordenadas o algún texto es inválido. */
    fun toNewReportOrNull(): NewReport? {
        if (ReportFormValidator.validate(this).isNotEmpty()) return null
        return NewReport(
            type = type ?: return null,
            title = title.trim(),
            description = description.trim(),
            location = location.trim(),
            point = point ?: return null,
        )
    }
}

/** Reglas del formulario con los mismos límites del backend (`ReportRequestDTO`). */
object ReportFormValidator {

    const val TITLE_MAX = 150
    const val DESCRIPTION_MAX = 1000
    const val LOCATION_MAX = 200

    /** Errores de los tres textos. Vacío = todo válido (el tipo y las fotos se revisan aparte). */
    fun validate(form: ReportForm): Map<ReportField, FieldError> = buildMap {
        text(form.title, TITLE_MAX)?.let { put(ReportField.TITLE, it) }
        text(form.description, DESCRIPTION_MAX)?.let { put(ReportField.DESCRIPTION, it) }
        text(form.location, LOCATION_MAX)?.let { put(ReportField.LOCATION, it) }
    }

    private fun text(value: String, max: Int): FieldError? = value.trim().let {
        when {
            it.isEmpty() -> FieldError.Required
            it.length > max -> FieldError.TooLong(max)
            else -> null
        }
    }
}
