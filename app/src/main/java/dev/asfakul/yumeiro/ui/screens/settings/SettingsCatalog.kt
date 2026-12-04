/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 * Do not remove or alter this notice.
 */
package dev.asfakul.yumeiro.ui.screens.settings

private val RX_SETTINGSCATALOG_1 = Regex("\\s+")

object SettingsCatalog {

    enum class Group(val label: String) {
        APPEARANCE("Appearance & account"),
        PLAYBACK("Playback & downloads"),
        SOURCES("Sources"),
        SYSTEM("System"),
        ABOUT("About"),
    }

    enum class Category(
        val group: Group,
        val title: String,
        val summary: String,
        val keywords: List<String>,
        val route: String? = null,
        val settings: List<String> = emptyList(),
    ) {
        APPEARANCE(
            Group.APPEARANCE,
            "Display & theme",
            "System, Light, or Dark theme with pastel top wash",
            listOf("theme", "dark", "light", "system", "material you", "dynamic", "color", "colour", "appearance"),
            settings = listOf("Theme", "System", "Light", "Dark", "Material You"),
        ),
        MOTION(
            Group.APPEARANCE,
            "Motion & transitions",
            "Choose M3E Spring, Fluid Glide, or Pixel Snappy animations",
            listOf("motion", "animation", "spring", "fluid", "snappy", "transition", "speed", "feel"),
            settings = listOf("M3E Spring", "Fluid Glide", "Pixel Snappy"),
        ),
        PROFILES(
            Group.APPEARANCE,
            "Profiles",
            "Separate history and lists per person, PIN or fingerprint lock",
            listOf("profile", "kids", "family", "pin", "user", "switch", "people"),
            settings = listOf("Add profile"),
        ),
        STATS(
            Group.APPEARANCE,
            "Your statistics",
            "Watch totals, streaks, and activity",
            listOf("stats", "streak", "activity", "totals", "insights"),
            route = "stats",
        ),

        PLAYER(
            Group.PLAYBACK,
            "Video player",
            "Background play, picture-in-picture, volume boost, controls, and overlay",
            listOf("video", "pip", "floating", "background", "volume", "boost", "controls", "overlay"),
            settings = listOf("Background play", "Picture-in-picture", "Volume boost", "Player controls", "Player info overlay"),
        ),
        VIDEO_QUALITY(
            Group.PLAYBACK,
            "Video quality & playback",
            "Default quality, speed, decoder, renderer, external player, and torrents",
            listOf("video", "resolution", "1080p", "720p", "decoder", "renderer", "external player", "vlc", "torrent", "magnet"),
            settings = listOf("Default quality", "Default speed", "Resume playback", "Video decoder", "Torrent streaming"),
        ),
        SUBTITLES(
            Group.PLAYBACK,
            "Subtitles & captions",
            "Captions, subtitle style, and online subtitle search",
            listOf("cc", "captions", "subs", "opensubtitles", "subdl", "subsource", "language"),
            settings = listOf("Captions on by default", "Subtitle style", "Subtitle search language"),
        ),
        DOWNLOADS(
            Group.PLAYBACK,
            "Video downloader (ADM / 1DM)",
            "External ADM, 1DM, 1DM+ hook & 500ms fast-start buffer",
            listOf("download", "adm", "1dm", "fdm", "video", "fast", "buffer", "external"),
            settings = listOf("ADM", "1DM", "1DM+", "Fast-start playback"),
        ),
        LIBRARY(
            Group.PLAYBACK,
            "Library & storage",
            "Rescan this device for local videos",
            listOf("scan", "rescan", "media", "files", "folder", "local"),
            settings = listOf("Rescan this device"),
        ),

        SOURCES(
            Group.SOURCES,
            "Sources & extensions",
            "CloudStream .cs3, Stremio, Aniyomi & home servers",
            listOf("sources", "extensions", "repo", "addon", "cloudstream", "cs3", "jellyfin", "plex", "stremio", "aniyomi"),
            route = "sources",
        ),
        LIVE_TV(
            Group.SOURCES,
            "Live TV & IPTV",
            "Direct M3U8 channels & playlists (moved out of bottom bar)",
            listOf("live", "tv", "iptv", "m3u", "m3u8", "channels", "playlist"),
            route = "live_tv",
        ),

        NOTIFICATIONS(
            Group.SYSTEM,
            "Notifications",
            "Alerts, inbox, and on-time push notifications",
            listOf("alerts", "inbox", "push", "reminders"),
            settings = listOf("Show notifications", "Instant alerts"),
        ),
        BACKGROUND(
            Group.SYSTEM,
            "Background & battery",
            "Background checks, Wi-Fi only, and battery optimization",
            listOf("battery", "doze", "worker", "background"),
            settings = listOf("Background checks", "Wi-Fi only"),
        ),
        NETWORK(
            Group.SYSTEM,
            "Network & DNS",
            "Smart DNS, fallback, and app proxy",
            listOf("dns", "doh", "vpn", "proxy", "cloudflare", "quad9"),
            settings = listOf("DNS", "Proxy"),
        ),
        PRIVACY(
            Group.SYSTEM,
            "Privacy & security",
            "App lock, incognito, permissions, and clearing history",
            listOf("lock", "fingerprint", "biometric", "incognito", "history", "clear", "cache", "permissions"),
            settings = listOf("Incognito", "Lock Yumeiro", "Clear watch history", "Clear cache"),
        ),
        BACKUP(
            Group.SYSTEM,
            "Backup & restore",
            "Export, import, or reset your settings and data",
            listOf("export", "import", "restore", "reset", "backup"),
            route = "backup",
        ),

        UPDATES(
            Group.ABOUT,
            "Updates",
            "Check for new versions of Yumeiro",
            listOf("update", "version", "release", "changelog"),
        ),
        CRASHES(
            Group.ABOUT,
            "Crash reports",
            "View and export local diagnostic logs",
            listOf("crash", "log", "bug", "diagnostics"),
        ),
        ABOUT(
            Group.ABOUT,
            "About Yumeiro",
            "Version, license, and links",
            listOf("about", "developer", "license", "github", "gpl"),
        ),
        GUIDE(
            Group.ABOUT,
            "User guide",
            "Tips for local playback, Live TV, and sources",
            listOf("guide", "help", "tips", "manual"),
        ),
    }

    fun byGroup(): List<Pair<Group, List<Category>>> =
        Group.entries.mapNotNull { g ->
            val items = Category.entries.filter { it.group == g && it != Category.GUIDE && it != Category.LIBRARY }
            if (items.isEmpty()) null else g to items
        }

    fun fromName(name: String?): Category? =
        name?.let { n -> Category.entries.firstOrNull { it.name.equals(n, ignoreCase = true) } }

    fun search(raw: String): List<Category> {
        val terms = raw.trim().lowercase().split(RX_SETTINGSCATALOG_1).filter { it.isNotEmpty() }
        if (terms.isEmpty()) return emptyList()
        return Category.entries.filter { c ->
            val hay = buildString {
                append(c.title).append(' ')
                append(c.summary).append(' ')
                append(c.group.label).append(' ')
                c.keywords.forEach { append(it).append(' ') }
                c.settings.forEach { append(it).append(' ') }
            }.lowercase()
            terms.all { it in hay }
        }
    }
}
