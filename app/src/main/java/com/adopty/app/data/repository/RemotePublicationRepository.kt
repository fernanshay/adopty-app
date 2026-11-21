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
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject

class RemotePublicationRepository @Inject constructor(
    private val api: PublicationApi,
    private val imageCompressor: ImageCompressor,
    private val json: Json,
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

        val data = json.encodeToString(publication.toDto()).toRequestBody(JSON_MEDIA_TYPE)
        val parts = compressed.mapIndexed { index, image -> image.toPart(index + 1) }
        return when (val result = safeApiCall { api.create(data, parts) }) {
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
        val JSON_MEDIA_TYPE = "application/json".toMediaType()
    }
}
