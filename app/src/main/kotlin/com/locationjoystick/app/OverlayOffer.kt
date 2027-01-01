package com.locationjoystick.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.locationjoystick.core.common.util.isOverlayPermissionGranted
import com.locationjoystick.core.common.util.startSettingsActivity
import com.locationjoystick.core.designsystem.LjSpacing
import com.locationjoystick.core.designsystem.component.LjButton
import com.locationjoystick.core.designsystem.component.LjCard
import com.locationjoystick.core.designsystem.component.LjTextButton

/**
 * Asks for the overlay permission when it first has a use: spoofing runs, and the joystick and widget cannot show.
 * "Not now" holds until the app restarts, because nothing else in the app offers this permission.
 */
@Composable
internal fun OverlayOffer(
    isSpoofing: Boolean,
    /** False hides the card only: the map parks in the background, and the grant arrives while it is parked. */
    onMainScreen: Boolean,
    viewModel: OverlayOfferViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(isOverlayPermissionGranted(context)) }
    var dismissed by rememberSaveable { mutableStateOf(false) }
    LifecycleResumeEffect(isSpoofing) {
        val now = isOverlayPermissionGranted(context)
        if (now && !granted && isSpoofing) viewModel.onGranted()
        granted = now
        onPauseOrDispose {}
    }
    if (!onMainScreen || !isSpoofing || granted || dismissed) return

    LaunchedEffect(Unit) { viewModel.onShown() }
    LjCard {
        Column(Modifier.padding(LjSpacing.smMd)) {
            Text(
                stringResource(R.string.overlay_offer_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(Modifier.padding(top = LjSpacing.sm), horizontalArrangement = Arrangement.spacedBy(LjSpacing.sm)) {
                LjButton(onClick = {
                    context.startSettingsActivity(
                        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:${context.packageName}".toUri()),
                    )
                }) { Text(stringResource(R.string.overlay_offer_allow)) }
                LjTextButton(onClick = { dismissed = true }) { Text(stringResource(R.string.overlay_offer_later)) }
            }
        }
    }
}

/** Asked while spoofing runs, when the notification has a use. The answer changes nothing else. */
@Composable
internal fun RequestNotificationsOnStart(isSpoofing: Boolean) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    // Saved, so a rotation while spoofing does not ask again.
    var asked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(isSpoofing) {
        if (isSpoofing &&
            !asked &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            asked = true
            request.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
