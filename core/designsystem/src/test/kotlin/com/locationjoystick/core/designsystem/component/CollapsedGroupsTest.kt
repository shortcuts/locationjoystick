package com.locationjoystick.core.designsystem.component

import androidx.compose.runtime.snapshots.Snapshot
import com.locationjoystick.core.model.GroupedListKind
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CollapsedGroupsTest {
    @Test
    fun `sync restores stored folds then saves each later change per kind`() =
        runTest(StandardTestDispatcher()) {
            val saved = mutableListOf<Pair<GroupedListKind, Set<String>>>()
            val handle = Snapshot.registerGlobalWriteObserver { Snapshot.sendApplyNotifications() }
            val job =
                launch {
                    CollapsedGroups.sync(
                        load = { if (it == GroupedListKind.ROUTES) setOf("u:Loops") else emptySet() },
                        save = { kind, keys -> saved += kind to keys },
                    )
                }
            advanceUntilIdle()
            assertEquals(listOf("u:Loops"), CollapsedGroups.of(GroupedListKind.ROUTES).toList())

            CollapsedGroups.of(GroupedListKind.FAVORITES).add("u:Home")
            advanceUntilIdle()
            job.cancel()
            handle.dispose()

            assertEquals(listOf(GroupedListKind.FAVORITES to setOf("u:Home")), saved)
        }
}
