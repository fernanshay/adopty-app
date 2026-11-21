package com.adopty.app.testutil

import android.net.Uri
import com.adopty.app.core.network.ApiResult
import com.adopty.app.data.repository.PublicationRepository
import com.adopty.app.domain.model.NewPublication
import kotlinx.coroutines.CompletableDeferred

/**
 * Repositorio de publicaciones falso. Se le indica qué responder y guarda las llamadas.
 * Con [compressGate] y [publishGate] se puede detener cada fase ("Preparando fotos…" y "Publicando…").
 */
class FakePublicationRepository : PublicationRepository {
    var result: ApiResult<Long> = ApiResult.Success(42L)
    var compressGate: CompletableDeferred<Unit>? = null
    var publishGate: CompletableDeferred<Unit>? = null

    val calls = mutableListOf<Pair<NewPublication, List<Uri>>>()

    override suspend fun createPublication(
        publication: NewPublication,
        photos: List<Uri>,
        onPhotosPrepared: () -> Unit,
    ): ApiResult<Long> {
        calls += publication to photos
        compressGate?.await()
        onPhotosPrepared()
        publishGate?.await()
        return result
    }
}
