/*
 * Copyright (c) 2026 rezvorck (Valence)
 * SPDX-License-Identifier: AGPL-3.0-only
 *
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.preferences.impl.root

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import io.element.android.compound.theme.AccentColor
import io.element.android.libraries.di.annotations.ApplicationContext

/**
 * Applies the chosen accent to the launcher icon. The launcher entry point is one activity-alias per preset (see the
 * manifest) and exactly one of them must be enabled. The icon is a static resource, so it cannot follow a dynamic
 * colour: Monet has its own alias, whose icon takes the wallpaper-derived system accent on API 31+ (standard colours
 * below). The icon itself only updates after the app has been
 * restarted, hence [restartApp].
 */
interface AccentColorApplier {
    fun applyLauncherIcon(accent: AccentColor)

    /** Applies the stored preference value (the preset id) - also used at startup, e.g. after a wallpaper change. */
    fun applyLauncherIconForPreference(value: String?)

    fun restartApp()
}

@Inject
@ContributesBinding(AppScope::class)
class DefaultAccentColorApplier(
    @ApplicationContext private val context: Context,
) : AccentColorApplier {
    override fun applyLauncherIcon(accent: AccentColor) {
        val wantedName = when {
            // Its alias uses the wallpaper-derived system accent resources on API 31+ (standard colours below).
            accent == AccentColor.Monet -> "Monet"
            accent.isPreset -> accent.name
            else -> "Standard"
        }
        val wantedAlias = "${context.packageName}.MainActivity.$wantedName"
        val candidates = listOf("Standard", "Monet") + AccentColor.entries.filter { it.isPreset }.map { it.name }
        val packageManager = context.packageManager
        for (candidate in candidates) {
            val component = ComponentName(context, "${context.packageName}.MainActivity.$candidate")
            val state = if (component.className == wantedAlias) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            runCatching { packageManager.setComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP) }
        }
    }

    override fun applyLauncherIconForPreference(value: String?) {
        applyLauncherIcon(AccentColor.byId(value))
    }

    /** Restarts the app the way the launcher would: a fresh task on the (new) launcher entry point. */
    override fun restartApp() {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        context.startActivity(intent)
        Runtime.getRuntime().exit(0)
    }
}
