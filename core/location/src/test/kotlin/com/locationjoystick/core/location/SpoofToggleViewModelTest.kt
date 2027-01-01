package com.locationjoystick.core.location

import com.locationjoystick.core.common.geocoding.Geocoding
import com.locationjoystick.core.data.LaunchAfterStartUseCase
import com.locationjoystick.core.model.LatLng
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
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
class SpoofToggleViewModelTest {
    private val spoofing = MutableStateFlow(false)
    private val shared = MutableStateFlow(MapSharedState())
    private val mapController =
        mockk<MapController>(relaxed = true) {
            every { isSpoofing } returns spoofing
            every { sharedState } returns shared
            every { toggleSpoofing() } answers { spoofing.value = !spoofing.value }
        }
    private val launchAfterStart = mockk<LaunchAfterStartUseCase>(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        // The view model looks up each position's name, and a real lookup outlives the test.
        mockkObject(Geocoding)
        every { Geocoding.provider } returns mockk { coEvery { reverse(any(), any()) } returns null }
    }

    @After
    fun tearDown() {
        unmockkObject(Geocoding)
        Dispatchers.resetMain()
    }

    @Test
    fun `a place picked on the default map centre counts as chosen`() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = SpoofToggleViewModel(mapController, launchAfterStart, mockk(relaxed = true))
            backgroundScope.launch { viewModel.hasChosenPlace.collect {} }
            shared.value = MapSharedState(currentPosition = PLACEHOLDER_POSITION)
            assertFalse(viewModel.hasChosenPlace.value)
            shared.value = MapSharedState(currentPosition = LatLng(48.8566, 2.3522))
            assertTrue(viewModel.hasChosenPlace.value)
        }

    @Test
    fun `start opens the picked app and stop does not`() {
        val viewModel = SpoofToggleViewModel(mapController, launchAfterStart, mockk(relaxed = true))
        viewModel.toggle()
        coVerify(exactly = 1) { launchAfterStart.launch() }
        viewModel.toggle()
        coVerify(exactly = 1) { launchAfterStart.launch() }
    }
}
