package com.locationjoystick.app.review

import org.junit.Assert.assertEquals
import org.junit.Test

class ReviewPromptStateTest {
    @Test
    fun `asks only after three completions on a later day and never twice`() {
        val cases =
            listOf(
                Triple(ReviewPromptState(completions = 2, firstCompletionDay = 100), 101L, false),
                Triple(ReviewPromptState(completions = 3, firstCompletionDay = 100), 100L, false),
                Triple(ReviewPromptState(completions = 3, firstCompletionDay = 100), 101L, true),
                Triple(ReviewPromptState(completions = 9, firstCompletionDay = 100, asked = true), 200L, false),
                Triple(ReviewPromptState(), 200L, false),
            )
        cases.forEach { (state, today, expected) ->
            assertEquals("$state on day $today", expected, state.shouldAsk(today))
        }
    }

    @Test
    fun `a completion keeps the first completion day`() {
        val state = ReviewPromptState().afterCompletion(100).afterCompletion(105)
        assertEquals(ReviewPromptState(completions = 2, firstCompletionDay = 100), state)
    }
}
