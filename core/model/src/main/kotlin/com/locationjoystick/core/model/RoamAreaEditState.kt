package com.locationjoystick.core.model

/** Lifecycle of the roam-area editor on the main map: one value, never several flags. */
sealed interface RoamAreaEditState {
    data object Off : RoamAreaEditState

    /** Waiting for the first drag, which draws the box. */
    data object Drawing : RoamAreaEditState

    data class Editing(
        val area: RoamArea,
    ) : RoamAreaEditState
}

sealed interface RoamAreaEditEvent {
    /** Opens the editor on [existing], or on a blank map when it is null. */
    data class Begin(
        val existing: RoamArea?,
    ) : RoamAreaEditEvent

    data class Drawn(
        val area: RoamArea,
    ) : RoamAreaEditEvent

    data class Changed(
        val area: RoamArea,
    ) : RoamAreaEditEvent

    /** Throws the box away and waits for a new drag. */
    data object Redraw : RoamAreaEditEvent

    data object Finish : RoamAreaEditEvent

    data object Cancel : RoamAreaEditEvent
}

/** Returns the next state, or null when the event is illegal in the current state. */
fun RoamAreaEditState.next(event: RoamAreaEditEvent): RoamAreaEditState? =
    when (event) {
        is RoamAreaEditEvent.Begin ->
            if (this is RoamAreaEditState.Off) {
                event.existing?.let { RoamAreaEditState.Editing(it) } ?: RoamAreaEditState.Drawing
            } else {
                null
            }
        is RoamAreaEditEvent.Drawn -> if (this is RoamAreaEditState.Drawing) RoamAreaEditState.Editing(event.area) else null
        is RoamAreaEditEvent.Changed -> if (this is RoamAreaEditState.Editing) RoamAreaEditState.Editing(event.area) else null
        RoamAreaEditEvent.Redraw -> if (this is RoamAreaEditState.Editing) RoamAreaEditState.Drawing else null
        RoamAreaEditEvent.Finish -> if (this is RoamAreaEditState.Editing) RoamAreaEditState.Off else null
        RoamAreaEditEvent.Cancel -> if (this is RoamAreaEditState.Off) null else RoamAreaEditState.Off
    }

/** The box being edited, or null while drawing or off. */
val RoamAreaEditState.editingArea: RoamArea? get() = (this as? RoamAreaEditState.Editing)?.area

val RoamAreaEditState.isActive: Boolean get() = this !is RoamAreaEditState.Off
