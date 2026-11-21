package com.adopty.app.data.repository

import android.net.Uri
import com.adopty.app.core.network.ApiResult
import com.adopty.app.domain.model.NewPublication

interface PublicationRepository {

    /**
     * PC1: crea la mascota, sube sus fotos y crea la publicación en una sola llamada.
     * Las fotos se comprimen antes de enviarlas (spec 09). Devuelve el id de la mascota creada.
     * Si alguna foto no se puede leer devuelve `ApiError.InvalidImage` sin llamar al backend.
     * [onPhotosPrepared] se llama una vez, cuando todas las fotos ya están comprimidas y antes de llamar al
     * backend: la pantalla pasa de "Preparando fotos…" a "Publicando…" (spec 10).
     */
    suspend fun createPublication(
        publication: NewPublication,
        photos: List<Uri>,
        onPhotosPrepared: () -> Unit = {},
    ): ApiResult<Long>
}
