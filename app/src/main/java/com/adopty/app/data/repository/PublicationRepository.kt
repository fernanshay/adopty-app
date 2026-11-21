package com.adopty.app.data.repository

import android.net.Uri
import com.adopty.app.core.network.ApiResult
import com.adopty.app.domain.model.NewPublication

interface PublicationRepository {

    /**
     * PC1: crea la mascota, sube sus fotos y crea la publicación en una sola llamada.
     * Las fotos se comprimen antes de enviarlas (spec 09). Devuelve el id de la mascota creada.
     * Si alguna foto no se puede leer devuelve `ApiError.InvalidImage` sin llamar al backend.
     */
    suspend fun createPublication(publication: NewPublication, photos: List<Uri>): ApiResult<Long>
}
