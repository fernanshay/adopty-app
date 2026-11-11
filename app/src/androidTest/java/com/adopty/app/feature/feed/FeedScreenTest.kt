package com.adopty.app.feature.feed

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.adopty.app.R
import com.adopty.app.core.network.ApiError
import com.adopty.app.data.repository.FakeData
import com.adopty.app.domain.model.FeedFilter
import com.adopty.app.ui.theme.AdoptyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Estados y eventos de la pantalla del feed (spec 01). */
class FeedScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private fun text(id: Int) = context.getString(id)

    private var selectedFilter: FeedFilter? = null
    private var retries = 0
    private var loadMoreRequests = 0

    private fun show(state: FeedUiState) {
        composeRule.setContent {
            AdoptyTheme {
                FeedScreen(
                    state = state,
                    onFilterSelected = { selectedFilter = it },
                    onRetry = { retries++ },
                    onLoadMore = { loadMoreRequests++ },
                    onLikeClick = {},
                    onOpenPost = {},
                )
            }
        }
    }

    @Test
    fun FEED_CA03_vacioMuestraElMensaje() {
        show(FeedUiState(content = FeedContent.Empty))
        composeRule.onNodeWithText(text(R.string.feed_empty)).assertIsDisplayed()
    }

    @Test
    fun FEED_CA04_errorMuestraReintentarYAvisa() {
        show(FeedUiState(content = FeedContent.Error(ApiError.Network)))
        composeRule.onNodeWithText(text(R.string.state_retry)).performClick()
        assertEquals(1, retries)
    }

    @Test
    fun FEED_CA05_elChipElegidoQuedaMarcadoYAvisaElFiltro() {
        show(FeedUiState(selectedFilter = FeedFilter.LOST, content = FeedContent.Loading))
        composeRule.onNodeWithText(text(R.string.feed_filter_lost)).assertIsSelected()

        composeRule.onNodeWithText(text(R.string.feed_filter_adoption)).performClick()
        assertEquals(FeedFilter.ADOPTION, selectedFilter)
    }

    @Test
    fun FEED_CA01_muestraLasPublicaciones() {
        show(FeedUiState(content = FeedContent.Success(FakeData.posts.take(1), hasMore = false)))
        composeRule.onNodeWithText(FakeData.posts[0].pet.name).assertIsDisplayed()
    }

    @Test
    fun FEED_CA10_falloAlPaginarMuestraReintentarAlFinal() {
        show(
            FeedUiState(
                content = FeedContent.Success(FakeData.posts.take(1), hasMore = true, loadMoreFailed = true),
            ),
        )
        val before = loadMoreRequests
        composeRule.onNodeWithText(text(R.string.feed_load_more_error)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.state_retry)).performClick()
        assertEquals(before + 1, loadMoreRequests)
    }
}
