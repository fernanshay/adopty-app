package com.adopty.app.core.image

import android.net.Uri

/** Achica una foto elegida por el usuario antes de subirla (spec 09). */
interface ImageCompressor {

    /**
     * Devuelve la foto como JPEG de máx. 1080 px por lado, orientada y sin EXIF.
     * Corre fuera del hilo principal (IMG_CA07).
     * @throws ImageDecodeException si la foto no se puede leer (IMG_CA08).
     */
    suspend fun compress(uri: Uri): CompressedImage
}

/** La foto no existe, no es una imagen o está dañada. */
class ImageDecodeException(message: String, cause: Throwable? = null) : Exception(message, cause)
