package com.adopty.app.feature.profile

import app.cash.turbine.test
import com.adopty.app.core.form.FieldError
import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.core.session.Session
import com.adopty.app.domain.model.HousingType
import com.adopty.app.domain.model.Role
import com.adopty.app.feature.auth.AuthEvent
import com.adopty.app.feature.publication.PublicationForm
import com.adopty.app.feature.report.ReportForm
import com.adopty.app.testutil.ANA
import com.adopty.app.testutil.FakeDraftStore
import com.adopty.app.testutil.FakeSessionRepository
import com.adopty.app.testutil.FakeUserRepository
import com.adopty.app.testutil.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Perfil de adoptante (docs/specs/05-user-profile.md, HU-03) y cerrar sesión (AUTH_CA07). */
class ProfileViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val users = FakeUserRepository()
    private val sessions = FakeSessionRepository(Session("tok", Role.USER, expiresAtMillis = Long.MAX_VALUE), "ana@mail.com")
    private val changes = ProfileChanges()
    private val publicationDrafts = FakeDraftStore(PublicationForm(name = "Canela"))
    private val reportDrafts = FakeDraftStore(ReportForm(title = "Gato"))

    private fun viewModel() = ProfileViewModel(users, sessions, changes, publicationDrafts, reportDrafts)

    private fun editing() = viewModel().apply { onEdit() }

    @Test
    fun PROF_CA07_alAbrirSeCarganLosDatos() = runTest {
        users.gate = CompletableDeferred()
        val viewModel = viewModel()
        assertEquals(ProfileLoad.Loading, viewModel.uiState.value.load)

        users.gate!!.complete(Unit)

        assertEquals(ProfileLoad.Success(ANA), viewModel.uiState.value.load)
        assertNull(viewModel.uiState.value.form)
    }

    @Test
    fun PROF_CA07_siFallaMuestraErrorYReintentarVuelveAPedir() = runTest {
        users.meResult = ApiResult.Failure(ApiError.Network)
        val viewModel = viewModel()
        assertEquals(ProfileLoad.Error, viewModel.uiState.value.load)

        users.meResult = ApiResult.Success(ANA)
        viewModel.retry()

        assertEquals(ProfileLoad.Success(ANA), viewModel.uiState.value.load)
    }

    @Test
    fun AUTH_CA07_cerrarSesionFuncionaAunqueElPerfilFalle() = runTest {
        users.meResult = ApiResult.Failure(ApiError.Network)
        val viewModel = viewModel()

        viewModel.events.test {
            viewModel.signOut()
            assertEquals(AuthEvent.SignedOut, awaitItem())
        }

        assertEquals(1, sessions.clearCalls)
        assertNull("cerrar sesión borra los borradores", publicationDrafts.stored)
        assertNull(reportDrafts.stored)
        assertEquals("ana@mail.com", sessions.email)
    }

    @Test
    fun PROF_CA05_editarPrecargaYCancelarVuelveSinGuardar() = runTest {
        val viewModel = editing()
        assertEquals(ProfileFormValidator.formOf(ANA), viewModel.uiState.value.form)

        viewModel.onFormChange { it.copy(firstName = "Otra") }
        viewModel.onCancel()

        assertNull(viewModel.uiState.value.form)
        assertTrue(users.updates.isEmpty())
    }

    @Test
    fun PROF_CA05_guardarEnviaElPerfilYMuestraLosDatosNuevos() = runTest {
        val viewModel = editing()
        viewModel.onFormChange { it.copy(housingType = HousingType.HOUSE) }
        assertTrue(viewModel.uiState.value.canSave)

        viewModel.save()

        assertEquals(HousingType.HOUSE, users.updates.single().housingType)
        val state = viewModel.uiState.value
        assertNull(state.form)
        assertTrue(state.saved)
        assertEquals(HousingType.HOUSE, (state.load as ProfileLoad.Success).profile.housingType)
        viewModel.consumeSaved()
        assertFalse(viewModel.uiState.value.saved)
    }

    @Test
    fun PROF_CA08_conDatosInvalidosNoSeGuarda() = runTest {
        val viewModel = editing()
        viewModel.onFormChange { it.copy(firstName = "") }

        viewModel.save()

        assertFalse(viewModel.uiState.value.canSave)
        assertEquals(FieldError.Required, viewModel.uiState.value.fieldErrors[ProfileField.FIRST_NAME])
        assertTrue(users.updates.isEmpty())
    }

    @Test
    fun PROF_CA08_mientrasGuardaNoHayDobleEnvioNiSePuedeCancelar() = runTest {
        users.updateGate = CompletableDeferred()
        val viewModel = editing()

        viewModel.save()
        viewModel.save()
        viewModel.onCancel()

        assertTrue(viewModel.uiState.value.saving)
        assertNotNull(viewModel.uiState.value.form)
        assertEquals(1, users.updates.size)
        users.updateGate!!.complete(Unit)
        assertFalse(viewModel.uiState.value.saving)
    }

    @Test
    fun PROF_CA09_unError400VaEnSuCampoYSeQuitaAlEditar() = runTest {
        users.updateResult = ApiResult.Failure(ApiError.Http(400, "Datos inválidos", mapOf("phone" to "Teléfono inválido")))
        val viewModel = editing()

        viewModel.save()

        assertEquals(FieldError.Server("Teléfono inválido"), viewModel.uiState.value.fieldErrors[ProfileField.PHONE])
        assertEquals(ProfileFormValidator.formOf(ANA), viewModel.uiState.value.form)

        viewModel.onFormChange { it.copy(phone = "999999999") }
        assertNull(viewModel.uiState.value.fieldErrors[ProfileField.PHONE])
    }

    @Test
    fun PROF_CA09_sinConexionConservaLoEscritoYPermiteReintentar() = runTest {
        users.updateResult = ApiResult.Failure(ApiError.Network)
        val viewModel = editing()
        viewModel.onFormChange { it.copy(firstName = "Anita") }

        viewModel.save()

        assertEquals(ProfileSaveError.NETWORK, viewModel.uiState.value.error)
        assertEquals("Anita", viewModel.uiState.value.form?.firstName)
        assertTrue(viewModel.uiState.value.canSave)

        users.updateResult = null
        viewModel.save()
        assertNull(viewModel.uiState.value.form)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun PROF_CA09_otroErrorEsGenerico() = runTest {
        users.updateResult = ApiResult.Failure(ApiError.Http(500, null))
        val viewModel = editing()

        viewModel.save()

        assertEquals(ProfileSaveError.GENERIC, viewModel.uiState.value.error)
    }

    @Test
    fun PROF_CA10_cambiarElEstiloDeVidaAvisaALaCompatibilidad() = runTest {
        val viewModel = editing()
        viewModel.onFormChange { it.copy(hours = "10") }

        viewModel.save()

        assertEquals(1, changes.lifestyle.value)
        assertEquals(1, changes.profile.value)
    }

    @Test
    fun PROF_CA10_cambiarSoloElNombreNoRecalcula() = runTest {
        val viewModel = editing()
        viewModel.onFormChange { it.copy(firstName = "Anita", phone = "") }

        viewModel.save()

        assertEquals(0, changes.lifestyle.value)
        assertEquals(1, changes.profile.value)
    }

    @Test
    fun PROF_CA11_unAlbergueNoVeElEstiloDeVidaYSeReenviaIgual() = runTest {
        sessions.session = Session("tok", Role.SHELTER, expiresAtMillis = Long.MAX_VALUE)
        val viewModel = editing()
        assertFalse(viewModel.uiState.value.showLifestyle)

        viewModel.onFormChange { it.copy(firstName = "Albergue") }
        viewModel.save()

        val update = users.updates.single()
        assertEquals(ANA.housingType, update.housingType)
        assertEquals(ANA.hoursAwayPerDay, update.hoursAwayPerDay)
        assertEquals(ANA.hasOtherPets, update.hasOtherPets)
    }

    @Test
    fun PROF_CA11_usuarioYAdminSiVenElEstiloDeVida() = runTest {
        assertTrue(viewModel().uiState.value.showLifestyle)
        sessions.session = Session("tok", Role.ADMIN, expiresAtMillis = Long.MAX_VALUE)
        assertTrue(viewModel().uiState.value.showLifestyle)
    }
}
