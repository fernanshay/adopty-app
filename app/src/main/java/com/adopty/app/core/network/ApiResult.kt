package com.adopty.app.core.network

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException

/** Resultado de una llamada a la API: éxito con datos o un [ApiError] que la UI sabe mostrar. */
sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Failure(val error: ApiError) : ApiResult<Nothing>
}

/** Errores posibles, independientes de Retrofit para que ViewModels y tests no dependan de la red. */
sealed interface ApiError {
    /** El servidor respondió con un código 4xx/5xx. [message] y [validations] vienen del backend si los envió. */
    data class Http(
        val status: Int,
        val message: String?,
        val validations: Map<String, String> = emptyMap(),
    ) : ApiError {
        val isUnauthorized: Boolean get() = status == 401
    }

    /** No hubo respuesta: sin conexión, servidor apagado o tiempo de espera agotado. */
    data object Network : ApiError

    /** La respuesta llegó pero no se pudo leer (JSON distinto al esperado). */
    data object Unexpected : ApiError

    /** Una foto elegida no se pudo leer; no se llegó a llamar al backend (spec 09, IMG_CA08). */
    data object InvalidImage : ApiError
}

/** Ejecuta una llamada de Retrofit y convierte cualquier fallo en [ApiResult.Failure]. */
suspend fun <T> safeApiCall(call: suspend () -> T): ApiResult<T> = try {
    ApiResult.Success(call())
} catch (e: CancellationException) {
    throw e // si la pantalla se cerró, se cancela normalmente; no es un error
} catch (e: HttpException) {
    ApiResult.Failure(e.toApiError())
} catch (e: IOException) {
    ApiResult.Failure(ApiError.Network)
} catch (e: SerializationException) {
    ApiResult.Failure(ApiError.Unexpected)
}

private val errorJson = Json { ignoreUnknownKeys = true }

private fun HttpException.toApiError(): ApiError.Http {
    val body = try {
        response()?.errorBody()?.string()?.let { errorJson.decodeFromString<ErrorResponseDto>(it) }
    } catch (e: SerializationException) {
        null // el cuerpo no era el JSON de error del backend (p. ej. HTML de un proxy)
    }
    return ApiError.Http(
        status = code(),
        message = body?.message,
        validations = body?.validations.orEmpty(),
    )
}
