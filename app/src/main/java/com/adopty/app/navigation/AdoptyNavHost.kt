package com.adopty.app.navigation

import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.adopty.app.feature.assistant.ReportPrefill
import com.adopty.app.feature.report.CreateReportViewModel
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.toRoute
import com.adopty.app.R
import com.adopty.app.core.ui.PlaceholderScreen
import com.adopty.app.feature.auth.LoginNotice
import com.adopty.app.feature.auth.LoginScreen
import com.adopty.app.feature.auth.RegisterScreen
import com.adopty.app.feature.auth.SessionExpiredViewModel
import com.adopty.app.feature.auth.StartDestination
import com.adopty.app.feature.auth.StartScreen
import com.adopty.app.feature.assistant.ReportAssistantScreen
import com.adopty.app.feature.favorites.FavoritesScreen
import com.adopty.app.feature.feed.FeedScreen
import com.adopty.app.feature.map.MapScreen
import com.adopty.app.feature.messages.ChatScreen
import com.adopty.app.feature.messages.ConversationsScreen
import com.adopty.app.feature.notifications.NotificationsScreen
import com.adopty.app.feature.petprofile.PetProfileScreen
import com.adopty.app.feature.profile.ProfileScreen
import com.adopty.app.feature.requests.ShelterRequestsScreen
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adopty.app.feature.feed.FeedNotice
import com.adopty.app.feature.feed.FeedViewModel
import com.adopty.app.feature.publication.CreatePublicationScreen
import kotlinx.coroutines.launch
import com.adopty.app.feature.report.CreateReportScreen
import com.adopty.app.feature.report.ReportDetailScreen
import com.adopty.app.feature.report.ReportEvent

/** Raíz de la app: barra inferior + grafo de navegación. */
private const val BACK_MILLIS = 260

private val backEnter = fadeIn(tween(BACK_MILLIS, easing = LinearOutSlowInEasing)) +
    scaleIn(tween(BACK_MILLIS, easing = FastOutSlowInEasing), initialScale = 0.98f)

private val backExit = fadeOut(tween(BACK_MILLIS * 2 / 3, easing = FastOutLinearInEasing)) +
    scaleOut(tween(BACK_MILLIS, easing = FastOutSlowInEasing), targetScale = 0.94f) +
    slideOutHorizontally(tween(BACK_MILLIS, easing = FastOutSlowInEasing)) { width -> width / 12 }

