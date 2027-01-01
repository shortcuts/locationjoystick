package com.locationjoystick.core.common.util

import android.app.AppOpsManager
import android.content.Context
import android.os.Process
import android.provider.Settings

fun isMockLocationEnabled(context: Context): Boolean {
    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
    val mode =
        appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_MOCK_LOCATION,
            Process.myUid(),
            context.packageName,
        )
    return mode == AppOpsManager.MODE_ALLOWED
}

/** While this is off, Android refuses to open the Developer options page and only shows a toast. */
fun isDeveloperOptionsEnabled(context: Context): Boolean =
    Settings.Global.getInt(context.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1

fun isOverlayPermissionGranted(context: Context): Boolean = Settings.canDrawOverlays(context)
