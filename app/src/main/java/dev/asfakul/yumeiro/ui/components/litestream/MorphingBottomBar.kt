package dev.asfakul.yumeiro.ui.components.litestream

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import dev.asfakul.yumeiro.ui.components.reducedMotion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.animation.core.snap
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.FastRewind
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import dev.asfakul.yumeiro.ui.components.litestream.ScreenRoute
import dev.asfakul.yumeiro.ui.theme.LiteStreamMotion
import dev.asfakul.yumeiro.ui.theme.LocalLiteStreamColors

/**
 * Exact zero-sum 364dp geometry calibrated for 412dp Pixel 8a width:
 * leftW + leftGap + centerW + rightGap + rightW == 364dp ALWAYS.
 */
@Immutable
data class DockSpec(
    val leftW: Float,
    val leftGap: Float,
    val centerW: Float,
    val rightGap: Float,
    val rightW: Float,
    val leftIconMorph: Float,
    val tabPos: Float,
    val opTabs: Float,
    val opTitle: Float,
    val opSearch: Float,
    val opPlayer: Float,
    val rightCast: Float,
    val rightCc: Float,
    val rightMode: RightCapsuleMode,
    val cinema: Boolean
)

enum class RightCapsuleMode { SEARCH, MORE, GEAR, NONE }

/**
 * Exact zero-sum 324dp x 52dp geometry:
 * leftW + leftGap + centerW + rightGap + rightW == 324f ALWAYS.
 */
fun dockSpecFor(route: ScreenRoute): DockSpec = when (route) {
    ScreenRoute.Home -> DockSpec(
        leftW = 0f, leftGap = 0f, centerW = 262f, rightGap = 10f, rightW = 52f,
        leftIconMorph = 0f, tabPos = 0f, opTabs = 1f, opTitle = 0f, opSearch = 0f, opPlayer = 0f,
        rightCast = 0f, rightCc = 0f, rightMode = RightCapsuleMode.SEARCH, cinema = false
    )
    ScreenRoute.Library -> DockSpec(
        leftW = 0f, leftGap = 0f, centerW = 262f, rightGap = 10f, rightW = 52f,
        leftIconMorph = 0f, tabPos = 1f, opTabs = 1f, opTitle = 0f, opSearch = 0f, opPlayer = 0f,
        rightCast = 0f, rightCc = 0f, rightMode = RightCapsuleMode.SEARCH, cinema = false
    )
    ScreenRoute.Search -> DockSpec(
        leftW = 52f, leftGap = 10f, centerW = 262f, rightGap = 0f, rightW = 0f,
        leftIconMorph = 1f, tabPos = 0f, opTabs = 0f, opTitle = 0f, opSearch = 1f, opPlayer = 0f,
        rightCast = 0f, rightCc = 0f, rightMode = RightCapsuleMode.NONE, cinema = false
    )
    is ScreenRoute.Player -> DockSpec(
        leftW = 52f, leftGap = 8f, centerW = 136f, rightGap = 8f, rightW = 120f,
        leftIconMorph = 0f, tabPos = 0f, opTabs = 0f, opTitle = 0f, opSearch = 0f, opPlayer = 1f,
        rightCast = 1f, rightCc = 1f, rightMode = RightCapsuleMode.GEAR, cinema = true
    )
    is ScreenRoute.Detail,
    ScreenRoute.SettingsHub -> DockSpec(
        leftW = 52f, leftGap = 8f, centerW = 204f, rightGap = 8f, rightW = 52f,
        leftIconMorph = 0f, tabPos = 0f, opTabs = 0f, opTitle = 1f, opSearch = 0f, opPlayer = 0f,
        rightCast = 0f, rightCc = 0f, rightMode = RightCapsuleMode.MORE, cinema = false
    )
    is ScreenRoute.SettingsSub -> DockSpec(
        leftW = 52f, leftGap = 10f, centerW = 262f, rightGap = 0f, rightW = 0f,
        leftIconMorph = 0f, tabPos = 0f, opTabs = 0f, opTitle = 1f, opSearch = 0f, opPlayer = 0f,
        rightCast = 0f, rightCc = 0f, rightMode = RightCapsuleMode.NONE, cinema = false
    )
}

