package com.adopty.app.data.repository

import com.adopty.app.core.image.CompressedImage
import com.adopty.app.core.network.ApiResult
import com.adopty.app.core.network.safeApiCall
import com.adopty.app.data.mapper.toDto
import com.adopty.app.data.remote.ReportApi
import com.adopty.app.domain.model.NewReport
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject

class RemoteReportRepository @Inject constructor(
    private val api: ReportApi,
) : ReportRepository {

    override suspend fun createReport(report: NewReport): ApiResult<Long> =
        safeApiCall { api.createReport(report.toDto()).idReport }

    override suspend fun uploadPhoto(reportId: Long, photo: CompressedImage): ApiResult<Unit> = safeApiCall {
        val part = MultipartBody.Part.createFormData(
            name = FILE_PART,
            filename = FILE_NAME,
            body = photo.bytes.toRequestBody(photo.mimeType.toMediaType()),
        )
        api.uploadPhoto(reportId, part)
        Unit
    }

    private companion object {
        const val FILE_PART = "file"
        const val FILE_NAME = "foto.jpg"
    }
}
