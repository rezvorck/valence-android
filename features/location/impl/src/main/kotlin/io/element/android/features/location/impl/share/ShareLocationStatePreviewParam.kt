/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2023-2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.location.impl.share

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import io.element.android.features.enterprise.api.remoteconfig.MapTilerConfig
import io.element.android.features.location.impl.common.ui.LocationConstraintsDialogState
import io.element.android.features.location.impl.common.userlocation.UserLocationState
import io.element.android.features.location.impl.show.aPreviewMapTilerConfig
import io.element.android.libraries.architecture.AsyncAction
import io.element.android.libraries.matrix.api.core.UserId
import io.element.android.libraries.matrix.api.user.MatrixUser
import kotlinx.collections.immutable.persistentListOf
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

private const val APP_NAME = "ApplicationName"

class ShareLocationStatePreviewParam : PreviewParameterProvider<ShareLocationState> {
    override val values: Sequence<ShareLocationState>
        get() = sequenceOf(
            aShareLocationState(
                dialogState = ShareLocationState.Dialog.None,
            ),
            aShareLocationState(
                dialogState = ShareLocationState.Dialog.Constraints(LocationConstraintsDialogState.PermissionDenied),
            ),
            aShareLocationState(
                dialogState = ShareLocationState.Dialog.Constraints(LocationConstraintsDialogState.PermissionRationale),
            ),
            aShareLocationState(
                dialogState = ShareLocationState.Dialog.Constraints(LocationConstraintsDialogState.LocationServiceDisabled),
            ),
            aShareLocationState(
                dialogState = ShareLocationState.Dialog.None,
            ),
            aShareLocationState(
                dialogState = ShareLocationState.Dialog.None,
            ),
            aShareLocationState(
                dialogState = ShareLocationState.Dialog.None,
                canShareLiveLocation = true,
            ),
            aShareLocationState(
                dialogState = ShareLocationState.Dialog.LiveLocationDisclaimer,
                canShareLiveLocation = true,
            ),
            aShareLocationState(
                dialogState = ShareLocationState.Dialog.LiveLocationDurations(
                    persistentListOf(
                        LiveLocationDuration(15.minutes, "15 minutes"),
                        LiveLocationDuration(1.hours, "1 hour"),
                        LiveLocationDuration(8.hours, "8 hours"),
                    )
                ),
                canShareLiveLocation = true,
            ),
            aShareLocationState(
                mapTilerConfig = null,
            ),
        )
}

fun aShareLocationState(
    mapTilerConfig: MapTilerConfig? = aPreviewMapTilerConfig(),
    currentUser: MatrixUser = MatrixUser(UserId("@user:matrix.org")),
    dialogState: ShareLocationState.Dialog = ShareLocationState.Dialog.None,
    userLocationState: UserLocationState = UserLocationState(null),
    canShareLiveLocation: Boolean = false,
    appName: String = APP_NAME,
    startLiveLocationAction: AsyncAction<Unit> = AsyncAction.Uninitialized,
    eventSink: (ShareLocationEvent) -> Unit = {},
): ShareLocationState {
    return ShareLocationState(
        mapTilerConfig = mapTilerConfig,
        currentUser = currentUser,
        dialogState = dialogState,
        userLocationState = userLocationState,
        canShareLiveLocation = canShareLiveLocation,
        appName = appName,
        startLiveLocationAction = startLiveLocationAction,
        eventSink = eventSink,
    )
}
