package com.locationjoystick.app.review

/** Finished route replays and roams count; walks do not, because tap to walk makes many short ones. */
data class ReviewPromptState(
    val completions: Int = 0,
    val firstCompletionDay: Long? = null,
    val asked: Boolean = false,
)

private const val MIN_COMPLETIONS = 3

// A later day than the first success: one long first session is not yet a returning user.
fun ReviewPromptState.shouldAsk(today: Long): Boolean =
    !asked && completions >= MIN_COMPLETIONS && firstCompletionDay != null && today > firstCompletionDay

fun ReviewPromptState.afterCompletion(today: Long): ReviewPromptState =
    copy(completions = completions + 1, firstCompletionDay = firstCompletionDay ?: today)
