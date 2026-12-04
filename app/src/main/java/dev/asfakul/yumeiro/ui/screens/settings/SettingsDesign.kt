/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 * Do not remove or alter this notice.
 */
package dev.asfakul.yumeiro.ui.screens.settings

import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.asfakul.yumeiro.ui.components.AppMessages
import dev.asfakul.yumeiro.ui.screens.extras.Links
import dev.asfakul.yumeiro.ui.theme.BrandGold
import dev.asfakul.yumeiro.ui.theme.GlassFill
import dev.asfakul.yumeiro.ui.theme.LocalMtPalette
import dev.asfakul.yumeiro.ui.theme.SpotifyGreen
import dev.asfakul.yumeiro.ui.theme.TextPrimary
import dev.asfakul.yumeiro.ui.theme.TextSecondary
import dev.asfakul.yumeiro.ui.theme.TextTertiary

/** Thin gold hairline used around premium cards (matches TsukiDialog and the reminder sheet). */
@Composable
internal fun goldHairline(): Brush {
    val p = LocalMtPalette.current
    return Brush.linearGradient(listOf(BrandGold.copy(alpha = if (p.isDark) 0.42f else 0.6f), p.accent.copy(alpha = 0.10f), Color.White.copy(alpha = 0.05f)))
}

/** Rounded square with a soft gradient and a tinted icon: the visual anchor of every category row. */
@Composable
internal fun IconTile(icon: ImageVector, tint: Color, size: Int = 38) {
    Box(
        // Calmer tonal tile: the category tint is kept, but as a quiet wash instead of a glowing chip.
        Modifier.size(size.dp).clip(RoundedCornerShape((size * 0.30f).dp))
            .background(tint.copy(alpha = if (LocalMtPalette.current.isDark) 0.16f else 0.13f)),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size((size * 0.52f).dp)) }
}

/** Small caps label above a group of categories ("WATCH & LISTEN"). */
@Composable
internal fun GroupLabel(text: String, modifier: Modifier = Modifier) {
    // Editorial overline (個性 · MAKE IT YOURS) — the same voice as Home's sections, with a kanji only where it fits.
    val kana = when (text.lowercase()) {
        "make it yours" -> "個性"; "watch & listen" -> "視聴"; "sources & accounts" -> "源"; "system" -> "仕組"
        "help & about" -> "案内"; "permissions" -> "許可"; "clear data" -> "消去"; "follow & support" -> "応援"
        "lock & incognito" -> "鍵"; "on-time alerts" -> "通知"; "anime" -> "アニメ"; "music" -> "音楽"
        "movies & shows" -> "映画"; "use my account" -> "アカウント"
        else -> null
    }
    Text(
        dev.asfakul.yumeiro.ui.components.kanaOverline(kana, text),
        style = dev.asfakul.yumeiro.ui.theme.OverlineStyle,
        maxLines = 1,
        modifier = modifier.padding(start = 4.dp, top = 14.dp, bottom = 8.dp).semantics { heading() },
    )
}

/** A glass card holding a column of rows, with the gold hairline. */
@Composable
internal fun GlassGroup(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        shape = dev.asfakul.yumeiro.ui.theme.Yume.shapeLg, color = GlassFill,
        modifier = modifier.fillMaxWidth().border(1.dp, dev.asfakul.yumeiro.ui.components.rememberMoonHairline(), dev.asfakul.yumeiro.ui.theme.Yume.shapeLg),
    ) { Column(Modifier.padding(vertical = 4.dp)) { content() } }
}

/** One category row: tile, title, summary, optional status chip and a chevron. */
@Composable
internal fun CategoryRow(
    icon: ImageVector, tint: Color, title: String, summary: String, testTag: String,
    status: String? = null, statusOk: Boolean? = null, onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp).testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon, tint)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(summary, color = TextTertiary, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (status != null) {
            Spacer(Modifier.width(8.dp))
            StatusChip(status, statusOk)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = TextTertiary)
    }
}

@Composable
internal fun StatusChip(text: String, ok: Boolean?) {
    val c = when (ok) { true -> SpotifyGreen; false -> dev.asfakul.yumeiro.ui.theme.WarnTone; null -> TextSecondary }
    Surface(shape = RoundedCornerShape(50), color = c.copy(alpha = 0.14f)) {
        Text(text, color = c, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
    }
}

/** Divider indented past the icon tile so rows in a group read as one list. */
@Composable
internal fun RowDivider() {
    Box(Modifier.fillMaxWidth().padding(start = 64.dp, end = 14.dp).height(0.5.dp).background(TextTertiary.copy(alpha = 0.16f)))
}

/** Header shown at the top of a category page: big tile, title and one-line description. */
@Composable
internal fun CategoryHero(icon: ImageVector, tint: Color, title: String, summary: String, kana: String? = null) {
    // A quiet banner: tint wash from the left, a large kanji watermark on the right (the page's
    // Japanese name, e.g. 音 for Audio), the icon tile and a two-line description.
    val p = LocalMtPalette.current
    val shape = dev.asfakul.yumeiro.ui.theme.Yume.shapeLg
    Box(
        Modifier.fillMaxWidth().clip(shape)
            .background(Brush.horizontalGradient(listOf(tint.copy(alpha = if (p.isDark) 0.20f else 0.16f), tint.copy(alpha = 0.04f), Color.Transparent)))
            .border(1.dp, dev.asfakul.yumeiro.ui.components.rememberMoonHairline(), shape)
            .testTag("settings_hero"),
    ) {
        if (kana != null) Text(
            kana, color = tint.copy(alpha = if (p.isDark) 0.16f else 0.20f), fontSize = 64.sp, fontWeight = FontWeight.Black, maxLines = 1,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 14.dp),
        )
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon, tint, size = 48)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f).padding(end = if (kana != null) 40.dp else 0.dp)) {
                Text(title, color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold, lineHeight = 26.sp)
                Spacer(Modifier.height(3.dp))
                Text(summary, color = TextSecondary, fontSize = 13.sp, lineHeight = 18.sp)
            }
        }
    }
}

internal fun copyToClipboard(context: Context, label: String, value: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, value))
    AppMessages.success(context, "Copied")
}

