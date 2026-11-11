package com.adopty.app.feature.petprofile

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.adopty.app.R
import com.adopty.app.data.repository.FakeData
import com.adopty.app.domain.model.PetStatus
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

    private fun show(state: PetProfileUiState) {
        composeRule.setContent {
            AdoptyTheme {
                PetProfileScreen(
                    state = state,
                    onBack = {},
                    onFavoriteClick = { favoriteClicks++ },
                    onRetry = {},
                    onOpenAdoptionTest = { testOpened++ },
                )
            }
        }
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
    fun PET_CA03_muestraLosPuntosTalComoVienenDeLaApi() {
        show(PetProfileUiState(pet = PetContent.Success(canela), compatibility = CompatibilityContent.Success(compatibility)))
        compatibility.items.forEach { item ->
            composeRule.onNodeWithText(context.getString(R.string.compat_points, item.points, item.max), useUnmergedTree = true)
                .performScrollTo()
                .assertIsDisplayed()
        }
    }

    @Test
    fun PET_CA04_elCorazonAvisaAlViewModel() {
        show(PetProfileUiState(pet = PetContent.Success(canela)))
        composeRule.onNodeWithContentDescription(context.getString(R.string.pet_favorite_add)).performClick()
        assertEquals(1, favoriteClicks)
    }

    @Test
    fun PET_CA06_mascotaAdoptadaMuestraElEstado() {
        show(PetProfileUiState(pet = PetContent.Success(canela.copy(status = PetStatus.ADOPTED))))
        composeRule.onNodeWithText(context.getString(R.string.pet_status_adopted_female)).assertIsDisplayed()
    }
}
