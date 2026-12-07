/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2023-2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.location.impl.show

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import io.element.android.compound.theme.ElementTheme
import io.element.android.compound.tokens.generated.CompoundIcons
import io.element.android.features.location.api.StaticMapView
import io.element.android.features.location.impl.R
import io.element.android.features.location.impl.common.LocationDefaults
import io.element.android.features.location.impl.common.ui.LocationShareRow
import io.element.android.libraries.designsystem.components.button.BackButton
import io.element.android.libraries.designsystem.preview.ElementPreview
import io.element.android.libraries.designsystem.preview.PreviewsDayNight
import io.element.android.libraries.designsystem.theme.components.BottomSheetScaffold
import io.element.android.libraries.designsystem.theme.components.CircularProgressIndicator
import io.element.android.libraries.designsystem.theme.components.Text
import io.element.android.libraries.designsystem.theme.components.TopAppBar
import io.element.android.libraries.ui.strings.CommonStrings

/**
 * Shows a location on a static map image (when a map provider is configured) with the list of the live shares, if any.
 * The location is opened in a map application with the floating button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShowLocationView(
    state: ShowLocationState,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scaffoldState = rememberBottomSheetScaffoldState(
        bottomSheetState = rememberBottomSheetState(
            initialValue = SheetValue.Expanded,
            enabledValues = setOf(SheetValue.PartiallyExpanded, SheetValue.Expanded),
        )
    )
    LaunchedEffect(state.isSheetDraggable) {
        if (!state.isSheetDraggable) {
            scaffoldState.bottomSheetState.expand()
        }
    }
    BottomSheetScaffold(
        modifier = modifier,
        scaffoldState = scaffoldState,
        sheetDragHandle = if (state.isSheetDraggable) {
            { BottomSheetDefaults.DragHandle() }
        } else {
            null
        },
        sheetSwipeEnabled = state.isSheetDraggable,
        topBar = {
            TopAppBar(
                titleStr = stringResource(R.string.screen_view_location_title),
                navigationIcon = {
                    BackButton(
                        onClick = onBackClick,
                    )
                },
            )
        },
        sheetContent = {
            if (!state.isSheetDraggable) {
                // If sheet is draggable the DragHandle has already some padding
                Spacer(Modifier.height(20.dp))
            }
            if (state.locationShares.isEmpty()) {
                Text(
                    text = stringResource(R.string.screen_live_location_sheet_nobody_sharing),
                    style = ElementTheme.typography.fontBodyLgMedium,
                    color = ElementTheme.colors.textPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(all = 16.dp),
                    textAlign = TextAlign.Center,
                )
            } else {
                Text(
                    text = stringResource(R.string.screen_static_location_sheet_title),
                    style = ElementTheme.typography.fontBodyLgMedium,
                    color = ElementTheme.colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                LazyColumn {
                    items(state.locationShares) { locationShare ->
                        LocationShareRow(
                            item = locationShare,
                            onShareClick = { state.eventSink(ShowLocationEvent.Share(locationShare.location)) },
                            onStopClick = { state.eventSink(ShowLocationEvent.StopLocationSharing) },
                            modifier = Modifier.clickable { state.eventSink(ShowLocationEvent.Focus(locationShare)) }
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val focusedLocation = state.focusedLocation
            if (focusedLocation != null) {
                StaticMapView(
                    mapTilerConfig = state.mapTilerConfig,
                    location = focusedLocation.location,
                    zoom = LocationDefaults.DEFAULT_ZOOM,
                    pinVariant = focusedLocation.pinVariant,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                )
                // Opens the location in a map application.
                FloatingActionButton(
                    shape = CircleShape,
                    containerColor = ElementTheme.colors.bgCanvasDefault,
                    contentColor = ElementTheme.colors.iconPrimary,
                    onClick = { state.eventSink(ShowLocationEvent.Share(focusedLocation.location)) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(all = 16.dp)
                        .size(48.dp),
                ) {
                    Icon(
                        imageVector = CompoundIcons.LocationNavigator(),
                        contentDescription = stringResource(CommonStrings.action_open_with),
                    )
                }
            } else {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}

@PreviewsDayNight
@Composable
internal fun ShowLocationViewPreview(
    @PreviewParameter(ShowLocationStatePreviewParam::class) state: ShowLocationState
) = ElementPreview {
    ShowLocationView(
        state = state,
        onBackClick = {},
    )
}
