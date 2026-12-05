/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
package dev.asfakul.yumeiro.ui.screens.video

import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import dev.asfakul.yumeiro.player.PlaybackDiagnostics
import dev.asfakul.yumeiro.stream.StreamRepository
import dev.asfakul.yumeiro.ui.theme.LocalAppPalette
import dev.asfakul.yumeiro.ui.theme.LocalMtPalette
import dev.asfakul.yumeiro.ui.theme.m3ExpressiveClickable

@Composable
fun ColumnScope.PortraitPlayerWatchDeck(
    video: VideoItem,
    player: PlayerHandle,
) {
    val context = LocalContext.current
    val appCtx = remember(context) { context.applicationContext }
    val palette = LocalAppPalette.current ?: LocalMtPalette.current
    val session by OnlineSession.state.collectAsStateWithLifecycle()
    val tryingIndex by OnlineSession.tryingIndex.collectAsStateWithLifecycle()
    val marks by OnlineBookmarks.marks.collectAsStateWithLifecycle()
    val downloaderPkg by DownloaderPrefs.selectedPkg.collectAsStateWithLifecycle()
    val fastStart by DownloaderPrefs.fastStart.collectAsStateWithLifecycle()
    val aotEnabled by DownloaderPrefs.aotEnabled.collectAsStateWithLifecycle()
    val aotState by dev.asfakul.yumeiro.stream.AotStreamEngine.state.collectAsStateWithLifecycle()
    val diag by PlaybackDiagnostics.state.collectAsStateWithLifecycle()
    var showCastDialog by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

    LaunchedEffect(Unit) {
        DownloaderPrefs.init(appCtx)
        OnlineBookmarks.ensureLoaded(appCtx)
    }

    val onlineState = session?.takeIf { OnlineSession.isOnline(video) }
    val currentLink = onlineState?.links?.getOrNull(onlineState.linkIndex)
    val detail = onlineState?.detail
    val isSaved = detail?.let { marks["${it.api}|${it.url}"]?.watchLater == true } == true

    val bg = if (palette.isDark) Color(0xFF101218) else Color(0xFFF5F4EF)
    val cardBg = if (palette.isDark) Color(0xFF1A1D26) else Color(0xFFFFFFFF)
    val borderColor = if (palette.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)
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
        item(key = "title", contentType = "title") {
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
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (palette.isDark) Color(0xFF282D38) else Color(0xFFE6E4DC),
                    ) {
                        Text(
                            text = badgeLabel,
                            color = primaryText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
                val epTitle = onlineState?.episodes?.getOrNull(onlineState.index)?.let { ep ->
                    listOfNotNull(ep.season?.let { "S$it" }, ep.episode?.let { "E$it" }, ep.name?.takeIf { it.isNotBlank() }).joinToString(" · ")
                }
                val aotBadge = when {
                    aotState.active && aotState.paused -> "AOT Paused · ${aotState.percent}% (${aotState.cachedMb} MB)"
                    aotState.active -> "AOT · ${aotState.percent}% (${aotState.cachedMb} MB)"
                    else -> null
                }
                val sub = listOfNotNull(
                    epTitle?.takeIf { it.isNotBlank() },
                    currentLink?.name,
                    aotBadge ?: if (fastStart) "500ms fast-start" else null,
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

        // Quick Action Split Buttons: ADM / 1DM · Watchlist · Fast-Start
        item(key = "actions", contentType = "actions") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val dlLabel = when (downloaderPkg) {
                    ExternalDownloader.IN_APP, ExternalDownloader.CHOOSER -> "Ketch / ADM"
                    else -> ExternalDownloader.label(downloaderPkg)
                }
                DeckActionButton(
                    icon = Icons.Outlined.Download,
                    label = dlLabel,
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
                        if (!fastStart) "Fast-Start 500ms buffer enabled" else "Standard 1500ms buffer enabled",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DeckActionButton(
                    icon = if (aotState.active && !aotState.paused) Icons.Outlined.Speed else Icons.Filled.PlayArrow,
                    label = when {
                        aotState.active && aotState.paused -> "Resume AOT (${aotState.percent}%)"
                        aotState.active -> "Pause AOT (${aotState.percent}%)"
                        aotEnabled -> "Start AOT"
                        else -> "AOT Off"
                    },
                    cardBg = cardBg,
                    borderColor = borderColor,
                    primaryText = primaryText,
                    modifier = Modifier.weight(1f),
                ) {
                    if (aotState.active) {
                        dev.asfakul.yumeiro.stream.AotStreamEngine.togglePause()
                        Toast.makeText(
                            context,
                            if (aotState.paused) "Resumed AOT prefetch" else "Paused AOT prefetch",
                            Toast.LENGTH_SHORT,
                        ).show()
                    } else {
                        DownloaderPrefs.setAotEnabled(appCtx, true)
                        val req = StreamRepository.requestFor(video.uri)
                        dev.asfakul.yumeiro.stream.AotStreamEngine.start(appCtx, currentLink?.url ?: video.uri, currentLink?.headers ?: req?.requestHeaders().orEmpty(), title = detail?.name ?: video.title)
                        Toast.makeText(context, "AOT streaming started", Toast.LENGTH_SHORT).show()
                    }
                }
                if (aotState.active) {
                    DeckActionButton(
                        icon = Icons.Outlined.Dns,
                        label = "Stop AOT",
                        cardBg = cardBg,
                        borderColor = borderColor,
                        primaryText = primaryText,
                        modifier = Modifier.weight(0.7f),
                    ) {
                        dev.asfakul.yumeiro.stream.AotStreamEngine.stop()
                        Toast.makeText(context, "Stopped AOT prefetch", Toast.LENGTH_SHORT).show()
                    }
                }
                DeckActionButton(
                    icon = Icons.Outlined.Dns,
                    label = "Cast TV",
                    cardBg = cardBg,
                    borderColor = borderColor,
                    primaryText = primaryText,
                    modifier = Modifier.weight(0.8f),
                ) {
                    showCastDialog = true
                }
                DeckActionButton(
                    icon = Icons.Filled.PlayArrow,
                    label = "VLC / Ext",
                    cardBg = cardBg,
                    borderColor = borderColor,
                    primaryText = primaryText,
                    modifier = Modifier.weight(0.85f),
                ) {
                    val uriStr = currentLink?.url ?: video.uri
                    val req = StreamRepository.requestFor(video.uri)
                    val headers = currentLink?.headers?.takeIf { it.isNotEmpty() } ?: req?.requestHeaders().orEmpty()
                    val subs = req?.subtitles?.map { dev.asfakul.yumeiro.player.ExternalPlayers.Sub(it.url, it.label) }.orEmpty()
                    val installed = dev.asfakul.yumeiro.player.ExternalPlayers.installed(context)
                    val prefPkg = dev.asfakul.yumeiro.player.VideoPrefs.externalApp.value
                    val chosen = dev.asfakul.yumeiro.player.ExternalPlayers.App.entries.firstOrNull { it.pkg == prefPkg && installed.contains(it) }
                        ?: installed.firstOrNull { it == dev.asfakul.yumeiro.player.ExternalPlayers.App.VLC }
                        ?: installed.firstOrNull()
                    val extras = dev.asfakul.yumeiro.player.ExternalPlayers.extras(
                        chosen,
                        detail?.name ?: video.title,
                        player.positionMs().coerceAtLeast(0L),
                        headers,
                        subs,
                        null,
                    )
                    val intent = dev.asfakul.yumeiro.player.ExternalPlayers.toIntent(
                        chosen,
                        android.net.Uri.parse(uriStr),
                        "video/*",
                        extras,
                        customPkg = chosen?.pkg ?: "",
                    )
                    val launched = dev.asfakul.yumeiro.player.ExternalPlayerHost.launch(
                        context,
                        intent,
                        if (chosen == null) "Open in external player (VLC)" else null,
                    ) { }
                    if (!launched) {
                        Toast.makeText(context, "Install VLC or another external video player", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            if (showCastDialog) {
                val req = StreamRepository.requestFor(video.uri)
                DlnaCastSheet(
                    title = detail?.name ?: video.title,
                    activeStreamUrl = currentLink?.url ?: video.uri,
                    activeHeaders = currentLink?.headers ?: req?.requestHeaders().orEmpty(),
                    currentPositionMs = player.positionMs().coerceAtLeast(0L),
                    mirrors = onlineState?.links.orEmpty(),
                    activeMirrorIndex = onlineState?.linkIndex ?: 0,
                    onDismiss = { showCastDialog = false },
                )
            }
        }

        // Live Server Health Indicator
        item(key = "server_health", contentType = "health") {
            val bufSec = (diag.bufferedAheadMs / 1000L).toInt()
            val mbps = if (diag.bitrate > 0) "%.1f Mbps".format(diag.bitrate / 1_000_000.0) else null
            val resLabel = when {
                diag.height >= 2100 -> "4K"
                diag.height >= 1400 -> "1440p"
                diag.height >= 1000 -> "1080p"
                diag.height >= 700 -> "720p"
                diag.height > 0 -> "${diag.height}p"
                else -> null
            }
            val (healthLabel, dotColor) = when {
                diag.error != null -> "Unstable" to Color(0xFFEF4444)
                diag.state == "BUFFERING" && bufSec < 2 -> "Fetching" to Color(0xFFF59E0B)
                diag.state == "BUFFERING" || diag.rebufferCount >= 2 || (diag.firstFrame && bufSec in 1..3) ->
                    "Fair" to Color(0xFFF59E0B)
                diag.state == "READY" || diag.firstFrame -> "Healthy" to Color(0xFF22C55E)
                else -> "Connecting" to Color(0xFF60A5FA)
            }
            val metrics = listOfNotNull(
                resLabel,
                if (diag.isHdr) "HDR10" else null,
                mbps,
                if (diag.firstFrame || bufSec > 0) "+${bufSec}s buf" else null,
                if (diag.rebufferCount > 0) "${diag.rebufferCount} stalls" else if (diag.firstFrame) "0 stalls" else null,
            ).joinToString(" · ")

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, borderColor, RoundedCornerShape(16.dp)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                    Text(
                        text = "Server $healthLabel",
                        color = primaryText,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    if (metrics.isNotBlank()) {
                        Text(
                            text = metrics,
                            color = secondaryText,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Inline Live Server List (highlights whichever server is currently being tried or playing)
        if (onlineState != null && onlineState.links.isNotEmpty()) {
            val visibleLinks = onlineState.links.take(onlineState.shownLinks)
            item(key = "srv_header", contentType = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Outlined.Dns, contentDescription = null, tint = secondaryText, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Servers (${visibleLinks.size})",
                        color = primaryText,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    if (tryingIndex >= 0) {
                        Text(
                            text = "· Switching mirror…",
                            color = if (palette.isDark) Color(0xFFFBBF24) else Color(0xFFB45309),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            itemsIndexed(visibleLinks, key = { idx, link -> "srv_${idx}_${link.url}" }, contentType = { _, _ -> "server_row" }) { idx, link ->
                var latencyMs by remember(link.url) { mutableStateOf<Int?>(null) }
                LaunchedEffect(link.url) {
                    if (idx < 8) {
                        latencyMs = dev.asfakul.yumeiro.online.ArtworkEnricher.probeLatencyMs(link.url, link.headers)
                    }
                }
                val isTrying = idx == tryingIndex
                val isPlaying = idx == onlineState.linkIndex && !isTrying
                val rowBg = when {
                    isTrying -> if (palette.isDark) Color(0xFF2D2516) else Color(0xFFFEF3C7)
                    isPlaying -> if (palette.isDark) Color(0xFF222A22) else Color(0xFFE6EFE5)
                    else -> cardBg
                }
                val rowBorder = when {
                    isTrying -> if (palette.isDark) Color(0xFFF59E0B) else Color(0xFFD97706)
                    isPlaying -> if (palette.isDark) Color(0xFF6EE7B7) else Color(0xFF2F5E39)
                    else -> borderColor
                }
                val accentText = when {
                    isTrying -> if (palette.isDark) Color(0xFFFCD34D) else Color(0xFFB45309)
                    isPlaying -> if (palette.isDark) Color(0xFF86EFAC) else Color(0xFF1F512B)
                    else -> secondaryText
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = rowBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(if (isTrying || isPlaying) 1.5.dp else 1.dp, rowBorder, RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .m3ExpressiveClickable {
                            if (!isPlaying && !isTrying) {
                                OnlineSession.switchSource(appCtx, idx, player.positionMs())
                            }
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = link.name.ifBlank { link.source.ifBlank { "Server ${idx + 1}" } },
                                color = primaryText,
                                fontWeight = if (isPlaying || isTrying) FontWeight.Bold else FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = listOfNotNull(
                                        if (link.isHls) "HLS Adaptive" else if (link.isDash) "DASH" else "Direct",
                                        link.quality.takeIf { it > 0 }?.let { "${it}p" },
                                    ).joinToString(" · "),
                                    color = secondaryText,
                                    fontSize = 11.5.sp,
                                )
                                latencyMs?.let { ms ->
                                    val pingColor = when {
                                        ms < 180 -> Color(0xFF4ADE80)
                                        ms < 450 -> Color(0xFFFBBF24)
                                        else -> Color(0xFFF87171)
                                    }
                                    Text(
                                        text = "${ms} ms",
                                        color = pingColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                        when {
                            isTrying -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = accentText,
                                    )
                                    Text(
                                        text = "Trying",
                                        color = accentText,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            isPlaying -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = "Playing", tint = accentText, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Playing",
                                        color = accentText,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Episodes List (if watching a series)
        if (onlineState != null && onlineState.episodes.size > 1) {
            item(key = "ep_header", contentType = "header") {
                Text(
                    text = "Episodes (${onlineState.episodes.size})",
                    color = primaryText,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            itemsIndexed(onlineState.episodes, contentType = { _, _ -> "episode_row" }) { idx, ep ->
                val isCurrent = idx == onlineState.index
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isCurrent) {
                        if (palette.isDark) Color(0xFF262A34) else Color(0xFFE7E6DF)
                    } else cardBg,
                    modifier = Modifier
                        .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                        .m3ExpressiveClickable { if (!isCurrent) OnlineSession.playEpisode(appCtx, idx) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = if (isCurrent) primaryText else secondaryText,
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
                            Text("Playing", color = primaryText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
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
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        modifier = modifier
                        .clip(RoundedCornerShape(14.dp))
            .m3ExpressiveClickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(vertical = 11.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = label, tint = primaryText, modifier = Modifier.size(17.dp))
            Text(label, color = primaryText, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
