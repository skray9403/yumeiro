/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
package dev.asfakul.yumeiro.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.asfakul.yumeiro.stream.IncomingMedia
import dev.asfakul.yumeiro.ui.navigation.Screen
import dev.asfakul.yumeiro.ui.navigation.bottomNavItems
import dev.asfakul.yumeiro.ui.screens.extras.InboxScreen
import dev.asfakul.yumeiro.ui.screens.extras.SupportScreen
import dev.asfakul.yumeiro.ui.screens.home.HomeScreen
import dev.asfakul.yumeiro.ui.screens.settings.BackupScreen
import dev.asfakul.yumeiro.ui.screens.settings.PrivacyScreen
import dev.asfakul.yumeiro.ui.screens.settings.SettingsScreen
import dev.asfakul.yumeiro.ui.screens.sources.SourcesHubScreen
import dev.asfakul.yumeiro.ui.screens.sources.UniversalAddHost
import dev.asfakul.yumeiro.ui.screens.stats.StatsScreen
import dev.asfakul.yumeiro.ui.screens.stream.PlaylistDetailScreen
import dev.asfakul.yumeiro.ui.screens.stream.PlaylistMarketScreen
import dev.asfakul.yumeiro.ui.screens.stream.StreamScreen
import dev.asfakul.yumeiro.ui.screens.video.VideoPlayerModal
import dev.asfakul.yumeiro.ui.screens.video.VideoScreen
import dev.asfakul.yumeiro.ui.viewmodel.MainViewModel
import dev.asfakul.yumeiro.update.ui.UpdateHost

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MTPlayerApp(viewModel: MainViewModel) {
    var activeTab by remember { mutableStateOf(Screen.Home.route) }
    val subStack = remember { mutableStateListOf<String>() }
    val pushSub: (String) -> Unit = { route ->
        val normalized = when (route) {
            "stats", Screen.Stats.route -> Screen.Stats.route
            "backup", Screen.Backup.route -> Screen.Backup.route
            "privacy", Screen.Privacy.route -> Screen.Privacy.route
            "sources", "online/sources" -> "sources"
            else -> route
        }
        if (subStack.lastOrNull() != normalized) subStack.add(normalized)
    }
    val popSub: () -> Unit = { if (subStack.isNotEmpty()) subStack.removeAt(subStack.lastIndex) }

    // Never close the app on Back while inside any subpage or non-Home tab
    BackHandler(enabled = subStack.isNotEmpty()) { popSub() }
    BackHandler(enabled = subStack.isEmpty() && activeTab != Screen.Home.route) {
        activeTab = Screen.Home.route
    }

    val stats by viewModel.storageStats.collectAsStateWithLifecycle()
    val videos by viewModel.filteredVideoItems.collectAsStateWithLifecycle()
    val videoFolders by viewModel.videoFolders.collectAsStateWithLifecycle()
    val continueVideos by viewModel.continueWatchingVideos.collectAsStateWithLifecycle()
    val recentVideos by viewModel.recentlyWatchedVideos.collectAsStateWithLifecycle()
    val favoriteVideos by viewModel.favoriteVideos.collectAsStateWithLifecycle()
    val hiddenFolders by viewModel.hiddenVideoFolderPaths.collectAsStateWithLifecycle()
    val activeVideoTab by viewModel.activeVideoTab.collectAsStateWithLifecycle()
    val videoSort by viewModel.videoSort.collectAsStateWithLifecycle()
    val isVideoGrid by viewModel.isVideoGridView.collectAsStateWithLifecycle()
    val selectedFolder by viewModel.selectedVideoFolder.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val activePlayingVideo by viewModel.activePlayingVideo.collectAsStateWithLifecycle()

    val pendingMedia by IncomingMedia.pending.collectAsState()
    LaunchedEffect(pendingMedia) {
        val item = pendingMedia ?: return@LaunchedEffect
        IncomingMedia.consume()
        viewModel.playVideo(item)
    }

    val currentSub = subStack.lastOrNull()

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.surface,
            bottomBar = {
                if (currentSub == null) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                        bottomNavItems.forEach { item ->
                            val selected = activeTab == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = item.route },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label,
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Box(Modifier.fillMaxSize().padding(innerPadding)) {
                when {
                    currentSub == Screen.Settings.route -> SettingsScreen(
                        onBackClick = popSub,
                        onRescanClick = { viewModel.scanMedia() },
                        onClearWatchHistory = { viewModel.clearWatchHistory() },
                        onClearListeningHistory = { viewModel.clearListeningHistory() },
                        onOpenPage = { route -> pushSub(route) },
                    )
                    currentSub == Screen.Privacy.route -> PrivacyScreen(onBack = popSub)
                    currentSub == Screen.Backup.route -> BackupScreen(onBack = popSub)
                    currentSub == Screen.Stats.route -> StatsScreen(onBack = popSub)
                    currentSub == Screen.Market.route -> PlaylistMarketScreen(
                        onBack = popSub,
                        onOpenPlaylist = { slug -> pushSub(Screen.PlaylistDetail.route(slug)) },
                    )
                    currentSub == "inbox" -> InboxScreen(onBack = popSub, onAction = {})
                    currentSub == "support" -> SupportScreen(onBack = popSub)
                    currentSub == "sources" || currentSub == "online/sources" -> SourcesHubScreen(onBack = popSub)
                    currentSub != null && currentSub.startsWith("stream/playlist/") -> {
                        val slug = android.net.Uri.decode(currentSub.removePrefix("stream/playlist/"))
                        PlaylistDetailScreen(
                            slug = slug,
                            onBack = popSub,
                            onOpenMarket = { pushSub(Screen.Market.route) },
                        )
                    }
                    activeTab == Screen.Home.route -> HomeScreen(
                        stats = stats,
                        recentVideos = (continueVideos + recentVideos + videos).distinctBy { it.id }.take(20),
                        onVideoClick = { v, q -> viewModel.playVideo(v, q) },
                        onToggleVideoFavorite = { viewModel.toggleVideoFavorite(it) },
                        onVideoOptionsClick = { viewModel.showVideoDetails(it) },
                        onRescanClick = { viewModel.scanMedia() },
                        onNavigateToVideos = { activeTab = Screen.Library.route },
                        onNavigateToLibrary = { activeTab = Screen.Library.route },
                        onNavigateToSettings = { pushSub(Screen.Settings.route) },
                        onOpenLive = { activeTab = Screen.Stream.route },
                        onOpenSources = { pushSub("sources") },
                    )
                    activeTab == Screen.Stream.route -> StreamScreen(
                        onOpenPlaylist = { slug -> pushSub(Screen.PlaylistDetail.route(slug)) },
                        onOpenMarket = { pushSub(Screen.Market.route) },
                    )
                    activeTab == Screen.Library.route -> Column(Modifier.fillMaxSize()) {
                        TopAppBar(
                            title = { Text("Library", fontWeight = FontWeight.Bold) },
                            actions = {
                                IconButton(onClick = { viewModel.scanMedia() }) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = "Rescan videos")
                                }
                                IconButton(onClick = { pushSub(Screen.Settings.route) }) {
                                    Icon(Icons.Outlined.Settings, contentDescription = "Settings")
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                            ),
                        )
                        VideoScreen(
                            videos = videos,
                            folders = videoFolders,
                            continueWatching = continueVideos,
                            recentlyWatched = recentVideos,
                            favorites = favoriteVideos,
                            hiddenFolderPaths = hiddenFolders,
                            activeTab = activeVideoTab,
                            currentSort = videoSort,
                            isGridView = isVideoGrid,
                            selectedFolder = selectedFolder,
                            searchQuery = searchQuery,
                            onTabChange = { viewModel.onVideoTabChange(it) },
                            onSortChange = { viewModel.onVideoSortChange(it) },
                            onToggleLayout = { viewModel.toggleVideoLayout() },
                            onSearchQueryChange = { viewModel.onSearchQueryChange(it) },
                            onVideoClick = { v, q -> viewModel.playVideo(v, q) },
                            onToggleFavorite = { viewModel.toggleVideoFavorite(it) },
                            onOptionsClick = { viewModel.showVideoDetails(it) },
                            onFolderClick = { viewModel.selectVideoFolder(it) },
                            onBackFromFolder = { viewModel.selectVideoFolder(null) },
                            onHideFolder = { viewModel.hideVideoFolder(it) },
                            onManageHiddenFoldersClick = { viewModel.setShowManageHiddenFolders(true) },
                            onRescanClick = { viewModel.scanMedia() },
                        )
                    }
                }
            }
        }

        activePlayingVideo?.let { video ->
            VideoPlayerModal(
                video = video,
                onClose = { viewModel.closeVideoPlayer() },
                onProgressUpdate = { id, pos, dur -> viewModel.updateVideoPlaybackProgress(id, pos, dur) },
                nextVideo = viewModel.nextVideoInQueue(),
                hasPreviousVideo = viewModel.previousVideoInQueue() != null,
                onNextVideo = { viewModel.playNextVideo() },
                onPreviousVideo = { viewModel.playPreviousVideo() },
            )
        }

        UniversalAddHost()
        UpdateHost()
    }
}
