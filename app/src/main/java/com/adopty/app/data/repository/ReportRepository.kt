package com.adopty.app.data.repository

import com.adopty.app.core.image.CompressedImage
import com.adopty.app.core.network.ApiResult
import com.adopty.app.domain.model.NewReport

/**
 * Crear un reporte en 2 pasos (spec 06): el backend crea el reporte y luego recibe cada foto por separado, así que
 * el reporte puede quedar creado aunque alguna foto falle (REP_CA08). Las fotos llegan ya comprimidas (spec 09).
 */
interface ReportRepository {

    /** `POST /api/reports`. Devuelve el `idReport`. */
    suspend fun createReport(report: NewReport): ApiResult<Long>

    /** `POST /api/reports/{id}/photos`: una foto del reporte [reportId]. */
    suspend fun uploadPhoto(reportId: Long, photo: CompressedImage): ApiResult<Unit>
}
