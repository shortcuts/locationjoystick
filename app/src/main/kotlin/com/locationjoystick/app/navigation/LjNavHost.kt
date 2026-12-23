package com.locationjoystick.app.navigation

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.navArgument
import com.locationjoystick.app.IDLE_ROUTE
import com.locationjoystick.app.IdleScreen
import com.locationjoystick.core.common.util.isMockLocationEnabled
import com.locationjoystick.core.common.util.isOverlayPermissionGranted
import com.locationjoystick.core.model.MockLocationState
import com.locationjoystick.feature.favorites.api.FAVORITES_ROUTE
import com.locationjoystick.feature.favorites.api.MAP_PICKER_ROUTE
import com.locationjoystick.feature.favorites.impl.FavoritesRoute
import com.locationjoystick.feature.favorites.impl.FavoritesViewModel
import com.locationjoystick.feature.favorites.impl.MapPickerRoute
import com.locationjoystick.feature.group.api.GROUP_ROUTE
import com.locationjoystick.feature.group.impl.GroupSyncRoute
import com.locationjoystick.feature.map.api.CAPTURE_ROUTE
import com.locationjoystick.feature.map.api.MAP_ROUTE
import com.locationjoystick.feature.map.impl.CaptureCoordinatesRoute
import com.locationjoystick.feature.map.impl.mapScreen
import com.locationjoystick.feature.onboarding.api.ONBOARDING_ROUTE
import com.locationjoystick.feature.onboarding.impl.OnboardingRoute
import com.locationjoystick.feature.routes.api.ROUTES_ROUTE
import com.locationjoystick.feature.routes.api.ROUTE_CREATOR_ROUTE
import com.locationjoystick.feature.routes.api.ROUTE_DETAIL_ROUTE
import com.locationjoystick.feature.routes.api.ROUTE_PASTE_CREATOR_ROUTE
import com.locationjoystick.feature.routes.impl.PasteCoordinatesRoute
import com.locationjoystick.feature.routes.impl.RouteCreatorRoute
import com.locationjoystick.feature.routes.impl.RouteDetailScreen
import com.locationjoystick.feature.routes.impl.RoutesRoute
import com.locationjoystick.feature.settings.api.SETTINGS_CAPTURE_ROUTE
import com.locationjoystick.feature.settings.api.SETTINGS_ROUTE
import com.locationjoystick.feature.settings.impl.SettingsRoute

private const val ROUTES_GRAPH = "routes_graph"
private const val FAVORITES_GRAPH = "favorites_graph"

private fun fadeInScale(): EnterTransition =
    fadeIn(animationSpec = spring(dampingRatio = 0.85f, stiffness = 400f)) +
        scaleIn(
            initialScale = 0.95f,
            animationSpec = spring(dampingRatio = 0.85f, stiffness = 400f),
        )

private fun fadeOutScale(): ExitTransition =
    fadeOut(animationSpec = spring(dampingRatio = 0.85f, stiffness = 400f)) +
        scaleOut(
            targetScale = 0.95f,
            animationSpec = spring(dampingRatio = 0.85f, stiffness = 400f),
        )

private fun corePermissionsGranted(
    context: Context,
    bypassMockLocationCheck: Boolean,
): Boolean {
    val locationGranted =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
    return locationGranted && (bypassMockLocationCheck || isMockLocationEnabled(context))
}

/**
 * A returning user (already completed onboarding once) only needs the core permissions to
 * reach the app — losing the overlay permission afterward disables joystick/widget overlays
 * gracefully (see MockLocationService's canDrawOverlays gate) rather than forcing a full
 * onboarding restart. A first-time user is never gated through: only finishing the onboarding path
 * picker sets `onboardingComplete`, so granting permissions or skipping the mock-location check
 * cannot skip it.
 */
internal fun isNavGateReachable(
    onboardingComplete: Boolean,
    coreGranted: Boolean,
): Boolean = coreGranted && onboardingComplete

/** Keyed on the shown route: onboarding also shows after a start on Home, and adb can complete it meanwhile. */
internal fun shouldLeaveOnboarding(
    currentRoute: String?,
    onboardingComplete: Boolean,
    coreGranted: Boolean,
): Boolean = currentRoute == ONBOARDING_ROUTE && isNavGateReachable(onboardingComplete, coreGranted)

internal fun shouldReturnToOnboarding(
    startDestination: String,
    onboardingComplete: Boolean,
): Boolean = startDestination != ONBOARDING_ROUTE && !onboardingComplete

/**
 * Where the app opens (cold start, or returning from background while on Home): the Map while
 * spoofing is running or paused, Home otherwise (issue #82). Exhaustive so a new state must choose.
 */
internal fun entryRouteFor(state: MockLocationState): String =
    when (state) {
        MockLocationState.RUNNING, MockLocationState.PAUSED -> MAP_ROUTE
        MockLocationState.IDLE, MockLocationState.ERROR -> IDLE_ROUTE
    }

