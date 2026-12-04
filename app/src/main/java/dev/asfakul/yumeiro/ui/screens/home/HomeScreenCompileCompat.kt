/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 * Do not remove or alter this notice.
 */
package dev.asfakul.yumeiro.ui.screens.home

import androidx.compose.runtime.Composable
import dev.asfakul.yumeiro.data.model.AudioTrack
import dev.asfakul.yumeiro.data.model.StorageStats
import dev.asfakul.yumeiro.data.model.VideoItem
import dev.asfakul.yumeiro.online.OnlineItem
import dev.asfakul.yumeiro.online.OnlineRow
import dev.asfakul.yumeiro.youtube.YtItem

/** The Home hero consumes the item directly; retain the old accessor during feed migration. */
internal val OnlineItem.item: OnlineItem get() = this

/** Feed channels are pairs of display name and rows; retain the old named accessor. */
internal val Pair<String, List<OnlineRow>>.rows: List<OnlineRow> get() = second

/** Backwards-compatible Home overload for hosts that no longer expose the separate Music tab. */
@Composable
fun HomeScreen(
    stats: StorageStats,
    allTracks: List<AudioTrack>,
    recentlyPlayed: List<AudioTrack>,
    mostPlayed: List<AudioTrack>,
    recentVideos: List<VideoItem>,
    selectedTrack: AudioTrack?,
    onTrackClick: (AudioTrack, List<AudioTrack>) -> Unit,
    onTrackOptionsClick: (AudioTrack) -> Unit,
    onVideoClick: (VideoItem, List<VideoItem>) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleVideoFavorite: (String) -> Unit = {},
    onVideoOptionsClick: (VideoItem) -> Unit = {},
    onRescanClick: () -> Unit,
    onNavigateToVideos: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToEqualizer: () -> Unit = {},
    onOpenShortcut: (HomeShortcut) -> Unit = {},
    onOpenSources: () -> Unit = {},
    onOpenOnlineTitle: (OnlineItem) -> Unit = {},
    onOpenRow: (OnlineRow) -> Unit = {},
    onOpenYouTube: () -> Unit = onNavigateToVideos,
    onOpenHues: () -> Unit = onNavigateToVideos,
    onOpenLive: () -> Unit = onNavigateToLibrary,
    onOpenSearch: () -> Unit = onNavigateToVideos,
    onOpenHueStore: () -> Unit = onNavigateToSettings,
    huesCount: Int = 0,
    yumixSources: Int = -1,
    onOpenDownloads: () -> Unit = onNavigateToLibrary,
    isPlaying: Boolean = false,
    durationMs: Long = 0L,
    positionMs: () -> Long = { 0L },
    onTogglePlayPause: () -> Unit = {},
    onOpenNowPlaying: () -> Unit = {},
    resumeVideo: ResumeVideo? = null,
    onResumeTrack: ((AudioTrack, List<AudioTrack>, Long) -> Unit)? = null,
    onPlayYouTube: (YtItem, List<YtItem>) -> Unit = { _, _ -> },
) = HomeScreen(
    stats = stats,
    allTracks = allTracks,
    recentlyPlayed = recentlyPlayed,
    mostPlayed = mostPlayed,
    recentVideos = recentVideos,
    selectedTrack = selectedTrack,
    onTrackClick = onTrackClick,
    onTrackOptionsClick = onTrackOptionsClick,
    onVideoClick = onVideoClick,
    onToggleFavorite = onToggleFavorite,
    onToggleVideoFavorite = onToggleVideoFavorite,
    onVideoOptionsClick = onVideoOptionsClick,
    onRescanClick = onRescanClick,
    onNavigateToMusic = {},
    onNavigateToVideos = onNavigateToVideos,
    onNavigateToLibrary = onNavigateToLibrary,
    onNavigateToSettings = onNavigateToSettings,
    onNavigateToEqualizer = onNavigateToEqualizer,
    onOpenShortcut = onOpenShortcut,
    onOpenSources = onOpenSources,
    onOpenOnlineTitle = onOpenOnlineTitle,
    onOpenRow = onOpenRow,
    onOpenYouTube = onOpenYouTube,
    onOpenHues = onOpenHues,
    onOpenLive = onOpenLive,
    onOpenSearch = onOpenSearch,
    onOpenHueStore = onOpenHueStore,
    huesCount = huesCount,
    yumixSources = yumixSources,
    onOpenDownloads = onOpenDownloads,
    isPlaying = isPlaying,
    durationMs = durationMs,
    positionMs = positionMs,
    onTogglePlayPause = onTogglePlayPause,
    onOpenNowPlaying = onOpenNowPlaying,
    resumeVideo = resumeVideo,
    onResumeTrack = onResumeTrack,
    onPlayYouTube = onPlayYouTube,
)
