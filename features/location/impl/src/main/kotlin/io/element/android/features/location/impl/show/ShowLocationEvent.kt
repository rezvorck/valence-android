/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2023-2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.location.impl.show

import io.element.android.features.location.api.Location

sealed interface ShowLocationEvent {
    /** Opens the location in a map application. */
    data class Share(val location: Location) : ShowLocationEvent

    /** Shows the given share on the map, in a live location screen with several sharers. */
    data class Focus(val item: LocationShareItem) : ShowLocationEvent

    data object StopLocationSharing : ShowLocationEvent
}
