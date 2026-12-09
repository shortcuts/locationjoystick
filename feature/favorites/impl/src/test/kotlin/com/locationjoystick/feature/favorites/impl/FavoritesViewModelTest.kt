package com.locationjoystick.feature.favorites.impl

import app.cash.turbine.test
import com.locationjoystick.core.data.FavoriteRepository
import com.locationjoystick.core.data.LocationRepository
import com.locationjoystick.core.data.SettingsRepository
import com.locationjoystick.core.data.TeleportUseCase
import com.locationjoystick.core.location.MapController
import com.locationjoystick.core.model.FavoriteLocation
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.RealPositionSnapshot
import com.locationjoystick.core.model.SavedItemSortMode
import com.locationjoystick.core.model.SpoofHistoryEntry
import com.locationjoystick.core.testing.FakeFavoriteDao
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FavoritesViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var fakeFavoriteDao: FakeFavoriteDao
    private lateinit var favoriteRepository: FavoriteRepository
    private val locationRepository = LocationRepository()
    private val settingsRepository: SettingsRepository = mockk(relaxed = true)
    private val teleportUseCase: TeleportUseCase = mockk(relaxed = true)
    private val mapController: MapController = mockk(relaxed = true)
    private val homeFlow = MutableStateFlow<String?>(null)
    private lateinit var viewModel: FavoritesViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        fakeFavoriteDao = FakeFavoriteDao()
        favoriteRepository = FavoriteRepository(fakeFavoriteDao, testDispatcher)
        every { settingsRepository.getFavoritesSortMode() } returns flowOf(SavedItemSortMode.NEWEST_FIRST)
        every { settingsRepository.getCooldownClock() } returns flowOf(0L)
        every { settingsRepository.getLastCooldownEndTime() } returns flowOf(0L)
        every { settingsRepository.getLastLocation() } returns flowOf(null)
        every { settingsRepository.getRecentSearches() } returns flowOf(emptyList())
        every { settingsRepository.getHideTeleportFeatures() } returns flowOf(false)
        every { settingsRepository.getHomeFavoriteId() } returns homeFlow
        every { settingsRepository.getFavoritesManualOrder() } returns flowOf(emptyList())
        every { settingsRepository.getLastKnownPositionEnabled() } returns flowOf(false)
        every { settingsRepository.getRealPositionSnapshot() } returns flowOf(null)
        every { settingsRepository.getSpoofHistory() } returns flowOf(listOf(SpoofHistoryEntry(1.0, 2.0, 3L)))
        viewModel = FavoritesViewModel(favoriteRepository, locationRepository, settingsRepository, teleportUseCase, mapController)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun walkTo_delegates_straight_walk_to_map_controller() {
        val favorite = FavoriteLocation("id", "Home", LatLng(1.0, 2.0), createdAt = 0L)
        viewModel.walkTo(favorite)
        verify { mapController.walkTo(LatLng(1.0, 2.0)) }
    }

    @Test
    fun walkViaRoadsTo_delegates_road_walk_to_map_controller() {
        val favorite = FavoriteLocation("id", "Home", LatLng(1.0, 2.0), createdAt = 0L)
        viewModel.walkViaRoadsTo(favorite)
        verify { mapController.walkViaRoads(LatLng(1.0, 2.0)) }
    }

    @Test
    fun uiState_emits_empty_list_initially() =
        runTest {
            viewModel.uiState.test {
                val state = awaitItem()
                assertEquals(emptyList<FavoriteLocation>(), state.favorites)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun uiState_flags_manual_order_when_a_drag_order_is_stored() =
        runTest {
            every { settingsRepository.getFavoritesManualOrder() } returns flowOf(listOf("b", "a"))
            val dragged = FavoritesViewModel(favoriteRepository, locationRepository, settingsRepository, teleportUseCase, mapController)

            viewModel.uiState.test {
                assertEquals(false, awaitItem().isManualOrder)
                cancelAndIgnoreRemainingEvents()
            }
            dragged.uiState.test {
                assertEquals(true, awaitItem().isManualOrder)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun toggleHome_sets_moves_and_clears() =
        runTest {
            viewModel.toggleHome("a")
            coVerify { settingsRepository.setHomeFavoriteId("a") }

            homeFlow.value = "a"
            viewModel.toggleHome("b")
            coVerify { settingsRepository.setHomeFavoriteId("b") }

            homeFlow.value = "b"
            viewModel.toggleHome("b")
            coVerify { settingsRepository.setHomeFavoriteId(null) }
        }

    @Test
    fun uiState_sorts_newest_first() =
        runTest {
            favoriteRepository.addFavorite("id1", "Old", LatLng(0.0, 0.0), createdAt = 1000L)
            favoriteRepository.addFavorite("id2", "New", LatLng(1.0, 1.0), createdAt = 2000L)

            viewModel.uiState.test {
                val state = awaitItem()
                assertEquals("New", state.favorites[0].name)
                assertEquals("Old", state.favorites[1].name)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun uiState_sorts_oldest_first_when_sort_flag_false() =
        runTest {
            every { settingsRepository.getFavoritesSortMode() } returns flowOf(SavedItemSortMode.OLDEST_FIRST)
            val vm = FavoritesViewModel(favoriteRepository, locationRepository, settingsRepository, teleportUseCase, mapController)
            favoriteRepository.addFavorite("id1", "Old", LatLng(0.0, 0.0), createdAt = 1000L)
            favoriteRepository.addFavorite("id2", "New", LatLng(1.0, 1.0), createdAt = 2000L)

            vm.uiState.test {
                val state = awaitItem()
                assertEquals("Old", state.favorites[0].name)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun uiState_exposes_last_known_position_when_enabled() =
        runTest {
            val snapshot = RealPositionSnapshot(LatLng(5.0, 6.0), 100L)
            every { settingsRepository.getLastKnownPositionEnabled() } returns flowOf(true)
            every { settingsRepository.getRealPositionSnapshot() } returns flowOf(snapshot)
            val vm = FavoritesViewModel(favoriteRepository, locationRepository, settingsRepository, teleportUseCase, mapController)

            vm.uiState.test {
                assertEquals(snapshot, awaitItem().lastKnownPosition)
                cancelAndIgnoreRemainingEvents()
            }
            vm.cooldownStates.test {
                assertEquals(true, awaitItem().containsKey(LAST_KNOWN_ID))
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun uiState_hides_last_known_position_when_disabled() =
        runTest {
            every { settingsRepository.getRealPositionSnapshot() } returns flowOf(RealPositionSnapshot(LatLng(5.0, 6.0), 100L))
            val vm = FavoritesViewModel(favoriteRepository, locationRepository, settingsRepository, teleportUseCase, mapController)

            vm.uiState.test {
                assertNull(awaitItem().lastKnownPosition)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun spoofHistory_mirrors_repository_and_clear_delegates() =
        runTest {
            viewModel.spoofHistory.test {
                assertEquals(listOf(SpoofHistoryEntry(1.0, 2.0, 3L)), expectMostRecentItem())
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.clearSpoofHistory()
            coVerify { settingsRepository.clearSpoofHistory() }
        }

    @Test
    fun setSortMode_saves_selection() =
        runTest {
            viewModel.setSortMode(SavedItemSortMode.NAME_ASCENDING)
            coVerify { settingsRepository.setFavoritesSortMode(SavedItemSortMode.NAME_ASCENDING) }
        }

    @Test
    fun uiState_sorts_names_z_to_a() =
        runTest {
            every { settingsRepository.getFavoritesSortMode() } returns flowOf(SavedItemSortMode.NAME_DESCENDING)
            val vm = FavoritesViewModel(favoriteRepository, locationRepository, settingsRepository, teleportUseCase, mapController)
            favoriteRepository.addFavorite("id1", "Alpha", LatLng(0.0, 0.0), 1000L)
            favoriteRepository.addFavorite("id2", "Zulu", LatLng(1.0, 1.0), 2000L)

            vm.uiState.test {
                assertEquals(listOf("Zulu", "Alpha"), awaitItem().favorites.map { it.name })
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun moveToGroup_moves_every_selected_favorite_into_the_group() =
        runTest {
            favoriteRepository.addFavorite("a", "A", LatLng(0.0, 0.0), 1L)
            favoriteRepository.addFavorite("b", "B", LatLng(1.0, 1.0), 2L)
            favoriteRepository.addFavorite("c", "C", LatLng(2.0, 2.0), 3L)

            viewModel.moveToGroup(listOf("a", "b"), "Trip")

            viewModel.uiState.test {
                val byId = awaitItem().favorites.associate { it.id to it.category }
                assertEquals(mapOf("a" to "Trip", "b" to "Trip", "c" to null), byId)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun setPendingDeleteId_updates_ui_state() =
        runTest {
            viewModel.setPendingDeleteId("target-id")
            viewModel.uiState.test {
                assertEquals("target-id", awaitItem().pendingDeleteId)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun confirmDelete_deletes_favorite_and_clears_pending() =
        runTest {
            favoriteRepository.addFavorite("fav1", "Tokyo", LatLng(35.68, 139.69), 1000L)
            viewModel.setPendingDeleteId("fav1")
            viewModel.confirmDelete()

            viewModel.uiState.test {
                val state = awaitItem()
                assertNull(state.pendingDeleteId)
                assertEquals(0, state.favorites.size)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun confirmDelete_is_noop_when_no_pending_id() =
        runTest {
            favoriteRepository.addFavorite("fav1", "Tokyo", LatLng(35.68, 139.69), 1000L)
            viewModel.confirmDelete()

            viewModel.uiState.test {
                assertEquals(1, awaitItem().favorites.size)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun addFavorite_persists_to_repository() =
        runTest {
            viewModel.addFavorite("Paris", 48.8566, 2.3522)

            viewModel.uiState.test {
                val state = awaitItem()
                assertEquals(1, state.favorites.size)
                assertEquals("Paris", state.favorites[0].name)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun addFavoriteFromPaste_parses_comma_separated_decimal_degrees() =
        runTest {
            val saved = viewModel.addFavoriteFromPaste("Thanjavur", "11.0127769, 79.48065")

            assertEquals(true, saved)
            viewModel.uiState.test {
                val state = awaitItem()
                assertEquals(1, state.favorites.size)
                assertEquals("Thanjavur", state.favorites[0].name)
                assertEquals(11.0127769, state.favorites[0].position.latitude, 1e-9)
                assertEquals(79.48065, state.favorites[0].position.longitude, 1e-9)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun addFavoriteFromPaste_rejects_invalid_text() =
        runTest {
            val saved = viewModel.addFavoriteFromPaste("Nowhere", "not a coordinate")

            assertEquals(false, saved)
            viewModel.uiState.test {
                assertEquals(0, awaitItem().favorites.size)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun addFavoriteFromPaste_uses_first_valid_pair() =
        runTest {
            val saved =
                viewModel.addFavoriteFromPaste(
                    "First",
                    "11.0127769, 79.48065\n48.8566, 2.3522",
                )

            assertEquals(true, saved)
            viewModel.uiState.test {
                val state = awaitItem()
                assertEquals(1, state.favorites.size)
                assertEquals(11.0127769, state.favorites[0].position.latitude, 1e-9)
                assertEquals(79.48065, state.favorites[0].position.longitude, 1e-9)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun addFavoriteFromPaste_honors_swap_lat_lon() =
        runTest {
            val saved = viewModel.addFavoriteFromPaste("Swapped", "139.77, 35.68", swapLatLon = true)

            assertEquals(true, saved)
            viewModel.uiState.test {
                val state = awaitItem()
                assertEquals(35.68, state.favorites[0].position.latitude, 1e-9)
                assertEquals(139.77, state.favorites[0].position.longitude, 1e-9)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun deleteFavorite_removes_from_repository() =
        runTest {
            favoriteRepository.addFavorite("fav1", "Tokyo", LatLng(35.68, 139.69), 1000L)
            viewModel.deleteFavorite("fav1")

            viewModel.uiState.test {
                assertEquals(0, awaitItem().favorites.size)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun renameFavorite_updates_name() =
        runTest {
            favoriteRepository.addFavorite("fav1", "Old Name", LatLng(35.68, 139.69), 1000L)

            viewModel.uiState.test {
                awaitItem()
                viewModel.renameFavorite("fav1", "New Name")
                assertEquals("New Name", awaitItem().favorites[0].name)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun updateFavorite_updates_name_and_position() =
        runTest {
            favoriteRepository.addFavorite("fav1", "Old", LatLng(0.0, 0.0), 1000L)

            viewModel.uiState.test {
                awaitItem()
                viewModel.updateFavorite("fav1", "Updated", 10.0, 20.0)
                val state = awaitItem()
                assertEquals("Updated", state.favorites[0].name)
                assertEquals(LatLng(10.0, 20.0), state.favorites[0].position)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun teleportTo_invokes_use_case() =
        runTest {
            val fav = FavoriteLocation("id", "Test", LatLng(1.0, 2.0), 0L)
            viewModel.teleportTo(fav)
            coVerify { teleportUseCase.execute(LatLng(1.0, 2.0)) }
        }
}
