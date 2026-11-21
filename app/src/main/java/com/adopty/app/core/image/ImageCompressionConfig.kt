package com.adopty.app.core.image

/** Parámetros de compresión de fotos antes de subirlas (spec 09). */
data class ImageCompressionConfig(
    val maxDimensionPx: Int = 1080,
    val initialQuality: Int = 80,
    val minQuality: Int = 60,
    val qualityStep: Int = 10,
    val targetMaxBytes: Int = 500 * 1024,
)

/** Ancho y alto en píxeles. Propio (y no `android.util.Size`) para probarlo en la JVM. */
data class ImageSize(val width: Int, val height: Int) {
    val longestSide: Int get() = maxOf(width, height)
}

/** Foto lista para subir: JPEG sin metadatos EXIF. */
class CompressedImage(
    val bytes: ByteArray,
    val width: Int,
    val height: Int,
    val quality: Int,
) {
    val mimeType: String get() = MIME_TYPE

    companion object {
        const val MIME_TYPE = "image/jpeg"
    }
}
