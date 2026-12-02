package dev.asfakul.yumeiro.ui.components.litestream

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Rect

/**
 * All navigation destinations in LiteStream.
 * Root tabs (Home, Library) share the 2-tab persistent morphing dock.
 * All other routes morph the same root dock without unmounting it.
 */
sealed interface ScreenRoute {
    data object Home : ScreenRoute
    data object Library : ScreenRoute
    data class Detail(val itemId: String) : ScreenRoute
    data class Player(val itemId: String, val episodeIndex: Int = 0) : ScreenRoute
    data object Search : ScreenRoute
    data object SettingsHub : ScreenRoute
    data class SettingsSub(val page: SettingsSubpage) : ScreenRoute

    val isRootTab: Boolean
        get() = this is Home || this is Library
}

enum class SettingsSubpage(val title: String, val subtitle: String) {
    SOURCES("Sources", "Aniyomi, Mihon, Stremio, JS & home servers"),
    TELEGRAM("Telegram", "Public channels & private chat streams"),
    WEBSITES("Websites", "Play videos from any site with ad-blocking"),
    VIDEO_PLAYER("Video player", "Gestures, double-tap seek & hardware decode"),
    VIDEO_QUALITY("Video quality", "Preferred resolution, codecs & TorrServer"),
    SUBTITLES("Subtitles & intros", "Track language, styling & skip intro/outro"),
    DOWNLOADS("Downloads", "Quality, folders, clean-up & Private downloads"),
    TRACKING("Tracking", "AniList, MyAnimeList, Kitsu & Trakt sync"),
    YOUTUBE("YouTube account", "Anonymous playback or Google sign-in"),
    NOTIFICATIONS("Notifications", "New episodes, downloads & extension updates"),
    NETWORK("Network", "DNS-over-HTTPS, proxy & connection retries"),
    BATTERY("Background & battery", "Unrestricted background downloads & sync"),
    PRIVACY("Privacy & security", "Incognito mode, app lock & Android permissions")
}

enum class LibrarySegment(val label: String) {
    UP_NEXT("Up Next"),
    WATCHLIST("Watchlist"),
    DOWNLOADS("Downloads")
}

@Immutable
data class Episode(
    val number: Int,
    val code: String,
    val title: String,
    val duration: String,
    val synopsis: String,
    val progress: Float = 0f
)

@Immutable
data class StreamSource(
    val id: String,
    val name: String,
    val provider: String,
    val quality: String,
    val codec: String,
    val size: String,
    val audio: String,
    val streamUrl: String
)

@Immutable
data class MediaItem(
    val id: String,
    val title: String,
    val category: String,
    val year: Int,
    val rating: String,
    val rottenTomatoes: String,
    val qualityBadge: String,
    val maturity: String,
    val tagline: String,
    val synopsis: String,
    val resumeLabel: String,
    val progress: Float,
    val timeLeft: String,
    val downloadSize: String,
    val artworkResName: String,
    val inWatchlist: Boolean = false,
    val isDownloaded: Boolean = false,
    val episodes: List<Episode> = emptyList(),
    val sources: List<StreamSource> = emptyList()
)

@Immutable
data class CastDevice(
    val id: String,
    val name: String,
    val subtitle: String
)

@Immutable
data class ContextMenuRequest(
    val itemId: String,
    val anchorBoundsInRoot: Rect
)

@Immutable
data class PlayerUiState(
    val isPlaying: Boolean = true,
    val currentSeconds: Int = 2200,
    val totalSeconds: Int = 3250,
    val activeSourceIndex: Int = 2,
    val activeAudioTrack: String = "English · Dolby Atmos",
    val activeSubtitleTrack: String = "English (CC)",
    val playbackSpeed: String = "1.0×",
    val aspectRatio: String = "Fit",
    val sleepTimer: String = "Off",
    val anime4kEnabled: Boolean = false,
    val isLandscapeFullscreen: Boolean = false,
    val isLocked: Boolean = false,
    val activeTabIndex: Int = 0, // 0 = Sources, 1 = Episodes
    val showAudioSheet: Boolean = false,
    val showCastSheet: Boolean = false,
    val showMoreDrawer: Boolean = false,
    val connectedCastDeviceId: String? = null
)

