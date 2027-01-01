package com.locationjoystick.app.navigation

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import com.locationjoystick.app.MORE_ROUTE
import com.locationjoystick.app.MoreScreen
import com.locationjoystick.core.common.util.isMockLocationEnabled
import com.locationjoystick.core.common.util.isOverlayPermissionGranted
import com.locationjoystick.core.model.RouteType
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
import kotlinx.coroutines.flow.Flow

private const val ROUTES_GRAPH = "routes_graph"
private const val FAVORITES_GRAPH = "favorites_graph"

internal const val FADE_IN_MS = 120
internal const val FADE_OUT_MS = 90

/** Shown while the app is in the background from the Map, so MapLibre unloads. The Map stays below it on the stack. */
internal const val PARKED_ROUTE = "parked"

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

@Composable
fun LjNavHost(
    navController: NavHostController,
    searchTaps: Flow<Unit>,
) {
    val context = LocalContext.current
    val navGateViewModel: NavGateViewModel = hiltViewModel()
    // The onboarding flag loads from DataStore after the first frame; the effect below corrects the start.
    val startDestination =
        remember {
            if (corePermissionsGranted(context, bypassMockLocationCheck = false) &&
                isOverlayPermissionGranted(context)
            ) {
                MAP_ROUTE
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
            navController.navigate(MAP_ROUTE) {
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
        enterTransition = { fadeIn(tween(FADE_IN_MS)) },
        exitTransition = { fadeOut(tween(FADE_OUT_MS)) },
    ) {
        composable(
            route = ONBOARDING_ROUTE,
        ) {
            OnboardingRoute(
                onSetupComplete = {
                    if (navController.currentDestination?.route == ONBOARDING_ROUTE) {
                        navController.navigate(MAP_ROUTE) {
                            popUpTo(ONBOARDING_ROUTE) { inclusive = true }
                        }
                    }
                },
            )
        }

        composable(MORE_ROUTE) {
            MoreScreen(onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } })
        }

        composable(PARKED_ROUTE) {}

        mapScreen(
            searchTaps = searchTaps,
            onNavigateToRoutes = { navController.navigate(ROUTES_GRAPH) { launchSingleTop = true } },
            onCreateRoute = { navController.navigate("$ROUTE_CREATOR_ROUTE/${RouteType.STRAIGHT.name}") { launchSingleTop = true } },
        )

        composable(
            route = CAPTURE_ROUTE,
        ) {
            CaptureCoordinatesRoute(
                onNavigateBack = { navController.navigateUp() },
                onOpenSetup = { navController.navigate(SETTINGS_CAPTURE_ROUTE) { launchSingleTop = true } },
            )
        }

        navigation(startDestination = ROUTES_ROUTE, route = ROUTES_GRAPH) {
            composable(
                route = ROUTES_ROUTE,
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
                    searchTaps = searchTaps,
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
            ) {
                RouteCreatorRoute(
                    onRouteSaved = { navController.navigateUp() },
                    onBack = { navController.navigateUp() },
                )
            }

            composable(
                route = ROUTE_PASTE_CREATOR_ROUTE,
            ) {
                PasteCoordinatesRoute(
                    onRouteSaved = { navController.navigateUp() },
                    onBack = { navController.navigateUp() },
                )
            }

            composable(
                route = "$ROUTE_DETAIL_ROUTE/{routeId}",
            ) { backStackEntry ->
                val routeId = backStackEntry.arguments?.getString("routeId") ?: return@composable
                RouteDetailScreen(
                    routeId = routeId,
                    onNavigateBack = { navController.navigateUp() },
                    onEditOnMap = { type -> navController.navigate("$ROUTE_CREATOR_ROUTE/${type.name}?routeId=$routeId") },
                )
            }
        }

        navigation(startDestination = FAVORITES_ROUTE, route = FAVORITES_GRAPH) {
            composable(
                route = FAVORITES_ROUTE,
            ) { backStackEntry ->
                val parentEntry =
                    remember(backStackEntry) {
                        navController.getBackStackEntry(FAVORITES_GRAPH)
                    }
                val favoritesViewModel: FavoritesViewModel = hiltViewModel(parentEntry)
                FavoritesRoute(
                    viewModel = favoritesViewModel,
                    onNavigateToMapPicker = { navController.navigate(MAP_PICKER_ROUTE) },
                    searchTaps = searchTaps,
                )
            }

            composable(
                route = MAP_PICKER_ROUTE,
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
        ) {
            SettingsRoute(
                onNavigateUp = { navController.navigateUp() },
                viewModel = hiltViewModel(),
            )
        }

        composable(
            route = SETTINGS_CAPTURE_ROUTE,
        ) {
            SettingsRoute(
                onNavigateUp = { navController.navigateUp() },
                viewModel = hiltViewModel(),
                openCaptureSetup = true,
            )
        }

        composable(
            route = GROUP_ROUTE,
        ) {
            GroupSyncRoute(
                onNavigateBack = { navController.navigateUp() },
            )
        }
    }
}
