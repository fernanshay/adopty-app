package com.adopty.app.data.remote

import com.adopty.app.data.remote.dto.ReportPhotoDto
import com.adopty.app.data.remote.dto.ReportRequestDto
import com.adopty.app.data.remote.dto.ReportResponseDto
import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path

/** Crear un reporte (R2): primero el reporte en JSON y después cada foto por separado. Solo roles `USER` y `ADMIN`. */
interface ReportApi {

    @POST("api/reports")
    suspend fun createReport(@Body body: ReportRequestDto): ReportResponseDto

    /** Una foto por llamada, en el campo `file`. Solo el dueño del reporte (o un `ADMIN`). */
    @Multipart
    @POST("api/reports/{idReport}/photos")
    suspend fun uploadPhoto(
        @Path("idReport") reportId: Long,
        @Part file: MultipartBody.Part,
    ): ReportPhotoDto
}
