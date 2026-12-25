package com.locationjoystick.core.model

/** Lifecycle of the roam-area editor on the main map: one value, never several flags. */
sealed interface RoamAreaEditState {
    data object Off : RoamAreaEditState

    /** Waiting for a drawing. [rejected] is true when the last one could not hold a roam, so the user is told. */
    data class Drawing(
        val rejected: Boolean = false,
    ) : RoamAreaEditState

    /** Shows a finished shape that waits for Done, Redraw or Cancel. */
    data class Review(
        val area: RoamArea,
    ) : RoamAreaEditState
}

sealed interface RoamAreaEditEvent {
    /** Opens the editor on [existing], or on a blank map when it is null. */
    data class Begin(
        val existing: RoamArea?,
    ) : RoamAreaEditEvent

    /** The finger lifted. An invalid [area] is refused and the editor waits for another drawing. */
    data class Drawn(
        val area: RoamArea,
    ) : RoamAreaEditEvent

    /** Throws the shape away and waits for a new drawing. */
    data object Redraw : RoamAreaEditEvent

    data object Finish : RoamAreaEditEvent

    data object Cancel : RoamAreaEditEvent
}

/** Returns the next state, or null when the event is illegal in the current state. */
fun RoamAreaEditState.next(event: RoamAreaEditEvent): RoamAreaEditState? =
    when (event) {
        is RoamAreaEditEvent.Begin ->
            if (this is RoamAreaEditState.Off) {
                event.existing?.let { RoamAreaEditState.Review(it) } ?: RoamAreaEditState.Drawing()
            } else {
                null
            }
        is RoamAreaEditEvent.Drawn ->
            when {
                this !is RoamAreaEditState.Drawing -> null
                event.area.isValid() -> RoamAreaEditState.Review(event.area)
                else -> RoamAreaEditState.Drawing(rejected = true)
            }
        RoamAreaEditEvent.Redraw -> if (this is RoamAreaEditState.Review) RoamAreaEditState.Drawing() else null
        RoamAreaEditEvent.Finish -> if (this is RoamAreaEditState.Review) RoamAreaEditState.Off else null
        RoamAreaEditEvent.Cancel -> if (this is RoamAreaEditState.Off) null else RoamAreaEditState.Off
    }

/** The finished shape on screen, or null while drawing or off. */
val RoamAreaEditState.reviewedArea: RoamArea? get() = (this as? RoamAreaEditState.Review)?.area

val RoamAreaEditState.isActive: Boolean get() = this !is RoamAreaEditState.Off
