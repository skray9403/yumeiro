/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 * Do not remove or alter this notice.
 */
package dev.asfakul.yumeiro.ui.theme

import android.os.Build
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

val MTPlayerShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val BaseM3ExpressiveLightScheme = lightColorScheme(
    primary = Color(0xFF3E5F90),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD5E3FF),
    onPrimaryContainer = Color(0xFF001B3C),
    secondary = Color(0xFF555F71),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD9E3F8),
    onSecondaryContainer = Color(0xFF121C2B),
    tertiary = Color(0xFF6F5575),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF8D8FE),
    onTertiaryContainer = Color(0xFF28132F),
    background = Color(0xFFF9F9FF),
    onBackground = Color(0xFF191C20),
    surface = Color(0xFFF9F9FF),
    onSurface = Color(0xFF191C20),
    surfaceVariant = Color(0xFFE0E2EC),
    onSurfaceVariant = Color(0xFF43474E),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F3FA),
    surfaceContainer = Color(0xFFEDEDF4),
    surfaceContainerHigh = Color(0xFFE7E8EE),
    surfaceContainerHighest = Color(0xFFE2E2E9),
    outline = Color(0xFF74777F),
    outlineVariant = Color(0xFFC4C6CF),
)

private val BaseM3ExpressiveDarkScheme = darkColorScheme(
    primary = Color(0xFFA7C8FF),
    onPrimary = Color(0xFF03305E),
    primaryContainer = Color(0xFF244776),
    onPrimaryContainer = Color(0xFFD5E3FF),
    secondary = Color(0xFFBDC7DC),
    onSecondary = Color(0xFF273141),
    secondaryContainer = Color(0xFF3D4758),
    onSecondaryContainer = Color(0xFFD9E3F8),
    tertiary = Color(0xFFDCBCE1),
    onTertiary = Color(0xFF3E2845),
    tertiaryContainer = Color(0xFF563E5C),
    onTertiaryContainer = Color(0xFFF8D8FE),
    background = Color(0xFF0D0F14),
    onBackground = Color(0xFFF3F5FA),
    surface = Color(0xFF0D0F14),
    onSurface = Color(0xFFF3F5FA),
    surfaceVariant = Color(0xFF3A3F4B),
    onSurfaceVariant = Color(0xFFC6CCD8),
    surfaceContainerLowest = Color(0xFF090B0F),
    surfaceContainerLow = Color(0xFF171A22),
    surfaceContainer = Color(0xFF1D212B),
    surfaceContainerHigh = Color(0xFF272C38),
    surfaceContainerHighest = Color(0xFF333948),
    outline = Color(0xFF969CA8),
    outlineVariant = Color(0xFF4B5263),
)

private fun ColorScheme.toPalette(isDark: Boolean) = MtPalette(
    isDark = isDark,
    accent = primary,
    accentBright = primaryContainer,
    accent2 = secondary,
    onAccent = onPrimary,
    background = background,
    surface = surfaceContainerLow,
    surfaceContainer = surfaceContainer,
    surfaceContainerHigh = surfaceContainerHigh,
    surfaceVariant = surfaceContainerHighest,
    outline = outline,
    outlineVariant = outlineVariant,
    textPrimary = onSurface,
    textSecondary = onSurfaceVariant,
    textTertiary = onSurfaceVariant.copy(alpha = 0.78f),
    bgTop = background,
    bgMid = background,
    bgBottom = background,
    navBar = surfaceContainerHigh,
    glass = surfaceContainerHigh,
    miniPlayer = surfaceContainerHigh,
    onMiniPlayer = onSurface,
    chipSelected = secondaryContainer,
    onChipSelected = onSecondaryContainer,
    scene = DreamScene.YOU,
)

private fun MtPalette.toColorScheme(): ColorScheme =
    if (isDark) BaseM3ExpressiveDarkScheme else BaseM3ExpressiveLightScheme

/** Resolves the pure Base Material 3 Expressive ColorScheme & MtPalette. */
@Composable
fun rememberM3ColorScheme(): Pair<ColorScheme, Boolean> {
    val context = LocalContext.current
    remember(context) { ThemeSettings.init(context); ThemeSettings }
    val mode by ThemeSettings.mode.collectAsStateWithLifecycle()
    val dynamicEnabled by ThemeSettings.dynamicColor.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val isDark = when (mode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }
    val useDynamic = dynamicEnabled &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val scheme = when {
        useDynamic && isDark -> dynamicDarkColorScheme(context)
        useDynamic && !isDark -> dynamicLightColorScheme(context)
        isDark -> BaseM3ExpressiveDarkScheme
        else -> BaseM3ExpressiveLightScheme
    }
    return scheme to isDark
}

@Composable
fun rememberMtPalette(): MtPalette {
    val (scheme, isDark) = rememberM3ColorScheme()
    return remember(scheme, isDark) { scheme.toPalette(isDark) }
}

fun MtPalette.solidSurfaces(): MtPalette = copy(
    glass = surfaceContainerHigh,
    navBar = surfaceContainerHigh,
    miniPlayer = surfaceContainerHigh,
)

fun previewPaletteFor(mode: ThemeMode, systemDark: Boolean, current: MtPalette): MtPalette = when (mode) {
    ThemeMode.LIGHT -> BaseM3ExpressiveLightScheme.toPalette(false)
    ThemeMode.DARK -> BaseM3ExpressiveDarkScheme.toPalette(true)
    ThemeMode.SYSTEM ->
        if (current.scene == DreamScene.YOU) current
        else (if (systemDark) BaseM3ExpressiveDarkScheme else BaseM3ExpressiveLightScheme).toPalette(systemDark)
}

