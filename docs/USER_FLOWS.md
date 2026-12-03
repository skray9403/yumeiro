# Yumeiro — Competitive Research, Information Architecture & User Flows

**Repository:** `skray9403/yumeiro`  
**Stage 3 Status:** Completed — Comparative Research Report

---

## Stage 3: Competitive Research

### 1. Google TV (Android Mobile & TV)
- **Sources:** [Google TV Features](https://tv.google/intl/en_us/features/), [Google TV on Google Play](https://play.google.com/store/apps/details?id=com.google.android.videos&hl=en_US)
- **What it does well:**
  - Unifies cross-provider recommendations, *Continue Watching*, *Live* channels, and a single *Watchlist* in one place without forcing users to jump between apps.
  - Uses clear source/provider attribution on detail pages so users immediately see where a title streams.
  - Offers a dedicated *Library / Watchlist* destination paired with *For You* discovery.
- **Why the interaction works:** Separates *Discovery* (`Home` / `For You`) from *Personal Collection* (`Library` / `Watchlist` + Downloads), keeping top-level navigation minimal while supporting deep catalog filtering.
- **What can be adapted for Yumeiro:**
  - Unified *Continue Watching* rail near the top of Home, *Live TV* channel strip, compact category filter pills (*All · Movies · Series · Anime · Live TV · YouTube · Local*), and unified *Library* (Watchlist, History, Downloads, Local Videos).
  - Clear provider/mirror badges on Detail pages (`CloudStream`, `Aniyomi`, `Stremio`, `Home Server`, `Local`).
- **What should not be copied:** Promotional/shopupsells, ad-driven hero carousels, and cluttered multi-row account promos.
- **How Yumeiro improves the pattern:** Pairs Google TV's cross-source clarity with Yumeiro's per-host circuit breaker health labels, offline-first local video + downloads, and 1:1 `PredictiveBackHandler` morphing dock.

### 2. Apple TV App
- **Sources:** [Apple TV UX Analysis](https://www.hectorosunadesign.com/apple-tv.html), [Apple TV Home Hierarchy Discussion](https://www.reddit.com/r/appletv/comments/zfgdbb/i_guess_this_is_a_compromise_not_really_apple_tv/)
- **What it does well:**
  - Full-bleed feathered hero artwork with soft bottom gradient scrims, bold editorial typography, primary *Play / Resume* pill CTA, and secondary `+` Watchlist toggle.
  - Crisp 16:9 landscape stills for *Continue Watching* / *Up Next* with subtle progress bars and episode metadata (`S2 · E4 · 26m left`).
  - Receding interface chrome so artwork leads from the first viewport.
- **Why the interaction works:** Visual hierarchy relies on scale, contrast scrims, and generous whitespace rather than heavy card borders or chrome slabs.
- **What can be adapted for Yumeiro:**
  - Full-bleed feathered hero spotlight on `Home` (with Play/Resume + Watchlist `+`), 16:9 landscape *Continue Watching* cards, and editorial Detail pages with large feathered backdrops, episode stills, and clean action pills.
  - Floating pill top chrome (`44–48.dp` circles) instead of solid top bars.
- **What should not be copied:** Burying *Continue Watching* below 30 promotional hero slides or hiding category filters behind deep menus.
- **How Yumeiro improves the pattern:** Limits the Hero Spotlight to curated/pinned/resumable picks, keeps *Continue Watching* immediately visible right below the hero, and embeds fast category pills + Search in the morphing bottom dock.

### 3. Material 3 Expressive & Pixel Android 16/17 Native Patterns
- **Sources:** [Compose Material 3 Releases](https://developer.android.com/jetpack/androidx/releases/compose-material3), [M3 Expressive Motion Theming](https://m3.material.io/blog/m3-expressive-motion-theming)
- **What it does well:**
  - `MaterialExpressiveTheme` with `MotionScheme.expressive()` / `MotionScheme.standard()` separates Spatial springs (position/size/shape) from Effects springs (color/alpha).
  - Expressive segmented `ListItem` groups (grouped pill-rows with `24.dp` outer / `4.dp` inner corners), floating toolbars, and dynamic color roles (`surfaceContainerLowest` through `surfaceContainerHighest`).
- **Why the interaction works:** Physics-based springs stay interruptible under rapid gestures and scale naturally across phones, foldables, and tablets (`WindowSizeClass`).
- **What can be adapted for Yumeiro:**
  - Base Material 3 Expressive theme as the single source of truth (retiring custom Tsuki/Afterglow/sparkle overlays).
  - Grouped pill-rows for Settings, Sources, and Mirrors (`PixelSettingsComponents`), `HorizontalFloatingToolbar` / locked 3-capsule `MorphingBottomBar`, and `0.97` press feedback.
- **What should not be copied:** Oversized default paddings or bouncy springs (`dampingRatio < 0.9f`) on zero-sum shared-boundary capsules.
- **How Yumeiro improves the pattern:** Uses critically damped `spring(0.95f, 920f)` on the zero-sum dock paired 1:1 with `PredictiveBackHandler`, and `MotionScheme.expressive()` for cards, sheets, and player container transforms.

---

### 4. Screen & Component Reference Matrix

| Screen / Surface | Primary Reference Pattern | Key Adaptation for Yumeiro |
| :--- | :--- | :--- |
| **Root Shell & Dock** | M3 Expressive + `morphing-dock-predictive-back` | 2-tab (`Home`, `Library`) + `Search` circle in zero-sum `MorphingBottomBar`, 1:1 `PredictiveBackHandler`, floating pill top chrome (`Profile` avatar → Settings). |
| **Home (`For You`)** | Apple TV Hero + Google TV Rails | Full-bleed feathered Hero Spotlight (Play/Resume + `+`), compact filter pills (*All · Movies · Series · Anime · Live TV · YouTube · Local*), 16:9 *Continue Watching*, *Live Channels*, *Yumix / For You* rails. |
| **Library** | Google TV Library + M3 Segmented Lists | Unified *Watchlist*, *Downloads & Vault*, *Local Videos*, *History*, plus quick access to *Sources Hub*, *Websites*, and *Telegram* channels. |
| **Detail Page** | Apple TV Detail + Google TV Providers | Feathered backdrop, Play/Resume + Watchlist `+` + Download split actions, episode stills list, and mirror/source picker with circuit-breaker health badges. |
| **Video Player** | Pure Compose Media3 `PlayerSurface` + Apple TV | Zero XML `PlayerView`, M3 Container Transform entry, portrait/landscape morphing controls, AniSkip/IntroDB pill, Anime4K V2, 90° rotation, subtitle style sheet. |
| **Settings** | Pixel Android 16 / M3 Expressive | Heading inside `MorphingBottomBar` `capCenter`, clean grouped pill-rows, inline search, zero top header slab. |

---

## Stage 4: Information Architecture

### 1. Root Navigation Structure (Zero-Sum 3-Capsule Morphing Dock)
- **Tab 0 — `Home`** (Discovery, Continue Watching, Live TV, Yumix, YouTube, Extensions *For You*)
  - Filterable inline via top/hero-adjacent category pills: `All` · `Movies` · `Series` · `Anime` · `Live TV` · `YouTube` · `Local`
- **Tab 1 — `Library`** (Personal Collection, Offline & Sources)
  - Segmented sections / chips: `Watchlist` · `Downloads & Vault` · `Local Videos` · `History` · `Sources & Sites` (Sources Hub, Extensions, IPTV Playlists, Home Servers, Saved Websites, Telegram Channels)
- **Trailing Dock Circle — `Search`**
  - Morphs `MorphingBottomBar` into Search mode (`capLeft` = Back `←`, `capCenter` = live query input, `capRight` = Clear `✕`).
  - Unified search across Local Videos, Installed Extensions, YouTube, Live TV Channels, and Home Servers.
- **Top Floating Pill Chrome** (44–48dp circles over 34dp top feather, zero solid `TopAppBar`):
  - **Home / Library**: Minimal floating right-side capsule(s): Notifications/Inbox pill (badge when unread) + **Profile Avatar pill** (tap opens Profile Switcher / Settings; long-press or quick menu opens Settings directly, matching `morphing-dock-predictive-back` rule: *no Settings tab in dock*).
  - **Sub-Pages & Settings**: Top stays clean (optional context pill only when needed); **page heading lives inside `capCenter`** of `MorphingBottomBar` (`capLeft` = Back `←`, `capRight` = contextual `⋮` menu or `NONE`).

### 2. Complete Sitemap & Screen Hierarchy

```mermaid
flowchart TD
    Splash[SplashScreen / AppLockGate] --> Root{Root Morphing Dock}

    Root -->|Tab 0| Home[Home: Hero + Continue Watching + Category Rails]
    Root -->|Tab 1| Library[Library: Watchlist + Downloads + Local + Sources]
    Root -->|Search Circle| Search[Unified Search: Online / YouTube / Live / Local]
    Root -->|Top Avatar Pill| ProfileSheet[Profile Switcher & Settings Entry]

    Home -->|Category: Live TV / Rail| LiveHub[Live TV & IPTV Hub]
    Home -->|Category: YouTube / Rail| YouTube[YouTube & Shorts]
    Home -->|Yumix / See All| OnlineRow[Extension / Category Grid]
    Home -->|Release Calendar| Upcoming[Upcoming Schedule]
    Home -->|Hero / Card Tap| Detail[Media Detail Screen]

    Library -->|Watchlist / History| OnlineLibrary[Saved Watchlist & History]
    Library -->|Downloads| Downloads[Downloads & Private Vault]
    Library -->|Sources Hub| SourcesHub[Sources Hub: Installed / Browse / Repos / Servers]
    Library -->|IPTV| PlaylistDetail[Playlist Detail & EPG]
    Library -->|IPTV Market| PlaylistMarket[Playlist Market]
    Library -->|Websites| WebSites[Saved Websites & Sniffer]
    Library -->|Telegram| Telegram[Telegram Account & Public Channels]
    Library -->|Watch Together| WatchTogether[Watch Together Room]
    Library -->|Stats| Stats[Profile Watch Stats]

    SourcesHub -->|Extensions| Extensions[Extension Manager & Market]
    SourcesHub -->|Health| SourceHealth[Provider Circuit-Breaker Health]

    ProfileSheet --> Settings[Settings Home]
    ProfileSheet --> Inbox[Push Alerts & Inbox]

    Settings --> Appearance[Appearance & Base M3E Options]
    Settings --> PlayerPrefs[Video Player Controls & Quality]
    Settings --> NetworkProxy[Network, DoH/DoT & Proxy]
    Settings --> PrivacyTracking[Privacy & Tracking V2: AniList/MAL/Kitsu/Trakt/Simkl]
    Settings --> Backup[Backup & Restore Center]
    Settings --> YouTubeAccount[YouTube Cookies & Account]
    Settings --> UserGuide[Illustrated User Guide & Updates]

    Detail -->|Play / Resume| Player[Pure Compose Media3 Player]
    Home -->|Continue Watching Tap| Player
    LiveHub -->|Channel Tap| Player
    YouTube -->|Video / Shorts Tap| Player
    Search -->|Playable Result| Player
```

### 3. Feature-to-Screen Mapping (Zero Orphaned Features)

| Feature Domain | Destination Screen(s) | Entry Point |
| :--- | :--- | :--- |
| **Hero Spotlight & Continue Watching** | `HomeScreen` | Root Tab 0 (`Home`) |
| **Yumix & Extension For You Feeds** | `HomeScreen` (rails) → `OnlineRowScreen`, `OnlineUpcomingScreen` | Root Tab 0 + category pills |
| **Media Detail, Episodes & Mirrors** | `OnlineDetailScreen` (with `SourceSelector` & circuit-breaker health) | Tap any Hero, Rail, or Search card |
| **Pure Compose Video Player** | `VideoPlayerScreen` (`PlayerSurface`, Anime4K V1/V2, 90° rotate, AniSkip, Subtitles, PiP, Mini-Player) | Container Transform from any playable item |
| **Live TV, M3U, EPG & Torrent** | `StreamScreen` / `LiveTvHub`, `PlaylistDetailScreen`, `PlaylistMarketScreen` | `Home` (`Live TV` pill) or `Library` → IPTV |
| **YouTube & Shorts (No Login)** | `YouTubeScreens`, `ShortsPlayer`, `YtChannelPage` | `Home` (`YouTube` pill) or Search |
| **Local Videos & Hidden Folders** | `VideoLibraryScreen` | `Home` (`Local` pill) or `Library` → Local Videos |
| **Watchlist & Watch History** | `LibraryScreen` (`Watchlist` / `History`), `OnlineHistoryScreen` | Root Tab 1 (`Library`) |
| **Downloads & Private Vault** | `DownloadsScreen`, `PrivateVault`, `DownloadSheet` | `Library` → Downloads |
| **Extensions & Home Servers** | `SourcesHubScreen` (CloudStream, Aniyomi, Stremio, JS, Jellyfin/Plex/DLNA/WebDAV/SMB), `ExtensionsScreen`, `ExtensionMarketScreen`, `SourceHealthScreen` | `Library` → Sources & Sites |
| **Websites & Telegram Media** | `WebSitesScreen`, `PageStreamFinderDialog`, `TelegramAccountScreen`, `TelegramChannelScreen` | `Library` → Sources & Sites |
| **Watch Together & Casting** | `WatchTogetherScreen`, `CastSupport` | `Library` → Watch Together / Player & Detail `Cast` pill |
| **Profiles, Stats & Settings** | `ProfileUi`, `StatsScreen`, `SettingsScreen` + all sub-pages | Top-right Profile Avatar pill |
| **Android TV & App Widget** | `TvNavRail` + `ContinueWidget` (Glance Compose) | TV launcher / Home screen widget |

### 4. Proposed Changes from Legacy Structure
1. **Removed**: `Music` tab, `NowPlayingScreen`, `EqualizerScreen` (if music-only; audio track/volume boost stays in Video Player), `YtMusicBrowse`, `MangaScreens`, `NovelScreens`, `ReadingLibrary`, `NovelSources`.
2. **Consolidated**: Merged `Videos` tab + `OnlineHome` + `Stream` discovery into `Home` (via Apple TV / Google TV category pills and rails), and merged `Downloads`, `OnlineLibrary`, `SourcesHub`, `WebSites`, `Telegram`, and `Local Videos` cleanly under `Library`.
3. **Relocated**: Moved `Settings` and `Inbox` out of crowded top-bar icon rows into the Profile Avatar pill + `MorphingBottomBar` bottom-dock heading pattern; moved `Search` exclusively to the dock's trailing circle.

---

## Stage 5: User Flows & Edge-Case Register

### 1. Primary & Secondary User Journeys

#### Flow A: First-Run, Profile PIN & Returning Launch
1. **Entry**: App cold start → `SplashScreen` (moon logo + `"Yumeiro"` crossfade `0.7s`, `0.3s` reduced-motion, tap to skip).
2. **Decision — Profile Lock Enabled?**:
   - **Yes**: `AppLockGate` prompts PIN / biometric → valid PIN unlocks active `ProfileScope` → `HomeScreen`. Invalid PIN shakes field (`MotionScheme.expressive()`) with clear error copy.
   - **No**: Direct crossfade to `HomeScreen` (no flash).
3. **First-Time Empty State**: If zero extensions, zero IPTV playlists, and zero local videos exist, `HomeScreen` renders an Apple TV-style onboarding spotlight card (*"Add your first source or folder"*) with direct CTAs to `SourcesHub` and `PermissionCenter` (never a blank screen).

#### Flow B: Home Discovery → Detail → Mirror Selection → Playback (Container Transform)
1. **Entry**: `HomeScreen` (`Tab 0`, `MorphingBottomBar` in Root Tab 0 mode).
2. **Filter & Browse**:
   - Tap category pill (`All`, `Movies`, `Series`, `Anime`, `Live TV`, `YouTube`, `Local`) → `AnimatedContent` filters Hero + rails smoothly; scroll past `70px` compacts dock to `0.84x` (Safari-style, labels preserved).
   - Tap Hero `+` or long-press any card (`SplitContextMenu` with tap-and-drag scrub) → toggles Watchlist / Pin / Download / Share.
3. **Open Detail**: Tap any title card → **M3 Shared Axis X** (`±30.dp`, `260ms`) to `OnlineDetailScreen`; `MorphingBottomBar` morphs into Detail mode (`capLeft` = `←`, `capCenter` = title, `capRight` = `Cast` + `⋮`).
4. **Select Mirror & Play**:
   - Tap `Play / Resume` → `StreamResolver` ranks mirrors using per-host circuit-breaker health.
   - **Success**: **M3 Container Transform** (`310ms`) expands from tapped CTA/card bounds into `VideoPlayerScreen` (`PlayerSurface` + Portrait/Landscape Player dock).
   - **Browser-Check / 403 Challenge**: `BrowserCheckHost` sheet opens with *"Complete check on site"* + *"Try again"* recovery.
   - **All Mirrors Failed**: Inline error banner with *"Switch source"* (opens `SourceSelector` with circuit-breaker badges) and *"Retry"*.

#### Flow C: 1:1 Predictive Back & Floating Mini-Player
1. **Standard Sub-Screen Back**: User swipes from left/right edge → `PredictiveBackHandler` drives `predictiveBackProgress` (`0f..1f`) 1:1:
   - Outgoing screen scales `1.00f → 0.89f`, rounds corners `0.dp → 28.dp`, shifts `±26.dp`.
   - `backStack[size - 2]` renders live underneath (`0.94f → 1.00f`, `alpha 0.72f → 1.00f`).
   - `MorphingBottomBar` interpolates `lerpDockSpec(current, previous, p)` in lockstep (`snapTo`).
   - Release `p >= 0.36f` commits pop; `p < 0.36f` springs back (`spring(0.95f, 920f)`).
2. **Player Minimize / Back**: Swiping down or pressing Back during active video playback collapses `VideoPlayerScreen` into the floating PiP / mini-player capsule without interrupting Media3 playback.

#### Flow D: Unified Search (`MorphingBottomBar` Search Mode)
1. **Entry**: Tap trailing `Search` circle in `MorphingBottomBar` from `Home` or `Library`.
2. **App Response**: `capLeft` morphs to `←` (`leftIconMorph = 1.0`), `capCenter` expands to live text input, `capRight` becomes `✕` Clear.
3. **Execution**: Typing queries Local Videos, Extensions, YouTube, Live TV, and Home Servers in parallel with debounced results grouped by source; tapping a result opens `OnlineDetailScreen` or `VideoPlayerScreen`.

#### Flow E: Library, Downloads, Sources & Settings
1. **Library (`Tab 1`)**: Switch between `Watchlist`, `Downloads & Vault` (with PIN-gated `PrivateVault`), `Local Videos`, `History`, and `Sources & Sites` (`SourcesHub`, `PlaylistDetail`, `WebSites`, `Telegram`, `WatchTogether`).
2. **Settings**: Tap top-right `Profile Avatar` pill → Profile Switcher / `SettingsScreen`. `MorphingBottomBar` displays `"Settings"` (or active sub-page heading) in `capCenter` (`capLeft` = `←`, `capRight` = `⋮` or `NONE`), with zero top header slab.

---

### 2. Transition & Interaction Specification

| Transition | Mechanism | Timing / Physics |
| :--- | :--- | :--- |
| **Root Tab Swap (`Home` ↔ `Library`)** | `fadeIn` / `fadeOut` + dock `tabPos` | `150ms` in / `120ms` out; dock `spring(0.95f, 920f)` |
| **Forward Navigation (Detail / Library sub-pages / Settings)** | M3 Shared Axis X | `±30.dp`, `260ms`, `CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)` |
| **Player Launch** | M3 Container Transform | `310ms` from tapped card/CTA `Rect` |
| **Predictive Back** | `PredictiveBackHandler` 1:1 | `snapTo` during drag (`commit >= 0.36f`), `spring(0.95f, 920f)` on release |
| **Press Feedback** | `graphicsLayer` scale | `scale(0.97f)` over `160ms` ease-out |
| **Context Menu (`SplitContextMenu`)** | Tap or Press-Hold-Drag | Anchored `boundsInRoot()`, `~400ms` dwell expands layered submenu card, haptic tick per row |

---

### 3. Edge-Case & Recovery Register

| Edge Case | App Response & Recovery Path |
| :--- | :--- |
| **Offline / Network Lost** | Non-blocking offline banner; `Home` & `Library` seamlessly surface Local Videos, Permanent/Offline Downloads, and cached metadata. |
| **Storage Permission Denied** | `PermissionCenter` card explains why media access is needed with *"Grant access"* and *"Browse online only"* fallback. |
| **Empty Search / Empty Filter** | Clear empty-state message with *"Clear filters"* or *"Search installed sources"* action; never an unlabelled blank screen. |
| **Extension / Source Failure (403 / Timeout)** | Circuit breaker marks host degraded; `SourceSelector` shows health badge and auto-fails over to next healthy mirror. |
| **Interrupted Download / App Kill** | `DownloadWorker` persists piece/byte state; `DownloadsScreen` shows *"Paused — Resume"* with storage-full guard (`DiskFullGuard`). |
| **Reduced Motion Enabled** | `SplashScreen` shortens to `0.3s`, skeleton shimmer stops (static placeholder), and Shared Axis / Container transforms degrade to crossfades. |
