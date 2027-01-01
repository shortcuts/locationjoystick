package com.locationjoystick.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.locationjoystick.app.navigation.FADE_IN_MS
import com.locationjoystick.app.navigation.FADE_OUT_MS
import com.locationjoystick.app.navigation.LjNavHost
import com.locationjoystick.app.navigation.PARKED_ROUTE
import com.locationjoystick.core.designsystem.LjIcons
import com.locationjoystick.core.designsystem.LjSpacing
import com.locationjoystick.core.designsystem.component.LjFloatingNavBar
import com.locationjoystick.core.designsystem.component.LjNavItem
import com.locationjoystick.core.designsystem.component.LjSnackbarHost
import com.locationjoystick.core.designsystem.component.LjStatusBanner
import com.locationjoystick.core.designsystem.component.LocalMainChromePadding
import com.locationjoystick.core.location.rememberSpoofToggleState
import com.locationjoystick.core.model.RouteType
import com.locationjoystick.feature.favorites.api.FAVORITES_ROUTE
import com.locationjoystick.feature.map.api.CAPTURE_ROUTE
import com.locationjoystick.feature.map.api.MAP_ROUTE
import com.locationjoystick.feature.routes.api.ROUTES_ROUTE
import com.locationjoystick.feature.routes.api.ROUTE_CREATOR_ROUTE
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import com.locationjoystick.core.designsystem.R as DesignR

