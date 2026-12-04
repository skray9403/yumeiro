package dev.asfakul.yumeiro.ui.navigation

import dev.asfakul.yumeiro.ui.components.litestream.ScreenRoute
import dev.asfakul.yumeiro.ui.components.litestream.SettingsSubpage

object DockRouteAdapter {
    fun toDockRoute(navRoute: String?, isPlayerOpen: Boolean = false): ScreenRoute {
        if (isPlayerOpen) return ScreenRoute.Player(itemId = "active")
        return when {
            navRoute == null || navRoute == Screen.Home.route -> ScreenRoute.Home
            navRoute == Screen.Library.route -> ScreenRoute.Library
            navRoute == Screen.Settings.route -> ScreenRoute.SettingsHub
            navRoute == Screen.Privacy.route -> ScreenRoute.SettingsSub(SettingsSubpage.PRIVACY)
            else -> ScreenRoute.SettingsSub(SettingsSubpage.SOURCES)
        }
    }

    fun titleFor(navRoute: String?): String = when {
        navRoute == null || navRoute == Screen.Home.route -> "Yumeiro"
        navRoute == Screen.Library.route -> "Library"
        navRoute == Screen.Settings.route -> "Settings"
        navRoute == Screen.Videos.route -> "Videos"
        navRoute == Screen.Stream.route -> "Live TV & Streams"
        navRoute == Screen.Stats.route -> "Statistics"
        navRoute == Screen.Privacy.route -> "Privacy"
        navRoute == Screen.Backup.route -> "Backup & Restore"
        navRoute.startsWith("stream/playlist") -> "Playlist"
        navRoute == Screen.Market.route -> "Playlist Market"
        else -> "Yumeiro"
    }
}
