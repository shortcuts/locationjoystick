package com.locationjoystick.feature.map.impl

import com.locationjoystick.core.map.maplibre.SavedPlaceHit
import com.locationjoystick.core.model.FavoriteLocation
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.RoamingKind
import com.locationjoystick.core.model.RouteStartConfig

sealed interface MapAction {
    data class TapToTeleport(
        val position: LatLng,
        /** Name of a searched or saved place, shown in the sheet. */
        val placeName: String? = null,
    ) : MapAction

    data class LongPressTapToWalk(
        val position: LatLng,
    ) : MapAction

    data class RecenterCamera(
        val fallbackPosition: LatLng? = null,
    ) : MapAction

    data object UserStartedPanning : MapAction

    data object OpenFavoritesPicker : MapAction

    data object CloseFavoritesPicker : MapAction

    data class SelectFavorite(
        val favorite: FavoriteLocation,
    ) : MapAction

    data object DeselectFavorite : MapAction

    data class ToggleHomeFavorite(
        val favorite: FavoriteLocation,
    ) : MapAction

    data object CameraTargetConsumed : MapAction

    data class SetLocationTo(
        val position: LatLng,
    ) : MapAction

    data class WalkStraightTo(
        val position: LatLng,
    ) : MapAction

    data class ConfirmTeleport(
        val position: LatLng,
    ) : MapAction

    data object ClearPendingTap : MapAction

    /** Starts spoofing at a place picked while it was off. */
    data class StartHere(
        val position: LatLng,
    ) : MapAction

    data class SaveCurrentLocation(
        val name: String,
    ) : MapAction

    data object PauseWalk : MapAction

    data object ResumeWalk : MapAction

    data object StopWalk : MapAction

    data class StopRouteAndTeleport(
        val position: LatLng,
    ) : MapAction

    data class StopRouteAndWalkTo(
        val position: LatLng,
    ) : MapAction

    data class FinishRouteAndWalkTo(
        val position: LatLng,
    ) : MapAction

    data object OpenRoamingSheet : MapAction

    data object DismissRoamingSheet : MapAction

    data class UpdateRoamingRadius(
        val meters: Double,
    ) : MapAction

    data class UpdateRoamingDistance(
        val meters: Double,
    ) : MapAction

    data class SelectRoamingSpeedProfile(
        val id: String,
    ) : MapAction

    data class SelectPlantingSpeedProfile(
        val id: String,
    ) : MapAction

    data class ToggleRoamingFollowRoads(
        val enabled: Boolean,
    ) : MapAction

    data class ToggleRoamingReturnToStart(
        val enabled: Boolean,
    ) : MapAction

    data class UpdateRoamingKind(
        val kind: RoamingKind,
    ) : MapAction

    data class UpdatePlantingStartRadius(
        val meters: Double,
    ) : MapAction

    data class UpdatePlantingEndRadius(
        val meters: Double,
    ) : MapAction

    data class TogglePlantingInfiniteLoops(
        val enabled: Boolean,
    ) : MapAction

    data class TogglePlantingExpandOnly(
        val enabled: Boolean,
    ) : MapAction

    data class UpdatePlantingLoopCount(
        val count: Int,
    ) : MapAction

    data class UpdatePlantingSpacing(
        val meters: Int,
    ) : MapAction

    data object StartRoaming : MapAction

    data object StopRoaming : MapAction

    data object PauseRoaming : MapAction

    data object ResumeRoaming : MapAction

    data object GenerateRoamingPreview : MapAction

    data object MinimizeRoamingSheet : MapAction

    data object ExpandRoamingSheet : MapAction

    data object ClearMap : MapAction

    data class AddEphemeralWaypoint(
        val position: LatLng,
        val followRoads: Boolean = false,
    ) : MapAction

    data class WalkViaRoadsTo(
        val position: LatLng,
    ) : MapAction

    data object OpenRoutesSheet : MapAction

    data object CloseRoutesSheet : MapAction

    data class SelectRoute(
        val routeId: String,
    ) : MapAction

    data object DeselectRoute : MapAction

    data class SavedPlaceTapped(
        val hit: SavedPlaceHit,
    ) : MapAction

    data class StartRouteReplay(
        val routeId: String,
        val config: RouteStartConfig = RouteStartConfig(),
    ) : MapAction

    data object PauseRouteReplay : MapAction

    data object ResumeRouteReplay : MapAction

    data object StopRouteReplay : MapAction

    data object ToggleRouteControls : MapAction

    data object JumpToNextWaypoint : MapAction

    data object JumpToPreviousWaypoint : MapAction

    data object ToggleRoamingControls : MapAction

    data object ToggleWalkControls : MapAction

    data object ClearPinnedPoint : MapAction

    data object OpenPasteCoordinates : MapAction

    data object ClosePasteCoordinates : MapAction

    data object ToggleDrawLine : MapAction

    data class DrawLineFinished(
        val points: List<LatLng>,
    ) : MapAction

    data object EditRoamArea : MapAction

    /** The finger lifted from the area editor. Empty when the drag was too short for a line. */
    data class RoamAreaDrawn(
        val points: List<LatLng>,
    ) : MapAction

    data object RedrawRoamArea : MapAction

    data object FinishRoamArea : MapAction

    data object CancelRoamArea : MapAction

    data object ClearRoamArea : MapAction

    data object OpenCaptureCoordinates : MapAction

    data object CloseCaptureCoordinates : MapAction

    data class PinCoordinateTarget(
        val position: LatLng,
    ) : MapAction

    data class SaveFavoriteAt(
        val name: String,
        val position: LatLng,
    ) : MapAction
}
