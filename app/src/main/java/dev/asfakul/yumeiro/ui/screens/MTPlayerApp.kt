/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
package dev.asfakul.yumeiro.ui.screens

import androidx.activity.BackEventCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.asfakul.yumeiro.online.OnlineItem
import dev.asfakul.yumeiro.online.OnlineSession
import dev.asfakul.yumeiro.ui.screens.sources.GoogleTvDetailScreen
import dev.asfakul.yumeiro.online.download.DownloaderPrefs
import dev.asfakul.yumeiro.stream.IncomingMedia
import dev.asfakul.yumeiro.ui.components.LocalPredictiveBackHandled
import dev.asfakul.yumeiro.ui.components.AppMessageHost
import dev.asfakul.yumeiro.ui.components.YumeiroFloatingDock
import dev.asfakul.yumeiro.ui.navigation.Screen
import dev.asfakul.yumeiro.ui.screens.extras.InboxScreen
import dev.asfakul.yumeiro.ui.screens.extras.SupportScreen
import dev.asfakul.yumeiro.ui.screens.home.HomeScreen
import dev.asfakul.yumeiro.ui.screens.library.YumeiroWatchlistScreen
import dev.asfakul.yumeiro.ui.screens.settings.BackupScreen
import dev.asfakul.yumeiro.ui.screens.settings.PrivacyScreen
import dev.asfakul.yumeiro.ui.screens.settings.SettingsScreen
import dev.asfakul.yumeiro.ui.screens.sources.ExtensionReviewHost
import dev.asfakul.yumeiro.ui.screens.sources.OnlineCatalogScreen
import dev.asfakul.yumeiro.ui.screens.sources.SourcesHubScreen
import dev.asfakul.yumeiro.ui.screens.sources.UniversalAddHost
import dev.asfakul.yumeiro.ui.screens.sources.UniversalSearchScreen
import dev.asfakul.yumeiro.ui.screens.stats.StatsScreen
import dev.asfakul.yumeiro.ui.screens.stream.PlaylistDetailScreen
import dev.asfakul.yumeiro.ui.screens.stream.PlaylistMarketScreen
import dev.asfakul.yumeiro.ui.screens.stream.StreamScreen
import dev.asfakul.yumeiro.ui.screens.video.PortraitPlayerWatchDeck
import dev.asfakul.yumeiro.ui.screens.video.VideoPlayerModal
import dev.asfakul.yumeiro.ui.theme.MotionPreset
import dev.asfakul.yumeiro.ui.theme.ThemeSettings
import dev.asfakul.yumeiro.ui.theme.YumeiroMotion
import dev.asfakul.yumeiro.ui.viewmodel.MainViewModel
import kotlinx.coroutines.CancellationException

