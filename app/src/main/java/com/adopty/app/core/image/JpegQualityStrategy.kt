package com.adopty.app.core.image

/** JPEG codificado y la calidad con la que se obtuvo. */
class EncodedJpeg(val bytes: ByteArray, val quality: Int)

/**
 * Elige la calidad JPEG (spec 09, IMG_CA05): empieza en [ImageCompressionConfig.initialQuality] y baja de
 * [ImageCompressionConfig.qualityStep] en [ImageCompressionConfig.qualityStep] mientras el resultado pese más que
 * [ImageCompressionConfig.targetMaxBytes], sin bajar de [ImageCompressionConfig.minQuality].
 * El codificador se inyecta para probar esta lógica sin Android.
 */
class JpegQualityStrategy(private val config: ImageCompressionConfig) {

    fun encode(encoder: (quality: Int) -> ByteArray): EncodedJpeg {
        var quality = config.initialQuality
        var bytes = encoder(quality)
        while (bytes.size > config.targetMaxBytes && quality - config.qualityStep >= config.minQuality) {
            quality -= config.qualityStep
            bytes = encoder(quality)
        }
        return EncodedJpeg(bytes, quality)
    }
}
