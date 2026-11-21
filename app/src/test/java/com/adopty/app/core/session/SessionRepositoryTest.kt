package com.adopty.app.core.session

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.adopty.app.domain.model.Role
import com.adopty.app.testutil.MutableClock
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** AUTH_CA02, AUTH_CA07, AUTH_CA08 y AUTH_CA12 contra un DataStore real en un archivo temporal. */
class SessionRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val clock = MutableClock(millis = 1_000_000)
    private val session = Session(token = "tok", role = Role.SHELTER, expiresAtMillis = 1_900_000)

    private fun TestScope.repository(): DataStoreSessionRepository {
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            File(folder.root, "session.preferences_pb")
        }
        return DataStoreSessionRepository(dataStore, clock)
    }

    @Test
    fun sinSesionGuardadaNoHayNada() = runTest {
        val repository = repository()

        assertNull(repository.current())
        assertNull(repository.lastEmail())
    }

    @Test
    fun AUTH_CA02_guardaTokenRolYVencimiento() = runTest {
        val repository = repository()

        repository.save(session, email = "mariana@mail.com")

        assertEquals(session, repository.current())
    }

    @Test
    fun AUTH_CA08_unaSesionVencidaNoSeDevuelveYSeBorra() = runTest {
        val repository = repository()
        repository.save(session, email = "mariana@mail.com")

        clock.millis = 1_900_000 // justo al vencer
        assertNull(repository.current())

        clock.millis = 1_000_000 // aunque el reloj "vuelva", ya se había borrado
        assertNull(repository.current())
    }

    @Test
    fun AUTH_CA12_guardaElUltimoCorreoYLoConservaAlBorrarLaSesion() = runTest {
        val repository = repository()
        repository.save(session, email = "mariana@mail.com")

        repository.clear() // AUTH_CA07: cerrar sesión

        assertNull(repository.current())
        assertEquals("mariana@mail.com", repository.lastEmail())
    }

    @Test
    fun AUTH_CA12_laSesionVencidaTampocoBorraElCorreo() = runTest {
        val repository = repository()
        repository.save(session, email = "mariana@mail.com")

        clock.millis = 2_000_000
        repository.current()

        assertEquals("mariana@mail.com", repository.lastEmail())
    }

    @Test
    fun AUTH_CA13_guardarSoloElCorreoNoCreaSesion() = runTest {
        val repository = repository()

        repository.saveLastEmail("nueva@mail.com")

        assertNull(repository.current())
        assertEquals("nueva@mail.com", repository.lastEmail())
    }
}