@Composable
fun AdoptyNavHost(navController: NavHostController = rememberNavController()) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // AUTH_CA06: si un endpoint responde 401 se vuelve al Login (salvo que ya se esté en una pantalla de acceso).
    val centerButton: CenterButtonViewModel = hiltViewModel()
    val scope = rememberCoroutineScope()
    // Datos que el asistente deja para Reportar (ASIS_CA04).
    var reportPrefill by remember { mutableStateOf<ReportPrefill?>(null) }
    val sessionExpired: SessionExpiredViewModel = hiltViewModel()
    LaunchedEffect(sessionExpired, navController) {
        sessionExpired.expired.collect {
            if (!isAuthRoute(navController.currentDestination?.route)) {
                navController.navigateClearingStack(LoginRoute(sessionExpired = true))
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (shouldShowBottomBar(currentRoute)) {
                BottomNavBar(
                    selected = selectedTab(currentRoute),
                    hasUnreadMessages = false, // se conecta con mensajería en S4
                    onTabClick = { tab ->
                        if (tab == TopLevelDestination.REPORT) {
                            // PUB_CA01 y REP_CA01: un albergue va a Publicar mascota; el resto, a Reportar.
                            // Ambos son formularios de pantalla completa que se abren sobre la pestaña actual.
                            scope.launch {
                                val route = centerButtonRoute(centerButton.currentRole())
                                // Reportar empieza por el asistente (spec 13).
                                navController.navigate(if (route == ReportRoute) ReportAssistantRoute else route)
                            }
                        } else {
                            navController.navigateToTab(tab)
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = StartRoute,
            modifier = Modifier.padding(innerPadding),
            // Al retroceder: la pantalla que se cierra se encoge apenas y se desvanece; la anterior reaparece suave.
            popEnterTransition = { backEnter },
            popExitTransition = { backExit },
            // El gesto de retroceso (deslizar desde el borde) tiene sus propios ajustes: se usa la misma animación.
            predictivePopEnterTransition = { backEnter },
            predictivePopExitTransition = { backExit },
        ) {
            composable<StartRoute> {
                StartScreen(
                    onDestination = { destination ->
                        val route: Any = if (destination == StartDestination.FEED) FeedRoute else LoginRoute()
                        navController.navigateClearingStack(route)
                    },
                )
            }
            composable<LoginRoute> { entry ->
                val login = entry.toRoute<LoginRoute>()
                LoginScreen(
                    notice = when {
                        login.sessionExpired -> LoginNotice.SessionExpired
                        login.accountCreated -> LoginNotice.AccountCreated
                        else -> null
                    },
                    onSignedIn = { navController.navigateClearingStack(FeedRoute) }, // AUTH_CA02
                    onCreateAccount = { navController.navigate(RegisterRoute) },
                )
            }
            composable<RegisterRoute> {
                RegisterScreen(
                    onSignedIn = { navController.navigateClearingStack(FeedRoute) }, // AUTH_CA09
                    onAccountCreated = { navController.navigateClearingStack(LoginRoute(accountCreated = true)) }, // AUTH_CA13
                    onLogin = { navController.popBackStack() },
                )
            }
            composable<FeedRoute> { entry ->
                val feedViewModel: FeedViewModel = hiltViewModel()
                // PUB_CA05: al publicar, la pantalla deja aquí el resultado y el Feed se recarga con un aviso.
                val handle = entry.savedStateHandle
                val publishedId by handle.getStateFlow<Long?>(KEY_PUBLISHED_PET_ID, null).collectAsStateWithLifecycle()
                val publishedName by handle.getStateFlow<String?>(KEY_PUBLISHED_PET_NAME, null).collectAsStateWithLifecycle()
                val reportNotice by handle.getStateFlow<String?>(KEY_REPORT_NOTICE, null).collectAsStateWithLifecycle()
                LaunchedEffect(reportNotice) {
                    val notice = when (reportNotice) {
                        REPORT_PUBLISHED -> FeedNotice.ReportPublished
                        REPORT_PUBLISHED_WITHOUT_PHOTOS -> FeedNotice.ReportPublishedWithoutPhotos
                        else -> null
                    }
                    if (notice != null) {
                        feedViewModel.onPublished(notice)
                        handle.remove<String>(KEY_REPORT_NOTICE)
                    }
                }
                LaunchedEffect(publishedId, publishedName) {
                    val id = publishedId
                    val name = publishedName
                    if (id != null && name != null) {
                        feedViewModel.onPublished(FeedNotice.PetPublished(id, name))
                        handle.remove<Long>(KEY_PUBLISHED_PET_ID)
                        handle.remove<String>(KEY_PUBLISHED_PET_NAME)
                    }
                }
                FeedScreen(
                    onOpenPet = { petId -> navController.navigate(PetRoute(petId)) },
                    onOpenReport = { reportId -> navController.navigate(ReportDetailRoute(reportId)) },
                    onOpenNotifications = { navController.navigate(NotificationsRoute) }, // HU-14
                    viewModel = feedViewModel,
                )
            }
            composable<PublicationNewRoute> {
                CreatePublicationScreen(
                    onBack = { navController.popBackStack() },
                    onPublished = { petId, petName ->
                        // El Feed siempre está en la base de la pila: se le deja el resultado y se vuelve a él.
                        navController.getBackStackEntry<FeedRoute>().savedStateHandle.apply {
                            set(KEY_PUBLISHED_PET_ID, petId)
                            set(KEY_PUBLISHED_PET_NAME, petName)
                        }
                        navController.popBackStack<FeedRoute>(inclusive = false)
                    },
                )
            }
            composable<MapRoute> {
                MapScreen(onOpenPet = { petId -> navController.navigate(PetRoute(petId)) }) // MAP_CA05
            }
            composable<ReportAssistantRoute> {
                val openForm = {
                    navController.navigate(ReportRoute) { popUpTo<ReportAssistantRoute> { inclusive = true } }
                }
                ReportAssistantScreen(
                    onReview = { prefill ->
                        reportPrefill = prefill
                        openForm()
                    },
                    onSkip = { openForm() },
                )
            }
            composable<FavoritesRoute> {
                FavoritesScreen(onOpenPet = { petId -> navController.navigate(PetRoute(petId)) }) // FAV_CA06
            }
            composable<NotificationsRoute> { NotificationsScreen() }
            composable<ShelterRequestsRoute> { ShelterRequestsScreen() }
            composable<ReportRoute> {
                val reportViewModel: CreateReportViewModel = hiltViewModel()
                LaunchedEffect(reportViewModel) {
                    reportPrefill?.let { prefill ->
                        reportViewModel.onFormChange { prefill.form }
                        reportViewModel.onPhotosPicked(prefill.photos)
                        reportPrefill = null
                    }
                }
                CreateReportScreen(
                    viewModel = reportViewModel,
                    onBack = { navController.popBackStack() },
                    onFinished = { event ->
                        // El Feed siempre está en la base de la pila: se le deja el aviso y se vuelve a él.
                        navController.getBackStackEntry<FeedRoute>().savedStateHandle[KEY_REPORT_NOTICE] = when (event) {
                            ReportEvent.Published -> REPORT_PUBLISHED
                            ReportEvent.PublishedWithoutSomePhotos -> REPORT_PUBLISHED_WITHOUT_PHOTOS
                        }
                        navController.popBackStack<FeedRoute>(inclusive = false)
                    },
                )
            }
            composable<MessagesRoute> {
                ConversationsScreen(onOpenChat = { id -> navController.navigate(ChatRoute(id)) })
            }
            composable<ChatRoute> {
                // El ViewModel lee el conversationId de la ruta (SavedStateHandle).
                ChatScreen(
                    onBack = { navController.popBackStack() },
                    onOpenPet = { petId -> navController.navigate(PetRoute(petId)) },
                )
            }
            composable<ProfileRoute> {
                ProfileScreen(
                    onOpenFavorites = { navController.navigate(FavoritesRoute) }, // FAV_CA06
                    onSignedOut = { navController.navigateClearingStack(LoginRoute()) }, // AUTH_CA07
                    // El margen de la barra inferior ya está aplicado: sin esto el teclado lo sumaría otra vez.
                    modifier = Modifier.consumeWindowInsets(innerPadding),
                )
            }
            composable<PetRoute> {
                // El ViewModel lee el petId de la ruta (SavedStateHandle).
                PetProfileScreen(
                    onBack = { navController.popBackStack() },
                    onOpenAdoptionTest = { navController.navigate(AdoptionTestRoute) },
                    onOpenPet = { petId -> navController.navigate(PetRoute(petId)) },
                    onOpenChat = { id -> navController.navigate(ChatRoute(id)) },
                )
            }
            composable<AdoptionTestRoute> {
                PlaceholderScreen(text = stringResource(R.string.placeholder_adoption_test))
            }
            composable<ReportDetailRoute> {
                // El ViewModel lee el reportId de la ruta (SavedStateHandle).
                ReportDetailScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}

// Resultado de Publicar mascota que el Feed recoge para mostrar el aviso (PUB_CA05).
private const val KEY_PUBLISHED_PET_ID = "published_pet_id"
private const val KEY_PUBLISHED_PET_NAME = "published_pet_name"

// Resultado de Reportar animal que el Feed recoge para mostrar el aviso (REP_CA06 y REP_CA08).
private const val KEY_REPORT_NOTICE = "report_notice"
private const val REPORT_PUBLISHED = "published"
private const val REPORT_PUBLISHED_WITHOUT_PHOTOS = "published_without_photos"
