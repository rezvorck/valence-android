/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2023-2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.preferences.impl.developer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import io.element.android.compound.theme.ElementTheme
import io.element.android.features.preferences.impl.R
import io.element.android.features.preferences.impl.developer.appsettings.AppDeveloperSettingsView
import io.element.android.libraries.architecture.AsyncAction
import io.element.android.libraries.designsystem.components.ProgressDialog
import io.element.android.libraries.designsystem.components.dialogs.ConfirmationDialog
import io.element.android.libraries.designsystem.components.dialogs.ErrorDialog
import io.element.android.libraries.designsystem.components.list.ListItemContent
import io.element.android.libraries.designsystem.components.preferences.PreferenceCategory
import io.element.android.libraries.designsystem.components.preferences.PreferencePage
import io.element.android.libraries.designsystem.preview.ElementPreview
import io.element.android.libraries.designsystem.preview.PreviewsDayNight
import io.element.android.libraries.designsystem.theme.components.CircularProgressIndicator
import io.element.android.libraries.designsystem.theme.components.ListItem
import io.element.android.libraries.designsystem.theme.components.Text
import io.element.android.libraries.matrix.api.core.DeviceId
import io.element.android.libraries.ui.strings.CommonStrings
import io.mhssn.colorpicker.ColorPickerDialog
import io.mhssn.colorpicker.ColorPickerType

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DeveloperSettingsView(
    state: DeveloperSettingsState,
    onPushHistoryClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    extraOptions: @Composable () -> Unit = {},
) {
    if (state.showLoader) {
        ProgressDialog()
    }
    if (state.markAllRoomsAsReadAction.isConfirming()) {
        ConfirmationDialog(
            title = stringResource(R.string.screen_developer_settings_mark_all_rooms_as_read_confirmation_title),
            content = "",
            submitText = stringResource(CommonStrings.action_yes),
            onSubmitClick = { state.eventSink(DeveloperSettingsEvent.MarkAllRoomsAsRead(needsConfirmation = false)) },
            onDismiss = { state.eventSink(DeveloperSettingsEvent.DismissMarkAllRoomsAsReadConfirmation) },
        )
    }
    (state.pushRulesAction as? AsyncAction.Failure)?.let { failure ->
        ErrorDialog(
            content = failure.error.message ?: stringResource(CommonStrings.error_unknown),
            onSubmit = { state.eventSink(DeveloperSettingsEvent.DismissPushRulesError) },
        )
    }
    BackHandler(
        enabled = !state.showLoader,
        onBack = onBackClick,
    )
    PreferencePage(
        modifier = modifier,
        onBackClick = {
            if (!state.showLoader) {
                onBackClick()
            }
        },
        title = stringResource(id = CommonStrings.common_developer_options)
    ) {
        AppDeveloperSettingsView(
            state = state.appDeveloperSettingsState,
        )
        SessionCategory(
            deviceId = state.deviceId,
            onCopyToClipboard = { state.eventSink(DeveloperSettingsEvent.CopyToClipboard(it)) },
        )
        NotificationCategory(
            onPushRulesClick = { state.eventSink(DeveloperSettingsEvent.OpenPushRules) },
            onPushHistoryClick = onPushHistoryClick,
        )
        MarkAllRoomsAsReadCategory(state)

        if (state.isEnterpriseBuild) {
            PreferenceCategory(title = stringResource(R.string.screen_developer_settings_theme_section_title)) {
                ListItem(
                    content = {
                        Text(stringResource(R.string.screen_developer_settings_change_brand_color))
                    },
                    onClick = {
                        state.eventSink(DeveloperSettingsEvent.SetShowColorPicker(true))
                    }
                )
                ListItem(
                    content = {
                        Text(stringResource(R.string.screen_developer_settings_reset_brand_color))
                    },
                    onClick = {
                        state.eventSink(DeveloperSettingsEvent.ChangeBrandColor(null))
                    }
                )
            }
        }

        extraOptions()

        val cache = state.cacheSize
        PreferenceCategory(title = stringResource(R.string.screen_developer_settings_cache_section_title)) {
            ListItem(
                content = { Text(stringResource(R.string.screen_developer_settings_database_sizes)) },
                supportingContent = {
                    if (state.databaseSizes.isLoading()) {
                        Text(stringResource(R.string.screen_developer_settings_computing))
                    } else {
                        val dbSizes = state.databaseSizes.dataOrNull()
                        if (dbSizes != null && dbSizes.isNotEmpty()) {
                            Column {
                                for ((dbName, size) in dbSizes) {
                                    Text("$dbName: $size")
                                }
                            }
                        } else {
                            Text(stringResource(R.string.screen_developer_settings_unknown))
                        }
                    }
                }
            )
            ListItem(
                content = {
                    Text(stringResource(R.string.screen_developer_settings_vacuum_stores))
                },
                onClick = {
                    state.eventSink(DeveloperSettingsEvent.VacuumStores)
                }
            )
            ListItem(
                content = {
                    Text(stringResource(R.string.screen_developer_settings_clear_cache))
                },
                trailingContent = if (state.cacheSize.isLoading() || state.clearCacheAction.isLoading()) {
                    ListItemContent.Custom {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .progressSemantics()
                                .size(20.dp),
                            strokeWidth = 2.dp
                        )
                    }
                } else {
                    ListItemContent.Text(cache.dataOrNull().orEmpty())
                },
                onClick = {
                    if (state.clearCacheAction.isLoading().not()) {
                        state.eventSink(DeveloperSettingsEvent.ClearCache)
                    }
                }
            )
        }
    }
    ColorPickerDialog(
        show = state.showColorPicker,
        type = ColorPickerType.Classic(
            showAlphaBar = false,
        ),
        onDismissRequest = {
            state.eventSink(DeveloperSettingsEvent.SetShowColorPicker(false))
        },
        onPickedColor = {
            state.eventSink(DeveloperSettingsEvent.ChangeBrandColor(it))
        },
    )
}

