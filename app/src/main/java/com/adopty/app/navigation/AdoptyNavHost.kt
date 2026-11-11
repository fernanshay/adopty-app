package com.adopty.app.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.adopty.app.R
import com.adopty.app.core.ui.PlaceholderScreen
import com.adopty.app.feature.feed.FeedScreen
import com.adopty.app.feature.petprofile.PetProfileScreen

/** Raíz de la app: barra inferior + grafo de navegación. */
@Composable
fun AdoptyNavHost(navController: NavHostController = rememberNavController()) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (shouldShowBottomBar(currentRoute)) {
                BottomNavBar(
                    selected = selectedTab(currentRoute),
                    hasUnreadMessages = false, // se conecta con mensajería en S4
                    onTabClick = { navController.navigateToTab(it) },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = FeedRoute,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable<FeedRoute> {
                FeedScreen(
                    onOpenPet = { petId -> navController.navigate(PetRoute(petId)) },
                    onOpenReport = { reportId -> navController.navigate(ReportDetailRoute(reportId)) },
                )
            }
            composable<MapRoute> { TabPlaceholder(TopLevelDestination.MAP) }
            composable<ReportRoute> { TabPlaceholder(TopLevelDestination.REPORT) }
            composable<MessagesRoute> { TabPlaceholder(TopLevelDestination.MESSAGES) }
            composable<ProfileRoute> { TabPlaceholder(TopLevelDestination.PROFILE) }
            composable<PetRoute> {
                // El ViewModel lee el petId de la ruta (SavedStateHandle).
                PetProfileScreen(
                    onBack = { navController.popBackStack() },
                    onOpenAdoptionTest = { navController.navigate(AdoptionTestRoute) },
                    onOpenPet = { petId -> navController.navigate(PetRoute(petId)) },
                )
            }
            composable<AdoptionTestRoute> {
                PlaceholderScreen(text = stringResource(R.string.placeholder_adoption_test))
            }
            composable<ReportDetailRoute> { entry ->
                val report = entry.toRoute<ReportDetailRoute>()
                PlaceholderScreen(text = stringResource(R.string.placeholder_report, report.reportId))
            }
        }
    }
}

@Composable
private fun TabPlaceholder(destination: TopLevelDestination) {
    PlaceholderScreen(text = stringResource(R.string.placeholder_coming_soon, stringResource(destination.labelRes)))
}

/**
 * Navega a una pestaña sin apilar pantallas: vuelve al inicio del grafo, guarda el estado
 * de la pestaña que se deja y restaura el de la pestaña elegida.
 */
private fun NavHostController.navigateToTab(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
