/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package config

object BuildTimeConfig {
    const val APPLICATION_ID = "ru.rezvorck.valence"
    const val APPLICATION_NAME = "Valence"
    // The OAuth client metadata, all on the same host: the authentication servers only accept a custom redirect scheme
    // which is the reverse-DNS of the host of the website (https://rezvorck.ru/valence/).
    val METADATA_HOST_REVERSED: String? = null
    val OAUTH_CLIENT_URL_PATH: String? = null
    const val URL_WEBSITE = "https://rezvorck.ru/valence/"
    const val URL_LOGO = "https://rezvorck.ru/valence/assets/logo.png"
    const val URL_COPYRIGHT = "https://rezvorck.ru/valence/"
    const val URL_ACCEPTABLE_USE = "https://rezvorck.ru/valence/terms.html"
    const val URL_PRIVACY = "https://rezvorck.ru/valence/privacy.html"
    const val URL_POLICY = "https://rezvorck.ru/valence/privacy.html"
    val SERVICES_MAPTILER_BASE_URL: String? = null
    val SERVICES_MAPTILER_APIKEY: String? = null
    val SERVICES_MAPTILER_LIGHT_MAPID: String? = null
    val SERVICES_MAPTILER_DARK_MAPID: String? = null
    // Where the bug reports and the issues of the fork live; reports are shared there by the user (see DefaultBugReporter).
    val BUG_REPORT_URL: String? = "https://github.com/rezvorck/valence-android"
    val BUG_REPORT_APP_NAME: String? = "valence"
    // Valence is not distributed through the Google Play Store and ships without the Firebase components.
    const val PUSH_CONFIG_INCLUDE_FIREBASE: Boolean = false
    const val PUSH_CONFIG_INCLUDE_UNIFIED_PUSH: Boolean = true
    val PUSHER_APP_ID_RELEASE: String? = null
    val PUSHER_APP_ID_DEBUG: String? = null
    const val ELEMENT_LINKS_ENABLED: Boolean = true
    const val ELEMENT_MOBILE_LINK_PATH: String = "/element/"
}
