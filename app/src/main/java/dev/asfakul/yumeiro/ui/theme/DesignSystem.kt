/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 * Do not remove or alter this notice.
 */
package dev.asfakul.yumeiro.ui.theme
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.clickable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape

/** Full-page background gradient (cached per palette, drawn once per frame — no allocation). */
@Composable
fun rememberPageBrush(): Brush {
    val p = LocalMtPalette.current
    return remember(p.bgTop, p.bgMid, p.bgBottom) {
        Brush.verticalGradient(0f to p.bgTop, 0.52f to p.bgMid, 1f to p.bgBottom)
    }
}

/**
 * Paints the themed page background ("Ambient" system), aligned to the window (not the
 * composable) so stacked pages / bars line up seamlessly:
 *  - a neutral sumi-ink vertical gradient (no brand hues on the page itself),
 *  - ONE soft ambient glow at the top taken from the artwork of what's playing
 *    ([LocalAmbientColor]; theme accent when nothing plays), echoed faintly lower down,
 *  - a few very faint moon-sky sparkles on dark themes.
 * Everything is built once per size/colour in [drawWithCache]; position is read in the draw phase.
 */
fun Modifier.pageBackground(): Modifier = composed {
    background(LocalMtPalette.current.background)
}

/** Deterministic sparkle positions (same sky on every page → no flicker between screens). */
private fun sparkleField(w: Float, h: Float): List<Triple<Offset, Float, Float>> {
    val rnd = java.util.Random(0x5A4B)
    return List(9) {
        val r = 2.5f + rnd.nextFloat() * 4.5f
        Triple(Offset(rnd.nextFloat() * w, 40f + rnd.nextFloat() * h), r, 0.06f + rnd.nextFloat() * 0.12f)
    }
}

/** Accent → deeper accent signature gradient (single hue family) used for selected states, CTAs and progress. */
@Composable
fun rememberSignatureBrush(): Brush {
    val p = LocalMtPalette.current
    return remember(p.accent, p.accent2) { Brush.linearGradient(listOf(p.accent, p.accent2)) }
}

/** Thin gradient hairline border used on floating glass surfaces (nav bar, mini player). */
@Composable
fun rememberGlassBorder(): Brush {
    val p = LocalMtPalette.current
    return remember(p.outlineVariant) {
        // R19 THEME-1: a plain theme hairline, not a white "glass edge" gradient.
        androidx.compose.ui.graphics.SolidColor(p.outlineVariant)
    }
}

/** Tonal fill used by cards, pills and round buttons (solid since R19 THEME-1; the name is historical). */
fun Modifier.glass(shape: Shape): Modifier = composed { clip(shape).background(LocalMtPalette.current.glass, shape) }

/** Artwork gradient pairs taken from the prototype; chosen deterministically per item. */
@Immutable
data class ArtGradient(val start: Color, val end: Color)

/** Muted, low-saturation placeholder tones (no rainbow) — real artwork is drawn on top. */
val ArtGradients = listOf(
    ArtGradient(Color(0xFF4A5470), Color(0xFF1B1E29)),
    ArtGradient(Color(0xFF6B5A44), Color(0xFF231D16)),
    ArtGradient(Color(0xFF46645C), Color(0xFF16211E)),
    ArtGradient(Color(0xFF5A5C66), Color(0xFF1C1D22)),
    ArtGradient(Color(0xFF6A4E4A), Color(0xFF231A18)),
    ArtGradient(Color(0xFF4A5E6E), Color(0xFF161E24)),
)

fun artGradientFor(key: Any?): ArtGradient {
    val h = (key?.hashCode() ?: 0)
    return ArtGradients[Math.floorMod(h, ArtGradients.size)]
}

/** Shared linear gradient brush for a key (cached). */
@Composable
fun rememberArtBrush(key: Any?): Brush = remember(key) {
    val g = artGradientFor(key)
    Brush.linearGradient(listOf(g.start, g.end))
}

/** Round 44dp glass container for top-bar style icon buttons. */
@Composable
fun GlassCircle(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.glass(CircleShape), contentAlignment = Alignment.Center, content = content)
}

