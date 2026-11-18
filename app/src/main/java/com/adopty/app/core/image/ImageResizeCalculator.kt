package com.adopty.app.core.image

import kotlin.math.roundToInt

/** Lógica pura de tamaños (spec 09, IMG_CA01–CA03 y CA06). No depende de Android. */
class ImageResizeCalculator(private val maxDimensionPx: Int) {

    /** Tamaño final: el lado mayor queda en [maxDimensionPx] como máximo, sin agrandar y con la misma proporción. */
    fun targetSize(source: ImageSize): ImageSize {
        if (source.longestSide <= maxDimensionPx) return source
        val scale = maxDimensionPx.toDouble() / source.longestSide
        return ImageSize(
            width = (source.width * scale).roundToInt().coerceAtLeast(1),
            height = (source.height * scale).roundToInt().coerceAtLeast(1),
        )
    }

    /**
     * Mayor potencia de 2 que, al decodificar, deja el lado mayor en al menos [maxDimensionPx].
     * Así no se carga en memoria una foto de 12 MP completa (≈48 MB) solo para achicarla.
     */
    fun inSampleSize(source: ImageSize): Int {
        var sample = 1
        while (source.longestSide / (sample * 2) >= maxDimensionPx) {
            sample *= 2
        }
        return sample
    }
}
