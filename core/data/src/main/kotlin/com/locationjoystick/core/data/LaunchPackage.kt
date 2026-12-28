package com.locationjoystick.core.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.util.Log

private const val TAG = "LaunchPackage"

/** Opens [pkg] in its own task. Does nothing for this app or for an app that cannot be opened. */
internal fun Context.launchPackage(pkg: String) {
    if (pkg == packageName) return
    val intent = packageManager.getLaunchIntentForPackage(pkg)
    if (intent == null) {
        Log.w(TAG, "$pkg is not launchable")
        return
    }
    try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: ActivityNotFoundException) {
        Log.w(TAG, "Cannot launch $pkg", e)
    } catch (e: SecurityException) {
        Log.w(TAG, "Not allowed to launch $pkg", e)
    }
}
