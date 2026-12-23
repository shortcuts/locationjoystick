package com.locationjoystick.core.location

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.locationjoystick.core.common.constants.AppConstants.ServiceConstants
import com.locationjoystick.core.common.di.ApplicationScope
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Takes adb broadcast commands. The manifest guards it with the DUMP permission, which only the shell holds. */
@AndroidEntryPoint
class AdbControlReceiver : BroadcastReceiver() {
    @Inject lateinit var handler: AdbControlHandler

    @Inject @ApplicationScope
    lateinit var appScope: CoroutineScope

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val pending = goAsync()
        val parsed =
            AdbExtras(
                enabled =
                    if (intent.hasExtra(ServiceConstants.EXTRA_ADB_ENABLED)) {
                        intent.getBooleanExtra(ServiceConstants.EXTRA_ADB_ENABLED, false)
                    } else {
                        null
                    },
                api = intent.getBooleanExtra(ServiceConstants.EXTRA_ADB_API, false),
                host = intent.getStringExtra(ServiceConstants.EXTRA_ADB_HOST),
                port = intent.getIntExtra(ServiceConstants.EXTRA_ADB_PORT, 0),
                groupId = intent.getStringExtra(ServiceConstants.EXTRA_ADB_GROUP_ID),
                path = intent.getStringExtra(ServiceConstants.EXTRA_ADB_PATH),
            )
        appScope.launch {
            try {
                val result = handler.handle(intent.action, parsed)
                pending.setResult(if (result.ok) Activity.RESULT_OK else Activity.RESULT_CANCELED, result.json, null)
            } finally {
                pending.finish()
            }
        }
    }
}
