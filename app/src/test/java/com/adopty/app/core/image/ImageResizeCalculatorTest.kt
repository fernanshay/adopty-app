package com.adopty.app.core.image

import org.junit.Assert.assertEquals
import org.junit.Test

/** Spec 09: tamaño final (IMG_CA01–CA03) y submuestreo al decodificar (IMG_CA06). */
class ImageResizeCalculatorTest {

    private val calculator = ImageResizeCalculator(maxDimensionPx = 1080)

    @Test
    fun IMG_CA01_reduceFotoHorizontalA1080DeAncho() {
        assertEquals(ImageSize(1080, 810), calculator.targetSize(ImageSize(4000, 3000)))
    }

    @Test
    fun IMG_CA02_reduceFotoVerticalA1080DeAlto() {
        assertEquals(ImageSize(810, 1080), calculator.targetSize(ImageSize(3000, 4000)))
    }

    @Test
    fun IMG_CA03_noAgrandaFotosPequenas() {
        assertEquals(ImageSize(800, 600), calculator.targetSize(ImageSize(800, 600)))
    }

    @Test
    fun IMG_CA03_fotoExactamenteDe1080QuedaIgual() {
        assertEquals(ImageSize(1080, 1080), calculator.targetSize(ImageSize(1080, 1080)))
    }

    @Test
    fun IMG_CA01_mantieneLaProporcionRedondeando() {
        // 4032×3024 (12 MP típico): 3024 × 1080 / 4032 = 810
        assertEquals(ImageSize(1080, 810), calculator.targetSize(ImageSize(4032, 3024)))
        // 1920×1081 → 1081 × 1080 / 1920 = 608,06 → 608
        assertEquals(ImageSize(1080, 608), calculator.targetSize(ImageSize(1920, 1081)))
    }

    @Test
    fun IMG_CA06_calculaLaMayorPotenciaDe2QueNoBajaDe1080() {
        assertEquals(2, calculator.inSampleSize(ImageSize(4000, 3000))) // 2000 ≥ 1080; 1000 < 1080
        assertEquals(4, calculator.inSampleSize(ImageSize(6000, 8000))) // 2000 ≥ 1080; 1000 < 1080
        assertEquals(8, calculator.inSampleSize(ImageSize(9000, 9000))) // 1125 ≥ 1080
    }

    @Test
    fun IMG_CA06_noSubmuestreaFotosPequenas() {
        assertEquals(1, calculator.inSampleSize(ImageSize(2000, 1500)))
        assertEquals(1, calculator.inSampleSize(ImageSize(800, 600)))
    }
}
