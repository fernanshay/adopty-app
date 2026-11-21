package com.adopty.app.testutil

import android.net.Uri
import com.adopty.app.core.image.CompressedImage
import com.adopty.app.core.image.ImageCompressor
import com.adopty.app.core.image.ImageDecodeException
import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.data.repository.ReportRepository
import com.adopty.app.domain.model.NewReport
import kotlinx.coroutines.CompletableDeferred

/**
 * Compresor falso: devuelve bytes "comprimidos" conocidos para cada llamada (la foto número n lleva [bytesFor] de n),
 * o falla si se le indica. Con [gate] se puede detener la compresión.
 */
class FakeImageCompressor(private val failOnCall: Int? = null) : ImageCompressor {
    var calls = 0
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun compress(uri: Uri): CompressedImage {
        calls++
        gate?.await()
        if (calls == failOnCall) throw ImageDecodeException("ilegible")
        return CompressedImage(bytes = bytesFor(calls), width = 1080, height = 810, quality = 80)
    }

    companion object {
        fun bytesFor(n: Int) = ByteArray(16) { (it + n).toByte() }
    }
}

/**
 * Repositorio de reportes falso. [createResult] es lo que responde al crear; [uploadResponder] decide el resultado
 * de cada subida según su número de llamada (1, 2, 3…). Con [createGate] y [uploadGate] se detiene cada fase.
 */
class FakeReportRepository : ReportRepository {
    var createResult: ApiResult<Long> = ApiResult.Success(7L)
    var uploadResponder: (call: Int, photo: CompressedImage) -> ApiResult<Unit> = { _, _ -> ApiResult.Success(Unit) }
    var createGate: CompletableDeferred<Unit>? = null
    var uploadGate: CompletableDeferred<Unit>? = null

    val created = mutableListOf<NewReport>()
    val uploads = mutableListOf<Pair<Long, CompressedImage>>()

    override suspend fun createReport(report: NewReport): ApiResult<Long> {
        created += report
        createGate?.await()
        return createResult
    }

    override suspend fun uploadPhoto(reportId: Long, photo: CompressedImage): ApiResult<Unit> {
        uploads += reportId to photo
        uploadGate?.await()
        return uploadResponder(uploads.size, photo)
    }

    /** Número de foto (la n-ésima que se comprimió) de cada subida, en orden. */
    val uploadedPhotoNumbers: List<Int> get() = uploads.map { (_, photo) -> photo.bytes[0].toInt() }

    fun failUpload(vararg calls: Int) {
        uploadResponder = { call, _ -> if (call in calls) ApiResult.Failure(ApiError.Network) else ApiResult.Success(Unit) }
    }
}
