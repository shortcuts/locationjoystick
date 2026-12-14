package com.locationjoystick.app.review

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.play.core.review.ReviewManagerFactory
import com.locationjoystick.app.MainActivityExtension
import com.locationjoystick.core.common.di.ApplicationScope
import com.locationjoystick.core.data.LocationRepository
import com.locationjoystick.core.data.SettingsRepository
import com.locationjoystick.core.model.CompletionKind
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "ReviewPrompt"

/** Counts finished sessions and asks for a Play review once, only while the app is in front. */
@Singleton
class ReviewPrompt
    @Inject
    constructor(
        private val store: ReviewPromptStore,
        private val settingsRepository: SettingsRepository,
        locationRepository: LocationRepository,
        @ApplicationScope scope: CoroutineScope,
    ) : MainActivityExtension {
        init {
            // shortcut: counting starts when MainActivity first injects this; a process started only by the service misses completions until then.
            scope.launch {
                locationRepository.completionEvents.collect { kind ->
                    if (kind != CompletionKind.WALK) {
                        store.recordCompletion(today())
                        Log.i(TAG, "Counted $kind completion")
                    }
                }
            }
        }

        override fun attach(activity: ComponentActivity) {
            activity.lifecycleScope.launch {
                activity.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                    combine(store.state, settingsRepository.getOnboardingComplete()) { state, onboarded ->
                        onboarded && state.shouldAsk(today())
                    }.first { it }
                    // Marked before the request: Play gives no result, and a failed request must not retry on every resume.
                    store.markAsked()
                    Log.i(TAG, "Requesting review flow")
                    val manager = ReviewManagerFactory.create(activity)
                    manager.requestReviewFlow().addOnCompleteListener { request ->
                        if (request.isSuccessful) {
                            manager.launchReviewFlow(activity, request.result).addOnCompleteListener {
                                Log.i(TAG, "Review flow finished")
                            }
                        } else {
                            Log.w(TAG, "Review flow unavailable", request.exception)
                        }
                    }
                }
            }
        }

        private fun today() = LocalDate.now().toEpochDay()
    }

@Module
@InstallIn(SingletonComponent::class)
abstract class ReviewPromptModule {
    @Binds
    @IntoSet
    abstract fun extension(impl: ReviewPrompt): MainActivityExtension
}
