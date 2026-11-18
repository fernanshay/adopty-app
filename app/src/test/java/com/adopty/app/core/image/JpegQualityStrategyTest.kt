package com.adopty.app.core.image

import org.junit.Assert.assertEquals
import org.junit.Test

/** Spec 09, IMG_CA05: calidad 80; si pesa más de 500 KB, 70 y luego 60; nunca menos de 60. */
class JpegQualityStrategyTest {

    private val strategy = JpegQualityStrategy(ImageCompressionConfig())
    private val kb = 1024

    /** Codificador falso: devuelve un arreglo del tamaño indicado para cada calidad y anota las llamadas. */
    private class FakeEncoder(private val sizes: Map<Int, Int>) {
        val qualities = mutableListOf<Int>()
        fun encode(quality: Int): ByteArray {
            qualities += quality
            return ByteArray(sizes.getValue(quality))
        }
    }

    @Test
    fun IMG_CA05_usaCalidad80SiElResultadoEsLiviano() {
        val encoder = FakeEncoder(mapOf(80 to 300 * kb))

        val result = strategy.encode(encoder::encode)

        assertEquals(listOf(80), encoder.qualities)
        assertEquals(80, result.quality)
        assertEquals(300 * kb, result.bytes.size)
    }

    @Test
    fun IMG_CA05_bajaA70SiA80PesaMasDe500KB() {
        val encoder = FakeEncoder(mapOf(80 to 600 * kb, 70 to 450 * kb))

        val result = strategy.encode(encoder::encode)

        assertEquals(listOf(80, 70), encoder.qualities)
        assertEquals(70, result.quality)
    }

    @Test
    fun IMG_CA05_exactamente500KBNoSeConsideraPesado() {
        val encoder = FakeEncoder(mapOf(80 to 500 * kb))

        assertEquals(80, strategy.encode(encoder::encode).quality)
    }

    @Test
    fun IMG_CA05_nuncaBajaDe60AunqueSigaPesando() {
        val encoder = FakeEncoder(mapOf(80 to 900 * kb, 70 to 800 * kb, 60 to 700 * kb))

        val result = strategy.encode(encoder::encode)

        assertEquals(listOf(80, 70, 60), encoder.qualities)
        assertEquals(60, result.quality)
        assertEquals(700 * kb, result.bytes.size)
    }
}
