package com.adopty.app.feature.petprofile

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.adopty.app.R
import com.adopty.app.data.repository.FakeData
import com.adopty.app.domain.model.AdoptionStatus
import com.adopty.app.domain.model.PetStatus
import com.adopty.app.feature.adoption.ADOPTION_SEND_TAG
import com.adopty.app.feature.adoption.AdoptionNotice
import com.adopty.app.feature.adoption.AdoptionRequestUiState
import com.adopty.app.feature.contact.ContactUiState
import com.adopty.app.ui.theme.AdoptyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Perfil de mascota (spec 02). Requiere emulador. */
class PetProfileScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val canela = FakeData.pets.first { it.id == FakeData.CANELA_ID }
    private val compatibility = FakeData.compatibility.getValue(FakeData.CANELA_ID)

    private var testOpened = 0
    private var favoriteClicks = 0
    private var openedPet: Long? = null
    private var sheetOpened = 0
    private var submitted = 0
    private var noticesShown = 0
    private val openedChats = mutableListOf<Long>()
    private var conversationsConsumed = 0

    private fun show(
        state: PetProfileUiState,
        adoption: AdoptionRequestUiState = AdoptionRequestUiState(),
        contact: ContactUiState = ContactUiState(),
    ) {
        composeRule.setContent {
            AdoptyTheme {
                PetProfileScreen(
                    state = state,
                    onBack = {},
                    onFavoriteClick = { favoriteClicks++ },
                    onRetry = {},
                    onOpenAdoptionTest = { testOpened++ },
                    onOpenPet = { openedPet = it },
                    adoption = adoption,
                    onAdoptionSheetOpened = { sheetOpened++ },
                    onSubmitAdoption = { submitted++ },
                    onAdoptionNoticeShown = { noticesShown++ },
                    contact = contact,
                    onOpenChat = { openedChats += it },
                    onContactConversationOpened = { conversationsConsumed++ },
                )
            }
        }
    }

    @Test
    fun PET_CA08_muestraLaUbicacionDeLaPublicacion() {
        val real = canela.copy(district = null, shelter = null) // como llega del backend real
        show(PetProfileUiState(pet = PetContent.Success(real), location = "Surco"))
        composeRule.onNodeWithText("Surco").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun PET_CA09_sinUbicacionNoSeMuestraLaLinea() {
        val real = canela.copy(district = null, shelter = null)
        show(PetProfileUiState(pet = PetContent.Success(real)))
        composeRule.onNodeWithText("Surco").assertDoesNotExist()
    }

    @Test
    fun PET_CA01_muestraLosDatosDeLaMascota() {
        show(PetProfileUiState(pet = PetContent.Success(canela)))
        composeRule.onNodeWithText(context.getString(R.string.pet_gender_female)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.pet_trait_sterilized_female)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun PET_CA02_sinTestMuestraLaInvitacionYLlevaAlTest() {
        show(PetProfileUiState(pet = PetContent.Success(canela), compatibility = CompatibilityContent.TestRequired))
        composeRule.onNodeWithText(context.getString(R.string.compat_test_button)).performScrollTo().performClick()
        assertEquals(1, testOpened)
    }

    @Test
    fun PET_CA03_muestraElPuntajeElMotivoYLaRecomendacionTalComoVienenDelBackend() {
        show(PetProfileUiState(pet = PetContent.Success(canela), compatibility = CompatibilityContent.Success(compatibility)))

        composeRule.onNodeWithText(context.getString(R.string.post_compatibility, compatibility.score))
            .performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(compatibility.reason).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.compat_recommendation_title)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(compatibility.recommendation).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun PET_CA03_sinRecomendacionNoSeDibujaElRecuadroVacio() {
        show(
            PetProfileUiState(
                pet = PetContent.Success(canela),
                compatibility = CompatibilityContent.Success(compatibility.copy(recommendation = "")),
            ),
        )

        composeRule.onNodeWithText(compatibility.reason).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.compat_recommendation_title)).assertDoesNotExist()
    }

    @Test
    fun PET_CA02_unAlbergueNoVeLaTarjetaDeCompatibilidadNiUnError() {
        show(PetProfileUiState(pet = PetContent.Success(canela), compatibility = CompatibilityContent.Hidden))

        composeRule.onNodeWithText(context.getString(R.string.compat_error)).assertDoesNotExist()
        composeRule.onNodeWithText(context.getString(R.string.compat_disclaimer)).assertDoesNotExist()
        composeRule.onNodeWithText(context.getString(R.string.pet_gender_female)).assertIsDisplayed()
    }

    @Test
    fun PET_CA04_elCorazonAvisaAlViewModel() {
        show(PetProfileUiState(pet = PetContent.Success(canela)))
        composeRule.onNodeWithContentDescription(context.getString(R.string.pet_favorite_add)).performClick()
        assertEquals(1, favoriteClicks)
    }

    @Test
    fun PET_CA05_solicitarAdopcionAbreElModalDeLaMascotaYPideElResumen() {
        show(PetProfileUiState(pet = PetContent.Success(canela)))
        composeRule.onNodeWithText(context.getString(R.string.pet_request_adoption)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.adoption_request_title)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.adoption_request_for, canela.name)).assertIsDisplayed()
        composeRule.waitForIdle()
        assertEquals(1, sheetOpened) // ADP_CA01
    }

    @Test
    fun ADP_CA03_enviarSolicitudAvisaAlViewModel() {
        show(PetProfileUiState(pet = PetContent.Success(canela)))
        composeRule.onNodeWithText(context.getString(R.string.pet_request_adoption)).performClick()
        composeRule.onNodeWithTag(ADOPTION_SEND_TAG).assertIsEnabled().performClick()
        assertEquals(1, submitted)
    }

    @Test
    fun ADP_CA07_conSolicitudEnviadaElBotonLoDiceYNoDejaPedirOtra() {
        show(PetProfileUiState(pet = PetContent.Success(canela)), AdoptionRequestUiState(status = AdoptionStatus.PENDING))
        composeRule.onNodeWithText(context.getString(R.string.adoption_status_pending)).assertIsNotEnabled()
        composeRule.onNodeWithText(context.getString(R.string.pet_request_adoption)).assertDoesNotExist()
    }

    @Test
    fun ADP_CA07_elBotonReflejaSiLaSolicitudSeAproboOSeRechazo() {
        show(PetProfileUiState(pet = PetContent.Success(canela)), AdoptionRequestUiState(status = AdoptionStatus.APPROVED))
        composeRule.onNodeWithText(context.getString(R.string.adoption_status_approved)).assertIsNotEnabled()
    }

    @Test
    fun ADP_CA03_alEnviarSeMuestraElAvisaUnaVezYSeLimpia() {
        show(
            PetProfileUiState(pet = PetContent.Success(canela)),
            AdoptionRequestUiState(status = AdoptionStatus.PENDING, notice = AdoptionNotice.SENT),
        )
        composeRule.onNodeWithText(context.getString(R.string.adoption_notice_sent)).assertIsDisplayed()
        composeRule.waitUntil(timeoutMillis = 10_000) { noticesShown == 1 }
    }

    @Test
    fun ADP_CA05_siYaExistiaSeAvisaQueYaSeEnvio() {
        show(
            PetProfileUiState(pet = PetContent.Success(canela)),
            AdoptionRequestUiState(status = AdoptionStatus.PENDING, notice = AdoptionNotice.ALREADY_SENT),
        )
        composeRule.onNodeWithText(context.getString(R.string.adoption_notice_already_sent)).assertIsDisplayed()
    }

    @Test
    fun PET_CA05_contactarAbreElModalDelAlbergueConElNombreDeLaMascota() {
        show(PetProfileUiState(pet = PetContent.Success(canela)))
        composeRule.onNodeWithText(context.getString(R.string.pet_contact)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.contact_shelter_title)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.contact_about_pet, canela.name)).assertIsDisplayed()
    }

    @Test
    fun CON_CA03_alCrearseLaConversacionSeAbreElChatUnaSolaVez() {
        show(PetProfileUiState(pet = PetContent.Success(canela)), contact = ContactUiState(conversationId = 42L))
        composeRule.waitForIdle()
        assertEquals(listOf(42L), openedChats)
        assertEquals(1, conversationsConsumed)
    }

    @Test
    fun PET_CA06_mascotaAdoptadaDeshabilitaLaSolicitudYLoDice() {
        show(PetProfileUiState(pet = PetContent.Success(canela.copy(status = PetStatus.ADOPTED))))
        composeRule.onNodeWithText(context.getString(R.string.pet_status_adopted_female)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.pet_already_adopted_female)).assertIsNotEnabled()
        composeRule.onNodeWithText(context.getString(R.string.pet_request_adoption)).assertDoesNotExist()
    }

    @Test
    fun PET_CA07_alPulsarUnaMascotaSimilarSeAbreSuPerfil() {
        val buddy = FakeData.pets.first { it.id == FakeData.BUDDY_ID }
        show(PetProfileUiState(pet = PetContent.Success(canela), similarPets = listOf(buddy)))
        // performScrollTo solo desplaza la fila horizontal (no el scroll vertical del perfil), así que la
        // tarjeta puede quedar fuera de pantalla: se dispara directamente su acción de clic.
        composeRule.onNodeWithText(buddy.name).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(buddy.id, openedPet)
    }
}
