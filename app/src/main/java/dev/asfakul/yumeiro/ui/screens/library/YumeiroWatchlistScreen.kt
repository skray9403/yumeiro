/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
package dev.asfakul.yumeiro.ui.screens.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import dev.asfakul.yumeiro.online.OnlineBookmarks
import dev.asfakul.yumeiro.online.OnlineHistory
import dev.asfakul.yumeiro.online.OnlineSession
import dev.asfakul.yumeiro.online.download.DownloaderPrefs
import dev.asfakul.yumeiro.online.download.ExternalDownloader
import dev.asfakul.yumeiro.ui.theme.LocalMtPalette
import dev.asfakul.yumeiro.ui.theme.pastelTopWash
import dev.asfakul.yumeiro.ui.theme.rememberArtBrush

@Composable
fun YumeiroWatchlistScreen(
    onOpenSearch: () -> Unit,
    onOpenOnline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appCtx = remember(context) { context.applicationContext }
    val palette = LocalMtPalette.current

    val bookmarks by OnlineBookmarks.items.collectAsState()
    val history by OnlineHistory.entries.collectAsState()
    val downloaderPkg by DownloaderPrefs.selectedPkg.collectAsState()

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Watchlist, 1 = Up Next, 2 = ADM Hook

    LaunchedEffect(Unit) {
        OnlineBookmarks.ensureLoaded(appCtx)
        OnlineHistory.ensureLoaded(appCtx)
        DownloaderPrefs.init(appCtx)
    }

    val cardBg = if (palette.isDark) Color(0xFF1B1E27) else Color.White.copy(alpha = 0.94f)
    val pillBg = if (palette.isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.78f)
    val borderColor = if (palette.isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.06f)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .pastelTopWash(palette.isDark)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "lib_header") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Library", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "Watchlist, episode tracking & ADM downloads",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(pillBg)
                        .border(1.dp, borderColor, CircleShape)
                        .clickable(onClick = onOpenSearch),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = "Search", modifier = Modifier.size(20.dp))
                }
            }
        }

        item(key = "lib_tabs") {
            val tabs = listOf("Watchlist (${bookmarks.size})", "Up Next (${history.size})", "ADM Hook")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(pillBg)
                    .border(1.dp, borderColor, CircleShape)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                tabs.forEachIndexed { idx, label ->
                    val selected = activeTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(
                                if (selected) {
                                    if (palette.isDark) Color(0xFFF0D0E4) else Color(0xFF26141E)
                                } else Color.Transparent
                            )
                            .clickable { activeTab = idx }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) {
                                if (palette.isDark) Color(0xFF2A1121) else Color.White
                            } else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        when (activeTab) {
            0 -> {
                if (bookmarks.isEmpty()) {
                    item(key = "empty_wl") {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = cardBg,
                            modifier = Modifier.fillMaxWidth().border(1.dp, borderColor, RoundedCornerShape(24.dp)),
                        ) {
                            Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Your Watchlist is empty", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Tap the bookmark icon on any movie or show on Home or Universal Search to track it here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(bookmarks, key = { it.key }) { bm ->
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = cardBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, borderColor, RoundedCornerShape(22.dp))
                                .clip(RoundedCornerShape(22.dp))
                                .clickable {
                                    OnlineSession.open(appCtx, bm.toItem()) { onOpenOnline() }
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    Modifier.size(58.dp).clip(RoundedCornerShape(16.dp)).background(rememberArtBrush(bm.key)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (!bm.posterUrl.isNullOrBlank()) {
                                        AsyncImage(model = bm.posterUrl, contentDescription = bm.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    } else {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White)
                                    }
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(bm.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${bm.api} · ${bm.status.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(
                                    imageVector = Icons.Filled.Bookmark,
                                    contentDescription = "Remove",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clickable { OnlineBookmarks.remove(appCtx, bm.api, bm.url) },
                                )
                            }
                        }
                    }
                }
            }
            1 -> {
                if (history.isEmpty()) {
                    item(key = "empty_hist") {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = cardBg,
                            modifier = Modifier.fillMaxWidth().border(1.dp, borderColor, RoundedCornerShape(24.dp)),
                        ) {
                            Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("No tracked episodes yet", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Episodes and movies you watch automatically appear here with resume progress.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(history, key = { it.key }) { entry ->
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = cardBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, borderColor, RoundedCornerShape(22.dp))
                                .clip(RoundedCornerShape(22.dp))
                                .clickable {
                                    OnlineSession.open(appCtx, entry.toItem()) { onOpenOnline() }
                                },
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Column(Modifier.weight(1f)) {
                                        Text(entry.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${entry.episodeLabel ?: "Movie"} · ${entry.api} · ${(entry.fraction * 100).toInt()}%",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Surface(shape = CircleShape, color = if (palette.isDark) Color(0xFFF0D0E4) else Color(0xFF26141E)) {
                                        Icon(
                                            Icons.Filled.PlayArrow,
                                            contentDescription = "Resume",
                                            tint = if (palette.isDark) Color(0xFF2A1121) else Color.White,
                                            modifier = Modifier.padding(7.dp).size(18.dp),
                                        )
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { entry.fraction.coerceIn(0.05f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                                )
                            }
                        }
                    }
                }
            }
            else -> {
                item(key = "adm_hook_card") {
                    val installedApps = remember(appCtx) { ExternalDownloader.installed(appCtx) }
                    val options = remember(installedApps) {
                        buildList {
                            add(ExternalDownloader.CHOOSER to "Ask each time (Android chooser)")
                            installedApps.forEach { add(it.pkg to "${it.label} (Installed)") }
                            ExternalDownloader.KNOWN.filter { k -> installedApps.none { it.pkg == k.pkg } }.forEach {
                                add(it.pkg to "${it.label} (Install from Play Store)")
                            }
                            add(ExternalDownloader.IN_APP to "Yumeiro built-in")
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = cardBg,
                        modifier = Modifier.fillMaxWidth().border(1.dp, borderColor, RoundedCornerShape(24.dp)),
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    Modifier.size(38.dp).clip(CircleShape).background(Color(0xFFDBE5FF)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Outlined.Download, contentDescription = null, tint = Color(0xFF1B408C), modifier = Modifier.size(20.dp))
                                }
                                Column {
                                    Text("Video Downloader Hook", fontWeight = FontWeight.Bold)
                                    Text(
                                        "Active: ${ExternalDownloader.label(downloaderPkg)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            options.forEach { (pkg, label) ->
                                val chosen = downloaderPkg == pkg
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (chosen) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else Color.Transparent)
                                        .clickable { DownloaderPrefs.setDownloader(appCtx, pkg) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal)
                                    if (chosen) Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
