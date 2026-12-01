package com.locationjoystick.feature.routes.impl

import androidx.lifecycle.SavedStateHandle
import com.locationjoystick.core.data.FavoriteRepository
import com.locationjoystick.core.data.LocationRepository
import com.locationjoystick.core.data.RouteRepository
import com.locationjoystick.core.data.SettingsRepository
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.Route
import com.locationjoystick.core.model.RouteType
import com.locationjoystick.core.model.Waypoint
import com.locationjoystick.core.routing.OsrmClient
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RouteCreatorEditTest {
    private val routeRepository: RouteRepository = mockk(relaxed = true)
    private val osrmClient: OsrmClient = mockk()

    private val a = LatLng(1.0, 1.0)
    private val b = LatLng(2.0, 2.0)
    private val c = LatLng(3.0, 3.0)
    private val d = LatLng(4.0, 4.0)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun savedRoute(type: RouteType) =
        Route(
            id = "route-1",
            name = "Morning loop",
            waypoints = listOf(a, b, c).mapIndexed { i, p -> Waypoint("wp$i", p, i, waitSeconds = i * 10) },
            routeType = type,
            category = "Walks",
            createdAt = 5L,
        )

    private fun viewModel(
        route: Route?,
        type: RouteType,
    ): RouteCreatorViewModel {
        if (route != null) every { routeRepository.getRouteWithWaypoints(route.id) } returns flowOf(route)
        val args = mutableMapOf<String, Any?>("routeType" to type.name)
        if (route != null) args["routeId"] = route.id
        return RouteCreatorViewModel(
            routeRepository,
            osrmClient,
            mockk<LocationRepository>(relaxed = true),
            mockk<FavoriteRepository>(relaxed = true),
            mockk<SettingsRepository>(relaxed = true),
            SavedStateHandle(args),
        )
    }

    @Test
    fun `insert move and delete then save overwrites the same route`() {
        val vm = viewModel(savedRoute(RouteType.TELEPORT), RouteType.TELEPORT)

        vm.insertWaypoint(1, d, waitSeconds = 7)
        vm.moveWaypoint(0, LatLng(9.0, 9.0))
        vm.deleteWaypoint(3)
        vm.saveRoute("ignored")

        val saved = slot<Route>()
        coVerify { routeRepository.updateRoute(capture(saved)) }
        assertEquals("route-1", saved.captured.id)
        assertEquals("Morning loop", saved.captured.name)
        assertEquals("Walks", saved.captured.category)
        assertEquals(5L, saved.captured.createdAt)
        assertEquals(listOf(LatLng(9.0, 9.0), d, b), saved.captured.waypoints.map { it.position })
        assertEquals(listOf(0, 7, 10), saved.captured.waypoints.map { it.waitSeconds })
        assertEquals(listOf(0, 1, 2), saved.captured.waypoints.map { it.orderIndex })
        coVerify(exactly = 0) { routeRepository.insertRoute(any()) }
    }

    @Test
    fun `guided insert fetches only the two legs it touches`() {
        coEvery { osrmClient.getRoute(any(), any()) } answers {
            Result.success(secondArg<List<LatLng>>())
        }
        val vm = viewModel(savedRoute(RouteType.GUIDED), RouteType.GUIDED)

        vm.insertWaypoint(1, d)

        coVerify(exactly = 2) { osrmClient.getRoute(any(), any()) }
        assertEquals(listOf(listOf(a, d), listOf(d, b), listOf(b, c)), vm.state.value.segments)
    }

    @Test
    fun `save without a route id inserts a new route`() {
        val vm = viewModel(null, RouteType.STRAIGHT)

        vm.addWaypoint(a)
        vm.addWaypoint(b)
        vm.saveRoute("Fresh")

        coVerify { routeRepository.insertRoute(match { it.name == "Fresh" && it.waypoints.size == 2 }) }
        coVerify(exactly = 0) { routeRepository.updateRoute(any()) }
    }
}