@Composable
private fun SessionCategory(
    deviceId: DeviceId,
    onCopyToClipboard: (String) -> Unit,
) {
    PreferenceCategory(title = stringResource(R.string.screen_developer_settings_session_section_title)) {
        ListItem(
            content = { Text(stringResource(CommonStrings.common_device_id)) },
            supportingContent = { Text(text = deviceId.value) },
            onClick = { onCopyToClipboard(deviceId.value) }
        )
    }
}

@Composable
private fun MarkAllRoomsAsReadCategory(state: DeveloperSettingsState) {
    PreferenceCategory(title = stringResource(R.string.screen_developer_settings_room_list_section_title)) {
        ListItem(
            content = {
                Text(stringResource(R.string.screen_developer_settings_mark_all_rooms_as_read))
            },
            supportingContent = {
                Text(
                    text = stringResource(R.string.screen_developer_settings_mark_all_rooms_as_read_description),
                    style = ElementTheme.typography.fontBodySmRegular,
                    color = ElementTheme.colors.textSecondary,
                )
            },
            enabled = !state.showLoader,
            onClick = {
                state.eventSink(DeveloperSettingsEvent.MarkAllRoomsAsRead(needsConfirmation = true))
            },
        )
    }
}

@Composable
private fun NotificationCategory(
    onPushRulesClick: () -> Unit,
    onPushHistoryClick: () -> Unit,
) {
    PreferenceCategory(title = stringResource(id = R.string.screen_notification_settings_title)) {
        ListItem(
            content = {
                Text(stringResource(R.string.screen_developer_settings_push_rules))
            },
            onClick = onPushRulesClick,
        )
        ListItem(
            content = {
                Text(stringResource(R.string.troubleshoot_notifications_entry_point_push_history_title))
            },
            onClick = onPushHistoryClick,
        )
    }
}

@PreviewsDayNight
@Composable
internal fun DeveloperSettingsViewPreview(
    @PreviewParameter(DeveloperSettingsStatePreviewParam::class) state: DeveloperSettingsState
) = ElementPreview {
    DeveloperSettingsView(
        state = state,
        onPushHistoryClick = {},
        onBackClick = {},
    )
}
