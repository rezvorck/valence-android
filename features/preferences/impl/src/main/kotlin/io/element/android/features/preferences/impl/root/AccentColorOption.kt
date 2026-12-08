/*
 * Copyright (c) 2026 rezvorck (Valence)
 * SPDX-License-Identifier: AGPL-3.0-only
 *
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.preferences.impl.root

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import io.element.android.compound.theme.AccentColor
import io.element.android.features.preferences.impl.R
import io.element.android.libraries.designsystem.components.preferences.DropdownOption

/** The "Theme colour" setting: one entry per [AccentColor], with its localized title. */
enum class AccentColorOption(val accent: AccentColor, @StringRes private val titleRes: Int) : DropdownOption {
    Standard(AccentColor.Standard, R.string.screen_settings_accent_color_standard),
    Monet(AccentColor.Monet, R.string.screen_settings_accent_color_monet),
    Red(AccentColor.Red, R.string.screen_settings_accent_color_red),
    Pink(AccentColor.Pink, R.string.screen_settings_accent_color_pink),
    Orange(AccentColor.Orange, R.string.screen_settings_accent_color_orange),
    Yellow(AccentColor.Yellow, R.string.screen_settings_accent_color_yellow),
    Green(AccentColor.Green, R.string.screen_settings_accent_color_green),
    Blue(AccentColor.Blue, R.string.screen_settings_accent_color_blue),
    Purple(AccentColor.Purple, R.string.screen_settings_accent_color_purple),
    Lilac(AccentColor.Lilac, R.string.screen_settings_accent_color_lilac);

    @Composable
    @ReadOnlyComposable
    override fun getText(): String = stringResource(titleRes)

    companion object {
        fun fromPreference(value: String?): AccentColorOption {
            val id = value?.substringBefore(':')
            return entries.firstOrNull { it.accent.id == id } ?: Standard
        }
    }
}
