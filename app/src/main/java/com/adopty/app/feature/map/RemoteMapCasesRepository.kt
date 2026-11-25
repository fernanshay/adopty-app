package com.adopty.app.feature.map

import com.adopty.app.core.network.ApiResult
import com.adopty.app.core.network.safeApiCall
import com.adopty.app.data.remote.FeedApi
import com.adopty.app.data.remote.PetApi
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import javax.inject.Inject

/**
 * Casos del mapa con el backend real (spec 03). M1 no existe: se juntan las publicaciones de adopción y los reportes
 * de los dos tipos, pedidos en paralelo. Cada petición falla por separado (MAP_CA08).
 */
class RemoteMapCasesRepository @Inject constructor(
    private val feedApi: FeedApi,
    private val petApi: PetApi,
) : MapCasesRepository {

    override suspend fun getCases(): ApiResult<MapCaseList> = coroutineScope {
        val requests = listOf(
            async { safeApiCall { feedApi.getPublications().mapNotNull { it.toMapCase() } } },
            async { safeApiCall { feedApi.getReportsByType("LOST").mapNotNull { it.toMapCase() } } },
            async { safeApiCall { feedApi.getReportsByType("FOUND").mapNotNull { it.toMapCase() } } },
        )
        val results = requests.map { it.await() }
        val loaded = results.filterIsInstance<ApiResult.Success<List<MapCase>>>()
        if (loaded.isEmpty()) {
            results.first() as ApiResult.Failure
        } else {
            ApiResult.Success(MapCaseList(loaded.flatMap { it.data }, partial = loaded.size < results.size))
        }
    }

    override suspend fun getPetPreview(petId: Long): ApiResult<MapPetPreview> =
        safeApiCall { petApi.getPet(petId).toMapPetPreview() }
}
