/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2023-2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.featureflag.api

import io.element.android.libraries.core.meta.BuildMeta
import io.element.android.libraries.core.meta.BuildType

/**
 * To enable or disable a FeatureFlags, change the `defaultValue` value.
 */
enum class FeatureFlags(
    override val key: String,
    override val titleRes: Int,
    override val descriptionRes: Int = 0,
    override val defaultValue: (BuildMeta) -> Boolean,
    override val isFinished: Boolean,
    override val isInLabs: Boolean = false,
) : Feature {
    ShowBlockedUsersDetails(
        key = "feature.showBlockedUsersDetails",
        titleRes = R.string.feature_flag_show_blocked_users_details_title,
        descriptionRes = R.string.feature_flag_show_blocked_users_details_description,
        defaultValue = { false },
        isFinished = false,
    ),
    SyncOnPush(
        key = "feature.syncOnPush",
        titleRes = R.string.feature_flag_sync_on_push_title,
        descriptionRes = R.string.feature_flag_sync_on_push_description,
        defaultValue = { true },
        isFinished = false,
    ),
    OnlySignedDeviceIsolationMode(
        key = "feature.onlySignedDeviceIsolationMode",
        titleRes = R.string.feature_flag_only_signed_device_isolation_mode_title,
        descriptionRes = R.string.feature_flag_only_signed_device_isolation_mode_description,
        defaultValue = { false },
        isFinished = false,
    ),
    PrintLogsToLogcat(
        key = "feature.print_logs_to_logcat",
        titleRes = R.string.feature_flag_print_logs_to_logcat_title,
        descriptionRes = R.string.feature_flag_print_logs_to_logcat_description,
        defaultValue = { buildMeta -> buildMeta.buildType != BuildType.RELEASE },
        // False so it's displayed in the developer options screen
        isFinished = false,
    ),
    SelectableMediaQuality(
        key = "feature.selectable_media_quality",
        titleRes = R.string.feature_flag_selectable_media_quality_title,
        descriptionRes = R.string.feature_flag_selectable_media_quality_description,
        defaultValue = { false },
        // False so it's displayed in the developer options screen
        isFinished = false,
    ),
    Threads(
        key = "feature.thread_timeline",
        titleRes = R.string.feature_flag_threads_title,
        descriptionRes = R.string.feature_flag_threads_description,
        defaultValue = { false },
        isFinished = false,
        isInLabs = true,
    ),
    MultiAccount(
        key = "feature.multi_account",
        titleRes = R.string.feature_flag_multi_account_title,
        descriptionRes = R.string.feature_flag_multi_account_description,
        // Valence: enabled by default (the owner's decision); still listed and switchable in the developer options.
        defaultValue = { true },
        isFinished = false,
    ),
    QrCodeLogin(
        key = "feature.qr_code_login",
        titleRes = R.string.feature_flag_qr_code_login_title,
        descriptionRes = R.string.feature_flag_qr_code_login_description,
        defaultValue = { false },
        isFinished = false,
    ),
    AllowBlackTheme(
        key = "feature.allow_black_theme",
        titleRes = R.string.feature_flag_allow_black_theme_title,
        descriptionRes = R.string.feature_flag_allow_black_theme_description,
        // Valence: enabled by default (the owner's decision); still listed and switchable in the developer options.
        defaultValue = { true },
        isFinished = false,
    ),
    ValidateNetworkWhenSchedulingNotificationFetching(
        key = "feature.validate_network_when_scheduling_notification_fetching",
        titleRes = R.string.feature_flag_validate_network_when_scheduling_notification_fetching_title,
        descriptionRes = R.string.feature_flag_validate_network_when_scheduling_notification_fetching_description,
        defaultValue = { true },
        isFinished = false,
    ),
    JumpToUnread(
        key = "feature.jump_to_unread",
        titleRes = R.string.feature_flag_jump_to_unread_title,
        descriptionRes = R.string.feature_flag_jump_to_unread_description,
        defaultValue = { false },
        isFinished = false,
    ),
    SlashCommand(
        key = "feature.slash_command",
        titleRes = R.string.feature_flag_slash_command_title,
        descriptionRes = R.string.feature_flag_slash_command_description,
        defaultValue = { false },
        isFinished = false,
    ),
    AutomaticBackPagination(
        key = "feature.automatic_back_pagination",
        titleRes = R.string.feature_flag_automatic_back_pagination_title,
        descriptionRes = R.string.feature_flag_automatic_back_pagination_description,
        defaultValue = { true },
        isFinished = false,
    ),
    UnreadIndicatorCount(
        key = "feature.unread_indicator_count",
        titleRes = R.string.feature_flag_unread_indicator_count_title,
        descriptionRes = R.string.feature_flag_unread_indicator_count_description,
        defaultValue = { true },
        isFinished = false,
    ),
    SendGalleryMessages(
        key = "feature.send_gallery_messages",
        titleRes = R.string.feature_flag_send_gallery_messages_title,
        descriptionRes = R.string.feature_flag_send_gallery_messages_description,
        defaultValue = { false },
        isFinished = false,
        isInLabs = true,
    ),
    Knock(
        key = "feature.knock",
        titleRes = R.string.feature_flag_knock_title,
        descriptionRes = R.string.feature_flag_knock_description,
        defaultValue = { false },
        isFinished = false,
        isInLabs = true,
    ),
    MessageSearch(
        key = "feature.message_search",
        titleRes = R.string.feature_flag_message_search_title,
        descriptionRes = R.string.feature_flag_message_search_description,
        defaultValue = { true },
        isFinished = false,
    ),
    NewTimelineEventRenderer(
        key = "feature.new_timeline_event_renderer",
        titleRes = R.string.feature_flag_new_timeline_event_renderer_title,
        descriptionRes = R.string.feature_flag_new_timeline_event_renderer_description,
        defaultValue = { true },
        isFinished = false,
        isInLabs = false,
    ),
    ReceiveNotificationsFromOtherSignedInAccounts(
        key = "feature.receive_notifications_from_other_signed_in_accounts",
        titleRes = R.string.feature_flag_receive_notifications_from_other_signed_in_accounts_title,
        descriptionRes = R.string.feature_flag_receive_notifications_from_other_signed_in_accounts_description,
        defaultValue = { false },
        isFinished = false,
    ),
    TimelineAnimations(
        key = "feature.timeline_animations",
        titleRes = R.string.feature_flag_timeline_animations_title,
        descriptionRes = R.string.feature_flag_timeline_animations_description,
        defaultValue = { true },
        isFinished = false,
    )
}

/**
 * Feature flag to show all activity indicators in the room list, using unread messages instead of notifications.
 *
 * This is separate from the [FeatureFlags] enum because it is not a feature flag that can be toggled in developer options,
 * but rather a setting that can be toggled in the app settings.
 */
object ShowAllActivityInRoomListFeature : Feature {
    override val key: String = "feature.show_all_activity_in_room_list"
    override val titleRes: Int = R.string.feature_flag_show_all_activity_in_room_list_title
    override val descriptionRes: Int = R.string.feature_flag_show_all_activity_in_room_list_description
    override val defaultValue: (BuildMeta) -> Boolean = { true }
    override val isFinished: Boolean = false
    override val isInLabs: Boolean = false
}
