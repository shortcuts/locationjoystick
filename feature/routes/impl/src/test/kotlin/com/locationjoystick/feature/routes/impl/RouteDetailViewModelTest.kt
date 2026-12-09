package com.locationjoystick.feature.routes.impl

import androidx.lifecycle.SavedStateHandle
import com.locationjoystick.core.data.RouteRepository
import com.locationjoystick.core.data.SettingsRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RouteDetailViewModelTest {
    private val routeRepository: RouteRepository = mockk(relaxed = true)
    private val settingsRepository: SettingsRepository = mockk(relaxed = true)
    private lateinit var viewModel: RouteDetailViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { routeRepository.getRouteWithWaypoints("r1") } returns flowOf(null)
        every { settingsRepository.getSpeedProfiles() } returns flowOf(emptyList())
        viewModel = RouteDetailViewModel(routeRepository, settingsRepository, SavedStateHandle(mapOf("routeId" to "r1")))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `blank name is rejected and not written`() =
        runTest {
            assertFalse(viewModel.renameRoute("  "))
            assertTrue(viewModel.nameError.value)
            coVerify(exactly = 0) { routeRepository.renameRoute(any(), any()) }
        }

    @Test
    fun `valid name is written and clears the error`() =
        runTest {
            viewModel.renameRoute("")
            coEvery { routeRepository.renameRoute("r1", "Park loop") } returns Result.success(Unit)
            assertTrue(viewModel.renameRoute("Park loop"))
            assertFalse(viewModel.nameError.value)
            coVerify { routeRepository.renameRoute("r1", "Park loop") }
        }

    @Test
    fun `failed write reports false and sets the error`() =
        runTest {
            coEvery { routeRepository.renameRoute("r1", "Park loop") } returns Result.failure(RuntimeException("db"))
            assertFalse(viewModel.renameRoute("Park loop"))
            assertTrue(viewModel.nameError.value)
        }
}
