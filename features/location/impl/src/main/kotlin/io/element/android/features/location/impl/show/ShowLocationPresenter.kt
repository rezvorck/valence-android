/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2023-2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.location.impl.show

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import io.element.android.features.location.api.Location
import io.element.android.features.location.api.LocationService
import io.element.android.features.location.api.ShowLocationMode
import io.element.android.features.location.api.live.ActiveLiveLocationShareManager
import io.element.android.features.location.impl.R
import io.element.android.features.location.impl.common.actions.LocationActions
import io.element.android.libraries.architecture.Presenter
import io.element.android.libraries.core.coroutine.mapState
import io.element.android.libraries.dateformatter.api.DateFormatter
import io.element.android.libraries.dateformatter.api.DateFormatterMode
import io.element.android.libraries.designsystem.components.avatar.AvatarData
import io.element.android.libraries.designsystem.components.avatar.AvatarSize
import io.element.android.libraries.matrix.api.core.UserId
import io.element.android.libraries.matrix.api.room.JoinedRoom
import io.element.android.libraries.matrix.api.room.getBestName
import io.element.android.libraries.matrix.api.room.joinedRoomMembers
import io.element.android.services.toolbox.api.strings.StringProvider
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

@AssistedInject
class ShowLocationPresenter(
    @Assisted private val mode: ShowLocationMode,
    private val locationActions: LocationActions,
    private val dateFormatter: DateFormatter,
    private val stringProvider: StringProvider,
    private val joinedRoom: JoinedRoom,
    private val liveLocationShareManager: ActiveLiveLocationShareManager,
    private val locationService: LocationService,
) : Presenter<ShowLocationState> {
    @AssistedFactory
    fun interface Factory {
        fun create(mode: ShowLocationMode): ShowLocationPresenter
    }

    @Composable
    override fun present(): ShowLocationState {
        val coroutineScope = rememberCoroutineScope()
        val mapTilerConfig by locationService.mapTilerConfig.collectAsState()
        // The share the user tapped in the sheet, if any: it is shown on the map instead of the default one.
        var focusedUserId by remember { mutableStateOf<UserId?>(null) }

        fun handleEvent(event: ShowLocationEvent) {
            when (event) {
                is ShowLocationEvent.Share -> locationActions.share(event.location, null)
                is ShowLocationEvent.Focus -> focusedUserId = event.item.userId
                ShowLocationEvent.StopLocationSharing -> coroutineScope.launch {
                    liveLocationShareManager.stopShare(joinedRoom.roomId)
                }
            }
        }

        val locationShares = when (mode) {
            is ShowLocationMode.Static -> {
                remember {
                    val relativeTime = dateFormatter.format(timestamp = mode.timestamp, mode = DateFormatterMode.Full, useRelative = true)
                    val formattedTimestamp = stringProvider.getString(
                        R.string.screen_static_location_sheet_timestamp_description,
                        relativeTime
                    )
                    persistentListOf(
                        LocationShareItem(
                            userId = mode.senderId,
                            displayName = mode.senderName,
                            avatarData = AvatarData(
                                id = mode.senderId.value,
                                name = mode.senderName,
                                url = mode.senderAvatarUrl,
                                size = AvatarSize.UserListItem,
                            ),
                            formattedTimestamp = formattedTimestamp,
                            location = mode.location,
                            isLive = false,
                            assetType = mode.assetType,
                            isOwnUser = mode.senderId == joinedRoom.sessionId
                        )
                    )
                }
            }
            is ShowLocationMode.Live -> {
                produceState(persistentListOf()) {
                    val comparator = LiveLocationShareComparator(currentUser = joinedRoom.sessionId)
                    val liveLocationSharesFlow = joinedRoom.subscribeToLiveLocationShares()
                    val membersStateFlow = joinedRoom.membersStateFlow.mapState { it.joinedRoomMembers() }
                    combine(liveLocationSharesFlow, membersStateFlow) { liveShares, members ->
                        liveShares.sortedWith(comparator).mapNotNull { share ->
                            val lastLocation = share.lastLocation ?: return@mapNotNull null
                            val location = Location.fromGeoUri(lastLocation.geoUri) ?: return@mapNotNull null
                            val member = members.find { it.userId == share.userId }
                            val displayName = member?.getBestName() ?: share.userId.value
                            val avatarUrl = member?.avatarUrl
                            val relativeTime = dateFormatter.format(timestamp = lastLocation.timestamp, mode = DateFormatterMode.Full, useRelative = true)
                            val formattedTimestamp = stringProvider.getString(
                                R.string.screen_static_location_sheet_timestamp_description,
                                relativeTime
                            )
                            LocationShareItem(
                                userId = share.userId,
                                displayName = displayName,
                                avatarData = AvatarData(
                                    id = share.userId.value,
                                    name = displayName,
                                    url = avatarUrl,
                                    size = AvatarSize.UserListItem,
                                ),
                                formattedTimestamp = formattedTimestamp,
                                location = location,
                                isLive = true,
                                assetType = lastLocation.assetType,
                                isOwnUser = share.userId == joinedRoom.sessionId
                            )
                        }.toImmutableList()
                    }.collect { value = it }
                }.value
            }
        }

        val updatedLocationShares by rememberUpdatedState(locationShares)
        val updatedFocusedUserId by rememberUpdatedState(focusedUserId)
        val focusedLocation by remember {
            derivedStateOf {
                // The share the user tapped, else the one of the sender the screen was opened for, else the first one.
                val defaultUserId = (mode as? ShowLocationMode.Live)?.senderId
                val userId = updatedFocusedUserId ?: defaultUserId
                updatedLocationShares.firstOrNull { it.userId == userId } ?: updatedLocationShares.firstOrNull()
            }
        }

        return ShowLocationState(
            mapTilerConfig = mapTilerConfig,
            isLive = mode is ShowLocationMode.Live,
            locationShares = locationShares,
            focusedLocation = focusedLocation,
            eventSink = ::handleEvent,
        )
    }
}
