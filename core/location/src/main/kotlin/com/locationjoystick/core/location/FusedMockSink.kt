package com.locationjoystick.core.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import com.google.android.gms.location.LocationServices

/**
 * Feeds Google Play services' fused provider in mock mode. Our test providers cannot reach it, and
 * with Google Location Accuracy on it mixes in the real Wi-Fi position. See
 * docs/features/mock-location.md.
 */
internal interface FusedMockSink {
    fun setMockMode(
        enabled: Boolean,
        onFailure: (Exception) -> Unit,
    )

    fun push(
        location: Location,
        onFailure: (Exception) -> Unit,
    )
}

/** Without Play services both calls fail through [onFailure], so no availability check is needed. */
internal class PlayServicesFusedMock(
    context: Context,
) : FusedMockSink {
    private val client = LocationServices.getFusedLocationProviderClient(context)

    // MockLocationServiceStarter checks location permission before the service can spoof.
    @SuppressLint("MissingPermission")
    override fun setMockMode(
        enabled: Boolean,
        onFailure: (Exception) -> Unit,
    ) {
        try {
            client.setMockMode(enabled).addOnFailureListener(onFailure)
        } catch (e: SecurityException) {
            onFailure(e)
        }
    }

    @SuppressLint("MissingPermission")
    override fun push(
        location: Location,
        onFailure: (Exception) -> Unit,
    ) {
        try {
            client.setMockLocation(location).addOnFailureListener(onFailure)
        } catch (e: SecurityException) {
            onFailure(e)
        }
    }
}