@Composable
fun MTPlayerTheme(palette: MtPalette = rememberMtPalette(), content: @Composable () -> Unit) {
    val (scheme, _) = rememberM3ColorScheme()
    val effectiveScheme = if (palette.isDark == (scheme.background.red < 0.5f)) scheme else palette.toColorScheme()
    val liteStreamColors = remember(effectiveScheme) { effectiveScheme.toLiteStreamExtendedColors() }
    CompositionLocalProvider(
        LocalMtPalette provides palette,
        LocalLiteStreamColors provides liteStreamColors,
    ) {
        MaterialTheme(
            colorScheme = effectiveScheme,
            typography = Typography,
            shapes = MTPlayerShapes,
        ) {
            val pressTint = (if (palette.isDark) Color.White else Color.Black).copy(alpha = 0.06f)
            val tv = false
            val focusRing = effectiveScheme.primary
            val indication = remember(pressTint, focusRing, tv) {
                SoftPressIndication(pressTint, focusRing, if (tv) 1.04f else 1f)
            }
            val rippleConfig = remember(effectiveScheme.primary) {
                androidx.compose.material3.RippleConfiguration(
                    color = effectiveScheme.primary,
                    rippleAlpha = androidx.compose.material.ripple.RippleAlpha(0.10f, 0.08f, 0.06f, 0.12f),
                )
            }
            CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides effectiveScheme.onBackground,
                androidx.compose.foundation.LocalIndication provides indication,
                androidx.compose.material3.LocalRippleConfiguration provides rippleConfig,
                content = content,
            )
        }
    }
}

val LocalAppPalette = androidx.compose.runtime.staticCompositionLocalOf<MtPalette?> { null }

fun playerPaletteFor(app: MtPalette): MtPalette =
    if (app.isDark) app else BaseM3ExpressiveDarkScheme.toPalette(true)

@Composable
fun ForceDarkTheme(content: @Composable () -> Unit) {
    val current = LocalMtPalette.current
    val app = LocalAppPalette.current ?: current
    CompositionLocalProvider(LocalAppPalette provides app) {
        MTPlayerTheme(palette = playerPaletteFor(current), content = content)
    }
}

@Composable
fun AppThemeLayer(content: @Composable () -> Unit) {
    val app = LocalAppPalette.current ?: LocalMtPalette.current
    MTPlayerTheme(palette = app, content = content)
}


/**
 * Material 3 Expressive spring physics tokens (spatial + effects) for app transitions.
 */
object YumeiroMotion {
    private val current: MotionPreset get() = ThemeSettings.motion.value

    fun <T> fastSpatialSpec(preset: MotionPreset = current): FiniteAnimationSpec<T> = when (preset) {
        MotionPreset.M3E_SPRING -> spring(dampingRatio = 0.62f, stiffness = 680f)
        MotionPreset.FLUID_GLIDE -> androidx.compose.animation.core.tween(
            durationMillis = 280,
            easing = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0.92f, 0.25f, 1f),
        )
        MotionPreset.PIXEL_SNAPPY -> spring(dampingRatio = 0.84f, stiffness = 1050f)
    }

    fun <T> defaultSpatialSpec(preset: MotionPreset = current): FiniteAnimationSpec<T> = when (preset) {
        MotionPreset.M3E_SPRING -> spring(dampingRatio = 0.72f, stiffness = 420f)
        MotionPreset.FLUID_GLIDE -> androidx.compose.animation.core.tween(
            durationMillis = 360,
            easing = androidx.compose.animation.core.CubicBezierEasing(0.16f, 1f, 0.3f, 1f),
        )
        MotionPreset.PIXEL_SNAPPY -> spring(dampingRatio = 0.88f, stiffness = 720f)
    }

    fun <T> slowSpatialSpec(preset: MotionPreset = current): FiniteAnimationSpec<T> = when (preset) {
        MotionPreset.M3E_SPRING -> spring(dampingRatio = 0.76f, stiffness = 220f)
        MotionPreset.FLUID_GLIDE -> androidx.compose.animation.core.tween(
            durationMillis = 440,
            easing = androidx.compose.animation.core.CubicBezierEasing(0.16f, 1f, 0.3f, 1f),
        )
        MotionPreset.PIXEL_SNAPPY -> spring(dampingRatio = 0.9f, stiffness = 480f)
    }

    fun <T> fastEffectsSpec(preset: MotionPreset = current): FiniteAnimationSpec<T> = when (preset) {
        MotionPreset.M3E_SPRING -> spring(dampingRatio = 1.0f, stiffness = 3400f)
        MotionPreset.FLUID_GLIDE -> androidx.compose.animation.core.tween(durationMillis = 220)
        MotionPreset.PIXEL_SNAPPY -> androidx.compose.animation.core.tween(durationMillis = 140)
    }

    fun <T> defaultEffectsSpec(preset: MotionPreset = current): FiniteAnimationSpec<T> = when (preset) {
        MotionPreset.M3E_SPRING -> spring(dampingRatio = 1.0f, stiffness = 1600f)
        MotionPreset.FLUID_GLIDE -> androidx.compose.animation.core.tween(durationMillis = 300)
        MotionPreset.PIXEL_SNAPPY -> androidx.compose.animation.core.tween(durationMillis = 190)
    }

    fun staggerDelayMs(preset: MotionPreset = current): Long = when (preset) {
        MotionPreset.M3E_SPRING -> 42L
        MotionPreset.FLUID_GLIDE -> 52L
        MotionPreset.PIXEL_SNAPPY -> 22L
    }
}
