/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 * Do not remove or alter this notice.
 */
package dev.asfakul.yumeiro.ui.navigation

import dev.asfakul.yumeiro.ui.components.litestream.ScreenRoute
import dev.asfakul.yumeiro.ui.components.litestream.SettingsSubpage

/**
 * Maps Yumeiro's NavHost route strings to the 3-capsule MorphingBottomBar [ScreenRoute]
 * and a concise capsule title when morphing on secondary/detail/settings destinations.
 */
object DockRouteAdapter {
    fun toDockRoute(navRoute: String?, isPlayerOpen: Boolean = false): ScreenRoute {
        if (isPlayerOpen) return ScreenRoute.Player(itemId = "active")
        return when {
            navRoute == null || navRoute == Screen.Home.route -> ScreenRoute.Home
            navRoute == Screen.Library.route -> ScreenRoute.Library
            navRoute == Screen.OnlineSearch.route -> ScreenRoute.Search
            navRoute == Screen.Settings.route -> ScreenRoute.SettingsHub
            navRoute.startsWith("videos/online/title") -> ScreenRoute.Detail("title")
            navRoute == Screen.Privacy.route -> ScreenRoute.SettingsSub(SettingsSubpage.PRIVACY)
            navRoute == Screen.Tracking.route -> ScreenRoute.SettingsSub(SettingsSubpage.TRACKING)
            navRoute == Screen.YouTubeAccount.route -> ScreenRoute.SettingsSub(SettingsSubpage.YOUTUBE)
            navRoute == Screen.Downloads.route -> ScreenRoute.SettingsSub(SettingsSubpage.DOWNLOADS)
            navRoute.startsWith("sources") -> ScreenRoute.SettingsSub(SettingsSubpage.SOURCES)
            navRoute == Screen.Telegram.route -> ScreenRoute.SettingsSub(SettingsSubpage.TELEGRAM)
            navRoute == Screen.WebSites.route -> ScreenRoute.SettingsSub(SettingsSubpage.WEBSITES)
            else -> ScreenRoute.SettingsSub(SettingsSubpage.SOURCES)
        }
    }

    fun titleFor(navRoute: String?): String = when {
        navRoute == null || navRoute == Screen.Home.route -> "Yumeiro"
        navRoute == Screen.Library.route -> "Library"
        navRoute == Screen.Settings.route -> "Settings"
        navRoute == Screen.Equalizer.route -> "Equalizer"
        navRoute == Screen.Videos.route -> "Videos"
        navRoute == Screen.Stream.route -> "Live TV & Streams"
        navRoute == Screen.WebSites.route -> "Websites"
        navRoute == Screen.Telegram.route -> "Telegram"
        navRoute == Screen.Downloads.route -> "Downloads"
        navRoute == Screen.OnlineLibrary.route -> "Watchlist"
        navRoute == Screen.OnlineHistory.route -> "History"
        navRoute == Screen.OnlineUpcoming.route -> "Upcoming"
        navRoute == Screen.Extensions.route -> "Extensions"
        navRoute == Screen.ExtensionMarket.route -> "Extension Market"
        navRoute == Screen.SourceHealth.route -> "Source Health"
        navRoute == Screen.Stats.route -> "Statistics"
        navRoute == Screen.Privacy.route -> "Privacy"
        navRoute == Screen.Tracking.route -> "Tracking"
        navRoute == Screen.YouTubeAccount.route -> "YouTube Account"
        navRoute == Screen.Backup.route -> "Backup & Restore"
        navRoute == Screen.WatchTogether.route -> "Watch Together"
        navRoute.startsWith("sources") -> "Sources"
        navRoute.startsWith("videos/online/title") -> "Details"
        navRoute.startsWith("videos/online/row") -> "Browse"
        navRoute.startsWith("stream/playlist") -> "Playlist"
        navRoute == Screen.Market.route -> "Playlist Market"
        else -> "Yumeiro"
    }
}
