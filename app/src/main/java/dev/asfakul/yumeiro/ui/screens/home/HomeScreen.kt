/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package dev.asfakul.yumeiro.ui.screens.home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import dev.asfakul.yumeiro.online.LocalTraktSync
import dev.asfakul.yumeiro.online.TmdbTracker
import dev.asfakul.yumeiro.online.HomeFeedCache

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.app.Activity
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import dev.asfakul.yumeiro.data.model.AudioTrack
import dev.asfakul.yumeiro.data.model.StorageStats
import dev.asfakul.yumeiro.data.model.VideoItem
import dev.asfakul.yumeiro.online.ExtensionManager
import dev.asfakul.yumeiro.online.OnlineBookmarks
import dev.asfakul.yumeiro.online.OnlineHistory
import dev.asfakul.yumeiro.online.OnlineItem
import dev.asfakul.yumeiro.online.OnlineRepository
import dev.asfakul.yumeiro.online.OnlineRow
import dev.asfakul.yumeiro.online.LocalCatalog
import dev.asfakul.yumeiro.online.DiscoveryEngine
import dev.asfakul.yumeiro.online.OnlineSession
import dev.asfakul.yumeiro.online.TasteProfileStore
import androidx.compose.material3.FilterChip
import dev.asfakul.yumeiro.ui.theme.LocalMtPalette
import dev.asfakul.yumeiro.ui.theme.TopScrollFeather
import dev.asfakul.yumeiro.ui.theme.m3ExpressiveClickable
import dev.asfakul.yumeiro.ui.theme.rememberArtBrush
import kotlinx.coroutines.delay

data class ResumeVideo(
    val id: String,
    val title: String,
    val progress: Float,
    val subtitle: String = "",
)

enum class HomeShortcut(val label: String) {
    VIDEOS("Videos"),
    LIVE("Live TV"),
    LIBRARY("Library"),
    SETTINGS("Settings"),
}

internal fun yumixTileLabel(extensions: Int, sources: Int): String = "Streams"

@Composable
fun rememberGreeting(): String = dev.asfakul.yumeiro.ui.components.greetingForNow()

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, onSeeAll: (() -> Unit)? = null) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (onSeeAll != null) {
            TextButton(onClick = onSeeAll) { Text("See all") }
        }
    }
}

