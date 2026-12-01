package com.locationjoystick.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.locationjoystick.core.model.GroupedListKind
import kotlinx.coroutines.flow.Flow

interface CollapsedGroupsPreferences {
    fun getCollapsedGroups(kind: GroupedListKind): Flow<Set<String>>

    suspend fun setCollapsedGroups(
        kind: GroupedListKind,
        keys: Set<String>,
    )
}

internal class CollapsedGroupsStore(
    private val dataStore: DataStore<Preferences>,
) : CollapsedGroupsPreferences {
    override fun getCollapsedGroups(kind: GroupedListKind): Flow<Set<String>> = dataStore.pref(keyOf(kind), emptySet())

    override suspend fun setCollapsedGroups(
        kind: GroupedListKind,
        keys: Set<String>,
    ) = dataStore.setPref(keyOf(kind), keys)

    private fun keyOf(kind: GroupedListKind) =
        when (kind) {
            GroupedListKind.FAVORITES -> Keys.COLLAPSED_FAVORITE_GROUPS
            GroupedListKind.ROUTES -> Keys.COLLAPSED_ROUTE_GROUPS
        }
}
