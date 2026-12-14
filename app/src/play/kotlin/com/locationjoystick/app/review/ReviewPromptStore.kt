package com.locationjoystick.app.review

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.reviewPromptDataStore by preferencesDataStore(name = "review_prompt")
private val COMPLETIONS = intPreferencesKey("completions")
private val FIRST_COMPLETION_DAY = longPreferencesKey("first_completion_day")
private val ASKED = booleanPreferencesKey("asked")

/** Its own file, not the app settings store, so GitHub builds and exports never see it. */
@Singleton
class ReviewPromptStore
    @Inject
    constructor(
        @ApplicationContext context: Context,
    ) {
        private val dataStore = context.reviewPromptDataStore

        val state: Flow<ReviewPromptState> =
            dataStore.data
                .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
                .map { p -> ReviewPromptState(p[COMPLETIONS] ?: 0, p[FIRST_COMPLETION_DAY], p[ASKED] ?: false) }

        suspend fun recordCompletion(today: Long) {
            dataStore.edit { p ->
                val next = ReviewPromptState(p[COMPLETIONS] ?: 0, p[FIRST_COMPLETION_DAY]).afterCompletion(today)
                p[COMPLETIONS] = next.completions
                next.firstCompletionDay?.let { p[FIRST_COMPLETION_DAY] = it }
            }
        }

        suspend fun markAsked() {
            dataStore.edit { it[ASKED] = true }
        }
    }
