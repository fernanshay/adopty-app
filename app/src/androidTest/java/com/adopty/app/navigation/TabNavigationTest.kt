package com.adopty.app.navigation

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Navegación entre pestañas (spec 01, NAV_CA01 a CA04), con el mismo arranque que la app: Start → Feed. */
class TabNavigationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var navController: NavHostController

    @Before
    fun entrarComoEnLaApp() {
        composeRule.setContent {
            navController = rememberNavController()
            NavHost(navController = navController, startDestination = StartRoute) {
                composable<StartRoute> {}
                composable<LoginRoute> {}
                composable<FeedRoute> {}
                composable<MapRoute> {}
                composable<ReportRoute> {}
                composable<MessagesRoute> {}
                composable<ProfileRoute> {}
            }
        }
        composeRule.runOnIdle { navController.navigateClearingStack(FeedRoute) }
    }

    private fun tap(vararg tabs: TopLevelDestination) = tabs.forEach { tab ->
        composeRule.runOnIdle { navController.navigateToTab(tab) }
        composeRule.waitForIdle()
    }

    private fun back(): Boolean = composeRule.runOnIdle { navController.popBackStack() }.also { composeRule.waitForIdle() }

    private fun current(): TopLevelDestination? =
        composeRule.runOnIdle { selectedTab(navController.currentDestination?.route) }

    private fun currentEntryId(): String? = composeRule.runOnIdle { navController.currentBackStackEntry?.id }

    @Test
    fun NAV_CA01_alAlternarPestanasUnSoloAtrasVuelveAInicio() {
        val m = TopLevelDestination.MESSAGES
        val p = TopLevelDestination.PROFILE
        tap(m, p, m, p, m, p)

        assertTrue(back())

        assertEquals(TopLevelDestination.FEED, current())
        assertFalse("no queda nada debajo de Inicio", composeRule.runOnIdle { navController.previousBackStackEntry != null })
    }

    @Test
    fun NAV_CA02_tocarInicioVuelveAlFeedQueYaEstabaAbierto() {
        val feed = currentEntryId()

        tap(TopLevelDestination.MAP, TopLevelDestination.PROFILE, TopLevelDestination.FEED)

        assertEquals(TopLevelDestination.FEED, current())
        assertEquals(feed, currentEntryId())
    }

    @Test
    fun NAV_CA03_cadaPestanaConservaSuEstado() {
        tap(TopLevelDestination.PROFILE)
        val profile = currentEntryId()

        tap(TopLevelDestination.MESSAGES, TopLevelDestination.PROFILE)

        assertEquals(profile, currentEntryId())
    }

    @Test
    fun NAV_CA04_alCerrarSesionNoQuedaElEstadoDeLasPestanasDeLaCuentaAnterior() {
        tap(TopLevelDestination.PROFILE)
        val profileDeAntes = currentEntryId()
        tap(TopLevelDestination.MESSAGES) // la sesión vence estando en otra pestaña

        composeRule.runOnIdle { navController.navigateClearingStack(LoginRoute()) }
        composeRule.runOnIdle { navController.navigateClearingStack(FeedRoute) }
        tap(TopLevelDestination.PROFILE)

        assertNotEquals(profileDeAntes, currentEntryId())
    }
}
