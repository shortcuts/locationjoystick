package com.locationjoystick.core.model

enum class RoamEndReason { COMPLETED, STOPPED, REPLACED, ERROR }

data class RoamEnd(
    val reason: RoamEndReason,
    val atMillis: Long,
)

/** [plannedMeters] is null while the route is still being planned and for planting. */
data class RoamProgress(
    val plannedMeters: Double?,
    val startOdometerM: Double,
    val area: RoamArea? = null,
)

/** [progress] is non-null while a roam session runs; [lastEnd] survives until the next end. */
data class RoamStatus(
    val progress: RoamProgress? = null,
    val lastEnd: RoamEnd? = null,
)
