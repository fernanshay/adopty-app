package com.adopty.app.testutil

import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.data.repository.AdoptionRepository
import com.adopty.app.data.repository.PublicationLocationRepository
import com.adopty.app.domain.model.ProfileUpdate
import com.adopty.app.data.repository.UserRepository
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.AdoptionRequest
import com.adopty.app.domain.model.AdoptionStatus
import com.adopty.app.domain.model.HousingType
import com.adopty.app.domain.model.UserProfile
import kotlinx.coroutines.CompletableDeferred

val ANA = UserProfile(
    fullName = "Ana Torres",
    phone = "987654321",
    housingType = HousingType.APARTMENT,
    hoursAwayPerDay = 4,
    hasChildren = false,
    hasOtherPets = true,
    activityLevel = ActivityLevel.MEDIUM,
    firstName = "Ana",
    lastName = "Torres",
    email = "ana@mail.com",
)

fun httpError(status: Int, message: String? = null) = ApiResult.Failure(ApiError.Http(status, message))

/**
 * Repositorio de solicitudes falso. [sendResult] es lo que responde al enviar y [mineResult] a "mis solicitudes".
 * Con [sendGate] se detiene el envío para probar el doble envío.
 */
class FakeAdoptionRepository(private val petId: Long = 5L) : AdoptionRepository {
    var sendResult: ApiResult<AdoptionRequest> = ApiResult.Success(AdoptionRequest(id = 90L, petId = petId, status = AdoptionStatus.PENDING))
    var mineResult: ApiResult<List<AdoptionRequest>> = ApiResult.Success(emptyList())
    var sendGate: CompletableDeferred<Unit>? = null
    val sentPetIds = mutableListOf<Long>()
    var mineCalls = 0

    override suspend fun send(petId: Long): ApiResult<AdoptionRequest> {
        sentPetIds += petId
        sendGate?.await()
        return sendResult
    }

    override suspend fun mine(): ApiResult<List<AdoptionRequest>> {
        mineCalls++
        return mineResult
    }
}

/** Repositorio de usuario falso: [meResult] es lo que responde `GET /api/users/me`. */
class FakeUserRepository : UserRepository {
    var meResult: ApiResult<UserProfile> = ApiResult.Success(ANA)
    var meCalls = 0

    /** Con una compuerta, la respuesta espera hasta que se complete (para ver el estado "cargando"). */
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun me(): ApiResult<UserProfile> {
        meCalls++
        gate?.await()
        return meResult
    }

    /** `null` = responde con el perfil ya actualizado, como el backend. */
    var updateResult: ApiResult<UserProfile>? = null
    var updateGate: CompletableDeferred<Unit>? = null
    val updates = mutableListOf<ProfileUpdate>()

    override suspend fun update(update: ProfileUpdate): ApiResult<UserProfile> {
        updates += update
        updateGate?.await()
        return updateResult ?: ApiResult.Success(
            ANA.copy(
                fullName = "${update.firstName} ${update.lastName}",
                firstName = update.firstName,
                lastName = update.lastName,
                phone = update.phone,
                hoursAwayPerDay = update.hoursAwayPerDay,
                hasChildren = update.hasChildren,
                hasOtherPets = update.hasOtherPets,
                housingType = update.housingType,
                activityLevel = update.activityLevel,
            ),
        )
    }
}

/** Ubicación de la publicación de una mascota (spec 02). */
class FakePublicationLocationRepository : PublicationLocationRepository {
    var result: ApiResult<String?> = ApiResult.Success(null)
    override suspend fun locationOf(petId: Long): ApiResult<String?> = result
}
