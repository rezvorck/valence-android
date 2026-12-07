/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2023-2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.location.impl.live.service

import android.annotation.SuppressLint
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
import android.os.IBinder
import androidx.core.app.ServiceCompat
import dev.zacsweers.metro.Inject
import io.element.android.features.location.impl.common.userlocation.LocationEvent
import io.element.android.features.location.impl.common.userlocation.LocationRequest
import io.element.android.features.location.impl.common.userlocation.createLocationProvider
import io.element.android.features.location.impl.di.LocationBindings
import io.element.android.features.location.impl.live.notification.LiveLocationSharingNotificationCreator
import io.element.android.libraries.architecture.bindings
import io.element.android.libraries.core.coroutine.CoroutineDispatchers
import io.element.android.libraries.core.coroutine.childScope
import io.element.android.libraries.core.extensions.runCatchingExceptions
import io.element.android.libraries.di.annotations.AppCoroutineScope
import io.element.android.libraries.preferences.api.store.AppPreferencesStore
import io.element.android.libraries.push.api.notifications.ForegroundServiceType
import io.element.android.libraries.push.api.notifications.NotificationIdProvider
import io.element.android.services.appnavstate.api.AppForegroundStateService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import timber.log.Timber
import kotlin.time.Duration.Companion.seconds

private const val UPDATE_INTERVAL_IN_SECOND = 10

class LiveLocationSharingService : Service() {
    @Inject lateinit var coordinator: LiveLocationSharingCoordinator
    @Inject lateinit var notificationCreator: LiveLocationSharingNotificationCreator
    @Inject lateinit var appPreferencesStore: AppPreferencesStore
    @Inject lateinit var appForegroundStateService: AppForegroundStateService
    @Inject lateinit var coroutineDispatchers: CoroutineDispatchers

    @AppCoroutineScope
    @Inject lateinit var appCoroutineScope: CoroutineScope
    private lateinit var coroutineScope: CoroutineScope

    override fun onBind(p0: Intent?): IBinder? = null

    @SuppressLint("InlinedApi")
    override fun onCreate() {
        super.onCreate()
        Timber.d("LiveLocationSharingService onCreate")
        bindings<LocationBindings>().inject(this)
        runCatchingExceptions {
            appForegroundStateService.updateIsSharingLiveLocation(true)
            coroutineScope = appCoroutineScope.childScope(coroutineDispatchers.computation, "LiveLocationSharingService")
            val notificationId = NotificationIdProvider.getForegroundServiceNotificationId(ForegroundServiceType.LIVE_LOCATION)
            Timber.d("LiveLocationSharingService starting foreground service with notificationId=$notificationId")
            ServiceCompat.startForeground(
                // service =
                this,
                // id =
                notificationId,
                // notification =
                notificationCreator.createNotification(),
                // foregroundServiceType =
                FOREGROUND_SERVICE_TYPE_LOCATION,
            )
            startLocationUpdatesListener()
        }.onFailure {
            Timber.e(it, "Failed to start live location sharing service")
            appCoroutineScope.launch { coordinator.dispatchUnrecoverableError() }
            stopSelf()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun startLocationUpdatesListener() {
        Timber.d("LiveLocationSharingService listening to location updates")
        val locationProvider = createLocationProvider(context = applicationContext)
        appPreferencesStore.getLiveLocationMinimumDistanceInMetersUpdateFlow()
            .flatMapLatest { minDistanceMeters ->
                locationProvider.updates(
                    LocationRequest(
                        minimumInterval = UPDATE_INTERVAL_IN_SECOND.seconds,
                        minimumDistanceMeters = minDistanceMeters.toDouble(),
                        highAccuracy = true,
                    )
                )
            }
            .onEach { locationEvent ->
                when (locationEvent) {
                    is LocationEvent.Update -> coordinator.dispatch(locationEvent.location)
                    is LocationEvent.Unavailable -> {
                        when (locationEvent.reason) {
                            LocationEvent.Reason.ServicesDisabled,
                            LocationEvent.Reason.TemporarilyUnavailable -> Unit
                            LocationEvent.Reason.Unsupported,
                            LocationEvent.Reason.PermissionDenied,
                            LocationEvent.Reason.Unknown -> coordinator.dispatchUnrecoverableError()
                        }
                    }
                }
            }
            .launchIn(coroutineScope)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Timber.d("LiveLocationSharingService onStartCommand startId=$startId")
        return START_STICKY
    }

    override fun onDestroy() {
        Timber.d("LiveLocationSharingService onDestroy")
        if (::coroutineScope.isInitialized) {
            coroutineScope.cancel()
        }
        appForegroundStateService.updateIsSharingLiveLocation(false)
        super.onDestroy()
    }
}