@Composable
fun LjApp(
    navigateToMapFlow: Flow<Unit> = emptyFlow(),
    navigateToRouteCreatorFlow: Flow<Unit> = emptyFlow(),
    navigateToFavoritesFlow: Flow<Unit> = emptyFlow(),
    navigateToRoutesFlow: Flow<Unit> = emptyFlow(),
    navigateToCaptureFlow: Flow<Unit> = emptyFlow(),
    deepLinkFailedFlow: Flow<Unit> = emptyFlow(),
    gpxOpenFailedFlow: Flow<Unit> = emptyFlow(),
) {
    val navController = rememberNavController()
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val couldNotOpenLinkMessage = stringResource(R.string.app_couldn_t_open_that_link)
    val couldNotOpenGpxMessage = stringResource(R.string.app_gpx_open_failed)

    LaunchedEffect(Unit) {
        deepLinkFailedFlow.collect {
            snackbarHostState.showSnackbar(couldNotOpenLinkMessage)
        }
    }

    LaunchedEffect(gpxOpenFailedFlow, couldNotOpenGpxMessage) {
        gpxOpenFailedFlow.collect {
            snackbarHostState.showSnackbar(couldNotOpenGpxMessage)
        }
    }

    LaunchedEffect(navController) {
        navigateToMapFlow.collect {
            navController.openMain(MAP_ROUTE)
        }
    }

    LaunchedEffect(navController) {
        navigateToRouteCreatorFlow.collect {
            navController.navigate("$ROUTE_CREATOR_ROUTE/${RouteType.STRAIGHT.name}") {
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(navController) {
        launch {
            navigateToFavoritesFlow.collect {
                navController.openMain(FAVORITES_ROUTE)
            }
        }
        launch {
            navigateToRoutesFlow.collect {
                navController.openMain(ROUTES_ROUTE)
            }
        }
        launch {
            navigateToCaptureFlow.collect {
                navController.openMain(CAPTURE_ROUTE)
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                val route = navController.currentDestination?.route
                if (event == Lifecycle.Event.ON_START && route == PARKED_ROUTE) navController.popBackStack()
                if (event == Lifecycle.Event.ON_STOP && route == MAP_ROUTE) navController.navigate(PARKED_ROUTE)
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val currentRoute =
        navController
            .currentBackStackEntryAsState()
            .value
            ?.destination
            ?.route
    val spoofToggle = rememberSpoofToggleState()
    RequestNotificationsOnStart(spoofToggle.isSpoofing)
    // Conflated: a tap on More opens the Map first, and the Map collects the tap when it appears.
    val searchChannel = remember { Channel<Unit>(Channel.CONFLATED) }
    val searchTaps = remember { searchChannel.receiveAsFlow() }
    val searchPlace = {
        navController.openMain(MAP_ROUTE)
        searchChannel.trySend(Unit)
        Unit
    }

    MainChrome(
        visible = currentRoute in MAIN_ROUTES,
        fadeContent = currentRoute != MAP_ROUTE,
        banner = {
            LjStatusBanner(
                isSpoofing = spoofToggle.isSpoofing,
                waitEndMs = spoofToggle.waitEndMs,
                place =
                    if (spoofToggle.hasChosenPlace || spoofToggle.isSpoofing) {
                        spoofToggle.locationLabel
                    } else {
                        stringResource(R.string.nav_choose_place)
                    },
                onToggleSpoofing = {
                    if (spoofToggle.hasChosenPlace || spoofToggle.isSpoofing) spoofToggle.onToggle() else searchPlace()
                },
            )
        },
        bar = {
            MainNavBar(
                currentRoute = currentRoute,
                onOpen = navController::openMain,
                onSearch = { if (currentRoute == MORE_ROUTE) searchPlace() else searchChannel.trySend(Unit) },
            )
        },
        snackbarHost = { LjSnackbarHost(snackbarHostState) },
        aboveBar = {
            OverlayOffer(spoofToggle.isSpoofing, onMainScreen = currentRoute in MAIN_ROUTES)
            if (currentRoute == MAP_ROUTE) {
                UpdateAvailablePopup()
                WhatsNewPopup()
            }
        },
    ) {
        LjNavHost(navController = navController, searchTaps = searchTaps)
    }
}

/** Keeps the cards off the gesture hint at the bottom of the map. */
private val MAP_HINT_HEIGHT = 36.dp

private val MAIN_ROUTES = setOf(MAP_ROUTE, ROUTES_ROUTE, FAVORITES_ROUTE, MORE_ROUTE)

/** The Map is the root: Back from any other main screen returns to it. */
private fun NavHostController.openMain(route: String) {
    if (route == MAP_ROUTE && popBackStack(MAP_ROUTE, inclusive = false, saveState = true)) return
    navigate(route) {
        popUpTo(MAP_ROUTE) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun MainNavBar(
    currentRoute: String?,
    onOpen: (String) -> Unit,
    onSearch: () -> Unit,
) {
    @Composable
    fun item(
        route: String,
        icon: ImageVector,
        label: Int,
    ) = LjNavItem(icon, stringResource(label), currentRoute == route) { onOpen(route) }
    LjFloatingNavBar(
        leading =
            listOf(
                item(MAP_ROUTE, LjIcons.Map, R.string.nav_map),
                item(ROUTES_ROUTE, LjIcons.Route, R.string.nav_routes),
            ),
        trailing =
            listOf(
                item(FAVORITES_ROUTE, LjIcons.Favorite, R.string.nav_favorites),
                item(MORE_ROUTE, LjIcons.Menu, R.string.nav_more),
            ),
        searchLabel =
            stringResource(
                when (currentRoute) {
                    ROUTES_ROUTE -> DesignR.string.routes_picker_list_search_routes
                    FAVORITES_ROUTE -> DesignR.string.list_search_field_search_favorites
                    else -> R.string.nav_search_place
                },
            ),
        onSearch = onSearch,
    )
}

/**
 * One banner and one bar for every main screen, so they stay still while the screens change below them.
 * The last measured padding is kept while they are hidden: a main screen that fades out must not jump.
 */
@Composable
private fun MainChrome(
    visible: Boolean,
    fadeContent: Boolean,
    banner: @Composable () -> Unit,
    bar: @Composable () -> Unit,
    snackbarHost: @Composable () -> Unit,
    aboveBar: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val lastPadding = remember { arrayOf(PaddingValues()) }
    val enter = fadeIn(tween(FADE_IN_MS))
    val exit = fadeOut(tween(FADE_OUT_MS))
    val background = MaterialTheme.colorScheme.background
    Scaffold(
        topBar = {
            AnimatedVisibility(visible, enter = enter, exit = exit) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            // The map runs under the status bar, whose icons need the theme background to stay readable.
                            .background(Brush.verticalGradient(listOf(background.copy(alpha = 0.85f), background.copy(alpha = 0f))))
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                            .padding(start = LjSpacing.smMd, top = LjSpacing.sm, end = LjSpacing.smMd, bottom = LjSpacing.xs),
                    contentAlignment = Alignment.Center,
                ) { banner() }
            }
        },
        bottomBar = {
            AnimatedVisibility(visible, enter = enter, exit = exit) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .then(
                                if (fadeContent) {
                                    Modifier.background(Brush.verticalGradient(listOf(background.copy(alpha = 0f), background)))
                                } else {
                                    Modifier
                                },
                            ).windowInsetsPadding(
                                WindowInsets.systemBars
                                    .union(WindowInsets.displayCutout)
                                    .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                            ).padding(LjSpacing.smMd),
                    contentAlignment = Alignment.Center,
                ) { bar() }
            }
        },
        snackbarHost = snackbarHost,
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        if (visible) lastPadding[0] = padding
        CompositionLocalProvider(LocalMainChromePadding provides lastPadding[0]) {
            Box(Modifier.fillMaxSize()) {
                content()
                Column(
                    modifier =
                        Modifier
                            .align(Alignment.BottomStart)
                            .padding(bottom = lastPadding[0].calculateBottomPadding() + LjSpacing.lg + MAP_HINT_HEIGHT)
                            .padding(horizontal = LjSpacing.smMd),
                    verticalArrangement = Arrangement.spacedBy(LjSpacing.sm),
                ) { aboveBar() }
            }
        }
    }
}