/**
 * Complete state backing all 13 Yumeiro-derived Settings sub-pages.
 */
@Immutable
data class AppSettingsState(
    // Sources
    val stremioAddonEnabled: Boolean = true,
    val aniyomiRepoEnabled: Boolean = true,
    val jellyfinServerEnabled: Boolean = true,
    val autoUpdateExtensions: Boolean = true,
    // Telegram
    val telegramSignedIn: Boolean = false,
    val telegramStreamCache: Boolean = true,
    val telegramParallelChunks: String = "4",
    // Websites
    val webAdBlocker: Boolean = true,
    val webBlockPopups: Boolean = true,
    val webDesktopUserAgent: Boolean = false,
    // Video Player
    val doubleTapSeekSec: String = "10s",
    val swipeBrightnessVolume: Boolean = true,
    val hardwareDecoding: Boolean = true,
    val autoPipOnHome: Boolean = true,
    val rememberPlaybackSpeed: Boolean = false,
    // Video Quality & TorrServer
    val preferredWifiQuality: String = "Best",
    val preferredMobileQuality: String = "1080p",
    val preferHevcAv1: Boolean = true,
    val torrServerEnabled: Boolean = true,
    val torrServerUrl: String = "http://127.0.0.1:8090",
    // Subtitles & Intros
    val defaultSubtitleLang: String = "English",
    val subtitleFontSize: String = "Medium",
    val autoSkipIntro: Boolean = true,
    val autoSkipOutro: Boolean = false,
    // Downloads
    val askBeforeDownload: Boolean = true,
    val downloadWith: String = "ADM",
    val autoDeleteWatched: String = "Never",
    val permanentByDefault: Boolean = false,
    val downloadEpisodeQuality: String = "Best",
    val concurrentDownloads: String = "2",
    val saveYtToPhoneGallery: Boolean = true,
    val showDownloadTips: Boolean = true,
    val hidePrivateEntry: Boolean = false,
    // Tracking
    val trackingStyle: String = "Classic",
    val traktConnected: Boolean = true,
    val aniListConnected: Boolean = true,
    val malConnected: Boolean = false,
    val autoScrobbleAt80: Boolean = true,
    // YouTube account
    val youtubeSignedIn: Boolean = false,
    val youtubeSponsorBlock: Boolean = true,
    val youtubeReturnDislikes: Boolean = true,
    // Notifications
    val notifyNewEpisodes: Boolean = true,
    val notifyDownloads: Boolean = true,
    val notifyAppUpdates: Boolean = true,
    // Network
    val dohProvider: String = "Cloudflare",
    val proxyEnabled: Boolean = false,
    val forceIpv4: Boolean = false,
    // Background & battery
    val batteryUnrestricted: Boolean = true,
    val wifiOnlyBackgroundSync: Boolean = true,
    // Privacy & security
    val incognitoMode: Boolean = false,
    val appLockBiometric: Boolean = false,
    val hideInRecents: Boolean = false
)

object LiteStreamCatalog {
    val filterChips = listOf("All", "Originals", "Movies", "Series", "Sci-Fi", "Drama", "Thriller")
    val audioTracks = listOf("English · Dolby Atmos", "Hindi · 5.1 Surround", "English · Stereo")
    val subtitleTracks = listOf("English (CC)", "Hindi", "Off")
    val speeds = listOf("0.75×", "1.0×", "1.25×", "1.5×", "2.0×")
    val aspectRatios = listOf("Fit", "Fill", "16:9", "20:9")
    val sleepTimers = listOf("Off", "15 min", "30 min", "60 min", "End of ep")

