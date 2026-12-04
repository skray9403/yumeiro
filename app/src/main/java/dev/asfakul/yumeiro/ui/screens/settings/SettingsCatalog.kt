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
            "Look & feel",
            "System, Light, or Dark theme with Material You",
            listOf("theme", "dark", "light", "system", "material you", "dynamic", "color", "colour", "appearance"),
            settings = listOf("Theme", "System", "Light", "Dark", "Material You"),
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
            "Downloads",
            "Audio quality for downloads only and offline preferences",
            listOf("download", "audio", "quality", "flac", "lossless", "bitrate", "offline", "storage", "wifi", "mobile"),
            settings = listOf("Download audio quality", "Wi-Fi", "Mobile data"),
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
            "Sources",
            "Home servers (Jellyfin, Emby, Plex, DLNA, SMB, WebDAV), Stremio, Aniyomi, Mihon, and script repos",
            listOf("sources", "extensions", "repo", "addon", "jellyfin", "plex", "emby", "dlna", "smb", "webdav", "stremio", "aniyomi", "mihon", "mangayomi"),
            route = "sources",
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
            val items = Category.entries.filter { it.group == g && it != Category.GUIDE }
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
