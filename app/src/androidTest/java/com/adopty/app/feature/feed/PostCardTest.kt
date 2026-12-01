package com.adopty.app.feature.feed

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.adopty.app.R
import com.adopty.app.data.repository.FakeData
import com.adopty.app.domain.model.FeedPost
import com.adopty.app.domain.model.PostType
import com.adopty.app.domain.model.ReportType
import androidx.compose.ui.unit.dp
import com.adopty.app.ui.theme.AdoptyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Criterios de la tarjeta del feed (spec 01). Requiere emulador: ./gradlew connectedDebugAndroidTest */
class PostCardTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val adoption = FakeData.posts.first { it.type == PostType.ADOPTION }
    private val report = FakeData.posts.first { it.type == PostType.REPORT }

    private fun badge(score: Int) = context.getString(R.string.post_compatibility, score)

    private fun show(post: FeedPost, onLikeClick: () -> Unit = {}, onDetailClick: () -> Unit = {}) {
        composeRule.setContent {
            AdoptyTheme { PostCard(post = post, onLikeClick = onLikeClick, onDetailClick = onDetailClick) }
        }
    }

    @Test
    fun FEED_CA08_adopcionConPuntajeMuestraLaInsignia() {
        show(adoption.copy(compatibilityScore = 96))
        composeRule.onNodeWithText(badge(96)).assertIsDisplayed()
    }

    @Test
    fun FEED_CA08_adopcionSinPuntajeNoMuestraLaInsignia() {
        show(adoption.copy(compatibilityScore = null))
        composeRule.onNodeWithText("compatible contigo", substring = true).assertDoesNotExist()
    }

    @Test
    fun FEED_CA08_reporteNoMuestraLaInsigniaAunqueTengaPuntaje() {
        show(report.copy(compatibilityScore = 96))
        composeRule.onNodeWithText(badge(96)).assertDoesNotExist()
        composeRule.onNodeWithText(context.getString(R.string.post_ai_badge, report.aiBadge)).assertIsDisplayed()
    }

    @Test
    fun alPulsarElCorazonAvisaAlViewModel() {
        var clicks = 0
        show(adoption.copy(likedByMe = false), onLikeClick = { clicks++ })
        composeRule.onNodeWithContentDescription(context.getString(R.string.post_like)).performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun FEED_CA09_verFichaYVerReporteAvisanElClic() {
        var clicks = 0
        show(adoption, onDetailClick = { clicks++ })
        composeRule.onNodeWithText(context.getString(R.string.post_view_pet)).performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun FEED_CA08_unTituloMuyLargoNoAplastaLaEtiquetaDeEstado() {
        val longTitle = "Gato encontrado en Barranco cerca del malecón y de la bajada de los baños"
        show(report.copy(pet = report.pet.copy(name = longTitle)))

        // "Reporte: Encontrado" necesita unos 130 dp en una sola línea. Con el defecto, el título largo se queda con
        // todo el ancho y la etiqueta se aplasta (en pantalla se parte en 4 líneas).
        val label = context.getString(if (report.reportType == ReportType.LOST) R.string.post_status_lost else R.string.post_status_found)
        val bounds = composeRule.onNodeWithText(label).getBoundsInRoot()
        val width = bounds.right - bounds.left
        assertTrue("la etiqueta solo mide $width de ancho", width > 100.dp)
    }

    @Test
    fun FEED_tocarElTextoDeLaTarjetaAbreElDetalle() {
        var opened = 0
        show(adoption, onDetailClick = { opened++ })

        composeRule.onNodeWithText(adoption.pet.name, useUnmergedTree = true).performClick()

        assertEquals(1, opened)
    }
}
