# Yumeiro — Product Requirements Document (PRD)

**Stage:** 1/15 — Product Discovery *(Updated with User Scope Decisions)*  
**Repository:** `skray9403/yumeiro` (fork of `siamform/yumeiro`, v2.3.0, `main` @ `49cd1f7`)  
**Platform:** Android 9+ (`minSdk = 28` phone, `minSdk = 24` TV, `compileSdk = 37`, `targetSdk = 37`)  
**Tech Stack:** Kotlin `2.4.21`, Pure Jetpack Compose (`composeBom = 2026.09.00`, zero XML UI), Base Material 3 Expressive (`MaterialTheme` + `MotionScheme`), Navigation Compose `2.10.2`, Media3 `1.11.1` (`PlayerSurface`) + NextLib FFmpeg, Coil, QuickJS, TDLib, libtorrent4j

---

## 1. Core Purpose & Product Positioning
Yumeiro (夢色) is a free, open-source, offline-first, ad-free **all-in-one Android video, anime, live TV, and streaming media hub**, designed with an editorial **Apple TV + Google TV** experience on **base Material 3 Expressive**.

---

## 2. Confirmed Scope Cuts & Target Architecture (User-Approved)
1. **Remove Music Tab & All Music Streaming Backend**:
   - Remove `Music` tab, `MusicScreen`, `MusicMix`, `NowPlayingScreen`, `YtMusicBrowse`, `MusicPlayerManager`, `YouTubeAudioDataSource`, `youtube/music/`, `lyrics/` (`LrcLib`, `EmbeddedLyrics`), `scrobble/` (`LastFm`), and music-only services/tests.
2. **Remove All Reading Backend & Frontend**:
   - Remove `MangaScreens`, `NovelScreens`, `NovelSources`, `ReadingLibrary`, `sources/manga/`, `sources/novel/`, `sources/tachiyomi/MihonMangaProvider`, `lnreader_*.js`, `mangayomi_runtime.js`, and reading-only tracking/tests.
3. **2-Tab Root Navigation (`Home` + `Library`)**:
   - Replace the 4-tab `MTBottomBar` with the persistent zero-sum 3-capsule `MorphingBottomBar` featuring **2 primary tabs (`Home`, `Library`) + trailing Search circle**, plus `PredictiveBackHandler` 1:1 scrubbing.
4. **Base Material 3 Expressive Theme Only**:
   - Retire custom multi-theme overrides (`Tsuki`, `Afterglow`, `DreamBackdrop` sparkles/sky, glassmorphism modifiers) in favor of clean **base Material 3 Expressive** (`MaterialTheme.colorScheme` with Dynamic Color + Light/Dark/AMOLED fallback, expressive shapes, and `MotionScheme`).
5. **100% Pure Jetpack Compose**:
   - Migrate `yumeiro_player_view.xml` / `yumeiro_player_view_surface.xml` to pure Compose Media3 `PlayerSurface` (and Glance Compose for `ContinueWidget`), achieving zero XML UI layouts.
6. **UI/UX Reference Direction — Apple TV & Google TV**:
   - **Apple TV**: Full-bleed feathered hero spotlight carousel with primary Play/Resume pill CTA + Watchlist `+`, crisp 16:9 landscape rails, generous whitespace, and receding chrome.
   - **Google TV**: Unified *For You* / *Live* / *Watchlist* / *Sources* organization, clear provider/source badges, compact filter pills, and rich detail pages with episodes, trailers/stills, and mirror selection.

---

## 3. Preserved Feature Inventory (100% Retained)
- **Home & Yumix**: Continue Watching, *For You* endless video/online feed, Yumix personalized feed (30 pinned sources, category/source filters).
- **Local Video & Media3 Player**: Device video grid, hidden folders, resume points, `PlayerSurface`, NextLib FFmpeg, Anime4K V1/V2, 90°/180°/270° rotation, pinch-to-zoom, vertical brightness/volume bars, hold-to-speed, AniSkip/IntroDB, subtitle search (OpenSubtitles, SubDL, SubSource) & live style editor, PiP, external players, customizable player controls.
- **Online Streaming & Extensions**: CloudStream, Aniyomi, Stremio, JavaScript sources, Home Servers (Jellyfin, Emby, Plex, DLNA, WebDAV, SMB), Extension Market, Source Finding V2, Source Health / circuit breaker.
- **YouTube, Live TV, Sites, Telegram & Watch Together**: Account-free YouTube & Shorts, IPTV/M3U playlists, Playlist Market, Country sheet, EPG, torrent/magnet (`LtCore`), WebView stream sniffer, Saved Websites + element blocker, TDLib public Telegram channels, Watch Together, Casting.
- **Library, Downloads, Profiles & Tracking**: My List, Watch History, Offline/Permanent Downloads, Private Vault, Multi-profile PIN lock & gallery avatars, Stats, Tracking V2 (AniList, MAL, Kitsu, Trakt, Simkl), Backup Center, Push Alerts/Inbox, In-App Updater, Android TV Rail.
