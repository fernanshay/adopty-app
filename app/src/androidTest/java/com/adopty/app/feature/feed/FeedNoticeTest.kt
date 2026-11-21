package com.adopty.app.feature.feed

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.adopty.app.R
import com.adopty.app.ui.theme.AdoptyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** PUB_CA05: al volver de Publicar mascota el Feed muestra "¡{nombre} ya está publicada!" con "Ver ficha". */
class FeedNoticeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private var shown = 0
    private val openedPets = mutableListOf<Long>()

    private fun show(notice: FeedNotice?) {
        composeRule.setContent {
            AdoptyTheme {
                FeedScreen(
                    state = FeedUiState(content = FeedContent.Empty, notice = notice),
                    onFilterSelected = {},
                    onRetry = {},
                    onLoadMore = {},
                    onLikeClick = {},
                    onOpenPost = {},
                    onNoticeShown = { shown++ },
                    onOpenNoticePet = { openedPets += it },
                )
            }
        }
    }

    @Test
    fun PUB_CA05_muestraElAvisoConElNombreDeLaMascota() {
        show(FeedNotice.PetPublished(petId = 42, petName = "Canela"))

        composeRule.onNodeWithText(context.getString(R.string.publication_published, "Canela")).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.publication_view_pet)).assertIsDisplayed()
    }

    @Test
    fun PUB_CA05_verFichaAbreLaMascotaYCierraElAviso() {
        show(FeedNotice.PetPublished(petId = 42, petName = "Canela"))

        composeRule.onNodeWithText(context.getString(R.string.publication_view_pet)).performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(42L), openedPets)
        assertEquals(1, shown)
    }

    @Test
    fun sinAvisoNoSeMuestraNada() {
        show(null)

        composeRule.onNodeWithText(context.getString(R.string.publication_view_pet)).assertDoesNotExist()
        assertEquals(0, shown)
    }

    @Test
    fun REP_CA06_muestraReportePublicadoSinAccion() {
        show(FeedNotice.ReportPublished)

        composeRule.onNodeWithText(context.getString(R.string.report_published)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.publication_view_pet)).assertDoesNotExist()
    }

    @Test
    fun REP_CA08_muestraQueSePublicoSinAlgunasFotos() {
        show(FeedNotice.ReportPublishedWithoutPhotos)

        composeRule.onNodeWithText(context.getString(R.string.report_published_without_photos)).assertIsDisplayed()
    }
}
