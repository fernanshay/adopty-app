package com.adopty.app.core.image

import org.junit.Assert.assertEquals
import org.junit.Test

/** PUB_CA03 y REP_CA03: lista ordenada de fotos elegidas, de 1 a 5; la primera es la principal. */
class PhotoListTest {

    @Test
    fun PUB_CA03_agregaLasFotosEnElOrdenEnQueSeEligen() {
        assertEquals(listOf("a", "b", "c"), PhotoList.add(listOf("a"), listOf("b", "c")))
    }

    @Test
    fun PUB_CA03_nuncaPasaDeCincoFotos() {
        val result = PhotoList.add(listOf("a", "b", "c"), listOf("d", "e", "f", "g"))

        assertEquals(listOf("a", "b", "c", "d", "e"), result)
    }

    @Test
    fun PUB_CA03_noRepiteUnaFotoYaElegida() {
        assertEquals(listOf("a", "b"), PhotoList.add(listOf("a"), listOf("a", "b")))
    }

    @Test
    fun PUB_CA03_quitaUnaFotoSinTocarElOrdenDelResto() {
        assertEquals(listOf("a", "c"), PhotoList.remove(listOf("a", "b", "c"), "b"))
    }

    @Test
    fun PUB_CA03_hacerPrincipalLaPoneEnElPrimerLugar() {
        assertEquals(listOf("c", "a", "b"), PhotoList.makePrimary(listOf("a", "b", "c"), "c"))
    }

    @Test
    fun PUB_CA03_hacerPrincipalUnaFotoQueNoEstaNoCambiaNada() {
        assertEquals(listOf("a", "b"), PhotoList.makePrimary(listOf("a", "b"), "z"))
    }

    @Test
    fun PUB_CA03_cuantasFotosSePuedenAgregarTodavia() {
        assertEquals(5, PhotoList.remaining(emptyList<String>()))
        assertEquals(2, PhotoList.remaining(listOf("a", "b", "c")))
        assertEquals(0, PhotoList.remaining(listOf("a", "b", "c", "d", "e")))
    }
}
