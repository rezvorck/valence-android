/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2023-2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.location.api

import io.element.android.features.enterprise.api.remoteconfig.MapTilerConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Location sharing does not need a map provider: locations are shown on static map images when one is configured, and
 * opened in an external map application otherwise.
 */
interface LocationService {
    /**
     * The [MapTilerConfig] to use to render the static map images, or null if no map provider is configured.
     * The configuration provided by the homeserver takes precedence over the one defined at build time.
     */
    val mapTilerConfig: StateFlow<MapTilerConfig?>

    /** Location sharing and rendering are always available. */
    fun isServiceAvailable(): StateFlow<Boolean> = MutableStateFlow(true)
}
