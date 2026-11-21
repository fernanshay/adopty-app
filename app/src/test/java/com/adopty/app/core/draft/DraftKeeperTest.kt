package com.adopty.app.core.draft

import com.adopty.app.testutil.FakeDraftStore
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** El guardián serializa las escrituras del borrador y decide cuándo se guarda, se borra o se ofrece. */
class DraftKeeperTest {

    private val store = FakeDraftStore<String>()
    private val keeper = DraftKeeper(store, empty = "")

    @Test
    fun guardaElBorradorCuandoHayAlgo() = runTest {
        keeper.save("Perro")

        assertEquals("Perro", store.stored)
    }

    @Test
    fun unFormularioVacioBorraElBorradorEnVezDeGuardarlo() = runTest {
        keeper.save("Perro")

        keeper.save("")

        assertNull(store.stored)
    }

    @Test
    fun soloOfreceUnBorradorQueNoEsteVacio() = runTest {
        store.stored = "Perro"
        assertEquals("Perro", keeper.load())

        store.stored = ""
        assertNull(keeper.load())

        store.stored = null
        assertNull(keeper.load())
    }

    @Test
    fun descartarBorraPeroSigueGuardandoLoQueElUsuarioEscribaDespues() = runTest {
        keeper.save("Perro")

        keeper.discard()
        assertNull(store.stored)
        keeper.save("Gato")

        assertEquals("Gato", store.stored)
    }

    @Test
    fun alTerminarBorraYYaNoVuelveAGuardarNada() = runTest {
        keeper.save("Perro")

        keeper.finish()
        keeper.save("Perro otra vez")

        assertNull(store.stored)
    }
}
