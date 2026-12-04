/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
package dev.asfakul.yumeiro.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.asfakul.yumeiro.ui.navigation.BottomNavItem
import dev.asfakul.yumeiro.ui.navigation.bottomNavItems
import dev.asfakul.yumeiro.ui.theme.LocalMtPalette
import dev.asfakul.yumeiro.ui.theme.ThemeSettings
import dev.asfakul.yumeiro.ui.theme.YumeiroMotion

/**
 * Compact floating capsule bottom bar:
 * - Selected tab expands smoothly with active MotionPreset to show Icon + Label inside a tonal pill.
 * - Unselected tabs collapse cleanly to Icon-only circular targets.
 */
@Composable
fun YumeiroFloatingDock(
    currentRoute: String,
    onSelectRoute: (String) -> Unit,
    modifier: Modifier = Modifier,
    items: List<BottomNavItem> = bottomNavItems,
) {
    val palette = LocalMtPalette.current
    val motion by ThemeSettings.motion.collectAsState()
    val haptic = LocalHapticFeedback.current

    val capsuleBg = if (palette.isDark) Color(0xF21C141C) else Color(0xFF26141E)
    val capsuleBorder = if (palette.isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.09f)
    val activePillBg = if (palette.isDark) Color(0xFF5E3B52) else Color(0xFF623C50)
    val activeContent = Color(0xFFFFF2F8)
    val inactiveContent = Color(0xBFF6DCEA)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 14.dp)
            .testTag("yumeiro_floating_dock"),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = capsuleBg,
            shadowElevation = 14.dp,
            tonalElevation = 0.dp,
            modifier = Modifier
                .height(60.dp)
                .border(1.dp, capsuleBorder, CircleShape),
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .animateContentSize(animationSpec = YumeiroMotion.defaultSpatialSpec(motion)),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { item ->
                    val isSelected = currentRoute == item.route
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()

                    val pressScale by animateFloatAsState(
                        targetValue = if (pressed) 0.92f else 1f,
                        animationSpec = YumeiroMotion.fastSpatialSpec(motion),
                        label = "dockPress",
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.08f else 1f,
                        animationSpec = YumeiroMotion.defaultSpatialSpec(motion),
                        label = "dockIconScale",
                    )
                    val bgColor by animateColorAsState(
                        targetValue = if (isSelected) activePillBg else Color.Transparent,
                        animationSpec = YumeiroMotion.defaultEffectsSpec(motion),
                        label = "dockBg",
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) activeContent else inactiveContent,
                        animationSpec = YumeiroMotion.defaultEffectsSpec(motion),
                        label = "dockTint",
                    )

                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .widthIn(min = 48.dp)
                            .graphicsLayer {
                                scaleX = pressScale
                                scaleY = pressScale
                            }
                            .clip(CircleShape)
                            .background(bgColor, CircleShape)
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                role = Role.Tab,
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (!isSelected) onSelectRoute(item.route)
                            }
                            .padding(horizontal = if (isSelected) 18.dp else 13.dp)
                            .semantics {
                                selected = isSelected
                                contentDescription = item.label
                            }
                            .testTag(item.testTag),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier
                                .size(21.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                },
                        )
                        AnimatedVisibility(
                            visible = isSelected,
                            enter = expandHorizontally(
                                animationSpec = YumeiroMotion.defaultSpatialSpec(motion),
                                expandFrom = Alignment.Start,
                            ) + fadeIn(animationSpec = YumeiroMotion.fastEffectsSpec(motion)),
                            exit = shrinkHorizontally(
                                animationSpec = YumeiroMotion.fastSpatialSpec(motion),
                                shrinkTowards = Alignment.Start,
                            ) + fadeOut(animationSpec = YumeiroMotion.fastEffectsSpec(motion)),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Spacer(Modifier.width(7.dp))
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
        }
    }
}