@Composable
fun LjNavHost(
    navController: NavHostController,
    onOpenDrawer: () -> Unit,
) {
    val context = LocalContext.current
    val navGateViewModel: NavGateViewModel = hiltViewModel()
    // The onboarding flag loads from DataStore after the first frame; the effect below corrects the start.
    val startDestination =
        remember {
            if (corePermissionsGranted(context, bypassMockLocationCheck = false) &&
                isOverlayPermissionGranted(context)
            ) {
                entryRouteFor(navGateViewModel.mockLocationState.value)
            } else {
                ONBOARDING_ROUTE
            }
        }

    val bypassMockLocationCheck by navGateViewModel.bypassMockLocationCheck.collectAsStateWithLifecycle()
    val onboardingComplete by navGateViewModel.onboardingComplete.collectAsStateWithLifecycle()
    val currentRoute =
        navController
            .currentBackStackEntryAsState()
            .value
            ?.destination
            ?.route
    LaunchedEffect(bypassMockLocationCheck, onboardingComplete, currentRoute) {
        // Read live, not from the key: the screen's own finish may have navigated already.
        val leave =
            shouldLeaveOnboarding(
                currentRoute = navController.currentDestination?.route,
                onboardingComplete = onboardingComplete,
                coreGranted = corePermissionsGranted(context, bypassMockLocationCheck),
            )
        if (leave) {
            navController.navigate(IDLE_ROUTE) {
                popUpTo(ONBOARDING_ROUTE) { inclusive = true }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (shouldReturnToOnboarding(startDestination, navGateViewModel.isOnboardingComplete())) {
            navController.navigate(ONBOARDING_ROUTE) {
                popUpTo(startDestination) { inclusive = true }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
    ) {
        composable(
            route = ONBOARDING_ROUTE,
            enterTransition = { fadeInScale() },
            exitTransition = { fadeOutScale() },
            popEnterTransition = { fadeInScale() },
            popExitTransition = { fadeOutScale() },
        ) {
            OnboardingRoute(
                onSetupComplete = {
                    if (navController.currentDestination?.route == ONBOARDING_ROUTE) {
                        navController.navigate(IDLE_ROUTE) {
                            popUpTo(ONBOARDING_ROUTE) { inclusive = true }
                        }
                    }
                },
            )
        }

        composable(
            route = IDLE_ROUTE,
            enterTransition = { fadeInScale() },
            exitTransition = { fadeOutScale() },
            popEnterTransition = { fadeInScale() },
            popExitTransition = { fadeOutScale() },
        ) {
            IdleScreen(
                onOpenDrawer = onOpenDrawer,
                onNavigateToMap = {
                    navController.navigate(MAP_ROUTE) { launchSingleTop = true }
                },
                onNavigateToRoutes = {
                    navController.navigate(ROUTES_ROUTE) { launchSingleTop = true }
                },
                onNavigateToFavorites = {
                    navController.navigate(FAVORITES_ROUTE) { launchSingleTop = true }
                },
                onNavigateToCapture = {
                    navController.navigate(CAPTURE_ROUTE) { launchSingleTop = true }
                },
                onNavigateToSettings = {
                    navController.navigate(SETTINGS_ROUTE) { launchSingleTop = true }
                },
                onNavigateToGroup = {
                    navController.navigate(GROUP_ROUTE) { launchSingleTop = true }
                },
            )
        }

        mapScreen(
            onOpenDrawer = onOpenDrawer,
            onNavigateToRoutes = { navController.navigate(ROUTES_GRAPH) { launchSingleTop = true } },
        )

        composable(
            route = CAPTURE_ROUTE,
            enterTransition = { fadeInScale() },
            exitTransition = { fadeOutScale() },
            popEnterTransition = { fadeInScale() },
            popExitTransition = { fadeOutScale() },
        ) {
            CaptureCoordinatesRoute(
                onOpenDrawer = onOpenDrawer,
                onOpenSetup = { navController.navigate(SETTINGS_CAPTURE_ROUTE) { launchSingleTop = true } },
            )
        }

        navigation(startDestination = ROUTES_ROUTE, route = ROUTES_GRAPH) {
            composable(
                route = ROUTES_ROUTE,
                enterTransition = { fadeInScale() },
                exitTransition = { fadeOutScale() },
                popEnterTransition = { fadeInScale() },
                popExitTransition = { fadeOutScale() },
            ) {
                val context = LocalContext.current
                val viewModel: com.locationjoystick.feature.routes.impl.RoutesViewModel = hiltViewModel()
                val gpxLauncher =
                    rememberLauncherForActivityResult(
                        ActivityResultContracts.OpenDocument(),
                    ) { uri ->
                        if (uri != null) {
                            viewModel.importRouteFromGpxAsync(uri, context)
                        }
                    }
                RoutesRoute(
                    onNavigateToDetail = { routeId ->
                        navController.navigate("$ROUTE_DETAIL_ROUTE/$routeId")
                    },
                    onNavigateToCreate = { routeType ->
                        navController.navigate("$ROUTE_CREATOR_ROUTE/${routeType.name}")
                    },
                    onNavigateToPaste = {
                        navController.navigate(ROUTE_PASTE_CREATOR_ROUTE)
                    },
                    onImportGpx = {
                        gpxLauncher.launch(arrayOf("*/*"))
                    },
                    onOpenDrawer = onOpenDrawer,
                    viewModel = viewModel,
                )
            }

            composable(
                route = "$ROUTE_CREATOR_ROUTE/{routeType}?routeId={routeId}",
                arguments =
                    listOf(
                        navArgument("routeId") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
                enterTransition = { fadeInScale() },
                exitTransition = { fadeOutScale() },
                popEnterTransition = { fadeInScale() },
                popExitTransition = { fadeOutScale() },
            ) {
                RouteCreatorRoute(
                    onRouteSaved = { navController.navigateUp() },
                    onBack = { navController.navigateUp() },
                )
            }

            composable(
                route = ROUTE_PASTE_CREATOR_ROUTE,
                enterTransition = { fadeInScale() },
                exitTransition = { fadeOutScale() },
                popEnterTransition = { fadeInScale() },
                popExitTransition = { fadeOutScale() },
            ) {
                PasteCoordinatesRoute(
                    onRouteSaved = { navController.navigateUp() },
                    onBack = { navController.navigateUp() },
                )
            }

            composable(
                route = "$ROUTE_DETAIL_ROUTE/{routeId}",
                enterTransition = { fadeInScale() },
                exitTransition = { fadeOutScale() },
                popEnterTransition = { fadeInScale() },
                popExitTransition = { fadeOutScale() },
            ) { backStackEntry ->
                val routeId = backStackEntry.arguments?.getString("routeId") ?: return@composable
                RouteDetailScreen(
                    routeId = routeId,
                    onNavigateBack = { navController.navigateUp() },
                    onEditOnMap = { type -> navController.navigate("$ROUTE_CREATOR_ROUTE/${type.name}?routeId=$routeId") },
                    onOpenDrawer = onOpenDrawer,
                )
            }
        }

        navigation(startDestination = FAVORITES_ROUTE, route = FAVORITES_GRAPH) {
            composable(
                route = FAVORITES_ROUTE,
                enterTransition = { fadeInScale() },
                exitTransition = { fadeOutScale() },
                popEnterTransition = { fadeInScale() },
                popExitTransition = { fadeOutScale() },
            ) { backStackEntry ->
                val parentEntry =
                    remember(backStackEntry) {
                        navController.getBackStackEntry(FAVORITES_GRAPH)
                    }
                val favoritesViewModel: FavoritesViewModel = hiltViewModel(parentEntry)
                FavoritesRoute(
                    viewModel = favoritesViewModel,
                    onNavigateToMapPicker = { navController.navigate(MAP_PICKER_ROUTE) },
                    onOpenDrawer = onOpenDrawer,
                )
            }

            composable(
                route = MAP_PICKER_ROUTE,
                enterTransition = { fadeInScale() },
                exitTransition = { fadeOutScale() },
                popEnterTransition = { fadeInScale() },
                popExitTransition = { fadeOutScale() },
            ) { backStackEntry ->
                val parentEntry =
                    remember(backStackEntry) {
                        navController.getBackStackEntry(FAVORITES_GRAPH)
                    }
                val favoritesViewModel: FavoritesViewModel = hiltViewModel(parentEntry)
                val recentSearches by favoritesViewModel.recentSearches.collectAsStateWithLifecycle()
                val mapTileSource by favoritesViewModel.mapTileSource.collectAsStateWithLifecycle()
                MapPickerRoute(
                    initialPosition = favoritesViewModel.currentPosition,
                    onLocationPicked = { name, lat, lon ->
                        favoritesViewModel.addFavorite(name, lat, lon)
                        navController.navigateUp()
                    },
                    onBack = { navController.navigateUp() },
                    recentSearches = recentSearches,
                    onSearchCommitted = favoritesViewModel::addRecentSearch,
                    tileSource = mapTileSource,
                )
            }
        }

        composable(
            route = SETTINGS_ROUTE,
            enterTransition = { fadeInScale() },
            exitTransition = { fadeOutScale() },
            popEnterTransition = { fadeInScale() },
            popExitTransition = { fadeOutScale() },
        ) {
            SettingsRoute(
                onOpenDrawer = onOpenDrawer,
                onNavigateUp = { navController.navigateUp() },
                viewModel = hiltViewModel(),
            )
        }

        composable(
            route = SETTINGS_CAPTURE_ROUTE,
            enterTransition = { fadeInScale() },
            exitTransition = { fadeOutScale() },
            popEnterTransition = { fadeInScale() },
            popExitTransition = { fadeOutScale() },
        ) {
            SettingsRoute(
                onOpenDrawer = onOpenDrawer,
                onNavigateUp = { navController.navigateUp() },
                viewModel = hiltViewModel(),
                openCaptureSetup = true,
            )
        }

        composable(
            route = GROUP_ROUTE,
            enterTransition = { fadeInScale() },
            exitTransition = { fadeOutScale() },
            popEnterTransition = { fadeInScale() },
            popExitTransition = { fadeOutScale() },
        ) {
            GroupSyncRoute(
                onOpenDrawer = onOpenDrawer,
            )
        }
    }
}