val ChipSelectedColor: Color @Composable @ReadOnlyComposable get() = LocalMtPalette.current.chipSelected
val OnChipSelectedColor: Color @Composable @ReadOnlyComposable get() = LocalMtPalette.current.onChipSelected


/**
 * Soft lavender-to-mint top ambient gradient wash (or plum-to-teal mist in Dark Mode) drawn behind
 * transparent edge-to-edge system bars across Home, Library, Settings, and Search.
 */
fun Modifier.pastelTopWash(isDark: Boolean): Modifier = drawWithCache {
    val base = if (isDark) Color(0xFF101218) else Color(0xFFF3F3EE)
    val leftGlow = if (isDark) Color(0x3DC084FC) else Color(0x78EBB2FA)
    val rightGlow = if (isDark) Color(0x332DD4BF) else Color(0x7291F2E0)
    val w = size.width.coerceAtLeast(1f)
    val h = size.height.coerceAtLeast(1f)
    val leftBrush = Brush.radialGradient(
        colors = listOf(leftGlow, Color.Transparent),
        center = Offset(w * 0.14f, 0f),
        radius = (w * 0.85f).coerceAtLeast(1f),
    )
    val rightBrush = Brush.radialGradient(
        colors = listOf(rightGlow, Color.Transparent),
        center = Offset(w * 0.90f, h * 0.02f),
        radius = (w * 0.80f).coerceAtLeast(1f),
    )
    onDrawBehind {
        drawRect(base)
        drawRect(leftBrush)
        drawRect(rightBrush)
    }
}


/**
 * Soft background-matched scroll feather under the status bar.
 * Invisible at rest (scroll == 0) so the top stays clean; fades in smoothly on scroll
 * so status-bar icons never collide with scrolled app content.
 */
@androidx.compose.runtime.Composable
fun TopScrollFeather(
    visible: Boolean,
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier,
    color: androidx.compose.ui.graphics.Color = androidx.compose.material3.MaterialTheme.colorScheme.background,
) {
    val alpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(220),
        label = "top_scroll_feather",
    )
    if (alpha > 0.01f) {
        androidx.compose.foundation.layout.Box(
            modifier = modifier
                .fillMaxWidth()
                .height(68.dp)
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        0.0f to color.copy(alpha = 0.96f * alpha),
                        0.55f to color.copy(alpha = 0.82f * alpha),
                        1.0f to color.copy(alpha = 0f),
                    )
                )
        )
    }
}

/**
 * High-contrast M3E split rounded-rect button group (Photos | Collections style),
 * replacing nested pill-inside-pill controls throughout the app.
 */
@androidx.compose.runtime.Composable
fun YumeiroSplitButtonGroup(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier,
) {
    val palette = LocalMtPalette.current
    val activeBg = if (palette.isDark) androidx.compose.ui.graphics.Color(0xFFE2E6DC) else androidx.compose.ui.graphics.Color(0xFF2F332B)
    val activeFg = if (palette.isDark) androidx.compose.ui.graphics.Color(0xFF141612) else androidx.compose.ui.graphics.Color.White
    val inactiveBg = if (palette.isDark) androidx.compose.ui.graphics.Color(0xFF24272D) else androidx.compose.ui.graphics.Color(0xFFE4E2DA)
    val inactiveFg = if (palette.isDark) androidx.compose.ui.graphics.Color(0xFFD8DCE3) else androidx.compose.ui.graphics.Color(0xFF242420)

    androidx.compose.foundation.layout.Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
    ) {
        labels.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            val bg by androidx.compose.animation.animateColorAsState(
                targetValue = if (selected) activeBg else inactiveBg,
                label = "split_bg_$idx",
            )
            val fg by androidx.compose.animation.animateColorAsState(
                targetValue = if (selected) activeFg else inactiveFg,
                label = "split_fg_$idx",
            )
            androidx.compose.foundation.layout.Box(
                modifier = androidx.compose.ui.Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                    .background(bg)
                    .clickable { onSelect(idx) },
                contentAlignment = androidx.compose.ui.Alignment.Center,
            ) {
                androidx.compose.material3.Text(
                    text = label,
                    color = fg,
                    fontSize = 12.5.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}
