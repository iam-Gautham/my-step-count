package com.stride.stepcounter.widget

import androidx.compose.ui.graphics.Color
import androidx.glance.color.ColorProvider

/**
 * Day/Night color tokens mirroring the main Takt Material 3 palette.
 * Glance resolves the matching variant automatically for light & dark home screens.
 */
object TaktWidgetColors {
    val background = ColorProvider(
        day = Color(0xFFFFFFFF),
        night = Color(0xFF111115)
    )
    val surface = ColorProvider(
        day = Color(0xFFF2F2EC),
        night = Color(0xFF1C1C22)
    )
    val divider = ColorProvider(
        day = Color(0xFFE0E0D8),
        night = Color(0xFF282832)
    )
    val ink = ColorProvider(
        day = Color(0xFF121215),
        night = Color(0xFFF4F4F1)
    )
    val muted = ColorProvider(
        day = Color(0xFF666670),
        night = Color(0xFF8E8E99)
    )
    val coral = ColorProvider(
        day = Color(0xFFE44825),
        night = Color(0xFFFF5A36)
    )
    val coralSoft = ColorProvider(
        day = Color(0xFFFDECE8),
        night = Color(0xFF2E1914)
    )
    val emerald = ColorProvider(
        day = Color(0xFF1D9858),
        night = Color(0xFF32C779)
    )
    val emeraldSoft = ColorProvider(
        day = Color(0xFFE6F7EE),
        night = Color(0xFF13281D)
    )
    val track = ColorProvider(
        day = Color(0xFFE4E4DC),
        night = Color(0xFF282830)
    )
    val barNeutral = ColorProvider(
        day = Color(0xFFC8C8C0),
        night = Color(0xFF454552)
    )
}
