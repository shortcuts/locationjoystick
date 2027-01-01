package com.locationjoystick.core.location

import com.locationjoystick.core.data.LaunchAfterStartUseCase
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SpoofToggleViewModelTest {
    private val spoofing = MutableStateFlow(false)
    private val mapController =
        mockk<MapController>(relaxed = true) {
            every { isSpoofing } returns spoofing
            every { sharedState } returns MutableStateFlow(MapSharedState())
            every { toggleSpoofing() } answers { spoofing.value = !spoofing.value }
        }
    private val launchAfterStart = mockk<LaunchAfterStartUseCase>(relaxed = true)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `start opens the picked app and stop does not`() {
        val viewModel = SpoofToggleViewModel(mapController, launchAfterStart, mockk(relaxed = true))
        viewModel.toggle()
        coVerify(exactly = 1) { launchAfterStart.launch() }
        viewModel.toggle()
        coVerify(exactly = 1) { launchAfterStart.launch() }
    }
}
