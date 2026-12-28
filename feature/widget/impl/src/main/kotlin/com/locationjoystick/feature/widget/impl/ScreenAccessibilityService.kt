package com.locationjoystick.feature.widget.impl

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Bitmap
import android.graphics.Path
import android.os.Build
import android.os.PowerManager
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.locationjoystick.core.common.constants.AppConstants
import com.locationjoystick.core.data.SettingsRepository
import com.locationjoystick.core.location.ScreenAccessibilityServiceBridge
import com.locationjoystick.core.location.ScreenCaptureSource
import com.locationjoystick.core.model.GroundFlowFit
import com.locationjoystick.core.model.ReconnectRunResult
import com.locationjoystick.core.model.ReconnectStatus
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import javax.inject.Inject
import kotlin.coroutines.resume

@AndroidEntryPoint
class ScreenAccessibilityService :
    AccessibilityService(),
    ScreenAccessibilityServiceBridge {
    companion object {
        private const val TAG = "ScreenAccessibilitySvc"

        /**
         * `takeScreenshot(int, Executor, TakeScreenshotCallback)` requires API 30 — no fallback exists.
         */
        fun isSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean = sdkInt >= Build.VERSION_CODES.R
    }

    @Inject lateinit var screenCaptureSource: ScreenCaptureSource

    @Inject lateinit var settingsRepository: SettingsRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val checkIntervalMs =
        if (BuildConfig.DEBUG) {
            AppConstants.ReconnectTapConstants.DEBUG_CHECK_INTERVAL_MS
        } else {
            AppConstants.ReconnectTapConstants.CHECK_INTERVAL_MS
        }

    // Package of the last window-state-changed event. Only the package name is read, never the view tree.
    @Volatile private var foregroundPackage: String? = null

    // Last control read, for the detector's dot shortcut while the reward pill hides a half of the ball. A stale one only reads null.
    @Volatile private var lastControl: ReconnectControl? = null

    private var reconnectLoop: Job? = null

    // Debug builds only: release builds keep nothing from the screen.
    private val cropArchive by lazy {
        if (BuildConfig.DEBUG) getExternalFilesDir(null)?.let { NoControlCropArchive(File(it, "reconnect-crops")) } else null
    }

    private val notifier = ReconnectNotifier(this)
    private val screenshotReader = ScreenshotReader(this)

    override fun onServiceConnected() {
        super.onServiceConnected()
        if (!isSupported()) {
            Log.d(TAG, "Service connected — skipping bind, API ${Build.VERSION.SDK_INT} < R")
            return
        }
        screenCaptureSource.bind(this)
        notifier.createChannel()
        Log.d(TAG, "Service connected — bound to ScreenCaptureSource")
        startReconnectLoop()
    }

    /**
     * Periodic reconnect check (docs/features/bluetooth-reconnect-tap.md). Runs only while
     * `ScreenFeatureGates` allows it; `collectLatest` cancels a run in flight the moment it turns off.
     */
    private fun startReconnectLoop() {
        if (reconnectLoop?.isActive == true) return
        reconnectLoop =
            serviceScope.launch {
                settingsRepository
                    .getEffectiveReconnect()
                    .collectLatest { active ->
                        Log.d(TAG, "Reconnect loop ${if (active) "active" else "gated off"}")
                        screenCaptureSource.reportReconnectLoop(active)
                        if (!active) {
                            screenCaptureSource.reportReconnect(null)
                            notifier.reset()
                        }
                        while (active) {
                            delay(checkIntervalMs)
                            guardedReconnectCheck(
                                onTimeout = { Log.w(TAG, "Reconnect check timed out; next interval retries") },
                                onError = { Log.e(TAG, "Reconnect check failed; next interval retries", it) },
                            ) { runReconnectCheck() }
                        }
                    }
            }
    }

    override fun restartReconnectLoop() {
        serviceScope.launch {
            reconnectLoop?.cancel()
            reconnectLoop = null
            startReconnectLoop()
        }
    }

    /** Reads only the detector's search window (~16% of the frame) so the heap stays free for the auto-fit analysis. */
    private fun detectControl(bitmap: Bitmap): ReconnectControl? {
        val w = bitmap.width
        val x0 = ReconnectControlDetector.searchX0(w)
        val h = bitmap.height
        val y1 = ReconnectControlDetector.searchY1(h)
        val pixels = IntArray((w - x0) * y1)
        bitmap.getPixels(pixels, 0, w - x0, x0, 0, w - x0, y1)
        val control = ReconnectControlDetector.detect(pixels, w, h, cropX = x0, hint = lastControl)
        if (control != null) lastControl = control else cropArchive?.save(pixels, w - x0, y1)
        return control
    }

    private suspend fun runReconnectCheck() {
        fun report(result: ReconnectRunResult) {
            Log.d(TAG, "Reconnect check: $result")
            screenCaptureSource.reportReconnect(ReconnectStatus(result, System.currentTimeMillis()))
            notifier.onResult(
                result,
                getSystemService(PowerManager::class.java).isInteractive,
                foregroundPackage == AppConstants.GameConstants.PACKAGE,
            )
        }
        val result =
            runReconnectTap(
                // Debug builds ignore the budget: the reliability matrix needs hundreds of unattended cycles.
                allowTap = BuildConfig.DEBUG || !notifier.tapBudgetSpent,
                screenWidth = resources.displayMetrics.widthPixels,
                screenHeight = resources.displayMetrics.heightPixels,
                gate = {
                    reconnectRunGateOpen(
                        getSystemService(PowerManager::class.java).isInteractive,
                        foregroundPackage,
                        TapToWalkOverlay.showing,
                    )
                },
                capture = {
                    val control = screenshotReader.read(::detectControl)
                    Log.d(TAG, "Reconnect read: ${control?.state ?: "NONE"}")
                    control
                },
                tap = { x, y, durationMs ->
                    Log.d(TAG, "Reconnect tap: $x,$y,$durationMs")
                    dispatchTap(x, y, durationMs).also { Log.d(TAG, "Reconnect tap result: $it") }
                },
                // A timed-out check still spent a connect attempt. After unbind nothing may post a notice.
                onCutAfterTap = { if (serviceScope.isActive) report(ReconnectRunResult.FAILED) },
            )
        report(result)
    }

    private suspend fun dispatchTap(
        x: Int,
        y: Int,
        durationMs: Long,
    ): Boolean =
        suspendCancellableCoroutine { cont ->
            val path = Path().apply { moveTo(x.toFloat(), y.toFloat()) }
            val gesture =
                GestureDescription
                    .Builder()
                    .addStroke(GestureDescription.StrokeDescription(path, 0, durationMs))
                    .build()
            val dispatched =
                dispatchGesture(
                    gesture,
                    object : GestureResultCallback() {
                        override fun onCompleted(gestureDescription: GestureDescription?) {
                            cont.resume(true)
                        }

                        override fun onCancelled(gestureDescription: GestureDescription?) {
                            cont.resume(false)
                        }
                    },
                    null,
                )
            if (!dispatched) cont.resume(false)
        }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        screenCaptureSource.unbind()
        notifier.cancelAll()
        serviceScope.cancel()
        Log.d(TAG, "Service unbound")
        return false
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val imePackages =
                getSystemService(android.view.inputmethod.InputMethodManager::class.java)
                    .enabledInputMethodList
                    .map { it.packageName }
                    .toSet()
            val next =
                foregroundAfterWindowEvent(
                    foregroundPackage,
                    event.packageName?.toString(),
                    event.className?.toString(),
                    packageName,
                    imePackages,
                )
            // A gate stuck closed otherwise leaves no trace of the window that closed it.
            // The change types tell an opened shade from a heads-up notification. Never log the event's text: it can hold a message.
            if (next != foregroundPackage) {
                val kind = "${event.className}, change ${event.contentChangeTypes}, texts ${event.text.size}, full ${event.isFullScreen}"
                Log.d(TAG, "Gate foreground: $foregroundPackage -> $next ($kind)")
            }
            foregroundPackage = next
        }
    }

    override fun onInterrupt() = Unit

    override val gameInFront: Boolean
        get() = reconnectGateOpen(getSystemService(PowerManager::class.java).isInteractive, foregroundPackage)

    override suspend fun captureCrops(): GroundFlowFit.Crops? = screenshotReader.read { GroundFlowFit.crops(BitmapGrayFrame(it)) }
}
