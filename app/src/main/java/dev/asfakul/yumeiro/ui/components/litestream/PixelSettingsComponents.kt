package dev.asfakul.yumeiro.ui.components.litestream

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.asfakul.yumeiro.ui.theme.LiteStreamMotion
import dev.asfakul.yumeiro.ui.theme.LiteStreamTokens
import dev.asfakul.yumeiro.ui.theme.LocalLiteStreamColors

@Composable
fun PixelSectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = LocalLiteStreamColors.current.accent,
        modifier = modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 8.dp)
    )
}

@Composable
fun PixelGroupedColumn(
    modifier: Modifier = Modifier,
    itemCount: Int,
    itemContent: @Composable (index: Int, shape: RoundedCornerShape) -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(LiteStreamTokens.GroupRowGap)
    ) {
        for (i in 0 until itemCount) {
            itemContent(i, LiteStreamTokens.groupedRowShape(i, itemCount))
        }
    }
}

/**
 * True 1st-party Pixel Android 16 Settings row (matches 1000102819.png):
 * 40dp pastel circular icon badge, 16sp Medium title, 13.5sp subtitle, 16dp H / 14dp V padding.
 */
@Composable
fun PixelSettingNavRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = LocalLiteStreamColors.current.accent,
    iconBg: Color = LocalLiteStreamColors.current.accentSoft,
    badgeText: String? = null,
    shape: RoundedCornerShape,
    onClick: () -> Unit
) {
    val ext = LocalLiteStreamColors.current
    Surface(
        shape = shape,
        color = ext.settingsRowSurface,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(LiteStreamTokens.SettingIconBadgeSize)
                        .clip(CircleShape)
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (badgeText != null) {
                Surface(shape = CircleShape, color = ext.surfaceContainerHigh) {
                    Text(
                        text = badgeText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun PixelSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    shape: RoundedCornerShape,
    onCheckedChange: (Boolean) -> Unit
) {
    val ext = LocalLiteStreamColors.current
    Surface(
        shape = shape,
        color = ext.settingsRowSurface,
        onClick = { onCheckedChange(!checked) },
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                if (!subtitle.isNullOrBlank()) {
                    Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            CompactPixelSwitch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

/**
 * True 1st-party Google Messages / Pixel M3 Switch (50x30dp).
 */
@Composable
fun CompactPixelSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val ext = LocalLiteStreamColors.current
    val trackColor by animateColorAsState(if (checked) ext.accent else ext.surfaceContainerHighest, label = "switchTrack")
    val thumbOffset by animateDpAsState(if (checked) 23.dp else 4.dp, LiteStreamMotion.dockSpring(), label = "switchThumb")
    val thumbSize by animateDpAsState(if (checked) 22.dp else 18.dp, LiteStreamMotion.dockSpring(), label = "switchThumbSize")

    Box(
        modifier = Modifier
            .size(width = LiteStreamTokens.SwitchWidth, height = LiteStreamTokens.SwitchHeight)
            .clip(CircleShape)
            .background(trackColor)
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(thumbSize)
                .clip(CircleShape)
                .background(if (checked) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PixelChipGroupRow(
    title: String,
    subtitle: String? = null,
    options: List<String>,
    selected: String,
    shape: RoundedCornerShape,
    onSelect: (String) -> Unit
) {
    val ext = LocalLiteStreamColors.current
    Surface(shape = shape, color = ext.settingsRowSurface, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                if (!subtitle.isNullOrBlank()) {
                    Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { opt ->
                    CompactM3Chip(label = opt, selected = opt == selected, onClick = { onSelect(opt) })
                }
            }
        }
    }
}

@Composable
fun CompactM3Chip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val ext = LocalLiteStreamColors.current
    val corner by animateDpAsState(if (selected) 17.dp else 10.dp, LiteStreamMotion.dockSpring(), label = "chipCorner")
    Surface(
        modifier = modifier.height(LiteStreamTokens.ChipHeight),
        shape = RoundedCornerShape(corner),
        color = if (selected) MaterialTheme.colorScheme.primary else ext.surfaceContainer,
        border = if (selected) null else BorderStroke(1.dp, ext.outlineSubtle),
        onClick = onClick
    ) {
        Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ConnectedSegmentedBar(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalLiteStreamColors.current
    Row(
        modifier = modifier.fillMaxWidth().height(LiteStreamTokens.ConnectedSegmentHeight),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        options.forEachIndexed { index, label ->
            val isSelected = index == selectedIndex
            val shape = when {
                isSelected -> CircleShape
                index == 0 -> RoundedCornerShape(topStart = 19.dp, bottomStart = 19.dp, topEnd = 6.dp, bottomEnd = 6.dp)
                index == options.lastIndex -> RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 19.dp, bottomEnd = 19.dp)
                else -> RoundedCornerShape(6.dp)
            }
            Surface(
                modifier = Modifier.weight(1f).height(LiteStreamTokens.ConnectedSegmentHeight),
                shape = shape,
                color = if (isSelected) MaterialTheme.colorScheme.primary else ext.surfaceContainerHigh,
                onClick = { onSelect(index) }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun TopFeatherScrim(color: Color = MaterialTheme.colorScheme.surface, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
            .background(Brush.verticalGradient(listOf(color, color.copy(alpha = 0f))))
    )
}

@Composable
fun BottomFeatherScrim(color: Color = MaterialTheme.colorScheme.surface, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .background(Brush.verticalGradient(listOf(color.copy(alpha = 0f), color.copy(alpha = 0.92f), color)))
    )
}
