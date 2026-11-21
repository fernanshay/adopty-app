package com.adopty.app.feature.report

import com.adopty.app.core.form.FieldError
import com.adopty.app.domain.model.NewReport
import com.adopty.app.domain.model.ReportType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** REP_CA02: reglas del formulario, con los mismos límites que `ReportRequestDTO` del backend. */
class ReportFormValidatorTest {

    private val valid = ReportForm(
        type = ReportType.LOST, title = "Perro perdido en Miraflores",
        description = "Labrador dorado con collar rojo", location = "Parque Kennedy, Miraflores",
    )

    private fun errors(form: ReportForm) = ReportFormValidator.validate(form)

    @Test
    fun REP_CA02_formularioValidoNoTieneErrores() {
        assertTrue(errors(valid).isEmpty())
    }

    @Test
    fun REP_CA02_tituloObligatorioDeHasta150() {
        assertEquals(FieldError.Required, errors(valid.copy(title = "   "))[ReportField.TITLE])
        assertEquals(FieldError.TooLong(150), errors(valid.copy(title = "a".repeat(151)))[ReportField.TITLE])
        assertTrue(errors(valid.copy(title = "a".repeat(150))).isEmpty())
    }

    @Test
    fun REP_CA02_descripcionObligatoriaDeHasta1000() {
        assertEquals(FieldError.Required, errors(valid.copy(description = ""))[ReportField.DESCRIPTION])
        assertEquals(FieldError.TooLong(1000), errors(valid.copy(description = "a".repeat(1001)))[ReportField.DESCRIPTION])
        assertTrue(errors(valid.copy(description = "a".repeat(1000))).isEmpty())
    }

    @Test
    fun REP_CA02_ubicacionObligatoriaDeHasta200() {
        assertEquals(FieldError.Required, errors(valid.copy(location = ""))[ReportField.LOCATION])
        assertEquals(FieldError.TooLong(200), errors(valid.copy(location = "a".repeat(201)))[ReportField.LOCATION])
        assertTrue(errors(valid.copy(location = "a".repeat(200))).isEmpty())
    }

    @Test
    fun REP_CA02_losEspaciosAlRededorNoCuentanParaElLimite() {
        assertTrue(errors(valid.copy(title = " " + "a".repeat(150) + " ")).isEmpty())
    }

    @Test
    fun REP_CA05_losDatosSeEnvianSinEspaciosSobrantes() {
        val form = valid.copy(title = "  Perro perdido ", description = " Collar rojo  ", location = "  Surco ", type = ReportType.FOUND)

        assertEquals(
            NewReport(type = ReportType.FOUND, title = "Perro perdido", description = "Collar rojo", location = "Surco"),
            form.toNewReportOrNull(),
        )
    }

    @Test
    fun REP_CA05_sinTipoOConErroresNoSeArmaElReporte() {
        assertNull(valid.copy(type = null).toNewReportOrNull())
        assertNull(valid.copy(title = "").toNewReportOrNull())
    }
}
