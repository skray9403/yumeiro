/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
package dev.asfakul.yumeiro.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import dev.asfakul.yumeiro.data.model.AudioTrack
import dev.asfakul.yumeiro.data.model.StorageStats
import dev.asfakul.yumeiro.data.model.VideoItem
import dev.asfakul.yumeiro.online.ExtensionManager
import dev.asfakul.yumeiro.online.OnlineBookmarks
import dev.asfakul.yumeiro.online.OnlineHistory
import dev.asfakul.yumeiro.online.OnlineItem
import dev.asfakul.yumeiro.online.OnlineRepository
import dev.asfakul.yumeiro.online.OnlineRow
import dev.asfakul.yumeiro.online.OnlineSession
import dev.asfakul.yumeiro.ui.theme.LocalMtPalette
import dev.asfakul.yumeiro.ui.theme.ThemeSettings
import dev.asfakul.yumeiro.ui.theme.YumeiroMotion
import dev.asfakul.yumeiro.ui.theme.pastelTopWash
import dev.asfakul.yumeiro.ui.theme.rememberArtBrush
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appCtx = remember(context) { context.applicationContext }
    val palette = LocalMtPalette.current
    val motion by ThemeSettings.motion.collectAsState()
    val scope = rememberCoroutineScope()

    val extSnap by ExtensionManager.state.collectAsState()
    val bookmarks by OnlineBookmarks.items.collectAsState()
    val marks by OnlineBookmarks.marks.collectAsState()
    val history by OnlineHistory.entries.collectAsState()

    var selectedFilter by remember { mutableStateOf("All") }
    var onlineRows by remember { mutableStateOf<List<OnlineRow>>(emptyList()) }
    var loadingFeed by remember { mutableStateOf(false) }
    var openingKey by remember { mutableStateOf<String?>(null) }
    var revealed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        OnlineBookmarks.ensureLoaded(appCtx)
        OnlineHistory.ensureLoaded(appCtx)
        ExtensionManager.ensureLoaded(appCtx)
        delay(24)
        revealed = true
    }

    LaunchedEffect(extSnap.installed.size) {
        val apis = ExtensionManager.providers()
        if (apis.isEmpty()) {
            onlineRows = emptyList()
            return@LaunchedEffect
        }
        loadingFeed = true
        val collected = mutableListOf<OnlineRow>()
        apis.take(3).forEach { api ->
            runCatching {
                val rows = OnlineRepository.home(api)
                collected.addAll(rows.filter { it.items.isNotEmpty() }.take(3))
                onlineRows = collected.toList()
            }
        }
        loadingFeed = false
    }

    val openOnlineItem: (OnlineItem) -> Unit = { item ->
        openingKey = item.key
        OnlineSession.open(appCtx, item) {
            openingKey = null
            onOpenOnline()
        }
        scope.launch {
            delay(2500)
            if (openingKey == item.key) openingKey = null
        }
    }

    val allFeedItems = remember(onlineRows, bookmarks, selectedFilter) {
        val base = onlineRows.flatMap { it.items }.ifEmpty { bookmarks.map { it.toItem() } }.distinctBy { it.key }
        when (selectedFilter) {
            "Movies" -> base.filter { it.type.orEmpty().contains("movie", ignoreCase = true) }
            "TV Shows" -> base.filter { it.type.orEmpty().let { t -> t.contains("tv", true) || t.contains("series", true) } }
            "Anime" -> base.filter { it.type.orEmpty().contains("anime", ignoreCase = true) }
            "Saved" -> bookmarks.map { it.toItem() }
            else -> base
        }
    }
    val heroItems = remember(allFeedItems) { allFeedItems.take(5) }
    val activeProvidersCount = remember(extSnap.installed) { ExtensionManager.providers().size }

    val pillSurface = if (palette.isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.78f)
    val pillBorder = if (palette.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .pastelTopWash(palette.isDark)
            .statusBarsPadding()
            .testTag("home_screen_root"),
        contentPadding = PaddingValues(top = 10.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // 1. Clean Google TV Header with Magnifying Glass Icon (No Bulky Search Bar)
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(listOf(Color(0xFFD946EF), Color(0xFF14B8A6)))
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                    }
                    Text(
                        text = "Yumeiro",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(pillSurface)
                            .border(1.dp, pillBorder, CircleShape)
                            .clickable(onClick = onOpenSearch)
                            .testTag("home_search_icon_btn"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Universal Search",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(pillSurface)
                            .border(1.dp, pillBorder, CircleShape)
                            .clickable(onClick = onOpenSources)
                            .testTag("home_sources_btn"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "Sources & Extensions",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }

        // 2. Google TV Category Filter Chips
        item(key = "filters") {
            val filters = listOf("All", "Movies", "TV Shows", "Anime", "Saved")
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filters) { chip ->
                    val active = selectedFilter == chip
                    val chipBg = if (active) {
                        if (palette.isDark) Color(0xFFF0D0E4) else Color(0xFF26141E)
                    } else pillSurface
                    val chipFg = if (active) {
                        if (palette.isDark) Color(0xFF2A1121) else Color.White
                    } else MaterialTheme.colorScheme.onSurface

                    Surface(
                        shape = CircleShape,
                        color = chipBg,
                        modifier = Modifier
                            .border(1.dp, if (active) Color.Transparent else pillBorder, CircleShape)
                            .clip(CircleShape)
                            .clickable { selectedFilter = chip },
                    ) {
                        Text(
                            text = chip,
                            color = chipFg,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        // 3. Google TV Rounded 16:9 Feature Spotlight Carousel (or Clean Source Setup Card)
        item(key = "hero") {
            AnimatedVisibility(
                visible = revealed,
                enter = fadeIn(YumeiroMotion.defaultEffectsSpec(motion)) +
                    slideInVertically(YumeiroMotion.defaultSpatialSpec(motion)) { it / 6 },
            ) {
                if (heroItems.isNotEmpty()) {
                    val pagerState = rememberPagerState(pageCount = { heroItems.size })
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        HorizontalPager(
                            state = pagerState,
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            pageSpacing = 12.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) { page ->
                            val item = heroItems[page]
                            val saved = marks[item.key]?.watchLater == true || marks[item.key]?.favorite == true
                            GoogleTvHeroCard(
                                item = item,
                                isSaved = saved,
                                isOpening = openingKey == item.key,
                                onWatch = { openOnlineItem(item) },
                                onToggleSave = { OnlineBookmarks.toggle(appCtx, item) },
                            )
                        }
                        if (heroItems.size > 1) {
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                repeat(heroItems.size) { idx ->
                                    val active = pagerState.currentPage == idx
                                    val dotW by animateDpAsState(
                                        targetValue = if (active) 22.dp else 6.dp,
                                        animationSpec = YumeiroMotion.defaultSpatialSpec(motion),
                                        label = "heroDotW",
                                    )
                                    Box(
                                        Modifier
                                            .height(6.dp)
                                            .width(dotW)
                                            .clip(CircleShape)
                                            .background(
                                                if (active) MaterialTheme.colorScheme.onSurface
                                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                                            )
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = if (palette.isDark) Color(0xFF1B1E27) else Color.White.copy(alpha = 0.92f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .border(1.dp, pillBorder, RoundedCornerShape(28.dp)),
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    Modifier.size(40.dp).clip(CircleShape).background(Color(0xFFC9EEFC)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Outlined.Extension, contentDescription = null, tint = Color(0xFF004F6B), modifier = Modifier.size(20.dp))
                                }
                                Column {
                                    Text(
                                        text = if (loadingFeed) "Loading your sources..." else "Connect your streaming sources",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = if (activeProvidersCount > 0) "$activeProvidersCount active providers syncing"
                                        else "Add CloudStream .cs3, Stremio, or Aniyomi extensions",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (loadingFeed) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = onOpenSources,
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (palette.isDark) Color(0xFFF0D0E4) else Color(0xFF26141E),
                                            contentColor = if (palette.isDark) Color(0xFF2A1121) else Color.White,
                                        ),
                                    ) {
                                        Text("Open Sources", fontWeight = FontWeight.Bold)
                                    }
                                    TextButton(onClick = onOpenSearch) {
                                        Text("Universal Search")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Continue Watching (Online History + Local Resume)
        if (history.isNotEmpty() || recentVideos.any { it.playbackPositionMs > 0L }) {
            item(key = "continue") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = "Continue watching", onSeeAll = onNavigateToLibrary)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(history.take(10), key = { it.key }) { entry ->
                            ContinueWatchingOnlineCard(
                                entry = entry,
                                onClick = { openOnlineItem(entry.toItem()) },
                            )
                        }
                        items(recentVideos.filter { it.playbackPositionMs > 0L }.take(6), key = { it.id }) { video ->
                            ContinueWatchingVideoCard(
                                video = video,
                                onClick = { onVideoClick(video, recentVideos) },
                            )
                        }
                    }
                }
            }
        }

        // 5. Dynamic Shelves from Active Extensions
        onlineRows.take(6).forEachIndexed { rowIdx, row ->
            item(key = "row_${row.api}_${row.title}_$rowIdx") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = row.title, onSeeAll = onOpenOnline)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(row.items.take(14), key = { "${rowIdx}_${it.key}" }) { item ->
                            val saved = marks[item.key]?.watchLater == true || marks[item.key]?.favorite == true
                            GoogleTvPosterCard(
                                item = item,
                                isSaved = saved,
                                onClick = { openOnlineItem(item) },
                                onToggleSave = { OnlineBookmarks.toggle(appCtx, item) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GoogleTvHeroCard(
    item: OnlineItem,
    isSaved: Boolean,
    isOpening: Boolean,
    onWatch: () -> Unit,
    onToggleSave: () -> Unit,
) {
    val brush = rememberArtBrush(item.key)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = YumeiroMotion.fastSpatialSpec(),
        label = "heroScale",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 10f)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(28.dp))
            .background(brush)
            .clickable(interactionSource = interaction, indication = null, onClick = onWatch),
    ) {
        if (!item.posterUrl.isNullOrBlank()) {
            AsyncImage(
                model = item.posterUrl,
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.20f),
                        0.45f to Color.Black.copy(alpha = 0.25f),
                        1f to Color.Black.copy(alpha = 0.88f),
                    )
                )
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.50f)) {
                Text(
                    text = listOfNotNull(item.quality, item.api).joinToString(" · "),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
            item.score?.let { sc ->
                Surface(shape = CircleShape, color = Color(0x38FBBF24)) {
                    Text(
                        text = "★ %.1f".format(sc),
                        color = Color(0xFFFDE68A),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }
        }
        Column(
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = item.name,
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = onWatch,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF121418)),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    if (isOpening) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF121418))
                    } else {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(5.dp))
                    Text(if (isOpening) "Opening..." else "Watch", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.18f),
                    modifier = Modifier.clip(CircleShape).clickable(onClick = onToggleSave),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Watchlist",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(if (isSaved) "Saved" else "Watchlist", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ContinueWatchingOnlineCard(entry: OnlineHistory.Entry, onClick: () -> Unit) {
    val palette = LocalMtPalette.current
    val surface = if (palette.isDark) Color(0xFF1B1E27) else Color.White.copy(alpha = 0.94f)
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = surface,
        modifier = Modifier
            .width(204.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
    ) {
        Column {
            Box(Modifier.fillMaxWidth().height(108.dp).background(rememberArtBrush(entry.key))) {
                if (!entry.posterUrl.isNullOrBlank()) {
                    AsyncImage(model = entry.posterUrl, contentDescription = entry.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)))
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.94f),
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(30.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color(0xFF121418), modifier = Modifier.size(18.dp))
                    }
                }
                LinearProgressIndicator(
                    progress = { entry.fraction.coerceIn(0.05f, 1f) },
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp),
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.25f),
                )
            }
            Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                Text(entry.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = entry.episodeLabel ?: entry.api,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ContinueWatchingVideoCard(video: VideoItem, onClick: () -> Unit) {
    val palette = LocalMtPalette.current
    val surface = if (palette.isDark) Color(0xFF1B1E27) else Color.White.copy(alpha = 0.94f)
    val frac = if (video.durationMs > 0L) (video.playbackPositionMs.toFloat() / video.durationMs).coerceIn(0.05f, 1f) else 0.1f
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = surface,
        modifier = Modifier.width(204.dp).clip(RoundedCornerShape(22.dp)).clickable(onClick = onClick),
    ) {
        Column {
            Box(Modifier.fillMaxWidth().height(108.dp).background(rememberArtBrush(video.id))) {
                LinearProgressIndicator(
                    progress = { frac },
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp),
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.25f),
                )
            }
            Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                Text(video.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(video.folderName.ifBlank { "Resume" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

@Composable
private fun GoogleTvPosterCard(
    item: OnlineItem,
    isSaved: Boolean,
    onClick: () -> Unit,
    onToggleSave: () -> Unit,
) {
    val palette = LocalMtPalette.current
    val surface = if (palette.isDark) Color(0xFF1B1E27) else Color.White.copy(alpha = 0.94f)
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = surface,
        modifier = Modifier.width(122.dp).clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick),
    ) {
        Column {
            Box(Modifier.fillMaxWidth().aspectRatio(2f / 2.85f).background(rememberArtBrush(item.key))) {
                if (!item.posterUrl.isNullOrBlank()) {
                    AsyncImage(model = item.posterUrl, contentDescription = item.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.52f))
                        .clickable(onClick = onToggleSave),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "Save to Watchlist",
                        tint = if (isSaved) Color(0xFFFDE68A) else Color.White,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
            Column(Modifier.padding(horizontal = 9.dp, vertical = 7.dp)) {
                Text(item.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(item.api, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
