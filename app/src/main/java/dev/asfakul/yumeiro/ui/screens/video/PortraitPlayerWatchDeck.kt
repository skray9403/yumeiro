/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
package dev.asfakul.yumeiro.ui.screens.video

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.asfakul.yumeiro.data.model.VideoItem
import dev.asfakul.yumeiro.online.OnlineBookmarks
import dev.asfakul.yumeiro.online.OnlineSession
import dev.asfakul.yumeiro.online.download.DownloaderPrefs
import dev.asfakul.yumeiro.online.download.ExternalDownloader
import dev.asfakul.yumeiro.stream.StreamRepository
import dev.asfakul.yumeiro.ui.theme.LocalAppPalette
import dev.asfakul.yumeiro.ui.theme.LocalMtPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColumnScope.PortraitPlayerWatchDeck(
    video: VideoItem,
    player: PlayerHandle,
) {
    val context = LocalContext.current
    val appCtx = remember(context) { context.applicationContext }
    val palette = LocalAppPalette.current ?: LocalMtPalette.current
    val session by OnlineSession.state.collectAsState()
    val marks by OnlineBookmarks.marks.collectAsState()
    val downloaderPkg by DownloaderPrefs.selectedPkg.collectAsState()
    val fastStart by DownloaderPrefs.fastStart.collectAsState()

    var showServerSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        DownloaderPrefs.init(appCtx)
        OnlineBookmarks.ensureLoaded(appCtx)
    }

    val onlineState = session?.takeIf { OnlineSession.isOnline(video) }
    val currentLink = onlineState?.links?.getOrNull(onlineState.linkIndex)
    val detail = onlineState?.detail
    val isSaved = detail?.let { marks["${it.api}|${it.url}"]?.watchLater == true } == true

    val bg = if (palette.isDark) Color(0xFF101218) else Color(0xFFF3F3EE)
    val cardBg = if (palette.isDark) Color(0xFF1B1E27) else Color.White
    val borderColor = if (palette.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
    val primaryText = if (palette.isDark) Color(0xFFF4F6FB) else Color(0xFF191B20)
    val secondaryText = if (palette.isDark) Color(0xFF9BA4B8) else Color(0xFF5C616C)

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .background(bg)
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Title & Source Status
        item(key = "title") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = detail?.name ?: video.title,
                        color = primaryText,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    val badgeLabel = onlineState?.api ?: video.folderName.ifBlank { "Stream" }
                    Surface(shape = CircleShape, color = if (palette.isDark) Color(0x33E5B8D4) else Color(0x225E3850)) {
                        Text(
                            text = badgeLabel,
                            color = if (palette.isDark) Color(0xFFE5B8D4) else Color(0xFF5E3850),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                val epTitle = onlineState?.episodes?.getOrNull(onlineState.index)?.let { ep ->
                    listOfNotNull(ep.season?.let { "S$it" }, ep.episode?.let { "E$it" }, ep.name?.takeIf { it.isNotBlank() }).joinToString(" · ")
                }
                val sub = listOfNotNull(
                    epTitle?.takeIf { it.isNotBlank() },
                    currentLink?.name,
                    if (fastStart) "500ms fast-start" else null,
                ).joinToString(" · ")
                if (sub.isNotBlank()) {
                    Text(sub, color = secondaryText, style = MaterialTheme.typography.bodySmall)
                }
                detail?.plot?.takeIf { it.isNotBlank() }?.let { plot ->
                    Spacer(Modifier.height(4.dp))
                    Text(plot, color = secondaryText, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // Action Bar: Servers · ADM / 1DM Download · Watchlist · Fast-Start
        item(key = "actions") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DeckActionButton(
                    icon = Icons.Outlined.Dns,
                    label = if (onlineState != null) "Servers (${onlineState.links.size})" else "Servers",
                    cardBg = cardBg,
                    borderColor = borderColor,
                    primaryText = primaryText,
                    modifier = Modifier.weight(1f),
                ) {
                    if (onlineState != null && onlineState.links.isNotEmpty()) {
                        showServerSheet = true
                    } else {
                        Toast.makeText(context, "Single stream source active", Toast.LENGTH_SHORT).show()
                    }
                }

                DeckActionButton(
                    icon = Icons.Outlined.Download,
                    label = "ADM / 1DM",
                    cardBg = cardBg,
                    borderColor = borderColor,
                    primaryText = primaryText,
                    modifier = Modifier.weight(1f),
                ) {
                    val req = StreamRepository.requestFor(video.uri)
                    val targetUrl = currentLink?.url ?: video.uri
                    val headers = currentLink?.headers ?: req?.headers.orEmpty()
                    val fileName = ExternalDownloader.fileName(detail?.name ?: video.title, null, currentLink?.isHls == true)
                    val choice = downloaderPkg.ifBlank { ExternalDownloader.CHOOSER }
                    val err = ExternalDownloader.send(context, choice, targetUrl, headers, fileName)
                    Toast.makeText(
                        context,
                        err ?: "Sent to ${ExternalDownloader.label(choice)}",
                        Toast.LENGTH_SHORT,
                    ).show()
                }

                DeckActionButton(
                    icon = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    label = if (isSaved) "Saved" else "Watchlist",
                    cardBg = cardBg,
                    borderColor = borderColor,
                    primaryText = primaryText,
                    modifier = Modifier.weight(1f),
                ) {
                    if (detail != null) {
                        val item = dev.asfakul.yumeiro.online.OnlineItem(
                            name = detail.name,
                            url = detail.url,
                            api = detail.api,
                            posterUrl = detail.posterUrl,
                            posterHeaders = detail.posterHeaders,
                            type = detail.type,
                        )
                        val added = OnlineBookmarks.toggle(appCtx, item)
                        Toast.makeText(context, if (added) "Added to Watchlist" else "Removed from Watchlist", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Watchlist available for online titles", Toast.LENGTH_SHORT).show()
                    }
                }

                DeckActionButton(
                    icon = Icons.Outlined.Speed,
                    label = if (fastStart) "500ms" else "1500ms",
                    cardBg = cardBg,
                    borderColor = borderColor,
                    primaryText = primaryText,
                    modifier = Modifier.weight(1f),
                ) {
                    DownloaderPrefs.setFastStart(appCtx, !fastStart)
                    Toast.makeText(
                        context,
                        if (!fastStart) "Fast-Start 500ms buffer enabled for next stream" else "Standard 1500ms buffer enabled",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        }

        // Episodes List (if watching a series)
        if (onlineState != null && onlineState.episodes.size > 1) {
            item(key = "ep_header") {
                Text(
                    text = "Episodes (${onlineState.episodes.size})",
                    color = primaryText,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            itemsIndexed(onlineState.episodes) { idx, ep ->
                val isCurrent = idx == onlineState.index
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isCurrent) {
                        if (palette.isDark) Color(0xFF2B2130) else Color(0xFFF3E4EE)
                    } else cardBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, borderColor, RoundedCornerShape(18.dp))
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { if (!isCurrent) OnlineSession.playEpisode(appCtx, idx) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = if (isCurrent) Color(0xFFD946EF) else secondaryText,
                            modifier = Modifier.size(18.dp),
                        )
                        Column(Modifier.weight(1f)) {
                            val title = ep.name?.takeIf { it.isNotBlank() } ?: "Episode ${ep.episode ?: (idx + 1)}"
                            Text(title, color = primaryText, fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            ep.season?.let { s ->
                                Text("Season $s · Ep ${ep.episode ?: (idx + 1)}", color = secondaryText, fontSize = 11.sp)
                            }
                        }
                        if (isCurrent) {
                            Text("Playing", color = Color(0xFFD946EF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // Server Switcher Bottom Sheet
    if (showServerSheet && onlineState != null) {
        ModalBottomSheet(
            onDismissRequest = { showServerSheet = false },
            containerColor = Color(0xFF161922),
            contentColor = Color.White,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Switch Stream Server", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text("Tap any mirror to switch instantly at your current position", style = MaterialTheme.typography.bodySmall, color = Color(0xFF9BA4B8))
                Spacer(Modifier.height(4.dp))
                onlineState.links.take(onlineState.shownLinks).forEachIndexed { idx, link ->
                    val active = idx == onlineState.linkIndex
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (active) Color(0x33D946EF) else Color.White.copy(alpha = 0.06f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                showServerSheet = false
                                OnlineSession.switchSource(appCtx, idx, player.positionMs())
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(link.name.ifBlank { link.source }, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    listOfNotNull(
                                        if (link.isHls) "HLS Adaptive" else if (link.isDash) "DASH" else "Direct",
                                        link.quality.takeIf { it > 0 }?.let { "${it}p" },
                                    ).joinToString(" · "),
                                    color = Color(0xFF9BA4B8),
                                    fontSize = 11.5.sp,
                                )
                            }
                            if (active) {
                                Icon(Icons.Filled.Check, contentDescription = "Active", tint = Color(0xFFF0ABFC), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun DeckActionButton(
    icon: ImageVector,
    label: String,
    cardBg: Color,
    borderColor: Color,
    primaryText: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        modifier = modifier
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = label, tint = primaryText, modifier = Modifier.size(19.dp))
            Text(label, color = primaryText, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
