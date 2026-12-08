/*
 * Copyright (c) 2026 rezvorck (Valence)
 * SPDX-License-Identifier: AGPL-3.0-only
 *
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.compound.theme

import android.graphics.Color as AndroidColor
import androidx.annotation.ColorInt
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import io.element.android.compound.tokens.generated.SemanticColors

/**
 * The accent colours the user can choose from ("Theme colour" in the settings).
 *
 * Every preset except [Standard] re-colours the accent family of a [SemanticColors] scheme by moving those tokens to
 * the preset's hue while keeping their saturation and lightness, so contrasts stay valid. [Monet] takes the hue from the
 * system's dynamic colour scheme (Android 12+; falls back to [Standard]).
 * Greys, text colours, success, critical, warning and info tokens are never touched.
 */
enum class AccentColor(val id: String, val hue: Float?) {
    Standard("standard", null),
    Monet("monet", null),
    Red("red", 0f),
    Pink("pink", 340f),
    Orange("orange", 25f),
    Yellow("yellow", 50f),
    Green("green", 140f),
    Blue("blue", 225f),
    Purple("purple", 275f),
    Lilac("lilac", 305f);

    val isPreset: Boolean get() = hue != null

    companion object {
        /** The launcher-icon aliases of the manifest, one per preset (Standard also stands in for Monet below API 31). */
        fun byId(id: String?): AccentColor = entries.firstOrNull { it.id == id } ?: Standard
    }
}

/** The hue of the system accent on Android 12+, or null. */
@ColorInt
fun systemAccentColor(context: android.content.Context): Int? {
    if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S) return null
    return runCatching { androidx.compose.material3.dynamicLightColorScheme(context).primary.toArgb() }.getOrNull()
}

/** Hue (0..360) of an ARGB colour, or null for greys. */
fun hueOf(@ColorInt argb: Int): Float? {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(argb, hsv)
    return if (hsv[1] < 0.15f) null else hsv[0]
}

/**
 * Returns this scheme with its accent family moved to [hue] (saturation and lightness kept). [hue] null returns the
 * scheme unchanged (the Standard preset). Tokens with a low saturation are kept as they are.
 */
fun SemanticColors.withAccentHue(hue: Float?): SemanticColors {
    if (hue == null) return this
    return copy(
        bgAccentHovered = bgAccentHovered.shiftedTo(hue),
        bgAccentPressed = bgAccentPressed.shiftedTo(hue),
        bgAccentRest = bgAccentRest.shiftedTo(hue),
        bgAccentSelected = bgAccentSelected.shiftedTo(hue),
        bgAccentSubtle = bgAccentSubtle.shiftedTo(hue),
        bgBadgeAccent = bgBadgeAccent.shiftedTo(hue),
        borderAccentPrimary = borderAccentPrimary.shiftedTo(hue),
        borderAccentSubtle = borderAccentSubtle.shiftedTo(hue),
        gradientActionStop1 = gradientActionStop1.shiftedTo(hue),
        gradientActionStop2 = gradientActionStop2.shiftedTo(hue),
        gradientActionStop3 = gradientActionStop3.shiftedTo(hue),
        gradientActionStop4 = gradientActionStop4.shiftedTo(hue),
        gradientSubtleStop1 = gradientSubtleStop1.shiftedTo(hue),
        gradientSubtleStop2 = gradientSubtleStop2.shiftedTo(hue),
        gradientSubtleStop3 = gradientSubtleStop3.shiftedTo(hue),
        gradientSubtleStop4 = gradientSubtleStop4.shiftedTo(hue),
        gradientSubtleStop5 = gradientSubtleStop5.shiftedTo(hue),
        gradientSubtleStop6 = gradientSubtleStop6.shiftedTo(hue),
        iconAccentPrimary = iconAccentPrimary.shiftedTo(hue),
        iconAccentTertiary = iconAccentTertiary.shiftedTo(hue),
        textActionAccent = textActionAccent.shiftedTo(hue),
        textBadgeAccent = textBadgeAccent.shiftedTo(hue),
        textDecorative2 = textDecorative2.shiftedTo(hue),
    )
}

private fun Color.shiftedTo(hue: Float): Color {
    val argb = toArgb()
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(argb, hsv)
    if (hsv[1] < 0.3f) return this // a neutral tint, not part of the accent
    hsv[0] = hue
    return Color(AndroidColor.HSVToColor(android.graphics.Color.alpha(argb), hsv))
}
