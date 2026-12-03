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
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Locked Motion constants calibrated for 324dp x 52dp MorphingBottomBar + 1:1 Predictive Back.
 */
object LiteStreamMotion {
    const val DOCK_RAIL_WIDTH_DP = 324f
    const val DOCK_HEIGHT_DP = 52f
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
 * Sizing & shape tokens for Material 3 Expressive grouped rows and dock elements.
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
 * Maps Base Material 3 Expressive ColorScheme to pure solid tonal surfaces (zero glassmorphism).
 */
fun ColorScheme.toLiteStreamExtendedColors(): LiteStreamExtendedColors = LiteStreamExtendedColors(
    settingsCanvas = background,
    settingsRowSurface = surfaceContainerLow,
    surfaceContainer = surfaceContainer,
    surfaceContainerHigh = surfaceContainerHigh,
    surfaceContainerHighest = surfaceContainerHighest,
    outlineSubtle = outlineVariant,
    accent = primary,
    accentSoft = secondaryContainer,
    dockPillBg = surfaceContainerHigh,
    dockPillBorder = outlineVariant,
    cinemaDockBg = Color(0xFF1F2227),
    menuCardBg = surfaceContainerHigh,
    menuHighlight = secondaryContainer,
    heroFadeTarget = background
)

fun MtPalette.toLiteStreamExtendedColors(): LiteStreamExtendedColors = LiteStreamExtendedColors(
    settingsCanvas = background,
    settingsRowSurface = surface,
    surfaceContainer = surfaceContainer,
    surfaceContainerHigh = surfaceContainerHigh,
    surfaceContainerHighest = surfaceVariant,
    outlineSubtle = outlineVariant,
    accent = accent,
    accentSoft = chipSelected,
    dockPillBg = surfaceContainerHigh,
    dockPillBorder = outlineVariant,
    cinemaDockBg = Color(0xFF1F2227),
    menuCardBg = surfaceContainerHigh,
    menuHighlight = chipSelected,
    heroFadeTarget = background
)

@Composable
fun rememberLiteStreamColors(palette: MtPalette = LocalMtPalette.current): LiteStreamExtendedColors =
    remember(palette) { palette.toLiteStreamExtendedColors() }

val LocalLiteStreamColors = staticCompositionLocalOf {
    Palettes.Light.toLiteStreamExtendedColors()
}
