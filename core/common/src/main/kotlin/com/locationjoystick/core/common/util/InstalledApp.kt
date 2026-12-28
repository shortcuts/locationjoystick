package com.locationjoystick.core.common.util

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent

data class InstalledApp(
    val packageName: String,
    val label: String,
)

/**
 * Apps with a launcher icon, except this one. Slow: it loads every label, so call it off the main thread.
 * The app manifest `<queries>` block declares MAIN/LAUNCHER; library lint cannot see it.
 */
@SuppressLint("QueryPermissionsNeeded")
fun queryLaunchableApps(context: Context): List<InstalledApp> {
    val pm = context.packageManager
    val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm
        .queryIntentActivities(launcherIntent, 0)
        .filter { it.activityInfo.packageName != context.packageName }
        .map { InstalledApp(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase() }
}
