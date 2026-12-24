package com.locationjoystick.core.model

enum class RouteEndReason { COMPLETED, STOPPED, REPLACED, ERROR }

/** [routeId] is null for a replay with no saved route, such as a walk through several points. */
data class RouteSession(
    val routeId: String?,
    val isLooping: Boolean,
)

data class RouteEnd(
    val routeId: String?,
    val reason: RouteEndReason,
    val atMillis: Long,
)

/** [session] is non-null while a replay runs or is paused; [lastEnd] survives until the next end. */
data class RouteStatus(
    val session: RouteSession? = null,
    val lastEnd: RouteEnd? = null,
)
