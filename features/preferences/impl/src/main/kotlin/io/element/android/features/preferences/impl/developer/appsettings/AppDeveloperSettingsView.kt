/*
 * Copyright (c) 2026 Element Creations Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.preferences.impl.developer.appsettings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.annotation.StringRes
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import io.element.android.compound.theme.ElementTheme
import io.element.android.features.preferences.impl.R
import io.element.android.features.preferences.impl.developer.tracing.LogLevelItem
import io.element.android.features.rageshake.api.preferences.RageshakePreferencesView
import io.element.android.libraries.designsystem.components.list.ListItemContent
import io.element.android.libraries.designsystem.components.preferences.PreferenceCategory
import io.element.android.libraries.designsystem.components.preferences.PreferenceDropdown
import io.element.android.libraries.designsystem.components.preferences.PreferenceSwitch
import io.element.android.libraries.designsystem.components.preferences.PreferenceTextField
import io.element.android.libraries.designsystem.preview.ElementPreview
import io.element.android.libraries.designsystem.preview.PreviewsDayNight
import io.element.android.libraries.designsystem.theme.components.ListItem
import io.element.android.libraries.designsystem.theme.components.Text
import io.element.android.libraries.featureflag.ui.FeatureListView
import io.element.android.libraries.featureflag.ui.model.FeatureUiModel
import io.element.android.libraries.matrix.api.tracing.TraceLogPack
import io.element.android.libraries.ui.strings.CommonStrings
import kotlinx.collections.immutable.toImmutableList

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppDeveloperSettingsView(
    state: AppDeveloperSettingsState,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        ListItem(
            content = {
                Text(text = stringResource(id = CommonStrings.action_view_source))
            },
            supportingContent = {
                Text(text = stringResource(id = R.string.screen_advanced_settings_view_source_description))
            },
            trailingContent = ListItemContent.Switch(
                checked = state.isDeveloperModeEnabled,
            ),
            onClick = { state.eventSink(AppDeveloperSettingsEvent.SetDeveloperModeEnabled(!state.isDeveloperModeEnabled)) }
        )
        PreferenceCategory(
            title = stringResource(R.string.screen_advanced_settings_feature_flags_section_title),
            showTopDivider = false,
        ) {
            FeatureListContent(state)
        }
        ElementCallCategory(state = state)
        PreferenceCategory(title = stringResource(R.string.screen_advanced_settings_rust_sdk_section_title)) {
            PreferenceDropdown(
                title = stringResource(R.string.screen_advanced_settings_tracing_log_level),
                supportingText = stringResource(R.string.screen_advanced_settings_requires_app_reboot),
                selectedOption = state.tracingLogLevel.dataOrNull(),
                options = LogLevelItem.entries.toImmutableList(),
                onSelectOption = { logLevel ->
                    state.eventSink(AppDeveloperSettingsEvent.SetTracingLogLevel(logLevel))
                }
            )
        }
        PreferenceCategory(title = stringResource(R.string.screen_advanced_settings_trace_logs_section_title)) {
            Text(
                text = stringResource(R.string.screen_advanced_settings_requires_app_reboot),
                style = ElementTheme.typography.fontBodyMdRegular,
                color = ElementTheme.colors.textSecondary,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
            )
            for (logPack in TraceLogPack.entries) {
                PreferenceSwitch(
                    title = stringResource(logPack.titleRes()),
                    isChecked = state.tracingLogPacks.contains(logPack),
                    onCheckedChange = { isChecked -> state.eventSink(AppDeveloperSettingsEvent.ToggleTracingLogPack(logPack, isChecked)) }
                )
            }
        }
        RageshakePreferencesView(
            state = state.rageshakeState,
        )
        PreferenceCategory(title = stringResource(R.string.screen_advanced_settings_crash_section_title)) {
            ListItem(
                content = {
                    Text(stringResource(R.string.screen_advanced_settings_crash_the_app))
                },
                onClick = { error("This crash is a test.") }
            )
        }
        GitCategory(
            gitBranch = state.gitBranch,
            gitSha = state.gitSha,
            onCopyToClipboard = { state.eventSink(AppDeveloperSettingsEvent.CopyToClipboard(it)) },
        )
    }
}

@Composable
private fun GitCategory(
    gitBranch: String,
    gitSha: String,
    onCopyToClipboard: (String) -> Unit,
) {
    PreferenceCategory(title = stringResource(R.string.screen_advanced_settings_git_section_title)) {
        ListItem(
            content = { Text(stringResource(R.string.screen_advanced_settings_git_branch)) },
            supportingContent = { Text(text = gitBranch) },
            onClick = { onCopyToClipboard(gitBranch) }
        )
        ListItem(
            content = { Text(stringResource(R.string.screen_advanced_settings_git_sha)) },
            supportingContent = { Text(text = gitSha) },
            onClick = { onCopyToClipboard(gitSha) }
        )
    }
}

@StringRes
private fun TraceLogPack.titleRes(): Int = when (this) {
    TraceLogPack.EVENT_CACHE -> R.string.screen_advanced_settings_trace_pack_event_cache
    TraceLogPack.SEND_QUEUE -> R.string.screen_advanced_settings_trace_pack_send_queue
    TraceLogPack.TIMELINE -> R.string.screen_advanced_settings_trace_pack_timeline
    TraceLogPack.NOTIFICATION_CLIENT -> R.string.screen_advanced_settings_trace_pack_notification_client
    TraceLogPack.SYNC_PROFILING -> R.string.screen_advanced_settings_trace_pack_sync_profiling
    TraceLogPack.LATEST_EVENTS -> R.string.screen_advanced_settings_trace_pack_latest_events
}

@Composable
private fun ElementCallCategory(
    state: AppDeveloperSettingsState,
) {
    PreferenceCategory(title = stringResource(R.string.screen_advanced_settings_element_call_section_title)) {
        val callUrlState = state.customElementCallBaseUrlState

        val supportingText = if (callUrlState.baseUrl.isNullOrEmpty()) {
            stringResource(R.string.screen_advanced_settings_element_call_base_url_description)
        } else {
            callUrlState.baseUrl
        }
        PreferenceTextField(
            headline = stringResource(R.string.screen_advanced_settings_element_call_base_url),
            value = callUrlState.baseUrl,
            placeholder = "https://.../room",
            supportingText = supportingText,
            validation = callUrlState.validator,
            onValidationErrorMessage = stringResource(R.string.screen_advanced_settings_element_call_base_url_validation_error),
            displayValue = { value -> !value.isNullOrEmpty() },
            keyboardOptions = KeyboardOptions.Default.copy(autoCorrectEnabled = false, keyboardType = KeyboardType.Uri),
            onChange = { state.eventSink(AppDeveloperSettingsEvent.SetCustomElementCallBaseUrl(it)) }
        )
    }
}

@Composable
private fun FeatureListContent(
    state: AppDeveloperSettingsState,
) {
    fun onFeatureEnabled(feature: FeatureUiModel, isEnabled: Boolean) {
        state.eventSink(AppDeveloperSettingsEvent.UpdateEnabledFeature(feature, isEnabled))
    }

    FeatureListView(
        features = state.features,
        onCheckedChange = ::onFeatureEnabled,
    )
}

@PreviewsDayNight
@Composable
internal fun AppDeveloperSettingsViewPreview(
    @PreviewParameter(AppDeveloperSettingsStatePreviewParam::class) state: AppDeveloperSettingsState
) = ElementPreview {
    AppDeveloperSettingsView(
        state = state,
    )
}
