package com.adopty.app.data.repository

import android.net.Uri
import com.adopty.app.core.image.CompressedImage
import com.adopty.app.core.image.ImageCompressor
import com.adopty.app.core.image.ImageDecodeException
import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.core.network.safeApiCall
import com.adopty.app.data.mapper.toDto
import com.adopty.app.data.remote.PublicationApi
import com.adopty.app.domain.model.NewPublication
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import com.adopty.app.data.mapper.toFormFields

class RemotePublicationRepository @Inject constructor(
    private val api: PublicationApi,
    private val imageCompressor: ImageCompressor,
) : PublicationRepository {

    override suspend fun createPublication(
        publication: NewPublication,
        photos: List<Uri>,
        onPhotosPrepared: () -> Unit,
    ): ApiResult<Long> {
        // Primero se comprimen todas: si una falla no se envía nada (IMG_CA08).
        val compressed = try {
            photos.map { imageCompressor.compress(it) }
        } catch (e: ImageDecodeException) {
            return ApiResult.Failure(ApiError.InvalidImage)
        }
        onPhotosPrepared()

        val fields = publication.toDto().toFormFields().mapValues { (_, value) -> value.toRequestBody(TEXT_MEDIA_TYPE) }
        val parts = compressed.mapIndexed { index, image -> image.toPart(index + 1) }
        return when (val result = safeApiCall { api.create(fields, parts) }) {
            is ApiResult.Success -> ApiResult.Success(result.data.petId)
            is ApiResult.Failure -> result
        }
    }

    private fun CompressedImage.toPart(number: Int) = MultipartBody.Part.createFormData(
        name = PHOTOS_PART,
        filename = "foto_$number.jpg",
        body = bytes.toRequestBody(mimeType.toMediaType()),
    )

    private companion object {
        const val PHOTOS_PART = "photos"
        val TEXT_MEDIA_TYPE = "text/plain; charset=utf-8".toMediaType()
    }
}