fun lerpDockSpec(from: DockSpec, to: DockSpec, fraction: Float): DockSpec {
    val t = fraction.coerceIn(0f, 1f)
    return DockSpec(
        leftW = lerp(from.leftW, to.leftW, t),
        leftGap = lerp(from.leftGap, to.leftGap, t),
        centerW = lerp(from.centerW, to.centerW, t),
        rightGap = lerp(from.rightGap, to.rightGap, t),
        rightW = lerp(from.rightW, to.rightW, t),
        leftIconMorph = lerp(from.leftIconMorph, to.leftIconMorph, t),
        tabPos = lerp(from.tabPos, to.tabPos, t),
        opTabs = lerp(from.opTabs, to.opTabs, t),
        opTitle = lerp(from.opTitle, to.opTitle, t),
        opSearch = lerp(from.opSearch, to.opSearch, t),
        opPlayer = lerp(from.opPlayer, to.opPlayer, t),
        rightCast = lerp(from.rightCast, to.rightCast, t),
        rightCc = lerp(from.rightCc, to.rightCc, t),
        rightMode = if (t < 0.5f) from.rightMode else to.rightMode,
        cinema = if (t < 0.5f) from.cinema else to.cinema
    )
}

@Composable
fun MorphingBottomBar(
    currentRoute: ScreenRoute,
    previousRoute: ScreenRoute?,
    predictiveBackProgress: Float,
    isCompacted: Boolean,
    isHidden: Boolean,
    centerTitle: String,
    searchQuery: String,
    isPlaying: Boolean,
    onSelectTab: (ScreenRoute) -> Unit,
    onBackClick: () -> Unit,
    onSearchClick: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRewindClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onForwardClick: () -> Unit,
    onCastClick: () -> Unit,
    onCcClick: () -> Unit,
    onMoreOrGearClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalLiteStreamColors.current
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.toFloat()
    val fitScale = ((screenWidthDp - 24f) / LiteStreamMotion.DOCK_RAIL_WIDTH_DP).coerceAtMost(1f)
    val dockH = LiteStreamMotion.DOCK_HEIGHT_DP.dp

    val baseSpec = remember(currentRoute) { dockSpecFor(currentRoute) }
    val targetSpec = if (predictiveBackProgress > 0f && previousRoute != null) {
        lerpDockSpec(baseSpec, dockSpecFor(previousRoute), predictiveBackProgress)
    } else {
        baseSpec
    }

    val reduced = reducedMotion()
    val springSpec = remember(reduced) { if (reduced) snap() else LiteStreamMotion.dockSpring<Float>() }
    val dpSpec = remember(reduced) { if (reduced) snap<androidx.compose.ui.unit.Dp>() else LiteStreamMotion.dockSpring() }
    val colorSpec = remember(reduced) { if (reduced) snap<Color>() else LiteStreamMotion.dockSpring() }
    val isScrubbing = predictiveBackProgress > 0f

    val leftW by animateFloatAsState(targetSpec.leftW, if (reduced) snap() else if (isScrubbing) LiteStreamMotion.snappySpring() else springSpec, label = "leftW")
    val leftGap by animateFloatAsState(targetSpec.leftGap, springSpec, label = "leftGap")
    val centerW by animateFloatAsState(targetSpec.centerW, springSpec, label = "centerW")
    val rightGap by animateFloatAsState(targetSpec.rightGap, springSpec, label = "rightGap")
    val rightW by animateFloatAsState(targetSpec.rightW, springSpec, label = "rightW")
    val leftMorph by animateFloatAsState(targetSpec.leftIconMorph, springSpec, label = "leftMorph")
    val tabPos by animateFloatAsState(targetSpec.tabPos, springSpec, label = "tabPos")
    val opTabs by animateFloatAsState(targetSpec.opTabs, springSpec, label = "opTabs")
    val opTitle by animateFloatAsState(targetSpec.opTitle, springSpec, label = "opTitle")
    val opSearch by animateFloatAsState(targetSpec.opSearch, springSpec, label = "opSearch")
    val opPlayer by animateFloatAsState(targetSpec.opPlayer, springSpec, label = "opPlayer")

    val dockScale by animateFloatAsState(
        targetValue = (if (currentRoute.isRootTab && isCompacted && !isScrubbing) LiteStreamMotion.DOCK_SCROLL_COMPACT_SCALE else 1f) * fitScale,
        animationSpec = springSpec,
        label = "dockScale"
    )
    val dockAlpha by animateFloatAsState(if (isHidden) 0f else 1f, springSpec, label = "dockAlpha")
    val dockTranslationY by animateDpAsState(
        targetValue = if (isHidden) 96.dp else if (currentRoute.isRootTab && isCompacted) 4.dp else 0.dp,
        animationSpec = dpSpec,
        label = "dockY"
    )

    val capsuleBg by animateColorAsState(if (targetSpec.cinema) ext.cinemaDockBg else ext.dockPillBg, animationSpec = colorSpec, label = "capsuleBg")
    val capsuleFg by animateColorAsState(if (targetSpec.cinema) Color.White else MaterialTheme.colorScheme.onSurface, animationSpec = colorSpec, label = "capsuleFg")
    val capsuleBorder by animateColorAsState(if (targetSpec.cinema) Color.White.copy(alpha = 0.14f) else ext.dockPillBorder, animationSpec = colorSpec, label = "capsuleBorder")

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 12.dp)
            .graphicsLayer {
                alpha = dockAlpha
                scaleX = dockScale
                scaleY = dockScale
                translationY = dockTranslationY.toPx()
            },
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .width(LiteStreamMotion.DOCK_RAIL_WIDTH_DP.dp)
                .height(dockH),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leftW > 1f) {
                Surface(
                    modifier = Modifier
                        .width(leftW.dp)
                        .height(dockH)
                        .graphicsLayer { alpha = (leftW / 52f).coerceIn(0f, 1f) }
                        .semantics { contentDescription = if (leftMorph > 0.5f) "Close" else "Navigate back" },
                    shape = CircleShape,
                    color = capsuleBg,
                    border = BorderStroke(1.dp, capsuleBorder),
                    shadowElevation = 0.dp,
                    onClick = onBackClick
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        MorphingBackToCloseIcon(progress = leftMorph, tint = capsuleFg, modifier = Modifier.size(22.dp))
                    }
                }
            }

            if (leftGap > 0.5f) Spacer(Modifier.width(leftGap.dp))

            Surface(
                modifier = Modifier
                    .width(centerW.dp)
                    .height(dockH),
                shape = CircleShape,
                color = capsuleBg,
                border = BorderStroke(1.dp, capsuleBorder),
                shadowElevation = 0.dp
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (opTabs > 0.02f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                                .graphicsLayer { alpha = opTabs }
                        ) {
                            val halfWidth = ((centerW - 8f) / 2f).coerceAtLeast(0f)
                            Box(
                                modifier = Modifier
                                    .graphicsLayer { translationX = (halfWidth * tabPos).dp.toPx() }
                                    .width(halfWidth.dp)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            Row(modifier = Modifier.fillMaxSize()) {
                                DockTabItem("Home", tabPos < 0.5f, Icons.Outlined.Home, { onSelectTab(ScreenRoute.Home) }, Modifier.weight(1f))
                                DockTabItem("Library", tabPos >= 0.5f, Icons.Outlined.VideoLibrary, { onSelectTab(ScreenRoute.Library) }, Modifier.weight(1f))
                            }
                        }
                    }

                    if (opTitle > 0.02f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp)
                                .graphicsLayer { alpha = opTitle },
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = centerTitle,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = capsuleFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (opSearch > 0.02f) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp)
                                .graphicsLayer { alpha = opSearch },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = capsuleFg, fontWeight = FontWeight.Medium),
                                cursorBrush = SolidColor(ext.accent),
                                decorationBox = { inner ->
                                    if (searchQuery.isEmpty()) {
                                        Text("Search movies, shows, sources…", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    inner()
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (opPlayer > 0.02f) {
                        val playCorner by animateDpAsState(if (isPlaying) 14.dp else 22.dp, LiteStreamMotion.dockSpring(), label = "playCorner")
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp)
                                .graphicsLayer { alpha = opPlayer },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(modifier = Modifier.size(width = 40.dp, height = 48.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = "Rewind 10 seconds", onClick = onRewindClick), contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.FastRewind, contentDescription = "Rewind 10s", tint = Color.White, modifier = Modifier.size(21.dp))
                            }
                            Surface(
                                modifier = Modifier.size(width = 48.dp, height = 40.dp),
                                shape = RoundedCornerShape(playCorner),
                                color = Color(0xFF7B93F5),
                                onClick = onPlayPauseClick
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                        contentDescription = if (isPlaying) "Pause" else "Play",
                                        tint = Color(0xFF0E1325),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Box(modifier = Modifier.size(width = 40.dp, height = 48.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = "Forward 10 seconds", onClick = onForwardClick), contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.FastForward, contentDescription = "Forward 10s", tint = Color.White, modifier = Modifier.size(21.dp))
                            }
                        }
                    }
                }
            }

            if (rightGap > 0.5f) Spacer(Modifier.width(rightGap.dp))

            if (rightW > 1f) {
                Surface(
                    modifier = Modifier
                        .width(rightW.dp)
                        .height(dockH)
                        .graphicsLayer { alpha = (rightW / 52f).coerceIn(0f, 1f) },
                    shape = CircleShape,
                    color = capsuleBg,
                    border = BorderStroke(1.dp, capsuleBorder),
                    shadowElevation = 0.dp
                ) {
                    if (targetSpec.rightMode == RightCapsuleMode.GEAR && rightW > 96f) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Box(modifier = Modifier.size(width = 36.dp, height = 48.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = "Cast", onClick = onCastClick), contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Cast, contentDescription = "Cast", tint = Color.White, modifier = Modifier.size(19.dp))
                            }
                            Box(modifier = Modifier.size(width = 36.dp, height = 48.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = "Audio and subtitles", onClick = onCcClick), contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.ClosedCaption, contentDescription = "Audio & Subtitles", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                            Box(modifier = Modifier.size(width = 36.dp, height = 48.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = "Player settings", onClick = onMoreOrGearClick), contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Settings, contentDescription = "Player settings", tint = Color.White, modifier = Modifier.size(19.dp))
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = if (targetSpec.rightMode == RightCapsuleMode.SEARCH) "Search" else "More options",
                                ) {
                                    if (targetSpec.rightMode == RightCapsuleMode.SEARCH) onSearchClick()
                                    else onMoreOrGearClick()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (targetSpec.rightMode == RightCapsuleMode.SEARCH) Icons.Outlined.Search else Icons.Outlined.MoreVert,
                                contentDescription = if (targetSpec.rightMode == RightCapsuleMode.SEARCH) "Search" else "More options",
                                tint = capsuleFg,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockTabItem(
    label: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "tabFg"
    )
    Row(
        modifier = modifier
            .fillMaxHeight()
            .semantics {
                this.selected = selected
                this.contentDescription = label
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClickLabel = label,
                onClick = onClick
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
        Text(text = label, color = fg, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun MorphingBackToCloseIcon(progress: Float, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 2.2.dp.toPx()
        val p = progress.coerceIn(0f, 1f)
        drawLine(tint, Offset(lerp(w * 0.48f, w * 0.22f, p), lerp(h * 0.20f, h * 0.22f, p)), Offset(lerp(w * 0.18f, w * 0.78f, p), lerp(h * 0.50f, h * 0.78f, p)), stroke, StrokeCap.Round)
        drawLine(tint, Offset(lerp(w * 0.48f, w * 0.22f, p), lerp(h * 0.80f, h * 0.78f, p)), Offset(lerp(w * 0.18f, w * 0.78f, p), lerp(h * 0.50f, h * 0.22f, p)), stroke, StrokeCap.Round)
        val shaftAlpha = (1f - p * 1.4f).coerceIn(0f, 1f)
        if (shaftAlpha > 0.01f) {
            drawLine(tint.copy(alpha = shaftAlpha), Offset(lerp(w * 0.22f, w * 0.50f, p), h * 0.50f), Offset(lerp(w * 0.82f, w * 0.50f, p), h * 0.50f), stroke, StrokeCap.Round)
        }
    }
}