    val castDevices = listOf(
        CastDevice("oled", "Living Room OLED TV", "Google TV · 4K HDR"),
        CastDevice("tablet", "Pixel Tablet", "Hub Mode"),
        CastDevice("nest", "Bedroom Nest Hub", "Display")
    )

    val defaultSources = listOf(
        StreamSource("s1", "Hblinks HubCloud 10Gbps · BluRay", "HDHub4U", "1080p", "BluRay · Direct", "2.5 GB", "Dolby", "https://example.invalid/stream1.m3u8"),
        StreamSource("s2", "HubCloud [Pixeldrain] DD5.1", "HDHub4U", "1080p", "BluRay · Direct", "3.5 GB", "Dolby", "https://example.invalid/stream2.m3u8"),
        StreamSource("s3", "Direct CDN · 4K HDR10+", "Stremio Add-on", "2160p", "WEB-DL · Direct", "5.4 GB", "Atmos", "https://example.invalid/stream3.m3u8"),
        StreamSource("s4", "Hblinks Fast Mirror · 720p", "HDHub4U", "720p", "BluRay · Direct", "1.2 GB", "Dolby", "https://example.invalid/stream4.m3u8"),
        StreamSource("s5", "Jellyfin Home Server · Remux", "Local NAS", "2160p", "HEVC · Local", "4.1 GB", "TrueHD", "https://example.invalid/stream5.m3u8"),
        StreamSource("s6", "TorrServer Cached · 1080p", "TorrServer", "1080p", "x265 · P2P", "1.8 GB", "AAC", "https://example.invalid/stream6.m3u8")
    )

