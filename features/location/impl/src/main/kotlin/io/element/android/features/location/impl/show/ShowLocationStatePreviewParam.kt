/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2023-2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.location.impl.show

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import io.element.android.features.enterprise.api.remoteconfig.MapTilerConfig
import io.element.android.features.location.api.Location
import io.element.android.libraries.designsystem.components.avatar.AvatarData
import io.element.android.libraries.designsystem.components.avatar.AvatarSize
import io.element.android.libraries.designsystem.preview.USER_NAME_ALICE
import io.element.android.libraries.matrix.api.core.UserId
import io.element.android.libraries.matrix.api.room.location.AssetType
import kotlinx.collections.immutable.toImmutableList

class ShowLocationStatePreviewParam : PreviewParameterProvider<ShowLocationState> {
    override val values: Sequence<ShowLocationState>
        get() = sequenceOf(
            aShowLocationState(),
            aShowLocationState(isLive = true),
            aShowLocationState(isLive = true, locationShares = emptyList()),
            aShowLocationState(mapTilerConfig = null),
        )
}

internal fun aPreviewMapTilerConfig() = MapTilerConfig(
    apiKey = "preview_api_key",
    lightStyleId = null,
    darkStyleId = null,
    baseUrl = null,
)

fun aShowLocationState(
    mapTilerConfig: MapTilerConfig? = aPreviewMapTilerConfig(),
    isLive: Boolean = false,
    locationShares: List<LocationShareItem> = listOf(aLocationShareItem(isLive = isLive)),
    focusedLocation: LocationShareItem? = locationShares.firstOrNull(),
    eventSink: (ShowLocationEvent) -> Unit = {},
): ShowLocationState {
    return ShowLocationState(
        mapTilerConfig = mapTilerConfig,
        isLive = isLive,
        locationShares = locationShares.toImmutableList(),
        focusedLocation = focusedLocation,
        eventSink = eventSink,
    )
}

fun aLocationShareItem(
    userId: UserId = UserId("@alice:matrix.org"),
    displayName: String = USER_NAME_ALICE,
    avatarData: AvatarData = AvatarData(
        id = userId.value,
        name = displayName,
        url = null,
        size = AvatarSize.UserListItem,
    ),
    isLive: Boolean = false,
    assetType: AssetType? = null,
    formattedTimestamp: String = "Shared 1 min ago",
    location: Location = Location(1.23, 2.34, 4f),
    isOwnUser: Boolean = false,
) = LocationShareItem(
    userId = userId,
    displayName = displayName,
    avatarData = avatarData,
    formattedTimestamp = formattedTimestamp,
    location = location,
    isLive = isLive,
    assetType = assetType,
    isOwnUser = isOwnUser,
)
