/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
package dev.asfakul.yumeiro.ui.screens.home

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.asfakul.yumeiro.data.model.AudioTrack
import dev.asfakul.yumeiro.data.model.StorageStats
import dev.asfakul.yumeiro.data.model.VideoItem
import dev.asfakul.yumeiro.ui.theme.TextPrimary
import dev.asfakul.yumeiro.ui.theme.TextSecondary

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
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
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
    modifier: Modifier = Modifier,
) {
    val greeting = rememberGreeting()
    val hero = recentVideos.firstOrNull()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "hero") {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(greeting, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = hero?.title ?: "Ready to watch",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (hero != null) hero.folderName else "${stats.videoCount} videos on device · Live TV & direct streams",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { if (hero != null) onVideoClick(hero, recentVideos) else onNavigateToVideos() },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(if (hero != null) "Resume video" else "Browse videos")
                        }
                        TextButton(
                            onClick = onOpenLive,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text("Live TV")
                        }
                    }
                }
            }
        }

        item(key = "quick_actions") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item("act_videos") {
                    AssistChip(onClick = onNavigateToVideos, label = { Text("Videos") }, leadingIcon = { Icon(Icons.Outlined.Movie, null) })
                }
                item("act_live") {
                    AssistChip(onClick = onOpenLive, label = { Text("Live TV") }, leadingIcon = { Icon(Icons.Outlined.LiveTv, null) })
                }
                item("act_library") {
                    AssistChip(onClick = onNavigateToLibrary, label = { Text("Library") }, leadingIcon = { Icon(Icons.Outlined.VideoLibrary, null) })
                }
                item("act_rescan") {
                    AssistChip(onClick = onRescanClick, label = { Text("Rescan") }, leadingIcon = { Icon(Icons.Outlined.Refresh, null) })
                }
                item("act_settings") {
                    AssistChip(onClick = onNavigateToSettings, label = { Text("Settings") }, leadingIcon = { Icon(Icons.Outlined.Settings, null) })
                }
            }
        }

        if (recentVideos.isNotEmpty()) {
            item(key = "recent_header") {
                SectionHeader("Continue watching", onSeeAll = onNavigateToVideos)
            }
            item(key = "recent_row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(recentVideos.take(12), key = { it.id }) { video ->
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.width(210.dp).clickable { onVideoClick(video, recentVideos) },
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(video.title, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(video.folderName, color = TextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        } else {
            item(key = "empty_home") {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text("No local videos found yet. Open Live TV to play streams or tap Rescan.", color = TextSecondary, fontSize = 14.sp)
                }
            }
        }
    }
}
