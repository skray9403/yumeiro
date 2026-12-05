/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
package dev.asfakul.yumeiro.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.asfakul.yumeiro.ui.navigation.BottomNavItem
import dev.asfakul.yumeiro.ui.navigation.bottomNavItems
import dev.asfakul.yumeiro.ui.theme.LocalMtPalette
import dev.asfakul.yumeiro.ui.theme.ThemeSettings
import dev.asfakul.yumeiro.ui.theme.YumeiroMotion

/**
 * Compact, theme-aware, reactive 3-tab floating capsule dock paired with a detached
 * circular Google Photos-style Search FAB on the right.
 */
@Composable
fun YumeiroFloatingDock(
    currentRoute: String,
    onSelectRoute: (String) -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMtPalette.current
    val motion by ThemeSettings.motion.collectAsState()

    // High-contrast elevated Material 3 dock surface with crisp separation from dark backgrounds
    val dockBg = if (palette.isDark) Color(0xFF282D3B) else Color(0xFFFFFFFF)
    val dockBorder = if (palette.isDark) BorderStroke(1.dp, Color(0x33FFFFFF)) else BorderStroke(0.75.dp, Color(0x18000000))
    val fabIconColor = if (palette.isDark) Color(0xFFF3F5FA) else MaterialTheme.colorScheme.onSurface

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 14.dp, start = 16.dp, end = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier
                    .wrapContentWidth()
                    .height(60.dp)
                    .testTag("yumeiro_floating_dock"),
                shape = RoundedCornerShape(999.dp),
                color = dockBg,
                border = dockBorder,
                shadowElevation = if (palette.isDark) 14.dp else 8.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    bottomNavItems.forEach { item ->
                        DockCapsuleItem(
                            item = item,
                            selected = currentRoute == item.route,
                            isDark = palette.isDark,
                            onClick = { onSelectRoute(item.route) },
                        )
                    }
                }
            }

            // Detached circular Search FAB (Google Photos expanding trigger)
            val fabInteraction = remember { MutableInteractionSource() }
            val fabPressed by fabInteraction.collectIsPressedAsState()
            val fabScale by animateFloatAsState(
                targetValue = if (fabPressed) 0.88f else 1f,
                animationSpec = YumeiroMotion.fastSpatialSpec(motion),
                label = "search_fab_scale",
            )
            Surface(
                modifier = Modifier
                    .size(60.dp)
                    .graphicsLayer {
                        scaleX = fabScale
                        scaleY = fabScale
                    }
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = fabInteraction,
                        indication = null,
                        onClick = onOpenSearch,
                    )
                    .testTag("dock_search_fab"),
                shape = CircleShape,
                color = dockBg,
                border = dockBorder,
                shadowElevation = if (palette.isDark) 14.dp else 8.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Universal Search",
                        tint = fabIconColor,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DockCapsuleItem(
    item: BottomNavItem,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
) {
    val motion by ThemeSettings.motion.collectAsState()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = YumeiroMotion.fastSpatialSpec(motion),
        label = "dock_item_scale_${item.route}",
    )

    val activePillBg = MaterialTheme.colorScheme.secondaryContainer
    val activeContentColor = MaterialTheme.colorScheme.onSecondaryContainer
    val inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant

    val pillColor by animateColorAsState(
        targetValue = if (selected) activePillBg else Color.Transparent,
        animationSpec = YumeiroMotion.fastEffectsSpec(motion),
        label = "dock_pill_color_${item.route}",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) activeContentColor else inactiveContentColor,
        animationSpec = YumeiroMotion.fastEffectsSpec(motion),
        label = "dock_content_color_${item.route}",
    )
    val hPad by animateDpAsState(
        targetValue = if (selected) 16.dp else 12.dp,
        animationSpec = YumeiroMotion.defaultSpatialSpec(motion),
        label = "dock_hpad_${item.route}",
    )

    Box(
        modifier = Modifier
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(999.dp))
            .background(pillColor)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = hPad)
            .testTag(item.testTag),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                contentDescription = item.label,
                tint = contentColor,
                modifier = Modifier.size(22.dp),
            )
            AnimatedVisibility(
                visible = selected,
                enter = expandHorizontally(animationSpec = YumeiroMotion.defaultSpatialSpec(motion)) +
                    fadeIn(animationSpec = YumeiroMotion.fastEffectsSpec(motion)),
                exit = shrinkHorizontally(animationSpec = YumeiroMotion.fastSpatialSpec(motion)) +
                    fadeOut(animationSpec = YumeiroMotion.fastEffectsSpec(motion)),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = item.label,
                        color = contentColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