    val initialItems = listOf(
        MediaItem(
            id = "morning-show",
            title = "The Morning Show",
            category = "Drama",
            year = 2026,
            rating = "8.2",
            rottenTomatoes = "84%",
            qualityBadge = "4K HDR",
            maturity = "TV-MA",
            tagline = "Behind the studio lights, power struggles and journalism collide.",
            synopsis = "An inside look at the lives of the people who help America wake up in the morning, exploring the unique challenges faced by the men and women who carry out this daily televised ritual.",
            resumeLabel = "Resume S1, E5",
            progress = 0.68f,
            timeLeft = "S1, E5 · 18m left",
            downloadSize = "4.8 GB",
            artworkResName = "hero_morning",
            inWatchlist = true,
            isDownloaded = true,
            episodes = listOf(
                Episode(1, "S1, E1", "In the Dark Night of the Soul", "58m", "A morning news anchor faces a sudden broadcast shake-up.", 1.0f),
                Episode(2, "S1, E2", "A Seat at the Table", "54m", "Negotiations escalate behind the scenes at UBA.", 1.0f),
                Episode(3, "S1, E3", "Chaos is the New Cocaine", "56m", "A surprise announcement forces the producers to pivot.", 1.0f),
                Episode(4, "S1, E4", "That Woman", "52m", "An internal investigation puts every desk under pressure.", 1.0f),
                Episode(5, "S1, E5", "No One's Gonna Harm You", "54m", "Live coverage spirals as the board prepares an emergency vote.", 0.68f)
            ),
            sources = defaultSources
        ),
        MediaItem(
            id = "widows-bay",
            title = "Widow's Bay",
            category = "Thriller",
            year = 2026,
            rating = "8.0",
            rottenTomatoes = "89%",
            qualityBadge = "4K HDR",
            maturity = "TV-14",
            tagline = "A storm-cut coastal town hides a decades-old secret.",
            synopsis = "When the ferry stops running to Widow's Bay, the mayor and a visiting journalist uncover why the lighthouse beam was deliberately darkened.",
            resumeLabel = "Resume S1, E2",
            progress = 0.42f,
            timeLeft = "S1, E2 · 29m left",
            downloadSize = "3.4 GB",
            artworkResName = "wide_widows",
            inWatchlist = true,
            episodes = listOf(
                Episode(1, "S1, E1", "Low Tide", "49m", "The last autumn ferry leaves behind an unexpected guest.", 1.0f),
                Episode(2, "S1, E2", "Fog Signal", "51m", "A rusted logbook surfaces near the breakwater.", 0.42f)
            ),
            sources = defaultSources
        ),
        MediaItem(
            id = "stick",
            title = "Stick",
            category = "Originals",
            year = 2026,
            rating = "7.9",
            rottenTomatoes = "91%",
            qualityBadge = "4K HDR",
            maturity = "TV-MA",
            tagline = "One last shot on the back nine.",
            synopsis = "A washed-up pro golfer bets his remaining savings on coaching a fiercely talented 17-year-old phenom across a chaotic regional circuit.",
            resumeLabel = "Play S1, E1",
            progress = 0.14f,
            timeLeft = "S1, E1 · New Episode",
            downloadSize = "2.9 GB",
            artworkResName = "wide_stick",
            episodes = listOf(
                Episode(1, "S1, E1", "Opening Tee", "44m", "A chance driving-range encounter changes everything.", 0.14f),
                Episode(2, "S1, E2", "Mulligan", "42m", "Qualifier week puts their makeshift partnership to the test.", 0f)
            ),
            sources = defaultSources
        ),
        MediaItem(
            id = "silo",
            title = "Silo",
            category = "Sci-Fi",
            year = 2025,
            rating = "8.3",
            rottenTomatoes = "92%",
            qualityBadge = "4K HDR",
            maturity = "TV-MA",
            tagline = "The truth lies outside the airlock.",
            synopsis = "In a ruined and toxic future, thousands live in a giant silo deep underground. After its sheriff breaks a cardinal rule, an engineer uncovers shocking secrets.",
            resumeLabel = "Resume S2, E1",
            progress = 0.25f,
            timeLeft = "S2, E1 · 44m left",
            downloadSize = "5.1 GB",
            artworkResName = "poster_silo",
            inWatchlist = true,
            isDownloaded = true,
            episodes = listOf(
                Episode(1, "S2, E1", "The Engineer", "58m", "Juliette discovers she is not alone beyond the ridge.", 0.25f),
                Episode(2, "S2, E2", "Order", "55m", "Mechanical prepares for a blackout across the lower levels.", 0f)
            ),
            sources = defaultSources
        ),
        MediaItem(
            id = "sugar",
            title = "Sugar",
            category = "Movies",
            year = 2025,
            rating = "7.7",
            rottenTomatoes = "82%",
            qualityBadge = "4K HDR",
            maturity = "TV-MA",
            tagline = "A private detective with a code in neon-drenched Los Angeles.",
            synopsis = "John Sugar investigates the mysterious disappearance of a legendary Hollywood producer's beloved granddaughter.",
            resumeLabel = "Play S1, E1",
            progress = 0f,
            timeLeft = "S1, E1 · 48m",
            downloadSize = "3.8 GB",
            artworkResName = "poster_sugar",
            episodes = listOf(
                Episode(1, "S1, E1", "Olivia", "48m", "Sugar returns from Tokyo to take a high-profile missing person case.", 0f)
            ),
            sources = defaultSources
        ),
        MediaItem(
            id = "finch",
            title = "Finch",
            category = "Movies",
            year = 2024,
            rating = "7.4",
            rottenTomatoes = "76%",
            qualityBadge = "4K HDR",
            maturity = "PG-13",
            tagline = "A journey across a scorched continent.",
            synopsis = "On a post-apocalyptic Earth, a robotics engineer builds a lifelike android to care for his beloved dog on a cross-country road trip.",
            resumeLabel = "Play Movie",
            progress = 0f,
            timeLeft = "1h 55m",
            downloadSize = "4.2 GB",
            artworkResName = "poster_finch",
            episodes = listOf(
                Episode(1, "Movie", "Finch (Full Feature)", "115m", "Complete 4K HDR feature presentation.", 0f)
            ),
            sources = defaultSources
        )
    )
}