@Composable
fun MTPlayerApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val appCtx = remember(context) { context.applicationContext }
    LaunchedEffect(Unit) { DownloaderPrefs.init(appCtx) }

    val motion by ThemeSettings.motion.collectAsStateWithLifecycle()
    var activeTab by remember { mutableStateOf(Screen.Home.route) }
    var activeDetailItem by remember { mutableStateOf<OnlineItem?>(null) }
    var pendingSearchQuery by remember { mutableStateOf("") }
    var settingsInSubpage by remember { mutableStateOf(false) }
    var settingsSearchOpen by remember { mutableStateOf(false) }
    var playerMinimized by remember { mutableStateOf(false) }
    val subStack = remember { mutableStateListOf<String>() }
    LaunchedEffect(activeTab, settingsInSubpage, subStack.size) {
        if (activeTab != Screen.Settings.route || settingsInSubpage || subStack.isNotEmpty()) {
            settingsSearchOpen = false
        }
    }
    var lastStackDepth by remember { mutableIntStateOf(0) }
    var backProgress by remember { mutableFloatStateOf(0f) }
    var backEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }

    val pushSub: (String) -> Unit = { route ->
        val normalized = when (route) {
            "stats", Screen.Stats.route -> Screen.Stats.route
            "backup", Screen.Backup.route -> Screen.Backup.route
            "privacy", Screen.Privacy.route -> Screen.Privacy.route
            "sources", "online/sources" -> "sources"
            "live_tv", Screen.Stream.route -> "live_tv"
            else -> route
        }
        if (subStack.lastOrNull() != normalized) {
            lastStackDepth = subStack.size
            subStack.add(normalized)
        }
    }
    val popSub: () -> Unit = {
        if (subStack.isNotEmpty()) {
            lastStackDepth = subStack.size
            subStack.removeAt(subStack.lastIndex)
        }
    }

    PredictiveBackHandler(enabled = subStack.isNotEmpty()) { progressFlow ->
        try {
            progressFlow.collect { event ->
                backProgress = event.progress
                backEdge = event.swipeEdge
            }
            backProgress = 0f
            popSub()
        } catch (_: CancellationException) {
            backProgress = 0f
        }
    }

    var detailBackProgress by remember { mutableFloatStateOf(0f) }
    var detailBackEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }
    PredictiveBackHandler(enabled = activeDetailItem != null) { progressFlow ->
        try {
            progressFlow.collect { event ->
                detailBackProgress = event.progress
                detailBackEdge = event.swipeEdge
            }
            detailBackProgress = 0f
            activeDetailItem = null
        } catch (_: CancellationException) {
            detailBackProgress = 0f
        }
    }

    BackHandler(enabled = activeDetailItem == null && subStack.isEmpty() && activeTab != Screen.Home.route) {
        activeTab = Screen.Home.route
    }

    val stats by viewModel.storageStats.collectAsStateWithLifecycle()
    val videos by viewModel.filteredVideoItems.collectAsStateWithLifecycle()
    val continueVideos by viewModel.continueWatchingVideos.collectAsStateWithLifecycle()
    val recentVideos by viewModel.recentlyWatchedVideos.collectAsStateWithLifecycle()
    val activePlayingVideo by viewModel.activePlayingVideo.collectAsStateWithLifecycle()

    val pendingMedia by IncomingMedia.pending.collectAsStateWithLifecycle()
    LaunchedEffect(pendingMedia) {
        val item = pendingMedia ?: return@LaunchedEffect
        IncomingMedia.consume()
        viewModel.playVideo(item)
    }

    val currentSub = subStack.lastOrNull()

    Box(Modifier.fillMaxSize()) {
        val isForward = subStack.size >= lastStackDepth
        AnimatedContent(
            targetState = currentSub,
            transitionSpec = {
                when {
                    targetState != null && (initialState == null || isForward) -> {
                        (slideInHorizontally(animationSpec = YumeiroMotion.defaultSpatialSpec(motion)) { it / 4 } +
                            fadeIn(animationSpec = YumeiroMotion.defaultEffectsSpec(motion))) togetherWith
                            (slideOutHorizontally(animationSpec = YumeiroMotion.defaultSpatialSpec(motion)) { -it / 10 } +
                                fadeOut(animationSpec = YumeiroMotion.fastEffectsSpec(motion)))
                    }
                    else -> {
                        (slideInHorizontally(animationSpec = YumeiroMotion.defaultSpatialSpec(motion)) { -it / 10 } +
                            fadeIn(animationSpec = YumeiroMotion.defaultEffectsSpec(motion))) togetherWith
                            (slideOutHorizontally(animationSpec = YumeiroMotion.defaultSpatialSpec(motion)) { it / 4 } +
                                fadeOut(animationSpec = YumeiroMotion.fastEffectsSpec(motion)))
                    }
                }
            },
            label = "root_subpage_transition",
        ) { sub ->
            if (sub == null) {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        when (motion) {
                            MotionPreset.FLUID_GLIDE -> (
                                slideInHorizontally(animationSpec = YumeiroMotion.defaultSpatialSpec(motion)) { it / 12 } +
                                    fadeIn(animationSpec = YumeiroMotion.defaultEffectsSpec(motion))
                                ) togetherWith (
                                slideOutHorizontally(animationSpec = YumeiroMotion.defaultSpatialSpec(motion)) { -it / 14 } +
                                    fadeOut(animationSpec = YumeiroMotion.fastEffectsSpec(motion))
                                )
                            else -> (
                                fadeIn(animationSpec = YumeiroMotion.defaultEffectsSpec(motion)) +
                                    scaleIn(initialScale = 0.965f, animationSpec = YumeiroMotion.fastSpatialSpec(motion))
                                ) togetherWith fadeOut(animationSpec = YumeiroMotion.fastEffectsSpec(motion))
                        }
                    },
                    label = "root_tab_transition",
                ) { tab ->
                    when (tab) {
                        Screen.Home.route -> HomeScreen(
                            stats = stats,
                            recentVideos = (continueVideos + recentVideos + videos).distinctBy { it.id }.take(20),
                            onVideoClick = { v, q -> viewModel.playVideo(v, q) },
                            onToggleVideoFavorite = { viewModel.toggleVideoFavorite(it) },
                            onVideoOptionsClick = { viewModel.showVideoDetails(it) },
                            onRescanClick = { viewModel.scanMedia() },
                            onNavigateToVideos = { activeTab = Screen.Library.route },
                            onNavigateToLibrary = { activeTab = Screen.Library.route },
                            onNavigateToSettings = { activeTab = Screen.Settings.route },
                            onOpenLive = { pushSub("live_tv") },
                            onOpenSources = { pushSub("sources") },
                            onOpenOnline = { pushSub("online") },
                            onOpenSearch = { pendingSearchQuery = ""; pushSub(Screen.Search.route) },
                            onSearchTitle = { title -> pendingSearchQuery = title; pushSub(Screen.Search.route) },
                            onOpenDetail = { activeDetailItem = it },
                        )
                        Screen.Library.route -> YumeiroWatchlistScreen(
                            onOpenSearch = {
                                pendingSearchQuery = ""
                                pushSub(Screen.Search.route)
                            },
                            onSearchTitle = { title ->
                                pendingSearchQuery = title
                                pushSub(Screen.Search.route)
                            },
                            onOpenOnline = { pushSub("online") },
                            onOpenDetail = { activeDetailItem = it },
                        )
                        else -> SettingsScreen(
                            onBackClick = { activeTab = Screen.Home.route },
                            onRescanClick = { viewModel.scanMedia() },
                            onClearWatchHistory = { viewModel.clearWatchHistory() },
                            onClearListeningHistory = { viewModel.clearListeningHistory() },
                            onOpenPage = { route -> pushSub(route) },
                            onSubpageChanged = { settingsInSubpage = it },
                            showBack = false,
                            searchOpen = settingsSearchOpen,
                            onSearchOpenChange = { settingsSearchOpen = it },
                        )
                    }
                }
            } else {
                val predictiveModifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = backProgress.coerceIn(0f, 1f)
                        val scale = 1f - (0.08f * p)
                        scaleX = scale
                        scaleY = scale
                        val dir = if (backEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
                        translationX = dir * 28.dp.toPx() * p
                    }
                    .clip(RoundedCornerShape((28f * backProgress.coerceIn(0f, 1f)).dp))

                CompositionLocalProvider(LocalPredictiveBackHandled provides true) {
                    Box(predictiveModifier) {
                        when {
                            sub == Screen.Search.route -> UniversalSearchScreen(
                                onBack = { pendingSearchQuery = ""; popSub() },
                                onOpenSources = { pushSub("sources") },
                                onOpenOnline = { pushSub("online") },
                                onOpenDetail = { activeDetailItem = it },
                                initialQuery = pendingSearchQuery,
                            )
                            sub == "live_tv" -> StreamScreen(
                                modifier = Modifier.statusBarsPadding(),
                                onOpenPlaylist = { slug -> pushSub(Screen.PlaylistDetail.route(slug)) },
                                onOpenMarket = { pushSub(Screen.Market.route) },
                            )
                            sub == Screen.Settings.route -> SettingsScreen(
                                onBackClick = popSub,
                                onRescanClick = { viewModel.scanMedia() },
                                onClearWatchHistory = { viewModel.clearWatchHistory() },
                                onClearListeningHistory = { viewModel.clearListeningHistory() },
                                onOpenPage = { route -> pushSub(route) },
                                showBack = true,
                            )
                            sub == Screen.Privacy.route -> PrivacyScreen(onBack = popSub)
                            sub == Screen.Backup.route -> BackupScreen(onBack = popSub)
                            sub == Screen.Stats.route -> StatsScreen(onBack = popSub)
                            sub == Screen.Market.route -> PlaylistMarketScreen(
                                onBack = popSub,
                                onOpenPlaylist = { slug -> pushSub(Screen.PlaylistDetail.route(slug)) },
                            )
                            sub == "inbox" -> InboxScreen(onBack = popSub, onAction = {})
                            sub == "support" -> SupportScreen(onBack = popSub)
                            sub == "sources" || sub == "online/sources" -> SourcesHubScreen(
                                onBack = popSub,
                                onBrowseOnline = { prov -> pushSub(if (prov.isNullOrBlank()) "online" else "online/${android.net.Uri.encode(prov)}") },
                            )
                            sub == "online" || sub.startsWith("online/") -> {
                                val prov = sub.removePrefix("online").removePrefix("/").takeIf { it.isNotBlank() }?.let { android.net.Uri.decode(it) }
                                OnlineCatalogScreen(
                                    initialProvider = prov,
                                    onBack = popSub,
                                    onOpenSources = { pushSub("sources") },
                                    onOpenDetail = { activeDetailItem = it },
                                )
                            }
                            sub.startsWith("stream/playlist/") -> {
                                val slug = android.net.Uri.decode(sub.removePrefix("stream/playlist/"))
                                PlaylistDetailScreen(
                                    slug = slug,
                                    onBack = popSub,
                                    onOpenMarket = { pushSub(Screen.Market.route) },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Compact, Reactive Floating Dock + Detached Search FAB (Hidden on ALL Subpages, Detail & Player)
        AnimatedVisibility(
            visible = currentSub == null && !settingsInSubpage && activeDetailItem == null && (activePlayingVideo == null || playerMinimized),
            enter = slideInVertically(animationSpec = YumeiroMotion.fastSpatialSpec(motion)) { it } +
                fadeIn(animationSpec = YumeiroMotion.fastEffectsSpec(motion)),
            exit = slideOutVertically(animationSpec = YumeiroMotion.fastSpatialSpec(motion)) { it } +
                fadeOut(animationSpec = YumeiroMotion.fastEffectsSpec(motion)),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            YumeiroFloatingDock(
                currentRoute = activeTab,
                onSelectRoute = { activeTab = it },
                onOpenSearch = {
                    if (activeTab == Screen.Settings.route) {
                        settingsSearchOpen = !settingsSearchOpen
                    } else {
                        pushSub(Screen.Search.route)
                    }
                },
            )
        }

        var latchedDetail by remember { mutableStateOf<OnlineItem?>(null) }
        if (activeDetailItem != null && latchedDetail != activeDetailItem) {
            latchedDetail = activeDetailItem
        }
        AnimatedVisibility(
            visible = activeDetailItem != null,
            enter = slideInVertically(animationSpec = YumeiroMotion.defaultSpatialSpec(motion)) { it / 8 } +
                scaleIn(initialScale = 0.92f, animationSpec = YumeiroMotion.defaultSpatialSpec(motion)) +
                fadeIn(animationSpec = YumeiroMotion.defaultEffectsSpec(motion)),
            exit = slideOutVertically(animationSpec = YumeiroMotion.fastSpatialSpec(motion)) { it / 8 } +
                scaleOut(targetScale = 0.92f, animationSpec = YumeiroMotion.fastSpatialSpec(motion)) +
                fadeOut(animationSpec = YumeiroMotion.fastEffectsSpec(motion)),
        ) {
            latchedDetail?.let { detailItem ->
                val detailPredictiveModifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = detailBackProgress.coerceIn(0f, 1f)
                        val scale = 1f - (0.10f * p)
                        scaleX = scale
                        scaleY = scale
                        val dir = if (detailBackEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
                        translationX = dir * 32.dp.toPx() * p
                    }
                    .clip(RoundedCornerShape((28f * detailBackProgress.coerceIn(0f, 1f)).dp))
                Box(detailPredictiveModifier) {
                    GoogleTvDetailScreen(
                        item = detailItem,
                        onBack = { activeDetailItem = null },
                    )
                }
            }
        }

        var latchedVideo by remember { mutableStateOf<dev.asfakul.yumeiro.data.model.VideoItem?>(null) }
        if (activePlayingVideo != null && latchedVideo != activePlayingVideo) {
            latchedVideo = activePlayingVideo
            playerMinimized = false
        }
        if (activePlayingVideo == null && playerMinimized) {
            playerMinimized = false
        }
        AnimatedVisibility(
            visible = activePlayingVideo != null,
            enter = slideInVertically(animationSpec = YumeiroMotion.defaultSpatialSpec(motion)) { it / 4 } +
                fadeIn(animationSpec = YumeiroMotion.defaultEffectsSpec(motion)),
            exit = slideOutVertically(animationSpec = YumeiroMotion.fastSpatialSpec(motion)) { it / 4 } +
                fadeOut(animationSpec = YumeiroMotion.fastEffectsSpec(motion)),
        ) {
            latchedVideo?.let { video ->
                VideoPlayerModal(
                    video = video,
                    onClose = { viewModel.closeVideoPlayer() },
                    onProgressUpdate = { id, pos, dur -> viewModel.updateVideoPlaybackProgress(id, pos, dur) },
                    nextVideo = viewModel.nextVideoInQueue(),
                    hasPreviousVideo = viewModel.previousVideoInQueue() != null,
                    onNextVideo = { viewModel.playNextVideo() },
                    onPreviousVideo = { viewModel.playPreviousVideo() },
                    onFatalError = { pos -> OnlineSession.failover(appCtx, pos, video.id) },
                    watchPage = { player -> PortraitPlayerWatchDeck(video = video, player = player) },
                    minimized = playerMinimized,
                    onMinimize = { playerMinimized = true },
                    onExpand = { playerMinimized = false },
                    minimizedBottomInset = 104.dp,
                )
            }
        }

        // Yumeiro v3.5 NectarLink Continuity & Watch-Together listener + incoming offer banner
        val cinemaPrefs by dev.asfakul.yumeiro.player.CinemaPrefs.state.collectAsStateWithLifecycle()
        val nectarState by dev.asfakul.yumeiro.stream.YumeiroNectarBridge.state.collectAsStateWithLifecycle()
        LaunchedEffect(Unit) { dev.asfakul.yumeiro.player.CinemaPrefs.init(appCtx) }
        LaunchedEffect(cinemaPrefs.nectarLinkEnabled) {
            if (cinemaPrefs.nectarLinkEnabled) dev.asfakul.yumeiro.stream.YumeiroNectarBridge.start(appCtx)
            else dev.asfakul.yumeiro.stream.YumeiroNectarBridge.stop()
        }
        nectarState.incomingOffer?.let { offer ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (offer.watchTogether) "Watch Together · ${offer.senderName}" else "Continue from ${offer.senderName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = offer.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { dev.asfakul.yumeiro.stream.YumeiroNectarBridge.dismissOffer() }) {
                            Text("Dismiss")
                        }
                        Button(onClick = {
                            dev.asfakul.yumeiro.stream.YumeiroNectarBridge.dismissOffer()
                            if (offer.streamUrl.isNotBlank()) {
                                viewModel.playVideo(
                                    dev.asfakul.yumeiro.data.model.VideoItem(
                                        id = "nectar_${offer.title.hashCode()}",
                                        title = offer.title,
                                        durationMs = 0L,
                                        uri = offer.streamUrl,
                                        playbackPositionMs = offer.positionMs,
                                    ),
                                    emptyList(),
                                )
                            } else {
                                pendingSearchQuery = offer.title
                                pushSub(Screen.Search.route)
                            }
                        }) { Text("Open") }
                    }
                }
            }
        }

        UniversalAddHost()
        ExtensionReviewHost()
        AppMessageHost(bottomPadding = 96.dp)
    }
}
