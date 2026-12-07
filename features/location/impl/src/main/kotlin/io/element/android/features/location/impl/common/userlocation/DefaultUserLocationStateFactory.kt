/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2023-2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.location.impl.common.userlocation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import dev.zacsweers.metro.ContributesBinding
import io.element.android.libraries.di.RoomScope
import kotlinx.coroutines.flow.mapNotNull
import kotlin.time.Duration.Companion.seconds

@ContributesBinding(RoomScope::class)
class DefaultUserLocationStateFactory : UserLocationState.Factory {
    @Composable
    override fun create(hasLocationPermission: Boolean): UserLocationState {
        val locationProvider = if (hasLocationPermission) {
            rememberLocationProvider()
        } else {
            rememberNotGrantedLocationProvider()
        }
        val locationFlow = remember(locationProvider) {
            locationProvider
                .updates(
                    LocationRequest(
                        minimumInterval = 5.seconds,
                        minimumDistanceMeters = 5.0,
                        highAccuracy = true,
                    )
                )
                .mapNotNull { event ->
                    (event as? LocationEvent.Update)?.location
                }
        }
        val location by locationFlow.collectAsState(null)
        return UserLocationState(location)
    }
}