@Composable
fun HomeScreen(
    stats: StorageStats,
    allTracks: List<AudioTrack> = emptyList(),
    recentlyPlayed: List<AudioTrack> = emptyList(),
    mostPlayed: List<AudioTrack> = emptyList(),
    recentVideos: List<VideoItem>,
    selectedTrack: AudioTrack? = null,
    onTrackClick: (AudioTrack, List<AudioTrack>) -> Unit = { _, _ -> },
    onTrackOptionsClick: (AudioTrack) -> Unit = {},
    onVideoClick: (VideoItem, List<VideoItem>) -> Unit,
    onToggleFavorite: (String) -> Unit = {},
    onToggleVideoFavorite: (String) -> Unit = {},
    onVideoOptionsClick: (VideoItem) -> Unit = {},
    onRescanClick: () -> Unit,
    onNavigateToMusic: () -> Unit = {},
    onNavigateToVideos: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onOpenLive: () -> Unit = onNavigateToLibrary,
    onOpenSources: () -> Unit = onNavigateToSettings,
    onOpenOnline: () -> Unit = onOpenSources,
    onOpenSearch: () -> Unit = onOpenOnline,
    onSearchTitle: (String) -> Unit = { onOpenSearch() },
    onOpenDetail: (OnlineItem) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appCtx = remember(context) { context.applicationContext }
    val palette = LocalMtPalette.current
    val listState = rememberLazyListState()

    val extSnap by ExtensionManager.state.collectAsStateWithLifecycle()
    val bookmarks by OnlineBookmarks.items.collectAsStateWithLifecycle()
    val history by OnlineHistory.entries.collectAsStateWithLifecycle()

    var onlineRows by remember { mutableStateOf(HomeFeedCache.load(appCtx)) }
    var sourcesReady by remember { mutableStateOf(ExtensionManager.providers().isNotEmpty()) }
    var loadingFeed by remember { mutableStateOf(onlineRows.isEmpty()) }
    var airingDrops by remember { mutableStateOf<List<TmdbTracker.AiringDrop>>(emptyList()) }
    val taste by TasteProfileStore.state.collectAsStateWithLifecycle()
    var selectedFilter by remember { mutableStateOf(DiscoveryEngine.HomeFilter.ALL) }
    var filteredItems by remember { mutableStateOf<List<OnlineItem>>(emptyList()) }
    var loadingFilter by remember { mutableStateOf(false) }
    var becauseYouWatched by remember { mutableStateOf<List<OnlineItem>>(emptyList()) }
    var publicDomainClassics by remember { mutableStateOf<List<OnlineItem>>(emptyList()) }

    LaunchedEffect(Unit) {
        OnlineBookmarks.ensureLoaded(appCtx)
        OnlineHistory.ensureLoaded(appCtx)
        ExtensionManager.ensureLoaded(appCtx)
        sourcesReady = true
        TasteProfileStore.init(appCtx)
        DiscoveryEngine.init(appCtx)
        LocalTraktSync.init(appCtx)
        publicDomainClassics = DiscoveryEngine.fetchPublicDomainClassics()
        airingDrops = TmdbTracker.fetchAiringDrops(appCtx)
    }

    LaunchedEffect(selectedFilter) {
        if (selectedFilter == DiscoveryEngine.HomeFilter.ALL) {
            filteredItems = emptyList()
            loadingFilter = false
        } else {
            loadingFilter = true
            filteredItems = DiscoveryEngine.fetchFilteredShelf(appCtx, selectedFilter)
            loadingFilter = false
        }
    }

    val seedTitle = remember(history, taste.recentLikedTitles) {
        taste.recentLikedTitles.firstOrNull() ?: history.firstOrNull()?.name
    }
    LaunchedEffect(seedTitle) {
        becauseYouWatched = if (!seedTitle.isNullOrBlank()) {
            DiscoveryEngine.fetchBecauseYouWatched(appCtx, seedTitle)
        } else emptyList()
    }

    LaunchedEffect(sourcesReady, extSnap.installed.size) {
        if (!sourcesReady) return@LaunchedEffect
        val apis = ExtensionManager.providers()
        if (apis.isEmpty()) {
            onlineRows = emptyList()
            loadingFeed = false
            return@LaunchedEffect
        }
        loadingFeed = true
        val collected = mutableListOf<OnlineRow>()
        apis.take(3).forEach { api ->
            runCatching {
                val rows = OnlineRepository.home(api)
                val valid = rows.filter { it.items.isNotEmpty() }.take(3)
                collected.addAll(valid)
                onlineRows = collected.toList()
                LocalCatalog.indexAll(appCtx, valid.flatMap { it.items })
            }
        }
        if (collected.isNotEmpty()) {
            HomeFeedCache.save(appCtx, collected)
        }
        loadingFeed = false
    }

    val allFeedItems = remember(onlineRows, bookmarks) {
        onlineRows.flatMap { it.items }.ifEmpty { bookmarks.map { it.toItem() } }.distinctBy { it.key }
    }
    val heroItems = remember(allFeedItems) { allFeedItems.take(6) }

    val pageBg = MaterialTheme.colorScheme.background
    val heroScrolledOut by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 380 }
    }

    // Light status-bar icons while the full-bleed dark hero banner is under the status bar.
    val activity = context as? Activity
    LaunchedEffect(heroScrolledOut, heroItems.isNotEmpty(), palette.isDark) {
        activity?.window?.let { win ->
            val ctrl = WindowCompat.getInsetsController(win, win.decorView)
            ctrl.isAppearanceLightStatusBars = if (heroItems.isNotEmpty() && !heroScrolledOut) {
                false
            } else {
                !palette.isDark
            }
        }
    }
    DisposableEffect(palette.isDark) {
        onDispose {
            activity?.window?.let { win ->
                WindowCompat.getInsetsController(win, win.decorView).isAppearanceLightStatusBars = !palette.isDark
            }
        }
    }

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Box(modifier = modifier.fillMaxSize().background(pageBg)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 124.dp + navBarBottom),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            // 1. 1:1 Google TV Full-Bleed Edge-to-Edge Hero Banner (top, left, right)
            if (heroItems.isNotEmpty()) {
                item(key = "gtv_hero", contentType = "hero") {
                    GoogleTvHeroCarousel(
                        items = heroItems,
                        pageBg = pageBg,
                        onOpenDetail = { item ->
                            OnlineSession.prefetchItem(appCtx, item)
                            onOpenDetail(item)
                        },
                    )
                }
            } else if (!sourcesReady || loadingFeed) {
                item(key = "hero_loading", contentType = "loading") {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(360.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else {
                item(key = "empty_sources", contentType = "empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 96.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            Icons.Outlined.Extension,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(44.dp),
                        )
                        Text(
                            "No streaming sources yet",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "Add a CloudStream, Stremio, or Aniyomi source in Settings to load posters and recommendations here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onOpenSources,
                            shape = CircleShape,
                        ) {
                            Text("Open Sources")
                        }
                    }
                }
            }

            // 1b. Trakt / TMDB / Cinemeta Genre & Language Filter Chips
            item(key = "genre_lang_chips", contentType = "chips") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(DiscoveryEngine.HomeFilter.entries, key = { it.name }, contentType = { "filter_chip" }) { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter.label) },
                        )
                    }
                }
            }
            if (selectedFilter != DiscoveryEngine.HomeFilter.ALL) {
                item(key = "filtered_discovery_shelf", contentType = "shelf") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        GoogleTvShelfHeader(title = "${selectedFilter.label} Picks", onMore = onOpenSearch)
                        if (loadingFilter && filteredItems.isEmpty()) {
                            Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(modifier = Modifier.size(28.dp))
                            }
                        } else if (filteredItems.isNotEmpty()) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(filteredItems.take(20), key = { "flt_${it.key}" }, contentType = { "poster" }) { item ->
                                    GoogleTvPosterCard(
                                        item = item,
                                        onClick = { onSearchTitle(item.name) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Continue watching shelf (online history)
            if (history.isNotEmpty()) {
                item(key = "continue_online", contentType = "continue_shelf") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        GoogleTvShelfHeader(title = "Continue watching", onMore = onNavigateToLibrary)
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(history.take(10), key = { it.key }, contentType = { "continue_card" }) { entry ->
                                val item = entry.toItem()
                                Column(
                                    modifier = Modifier
                                        .width(156.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            OnlineSession.prefetchItem(appCtx, item)
                                            onOpenDetail(item)
                                        },
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1.6f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(rememberArtBrush(entry.key)),
                                    ) {
                                        if (!entry.posterUrl.isNullOrBlank()) {
                                            val cwReq = remember(entry.posterUrl) {
                                                ImageRequest.Builder(appCtx)
                                                    .data(entry.posterUrl)
                                                    .size(480, 270)
                                                    .crossfade(false)
                                                    .build()
                                            }
                                            AsyncImage(
                                                model = cwReq,
                                                contentDescription = entry.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                        var showCwMenu by remember(entry.key) { mutableStateOf(false) }
                                        Box(modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)) {
                                            Surface(
                                                onClick = { showCwMenu = true },
                                                shape = CircleShape,
                                                color = Color(0xAA0D0F14),
                                                modifier = Modifier.size(26.dp),
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(Icons.Filled.MoreVert, contentDescription = "Options", tint = Color.White, modifier = Modifier.size(15.dp))
                                                }
                                            }
                                            DropdownMenu(expanded = showCwMenu, onDismissRequest = { showCwMenu = false }) {
                                                DropdownMenuItem(
                                                    text = { Text("Mark as watched") },
                                                    onClick = {
                                                        showCwMenu = false
                                                        LocalTraktSync.markWatched(
                                                            appCtx,
                                                            title = entry.name,
                                                            isTv = !entry.episodeData.isNullOrBlank(),
                                                            posterUrl = entry.posterUrl,
                                                            epCode = entry.episodeLabel,
                                                            watched = true,
                                                        )
                                                        OnlineHistory.remove(appCtx, entry.api, entry.url)
                                                    },
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Remove from row") },
                                                    onClick = {
                                                        showCwMenu = false
                                                        OnlineHistory.remove(appCtx, entry.api, entry.url)
                                                    },
                                                )
                                            }
                                        }
                                        val remMin = ((entry.durationMs - entry.positionMs) / 60_000L).coerceAtLeast(0L)
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = Color(0xCC0D0F14),
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(end = 6.dp, bottom = 10.dp),
                                        ) {
                                            Text(
                                                text = if (remMin > 0L) "▶ ${remMin}m left" else "▶ Resume",
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { entry.fraction.coerceIn(0.05f, 1f) },
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .height(4.dp),
                                        )
                                    }
                                    Text(
                                        text = entry.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = entry.episodeLabel ?: entry.api,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2b. Because you watched... (Trakt / TMDB / Cinemeta)
            if (becauseYouWatched.isNotEmpty() && !seedTitle.isNullOrBlank()) {
                item(key = "because_you_watched", contentType = "shelf") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        GoogleTvShelfHeader(title = "Because you watched $seedTitle", onMore = onOpenSearch)
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(becauseYouWatched.take(15), key = { "byw_${it.key}" }, contentType = { "poster" }) { item ->
                                GoogleTvPosterCard(item = item, onClick = { onSearchTitle(item.name) })
                            }
                        }
                    }
                }
            }

            // 3. Google TV Top picks (ranked by Real Taste Profile) & extension shelves
            onlineRows.forEachIndexed { idx, row ->
                val shelfItems = if (idx == 0) DiscoveryEngine.rankForUser(appCtx, row.items) else row.items
                item(key = "shelf_${idx}_${row.api}_${row.title}", contentType = "shelf") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        GoogleTvShelfHeader(
                            title = if (idx == 0) "Top picks for you" else row.title.ifBlank { row.api },
                            onMore = onOpenOnline,
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(shelfItems.take(15), key = { "${idx}_${it.key}" }, contentType = { "poster" }) { item ->
                                GoogleTvPosterCard(
                                    item = item,
                                    onClick = {
                                        OnlineSession.prefetchItem(appCtx, item)
                                        onOpenDetail(item)
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // 3b. Public Domain Movies / Internet Archive Classics
            if (publicDomainClassics.isNotEmpty()) {
                item(key = "public_domain_classics", contentType = "shelf") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        GoogleTvShelfHeader(title = "Public Domain Classics", onMore = onOpenSearch)
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(publicDomainClassics.take(15), key = { "pd_${it.key}" }, contentType = { "poster" }) { item ->
                                GoogleTvPosterCard(item = item, onClick = { onSearchTitle(item.name) })
                            }
                        }
                    }
                }
            }

            // 4. Local device videos (if any)
            if (recentVideos.isNotEmpty()) {
                item(key = "local_videos", contentType = "local_shelf") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        GoogleTvShelfHeader(title = "On this device", onMore = onNavigateToVideos)
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(recentVideos.take(10), key = { it.id }, contentType = { "local_card" }) { v ->
                                val progress = if (v.durationMs > 0) (v.playbackPositionMs.toFloat() / v.durationMs.toFloat()).coerceIn(0f, 1f) else 0f
                                Column(
                                    modifier = Modifier
                                        .width(156.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onVideoClick(v, recentVideos) },
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1.6f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(rememberArtBrush(v.id)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
                                        if (progress > 0.02f) {
                                            LinearProgressIndicator(
                                                progress = { progress },
                                                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(4.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = v.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Soft scroll feather under status bar once scrolled past hero
        TopScrollFeather(
            visible = heroScrolledOut,
            color = pageBg,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

@Composable
private fun GoogleTvHeroCarousel(
    items: List<OnlineItem>,
    pageBg: Color,
    onOpenDetail: (OnlineItem) -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { items.size })

    LaunchedEffect(pagerState.pageCount) {
        if (pagerState.pageCount <= 1) return@LaunchedEffect
        while (true) {
            delay(6500L)
            val next = (pagerState.currentPage + 1) % pagerState.pageCount
            pagerState.animateScrollToPage(next)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(500.dp),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val item = items[page]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .m3ExpressiveClickable { onOpenDetail(item) },
            ) {
                var heroArt by remember(item.key) { mutableStateOf(dev.asfakul.yumeiro.online.ArtworkEnricher.Art(posterUrl = item.posterUrl)) }
                var logoFailed by remember(item.key) { mutableStateOf(false) }
                LaunchedEffect(item.key) {
                    heroArt = dev.asfakul.yumeiro.online.ArtworkEnricher.enrich(
                        title = item.name,
                        url = item.url,
                        existingPoster = item.posterUrl,
                        isSeries = item.type?.contains("series", ignoreCase = true) == true,
                    )
                }
                val resolvedHeroImg = heroArt.backdropUrl?.takeIf { it.isNotBlank() }
                    ?: heroArt.posterUrl?.takeIf { it.isNotBlank() }
                    ?: item.posterUrl
                // Full-bleed edge-to-edge poster/backdrop (top, left, right)
                Box(modifier = Modifier.fillMaxSize().background(rememberArtBrush(item.key)))
                if (!resolvedHeroImg.isNullOrBlank()) {
                    val heroAppCtx = LocalContext.current.applicationContext
                    val heroReq = remember(resolvedHeroImg) {
                        ImageRequest.Builder(heroAppCtx)
                            .data(resolvedHeroImg)
                            .size(1080, 720)
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = heroReq,
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Top status-bar scrim + high-contrast dark bottom scrim so title, meta, Watch pill & dots
                // stay 100% legible in both Light and Dark modes (matching Google TV hero contrast).
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.45f),
                                0.22f to Color.Transparent,
                                0.46f to Color(0xFF0E1015).copy(alpha = 0.35f),
                                0.74f to Color(0xFF0E1015).copy(alpha = 0.84f),
                                0.94f to Color(0xFF0E1015).copy(alpha = 0.95f),
                                1.0f to Color(0xFF0E1015),
                            )
                        )
                )

                // Left-aligned Google TV hero typography & Watch pill
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val isCatalog = dev.asfakul.yumeiro.online.CatalogResolver.isCatalogOnly(item.api)
                    Text(
                        text = if (isCatalog) "WATCHLIST · ${item.api.uppercase()}" else item.api.uppercase(),
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                    )
                    val logoUrl = heroArt.clearLogoUrl?.takeIf { it.isNotBlank() && !logoFailed }
                    if (logoUrl != null) {
                        val logoAppCtx = LocalContext.current.applicationContext
                        val logoReq = remember(logoUrl) {
                            ImageRequest.Builder(logoAppCtx)
                                .data(logoUrl)
                                .size(640, 200)
                                .crossfade(false)
                                .build()
                        }
                        AsyncImage(
                            model = logoReq,
                            contentDescription = item.name,
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.CenterStart,
                            onError = { logoFailed = true },
                            modifier = Modifier.height(64.dp).fillMaxWidth(0.75f),
                        )
                    } else {
                        Text(
                            text = item.name,
                            color = Color.White,
                            fontSize = 34.sp,
                            lineHeight = 38.sp,
                            fontWeight = FontWeight.Light,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    val meta = listOfNotNull(
                        item.type?.takeIf { it.isNotBlank() },
                        item.quality?.takeIf { it.isNotBlank() },
                        item.score?.takeIf { it > 0 }?.let { "★ ${"%.1f".format(it)}" },
                    ).joinToString(" · ")
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            color = Color.White.copy(alpha = 0.80f),
                            fontSize = 13.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = { onOpenDetail(item) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF14161A),
                            ),
                            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                        ) {
                            Text(
                                text = if (isCatalog) "Watch Now" else "Watch on ${item.api}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        // Right-aligned Google TV pagination dots
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            repeat(items.size) { i ->
                                val active = i == pagerState.currentPage
                                Box(
                                    modifier = Modifier
                                        .height(6.dp)
                                        .width(if (active) 18.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) Color.White else Color.White.copy(alpha = 0.40f)
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GoogleTvShelfHeader(
    title: String,
    onMore: () -> Unit,
) {
    val palette = LocalMtPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Surface(
            shape = CircleShape,
            color = if (palette.isDark) Color(0xFF282B31) else Color(0xFFE6E5DF),
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .clickable(onClick = onMore),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "See all",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun GoogleTvPosterCard(
    item: OnlineItem,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(118.dp)
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        var resolvedPoster by remember(item.key, item.posterUrl) { mutableStateOf(item.posterUrl) }
        if (resolvedPoster.isNullOrBlank()) {
            LaunchedEffect(item.key) {
                val art = dev.asfakul.yumeiro.online.ArtworkEnricher.enrich(
                    title = item.name,
                    url = item.url,
                    existingPoster = item.posterUrl,
                    isSeries = item.type?.contains("series", ignoreCase = true) == true,
                )
                if (!art.posterUrl.isNullOrBlank()) resolvedPoster = art.posterUrl
            }
        }
        val placeholderBg = MaterialTheme.colorScheme.surfaceContainerHigh
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(14.dp))
                .then(
                    if (resolvedPoster.isNullOrBlank()) Modifier.background(rememberArtBrush(item.key))
                    else Modifier.background(placeholderBg)
                ),
        ) {
            val url = resolvedPoster
            if (!url.isNullOrBlank()) {
                val cardAppCtx = LocalContext.current.applicationContext
                val posterReq = remember(url) {
                    ImageRequest.Builder(cardAppCtx)
                        .data(url)
                        .size(240, 360)
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = posterReq,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Text(
            text = item.name,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = listOfNotNull(
                item.api.takeIf { it.isNotBlank() },
                item.score?.takeIf { it > 0 }?.let { "★ ${"%.1f".format(it)}" },
            ).joinToString(" · "),
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
