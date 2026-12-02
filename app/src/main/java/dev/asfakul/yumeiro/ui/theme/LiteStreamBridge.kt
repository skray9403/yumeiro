/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 * Do not remove or alter this notice.
 */
package dev.asfakul.yumeiro.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Motion constants ported from LiteStream v4, calibrated for 1st-party Pixel-style spring physics.
 */
object LiteStreamMotion {
    const val DOCK_RAIL_WIDTH_DP = 364f
    const val DOCK_HEIGHT_DP = 58f
    const val DOCK_SPRING_STIFFNESS = 920f
    const val DOCK_SPRING_DAMPING_RATIO = 0.95f
    const val DOCK_SCROLL_COMPACT_SCALE = 0.84f

    const val BACK_COMMIT_THRESHOLD = 0.36f
    const val BACK_MIN_SCALE = 0.89f
    const val BACK_MAX_CORNER_DP = 28f

    const val SHARED_AXIS_DURATION_MS = 260
    const val SHARED_AXIS_SLIDE_DP = 30f
    const val CONTAINER_TRANSFORM_DURATION_MS = 310

    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val StandardSpatial = CubicBezierEasing(0.2f, 0.92f, 0.24f, 1.06f)

    fun <T> dockSpring(visibilityThreshold: T? = null): SpringSpec<T> = spring(
        dampingRatio = DOCK_SPRING_DAMPING_RATIO,
        stiffness = DOCK_SPRING_STIFFNESS,
        visibilityThreshold = visibilityThreshold
    )

    fun <T> snappySpring(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )
}

/**
 * Sizing & shape tokens ported from LiteStream v4.
 */
object LiteStreamTokens {
    val GroupOuterCorner = 24.dp
    val GroupInnerCorner = 4.dp
    val GroupRowGap = 2.dp

    val MenuWidth = 228.dp
    val MenuCorner = 22.dp

    val HeroCtaHeight = 42.dp
    val ChipHeight = 34.dp
    val ConnectedSegmentHeight = 38.dp
    val DetailSplitButtonHeight = 42.dp
    val SettingIconBadgeSize = 40.dp
    val SwitchWidth = 50.dp
    val SwitchHeight = 30.dp

    fun groupedRowShape(index: Int, count: Int): RoundedCornerShape {
        return when {
            count <= 1 -> RoundedCornerShape(GroupOuterCorner)
            index == 0 -> RoundedCornerShape(
                topStart = GroupOuterCorner,
                topEnd = GroupOuterCorner,
                bottomStart = GroupInnerCorner,
                bottomEnd = GroupInnerCorner
            )
            index == count - 1 -> RoundedCornerShape(
                topStart = GroupInnerCorner,
                topEnd = GroupInnerCorner,
                bottomStart = GroupOuterCorner,
                bottomEnd = GroupOuterCorner
            )
            else -> RoundedCornerShape(GroupInnerCorner)
        }
    }
}

@Immutable
data class LiteStreamExtendedColors(
    val settingsCanvas: Color,
    val settingsRowSurface: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val outlineSubtle: Color,
    val accent: Color,
    val accentSoft: Color,
    val dockPillBg: Color,
    val dockPillBorder: Color,
    val cinemaDockBg: Color,
    val menuCardBg: Color,
    val menuHighlight: Color,
    val heroFadeTarget: Color
)

/**
 * Maps any Yumeiro [MtPalette] (Washi Day, Tsuki Night, Time of day, Afterglow, Material You, AMOLED)
 * into [LiteStreamExtendedColors] so LiteStream UI components preserve Yumeiro's active theme.
 */
fun MtPalette.toLiteStreamExtendedColors(): LiteStreamExtendedColors = LiteStreamExtendedColors(
    settingsCanvas = background,
    settingsRowSurface = surface,
    surfaceContainer = surfaceContainer,
    surfaceContainerHigh = surfaceContainerHigh,
    surfaceContainerHighest = surfaceVariant,
    outlineSubtle = outlineVariant,
    accent = accent,
    accentSoft = accent.copy(alpha = if (isDark) 0.16f else 0.12f),
    dockPillBg = navBar,
    dockPillBorder = outline,
    cinemaDockBg = miniPlayer,
    menuCardBg = surfaceContainerHigh,
    menuHighlight = accent.copy(alpha = if (isDark) 0.22f else 0.14f),
    heroFadeTarget = background
)

@Composable
fun rememberLiteStreamColors(palette: MtPalette = LocalMtPalette.current): LiteStreamExtendedColors =
    remember(palette) { palette.toLiteStreamExtendedColors() }

val LocalLiteStreamColors = staticCompositionLocalOf {
    Palettes.Light.toLiteStreamExtendedColors()
}
