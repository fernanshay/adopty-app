package com.adopty.app.feature.assistant

import com.adopty.app.core.network.ApiResult
import com.adopty.app.core.network.safeApiCall
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.Serializable
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Retrofit
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import javax.inject.Inject
import javax.inject.Singleton

/** Lo que la IA reconoció en la foto, ya en español; `null` cuando no pudo determinarlo (HU-09). */
data class PhotoTraits(
    val species: String?,
    val age: String?,
    val size: String?,
    val color: String?,
    val health: String?,
    val collar: String?,
)

sealed interface PhotoAnalysis {
    data object None : PhotoAnalysis
    data object Analyzing : PhotoAnalysis
    data class Done(val traits: PhotoTraits) : PhotoAnalysis
    data object Failed : PhotoAnalysis
}

/** Respuesta de `POST /api/photo-analysis` (solo roles USER y ADMIN). */
@Serializable
data class PhotoAnalysisDto(
    val species: String? = null,
    val estimatedAge: String? = null,
    val size: String? = null,
    val color: String? = null,
    val healthCondition: String? = null,
    val hasCollar: Boolean? = null,
)

private val SPANISH = mapOf(
    "DOG" to "perro", "CAT" to "gato", "OTHER" to "otro", "PUPPY" to "cachorro", "KITTEN" to "cachorro", "BABY" to "cachorro",
    "YOUNG" to "joven", "JUVENILE" to "joven", "ADULT" to "adulto", "SENIOR" to "mayor", "SMALL" to "pequeño",
    "MEDIUM" to "mediano", "LARGE" to "grande", "BLACK" to "negro", "WHITE" to "blanco", "BROWN" to "marrón",
    "GOLDEN" to "dorado", "GOLD" to "dorado", "GRAY" to "gris", "GREY" to "gris", "ORANGE" to "naranja", "TAN" to "canela",
    "CREAM" to "crema", "BRINDLE" to "atigrado", "TABBY" to "atigrado", "SPOTTED" to "manchado", "MIXED" to "mezclado",
    "TRICOLOR" to "tricolor", "YELLOW" to "amarillo", "RED" to "rojizo", "BEIGE" to "beige", "AND" to "y",
    "HEALTHY" to "se ve saludable", "INJURED" to "herida visible", "SICK" to "se ve enferma", "THIN" to "delgada",
)

/** Traduce palabra por palabra; una palabra desconocida se deja como llega. */
private fun spanish(value: String?): String? {
    val text = value?.trim().orEmpty()
    if (text.isEmpty() || text.equals("UNKNOWN", ignoreCase = true)) return null
    return text.split(Regex("[_ ,/-]+")).filter { it.isNotEmpty() }
        .joinToString(" ") { SPANISH[it.uppercase()] ?: it.lowercase() }
        .replaceFirstChar { it.uppercase() }
}

fun PhotoAnalysisDto.toTraits() = PhotoTraits(
    species = spanish(species),
    age = spanish(estimatedAge),
    size = spanish(size),
    color = spanish(color),
    health = spanish(healthCondition),
    collar = hasCollar?.let { if (it) "Sí" else "No" },
)

interface PhotoAnalysisApi {
    @Multipart
    @POST("api/photo-analysis")
    suspend fun analyze(@Part file: MultipartBody.Part): PhotoAnalysisDto
}

interface PhotoAnalysisRepository {
    suspend fun analyze(photo: ByteArray, mimeType: String): ApiResult<PhotoTraits>
}

class RemotePhotoAnalysisRepository @Inject constructor(private val api: PhotoAnalysisApi) : PhotoAnalysisRepository {
    override suspend fun analyze(photo: ByteArray, mimeType: String): ApiResult<PhotoTraits> = safeApiCall {
        val part = MultipartBody.Part.createFormData("file", "foto.jpg", photo.toRequestBody(mimeType.toMediaType()))
        api.analyze(part).toTraits()
    }
}

@Module
@InstallIn(SingletonComponent::class)
object PhotoAnalysisModule {

    @Provides
    @Singleton
    fun providePhotoAnalysisApi(retrofit: Retrofit): PhotoAnalysisApi = retrofit.create(PhotoAnalysisApi::class.java)

    @Provides
    @Singleton
    fun providePhotoAnalysisRepository(remote: RemotePhotoAnalysisRepository): PhotoAnalysisRepository = remote
}
