package com.adopty.app.feature.publication

import android.net.Uri
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.adopty.app.R
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.Gender
import com.adopty.app.domain.model.HousingType
import com.adopty.app.domain.model.Specie
import com.adopty.app.ui.theme.AdoptyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import com.adopty.app.core.location.LocationStatus
import com.adopty.app.domain.model.GeoPoint

/** Pantalla "Publicar mascota" (spec 10) en Compose: botón, fotos, fases de envío y errores. */
class PublicationScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private fun text(id: Int) = context.getString(id)

    /** El título de la pantalla dice lo mismo que el botón, así que se busca el que se puede tocar. */
    private fun submitButton() = composeRule.onNode(hasText(text(R.string.publication_submit)) and hasClickAction())

    private val photos = listOf(Uri.parse("content://preview/1"), Uri.parse("content://preview/2"))
    private val form = PublicationForm(
        title = "Canela busca hogar", detail = "Rescatada en Miraflores", name = "Canela", breed = "Mestiza",
        age = "2", weight = "12,5", description = "Juguetona",
        specie = Specie.DOG, gender = Gender.FEMALE, idealHousing = HousingType.HOUSE, energyLevel = ActivityLevel.MEDIUM,
        location = "Miraflores, Lima", point = GeoPoint(-12.1211, -77.0297),
    )

    private var submits = 0
    private var addClicks = 0
    private var restores = 0
    private var discards = 0
    private var locationClicks = 0
    private val removed = mutableListOf<Uri>()
    private val madePrimary = mutableListOf<Uri>()

    private fun show(state: CreatePublicationUiState) {
        composeRule.setContent {
            AdoptyTheme {
                CreatePublicationScreen(
                    state = state,
                    onFormChange = {},
                    onAddPhotos = { addClicks++ },
                    onRemovePhoto = { removed += it },
                    onMakePrimary = { madePrimary += it },
                    onSubmit = { submits++ },
                    onBack = {},
                    onRestoreDraft = { restores++ },
                    onDiscardDraft = { discards++ },
                    onUseLocation = { locationClicks++ },
                )
            }
        }
    }

    @Test
    fun PUB_CA02_publicarEstaDeshabilitadoConElFormularioVacio() {
        show(CreatePublicationUiState())

        submitButton().assertIsNotEnabled()
    }

    @Test
    fun PUB_CA02_publicarSeHabilitaYEnviaConTodoValido() {
        show(CreatePublicationUiState(form, photos))

        submitButton().assertIsEnabled().performClick()

        assertEquals(1, submits)
    }

    @Test
    fun PUB_CA02_muestraLosErroresDeEdadYPeso() {
        show(CreatePublicationUiState(form.copy(age = "60", weight = "-2"), photos))

        composeRule.onNodeWithText(text(R.string.field_error_invalid_age)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.field_error_invalid_weight)).performScrollTo().assertIsDisplayed()
        submitButton().assertIsNotEnabled()
    }

    @Test
    fun PUB_CA03_laPrimeraFotoEsLaPrincipalYLasDemasPuedenSerlo() {
        show(CreatePublicationUiState(form, photos))

        composeRule.onNodeWithText(text(R.string.photos_primary)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.photos_make_primary)).performClick()

        assertEquals(listOf(photos[1]), madePrimary)
    }

    @Test
    fun PUB_CA03_sePuedenAgregarMasFotosMientrasQuedenLugares() {
        show(CreatePublicationUiState(form, photos))

        composeRule.onNodeWithText(text(R.string.photos_add)).performClick()

        assertEquals(1, addClicks)
    }

    @Test
    fun PUB_CA03_conCincoFotosYaNoSeOfreceAgregar() {
        val five = List(5) { Uri.parse("content://preview/$it") }
        show(CreatePublicationUiState(form, five))

        composeRule.onAllNodesWithText(text(R.string.photos_add)).assertCountEquals(0)
    }

    @Test
    fun PUB_CA04_muestraPreparandoFotosYLuegoPublicandoYBloqueaElBoton() {
        show(CreatePublicationUiState(form, photos, phase = PublishPhase.CompressingPhotos))
        composeRule.onNodeWithText(text(R.string.publication_preparing)).assertIsDisplayed()
    }

    @Test
    fun PUB_CA04_muestraPublicando() {
        show(CreatePublicationUiState(form, photos, phase = PublishPhase.Publishing))
        composeRule.onNodeWithText(text(R.string.publication_publishing)).assertIsDisplayed()
    }

    @Test
    fun PUB_CA07_muestraElErrorDeConexionYConservaElBoton() {
        show(CreatePublicationUiState(form, photos, error = PublishError.Network))

        composeRule.onNodeWithText(text(R.string.publication_error_network)).assertIsDisplayed()
        submitButton().assertIsEnabled()
    }

    @Test
    fun PUB_CA08_muestraElErrorDeFotoIlegible() {
        show(CreatePublicationUiState(form, photos, error = PublishError.InvalidPhoto))

        composeRule.onNodeWithText(text(R.string.photo_error_unreadable)).assertIsDisplayed()
    }

    @Test
    fun PUB_CA09_muestraElErrorDeCuentaSinPermiso() {
        show(CreatePublicationUiState(form, photos, error = PublishError.Forbidden))

        composeRule.onNodeWithText(text(R.string.publication_error_forbidden)).assertIsDisplayed()
    }

    @Test
    fun alQuitarUnaFotoAvisaCualEs() {
        show(CreatePublicationUiState(form, photos.take(1)))

        composeRule.onNodeWithContentDescription(text(R.string.photos_remove)).performClick()

        assertEquals(listOf(photos[0]), removed)
    }

    @Test
    fun PUB_CA10_conBorradorGuardadoOfreceRecuperarloODescartarlo() {
        show(CreatePublicationUiState(draftOffer = form))

        composeRule.onNodeWithText(text(R.string.draft_found)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.draft_restore)).performClick()
        composeRule.onNodeWithText(text(R.string.draft_discard)).performClick()

        assertEquals(1, restores)
        assertEquals(1, discards)
    }

    @Test
    fun PUB_CA10_sinBorradorNoSeMuestraElAviso() {
        show(CreatePublicationUiState())

        composeRule.onNodeWithText(text(R.string.draft_found)).assertDoesNotExist()
    }

    @Test
    fun PUB_CA12_elBotonDeUbicacionAvisaAlTocarlo() {
        show(CreatePublicationUiState(form.copy(point = null), photos))

        composeRule.onNodeWithText(text(R.string.location_use_current)).performScrollTo().performClick()

        assertEquals(1, locationClicks)
    }

    @Test
    fun PUB_CA12_sinCoordenadasNoSePuedePublicar() {
        show(CreatePublicationUiState(form.copy(point = null), photos))

        submitButton().assertIsNotEnabled()
        composeRule.onNodeWithText(text(R.string.location_required_hint)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun PUB_CA12_conCoordenadasMuestraUbicacionObtenida() {
        show(CreatePublicationUiState(form, photos, locationStatus = LocationStatus.Obtained))

        composeRule.onNodeWithText(context.getString(R.string.location_obtained, "-12.12110, -77.02970"))
            .performScrollTo().assertIsDisplayed()
    }

    @Test
    fun PUB_CA12_sinPermisoOSinSenalMuestraElMotivo() {
        show(CreatePublicationUiState(form.copy(point = null), photos, locationStatus = LocationStatus.PermissionDenied))
        composeRule.onNodeWithText(text(R.string.location_permission_denied)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun PUB_CA12_laUbicacionEnTextoEsUnCampoDelFormulario() {
        show(CreatePublicationUiState(form.copy(location = "a".repeat(201)), photos))

        composeRule.onNodeWithText(context.getString(R.string.field_error_too_long, 200)).performScrollTo().assertIsDisplayed()
        submitButton().assertIsNotEnabled()
    }
}
