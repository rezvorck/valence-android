/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2023-2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.location.impl.common.userlocation

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Handler
import android.os.HandlerThread
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.location.LocationListenerCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.location.LocationRequestCompat
import androidx.core.os.ExecutorCompat
import io.element.android.features.location.api.Location
import io.element.android.libraries.core.data.tryOrNull
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlin.time.Duration

/** What the caller needs from the location updates. */
data class LocationRequest(
    /** Minimum interval between two updates. */
    val minimumInterval: Duration,
    /** Minimum distance between two updates, in meters. */
    val minimumDistanceMeters: Double,
    /**
     * High accuracy is required for live location sharing: with a balanced quality, some providers (e.g. microG) never
     * enable the GPS, so no update is received when no network location is available.
     */
    val highAccuracy: Boolean,
)

sealed interface LocationEvent {
    data class Update(val location: Location) : LocationEvent

    data class Unavailable(val reason: Reason) : LocationEvent

    enum class Reason {
        ServicesDisabled,
        TemporarilyUnavailable,
        PermissionDenied,
        Unsupported,
        Unknown,
    }
}

interface LocationProvider {
    fun updates(request: LocationRequest): Flow<LocationEvent>
}

/** Creates the location provider: Android's own, without any fused backend. */
fun createLocationProvider(context: Context): LocationProvider = PlatformLocationProvider(context)

@Composable
fun rememberLocationProvider(context: Context = LocalContext.current): LocationProvider {
    return remember(context) { createLocationProvider(context) }
}

/** A provider for a caller without the location permission, which reports the permission as denied. */
class NotGrantedLocationProvider : LocationProvider {
    override fun updates(request: LocationRequest): Flow<LocationEvent> {
        return flowOf(LocationEvent.Unavailable(LocationEvent.Reason.PermissionDenied))
    }
}

@Composable
fun rememberNotGrantedLocationProvider(): NotGrantedLocationProvider {
    return remember { NotGrantedLocationProvider() }
}

private class PlatformLocationProvider(
    private val context: Context,
) : LocationProvider {
    @SuppressLint("MissingPermission")
    override fun updates(request: LocationRequest): Flow<LocationEvent> = callbackFlow {
        if (!context.hasLocationPermission()) {
            trySend(LocationEvent.Unavailable(LocationEvent.Reason.PermissionDenied))
            close()
            return@callbackFlow
        }
        val locationManager = context.getSystemService(LocationManager::class.java)
        val listener = object : LocationListenerCompat {
            override fun onLocationChanged(location: android.location.Location) {
                trySend(LocationEvent.Update(location.toApiLocation()))
            }

            override fun onProviderDisabled(provider: String) {
                trySend(LocationEvent.Unavailable(LocationEvent.Reason.ServicesDisabled))
            }
        }

        var registered = false

        fun refreshRegistration() {
            if (registered) {
                LocationManagerCompat.removeUpdates(locationManager, listener)
                registered = false
            }
            if (!LocationManagerCompat.isLocationEnabled(locationManager)) {
                trySend(LocationEvent.Unavailable(LocationEvent.Reason.ServicesDisabled))
                return
            }
            val provider = PROVIDERS_BY_PRIORITY.firstOrNull { LocationManagerCompat.hasProvider(locationManager, it) }
            if (provider == null) {
                trySend(LocationEvent.Unavailable(LocationEvent.Reason.Unsupported))
                return
            }
            locationManager.getLastKnownLocation(provider)?.let { location ->
                trySend(LocationEvent.Update(location.toApiLocation()))
            }
            val locationRequestCompat = LocationRequestCompat.Builder(request.minimumInterval.inWholeMilliseconds)
                .setQuality(
                    if (request.highAccuracy) {
                        LocationRequestCompat.QUALITY_HIGH_ACCURACY
                    } else {
                        LocationRequestCompat.QUALITY_BALANCED_POWER_ACCURACY
                    }
                )
                .setMinUpdateDistanceMeters(request.minimumDistanceMeters.toFloat())
                .build()
            LocationManagerCompat.requestLocationUpdates(
                locationManager,
                provider,
                locationRequestCompat,
                ExecutorCompat.create(Handler(handlerThread.looper)),
                listener,
            )
            registered = true
        }

        // Re-select and re-register when the user toggles location settings, so updates resume
        // automatically once a usable provider comes back.
        val settingsReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                try {
                    refreshRegistration()
                } catch (error: SecurityException) {
                    trySend(LocationEvent.Unavailable(LocationEvent.Reason.PermissionDenied))
                    close()
                } catch (error: IllegalArgumentException) {
                    trySend(LocationEvent.Unavailable(LocationEvent.Reason.Unknown))
                    close()
                }
            }
        }

        try {
            ContextCompat.registerReceiver(
                context,
                settingsReceiver,
                IntentFilter().apply {
                    addAction(LocationManager.MODE_CHANGED_ACTION)
                    addAction(LocationManager.PROVIDERS_CHANGED_ACTION)
                },
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            refreshRegistration()
        } catch (error: SecurityException) {
            trySend(LocationEvent.Unavailable(LocationEvent.Reason.PermissionDenied))
            close()
        } catch (error: IllegalArgumentException) {
            trySend(LocationEvent.Unavailable(LocationEvent.Reason.Unknown))
            close()
        }
        awaitClose {
            tryOrNull { context.unregisterReceiver(settingsReceiver) }
            LocationManagerCompat.removeUpdates(locationManager, listener)
        }
    }

    private companion object {
        private val PROVIDERS_BY_PRIORITY = listOf(
            LocationManager.FUSED_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
        )
        private val handlerThread by lazy {
            HandlerThread("PlatformLocationProvider").apply { start() }
        }
    }
}

private fun Context.hasLocationPermission(): Boolean =
    checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED ||
        checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

private fun android.location.Location.toApiLocation(): Location = Location(
    lat = latitude,
    lon = longitude,
    accuracy = if (hasAccuracy()) accuracy else null,
)
