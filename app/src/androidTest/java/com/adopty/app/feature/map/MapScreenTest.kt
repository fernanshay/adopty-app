package com.adopty.app.feature.map

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.adopty.app.R
import com.adopty.app.core.network.ApiError
import com.adopty.app.domain.model.GeoPoint
import com.adopty.app.ui.theme.AdoptyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Chips, tarjetas y estados del mapa (spec 03). El dibujo del mapa se reemplaza por una caja vacía. */
class MapScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private fun text(id: Int, vararg args: Any) = context.getString(id, *args)

    private var selectedFilter: MapCaseFilter? = null
    private var retries = 0
    private var openedPet: Long? = null
    private var locationRequests = 0

    private fun show(state: MapUiState) {
        composeRule.setContent {
            AdoptyTheme {
                MapContent(
                    state = state,
                    onFilterSelected = { selectedFilter = it },
                    onRetry = { retries++ },
                    onRetryPet = {},
                    onRetryMap = {},
                    onOpenPet = { openedPet = it },
                    onMyLocation = { locationRequests++ },
                    map = { Box(it) },
                )
            }
        }
    }

    private val adoption = MapCase(3, MapCaseType.ADOPTION, GeoPoint(-12.12, -77.03), "Canela", "Miraflores", null, null)
    private val lost = MapCase(9, MapCaseType.LOST, GeoPoint(-12.14, -77.01), "Perro perdido", "Surco", "Collar rojo", null)
    private val ready = MapUiState(cases = listOf(adoption, lost), load = MapLoad.Ready(partial = false))

    @Test
    fun MAP_CA03_muestraElContadorYAvisaElChipElegido() {
        show(ready)
        composeRule.onNodeWithText(context.resources.getQuantityString(R.plurals.map_case_count, 2, 2)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.map_filter_all, 2)).assertIsSelected()

        composeRule.onNodeWithText(text(R.string.map_filter_lost)).performClick()

        assertEquals(MapCaseFilter.LOST, selectedFilter)
    }

    @Test
    fun MAP_CA05_laAdopcionAbreLaFicha() {
        val pet = MapPetPreview("Canela", "Mestiza", 14.0, null)
        show(ready.copy(preview = MapPreview(adoption, MapPreviewDetail.Pet(pet))))
        composeRule.onNodeWithText(text(R.string.map_pet_breed_weight, "Mestiza", "14")).assertIsDisplayed()

        composeRule.onNodeWithText(text(R.string.map_view_pet)).performClick()

        assertEquals(3L, openedPet)
    }

    @Test
    fun MAP_CA05_elReporteMuestraLaDescripcionSinBotonDeDetalle() {
        show(ready.copy(preview = MapPreview(lost, MapPreviewDetail.Report)))

        composeRule.onNodeWithText("Collar rojo").assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.map_view_pet)).assertDoesNotExist()
    }

    @Test
    fun MAP_CA06_elBotonMiUbicacionAvisa() {
        show(ready)

        composeRule.onNodeWithContentDescription(text(R.string.map_my_location)).performClick()

        assertEquals(1, locationRequests)
    }

    @Test
    fun MAP_CA07_sinCasosDelChipMuestraElVacio() {
        show(ready.copy(filter = MapCaseFilter.FOUND))

        composeRule.onNodeWithText(text(R.string.map_empty_filter)).assertIsDisplayed()
    }

    @Test
    fun MAP_CA08_elErrorOfreceReintentar() {
        show(MapUiState(load = MapLoad.Failed(ApiError.Network)))
        composeRule.onNodeWithText(text(R.string.map_error)).assertIsDisplayed()

        composeRule.onNodeWithText(text(R.string.map_retry)).performClick()

        assertEquals(1, retries)
    }

    @Test
    fun MAP_CA11_laAtribucionSigueVisibleConLaVistaPreviaAbierta() {
        show(ready.copy(preview = MapPreview(lost, MapPreviewDetail.Report)))

        composeRule.onNodeWithText(text(R.string.map_attribution)).assertIsDisplayed()
    }
}
