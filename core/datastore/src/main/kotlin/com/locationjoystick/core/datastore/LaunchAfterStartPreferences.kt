package com.locationjoystick.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface LaunchAfterStartPreferences {
    /** App to open after the in-app Start; null means none. */
    fun getLaunchAfterStartPackage(): Flow<String?>

    suspend fun setLaunchAfterStartPackage(packageName: String?)
}

internal class LaunchAfterStartStore(
    private val dataStore: DataStore<Preferences>,
) : LaunchAfterStartPreferences {
    override fun getLaunchAfterStartPackage(): Flow<String?> =
        dataStore.pref(Keys.LAUNCH_AFTER_START_PACKAGE, "").map { it.ifBlank { null } }

    override suspend fun setLaunchAfterStartPackage(packageName: String?) =
        dataStore.setPref(Keys.LAUNCH_AFTER_START_PACKAGE, packageName.orEmpty())
}
