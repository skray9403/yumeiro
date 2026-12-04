/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 * Do not remove or alter this notice.
 */
package dev.asfakul.yumeiro.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object Videos : Screen("videos")
    data object Stream : Screen("stream")
    data object Library : Screen("library")
    data object Settings : Screen("settings")
    /** One stream playlist on its own page; slug = playlist id or "opened" for an unsaved list. */
    data object PlaylistDetail : Screen("stream/playlist/{slug}") {
        const val ARG = "slug"
        fun route(slug: String): String = "stream/playlist/" + android.net.Uri.encode(slug)
    }
    data object Market : Screen("stream/market")
    /** Profile statistics. */
    data object Stats : Screen("library/stats")
    /** Offline downloads: Permanent / Offline groups, settings and tips. */
    data object Downloads : Screen("videos/downloads")
    /** Home servers (Jellyfin, Plex, DLNA, WebDAV, SMB). */
    data object SourcesHub : Screen("sources?tab={tab}") {
        const val ARG = "tab"
        fun route(tab: Int = 0): String = "sources?tab=$tab"
    }
    data object Privacy : Screen("settings/privacy")
    data object Backup : Screen("settings/backup")
    data object WatchTogether : Screen("watch/together")
    data object SourceHealth : Screen("sources/health")
}

data class BottomNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

/**
 * Google TV-inspired root navigation: Home, Videos, Live TV, and Library.
 */
val bottomNavItems = listOf(
    BottomNavItem(
        route = Screen.Home.route,
        label = "Home",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_tab_home"
    ),
    BottomNavItem(
        route = Screen.Videos.route,
        label = "Videos",
        selectedIcon = Icons.Filled.Movie,
        unselectedIcon = Icons.Outlined.Movie,
        testTag = "nav_tab_videos"
    ),
    BottomNavItem(
        route = Screen.Stream.route,
        label = "Live TV",
        selectedIcon = Icons.Filled.LiveTv,
        unselectedIcon = Icons.Outlined.LiveTv,
        testTag = "nav_tab_stream"
    ),
    BottomNavItem(
        route = Screen.Library.route,
        label = "Library",
        selectedIcon = Icons.Filled.VideoLibrary,
        unselectedIcon = Icons.Outlined.VideoLibrary,
        testTag = "nav_tab_library"
    )
)
