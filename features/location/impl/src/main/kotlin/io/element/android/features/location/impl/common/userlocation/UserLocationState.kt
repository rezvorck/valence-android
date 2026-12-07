/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2023-2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.location.impl.common.userlocation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import io.element.android.features.location.api.Location

/** The current location of the device, or null while it is unknown. */
@Immutable
data class UserLocationState(val location: Location?) {
    fun interface Factory {
        @Composable
        fun create(hasLocationPermission: Boolean): UserLocationState
    }
}
