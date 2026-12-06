/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
package dev.asfakul.yumeiro.ui.screens.library
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.runtime.mutableStateOf
import coil.request.ImageRequest
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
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
import android.widget.Toast
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import dev.asfakul.yumeiro.online.LetterboxdSync
import dev.asfakul.yumeiro.online.OnlineBookmarks
import kotlinx.coroutines.launch
import dev.asfakul.yumeiro.online.OnlineHistory
import dev.asfakul.yumeiro.online.OnlineItem
import dev.asfakul.yumeiro.online.download.DownloaderPrefs
import dev.asfakul.yumeiro.online.download.ExternalDownloader
import dev.asfakul.yumeiro.ui.theme.LocalMtPalette
import dev.asfakul.yumeiro.ui.theme.m3ExpressiveClickable
import dev.asfakul.yumeiro.ui.theme.YumeiroMotion
import dev.asfakul.yumeiro.ui.theme.ThemeSettings
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedContent
import dev.asfakul.yumeiro.ui.theme.TopScrollFeather
import dev.asfakul.yumeiro.ui.theme.YumeiroSplitButtonGroup
import dev.asfakul.yumeiro.ui.theme.rememberArtBrush

@Composable
fun YumeiroWatchlistScreen(
    onOpenSearch: () -> Unit,
    onSearchTitle: (String) -> Unit = { onOpenSearch() },
    onOpenOnline: () -> Unit = {},
    onOpenDetail: (OnlineItem) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appCtx = remember(context) { context.applicationContext }
    val palette = LocalMtPalette.current
    val listState = rememberLazyListState()
    val scrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 14 }
    }

    val bookmarks by OnlineBookmarks.items.collectAsStateWithLifecycle()
    val history by OnlineHistory.entries.collectAsStateWithLifecycle()
    val downloaderPkg by DownloaderPrefs.selectedPkg.collectAsStateWithLifecycle()
    val lbState by LetterboxdSync.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Watchlist, 1 = Up Next, 2 = Downloader
    var showLetterboxdDialog by remember { mutableStateOf(false) }
    var lbInput by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        OnlineBookmarks.ensureLoaded(appCtx)
        OnlineHistory.ensureLoaded(appCtx)
        DownloaderPrefs.init(appCtx)
        LetterboxdSync.init(appCtx)
    }

    val pageBg = MaterialTheme.colorScheme.background
    val cardBg = if (palette.isDark) Color(0xFF1B1E27) else Color(0xFFFFFFFF)
    val borderColor = if (palette.isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.07f)

    Box(modifier = modifier.fillMaxSize().background(pageBg)) {
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 108.dp + navBottom),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "lib_header") {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp)) {
                    Text(
                        "Library",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        "Watchlist, Letterboxd sync & Ketch / ADM downloads",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item(key = "lib_tabs") {
                YumeiroSplitButtonGroup(
                    labels = listOf("Watchlist (${bookmarks.size})", "Up Next (${history.size})", "Downloader"),
                    selectedIndex = activeTab,
                    onSelect = { activeTab = it },
                )
            }

            when (activeTab) {
                0 -> {
                    item(key = "letterboxd_sync_card") {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = cardBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .clickable {
                                    lbInput = lbState.username
                                    showLetterboxdDialog = true
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(if (palette.isDark) Color(0xFF1F3329) else Color(0xFFD8F3DC)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (lbState.syncing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = if (palette.isDark) Color(0xFF86EFAC) else Color(0xFF1B5E20),
                                        )
                                    } else {
                                        Icon(
                                            Icons.Outlined.Sync,
                                            contentDescription = null,
                                            tint = if (palette.isDark) Color(0xFF86EFAC) else Color(0xFF1B5E20),
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = if (lbState.username.isBlank()) "Sync Letterboxd Watchlist" else "Letterboxd · @${lbState.username}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = when {
                                            lbState.syncing -> "Pulling public watchlist…"
                                            lbState.error != null -> lbState.error!!
                                            lbState.lastCount > 0 -> "${lbState.lastCount} films synced · Tap to edit or refresh"
                                            else -> "Import your public Letterboxd watchlist (no login needed)"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (lbState.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (lbState.username.isNotBlank() && !lbState.syncing) {
                                    TextButton(
                                        onClick = {
                                            scope.launch {
                                                val res = LetterboxdSync.sync(appCtx, lbState.username)
                                                val msg = res.fold(
                                                    onSuccess = { n -> "Synced $n films from Letterboxd" },
                                                    onFailure = { e -> e.message ?: "Letterboxd sync failed" },
                                                )
                                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                    ) {
                                        Text("Sync")
                                    }
                                }
                            }
                        }
                    }
                    if (bookmarks.isEmpty()) {
                        item(key = "empty_wl") {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = cardBg,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Your Watchlist is empty", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Tap Watchlist on any movie or show detail page to track it here.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    } else {
                        val rows = bookmarks.chunked(2)
                        items(rows, key = { row -> row.joinToString("|") { it.key } }) { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                rowItems.forEach { bm ->
                                    var resolvedArt by remember(bm.key, bm.posterUrl) { mutableStateOf(bm.posterUrl) }
                                    if (resolvedArt.isNullOrBlank()) {
                                        LaunchedEffect(bm.key) {
                                            val art = dev.asfakul.yumeiro.online.ArtworkEnricher.enrich(
                                                title = bm.name,
                                                url = bm.url,
                                                existingPoster = bm.posterUrl,
                                                isSeries = false,
                                            )
                                            val picked = art.backdropUrl?.takeIf { it.isNotBlank() }
                                                ?: art.posterUrl?.takeIf { it.isNotBlank() }
                                            if (picked != null) resolvedArt = picked
                                        }
                                    }
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                if (bm.api == LetterboxdSync.API_NAME) onSearchTitle(bm.name)
                                                else onOpenDetail(bm.toItem())
                                            },
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(20.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(1.6f),
                                        ) {
                                            Box(modifier = Modifier.fillMaxSize()) {
                                                val imgUrl = resolvedArt
                                                if (!imgUrl.isNullOrBlank()) {
                                                    val req = remember(imgUrl) {
                                                        ImageRequest.Builder(appCtx)
                                                            .data(imgUrl)
                                                            .size(480, 300)
                                                            .crossfade(false)
                                                            .build()
                                                    }
                                                    AsyncImage(
                                                        model = req,
                                                        contentDescription = bm.name,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize(),
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Movie,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                                        modifier = Modifier.align(Alignment.Center).size(28.dp),
                                                    )
                                                }
                                                Surface(
                                                    onClick = { OnlineBookmarks.remove(appCtx, bm.api, bm.url) },
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.88f),
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(8.dp)
                                                        .size(32.dp),
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Bookmark,
                                                            contentDescription = "Remove from watchlist",
                                                            tint = MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                                            Text(
                                                text = bm.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${bm.api} · ${bm.status.label}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                if (rowItems.size == 1) {
                                    Spacer(Modifier.weight(1f))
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
                                modifier = Modifier.fillMaxWidth(),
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
                                shape = RoundedCornerShape(20.dp),
                                color = cardBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                                                        .clip(RoundedCornerShape(20.dp))
                                    .clickable { onOpenDetail(entry.toItem()) },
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
                                        Surface(shape = CircleShape, color = if (palette.isDark) Color(0xFFE2E6DC) else Color(0xFF2F332B)) {
                                            Icon(
                                                Icons.Filled.PlayArrow,
                                                contentDescription = "Resume",
                                                tint = if (palette.isDark) Color(0xFF141612) else Color.White,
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
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(
                                        Modifier.size(38.dp).clip(CircleShape).background(if (palette.isDark) Color(0xFF2A3142) else Color(0xFFE1E6F2)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Outlined.Download,
                                            contentDescription = null,
                                            tint = if (palette.isDark) Color(0xFFB7C4E3) else Color(0xFF334770),
                                            modifier = Modifier.size(20.dp),
                                        )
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
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (chosen) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else Color.Transparent)
                                            .clickable { DownloaderPrefs.setDownloader(appCtx, pkg) }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal)
                                        if (chosen) Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    }
                                }
                                var customDlPkg by remember(downloaderPkg) { mutableStateOf(if (ExternalDownloader.KNOWN.none { it.pkg == downloaderPkg } && downloaderPkg != ExternalDownloader.IN_APP && downloaderPkg != ExternalDownloader.CHOOSER) downloaderPkg else "") }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedTextField(
                                        value = customDlPkg,
                                        onValueChange = { customDlPkg = it },
                                        label = { Text("Custom downloader package ID") },
                                        placeholder = { Text("e.g. com.linroid.ketch.app.debug") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        enabled = customDlPkg.isNotBlank(),
                                        onClick = {
                                            val pkg = customDlPkg.trim()
                                            DownloaderPrefs.setDownloader(appCtx, pkg)
                                            Toast.makeText(context, "Downloader set to $pkg", Toast.LENGTH_SHORT).show()
                                        },
                                    ) {
                                        Text("Use")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        TopScrollFeather(
            visible = scrolled,
            color = pageBg,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        if (showLetterboxdDialog) {
            AlertDialog(
                onDismissRequest = { showLetterboxdDialog = false },
                title = { Text("Sync Letterboxd Watchlist", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Enter your public Letterboxd username. Yumeiro will import your watchlist films and let you tap any title to search across your installed sources.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = lbInput,
                            onValueChange = { lbInput = it },
                            label = { Text("Letterboxd username") },
                            placeholder = { Text("e.g. davidehrlich") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = lbInput.isNotBlank() && !lbState.syncing,
                        onClick = {
                            val target = lbInput.trim()
                            showLetterboxdDialog = false
                            scope.launch {
                                val res = LetterboxdSync.sync(appCtx, target)
                                val msg = res.fold(
                                    onSuccess = { n -> "Synced $n films from @$target" },
                                    onFailure = { e -> e.message ?: "Letterboxd sync failed" },
                                )
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                    ) {
                        Text("Sync now")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showLetterboxdDialog = false }) {
                        Text("Cancel")
                    }
                },
            )
        }
    }
}
