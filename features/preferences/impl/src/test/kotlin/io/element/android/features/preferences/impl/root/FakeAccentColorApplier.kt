/*
 * Copyright (c) 2026 rezvorck (Valence)
 * SPDX-License-Identifier: AGPL-3.0-only
 *
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.preferences.impl.root

import io.element.android.compound.theme.AccentColor

class FakeAccentColorApplier : AccentColorApplier {
    val applied = mutableListOf<AccentColor>()
    var restartCount = 0

    override fun applyLauncherIcon(accent: AccentColor) {
        applied += accent
    }

    override fun applyLauncherIconForPreference(value: String?) {
        applied += AccentColor.byId(value)
    }

    override fun restartApp() {
        restartCount++
    }
}
