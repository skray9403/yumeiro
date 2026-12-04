# Yumeiro — Wireframes & Design System

**Repository:** `skray9403/yumeiro`  
**Stage 6 Status:** Completed — Grayscale Structural Wireframes & Responsive Layout Specifications

---

## Stage 6: Low-Fidelity Grayscale Wireframes

*(Strict grayscale structural focus: layout hierarchy, component placement, scrolling behavior, responsive panes, and required states — zero color, gradients, or shadows.)*

### 1. Root Shell & Persistent 324dp Morphing Dock
```text
+--------------------------------------------------+
| [status bar inset]             (Inbox) (Avatar)  | <- Floating 44dp top pills (Home/Library only)
|                                                  |
|              EDGE-TO-EDGE CONTENT                |
|            (Vertical Scroll / Pager)             |
|                                                  |
|  +--------------------+  +--------------------+  |
|  | [Home]   [Library] |  |      (Search)      |  | <- Root Tab 0/1: 263 + 9 + 52 = 324dp
|  +--------------------+  +--------------------+  |
+--------------------------------------------------+
```
- **Component Inventory**: Root `Box`, `PredictiveBackContainer`, `FloatingTopPills` (Inbox + Profile Avatar on Home/Library; omitted on Settings/Detail where heading lives in dock), `MorphingBottomBar` (`52.dp` height, `10.dp` above `navigationBarsPadding()`).
- **Responsive Rule**: Fit-scale `min(1f, (widthDp - 22f) / 324f)` on narrow phones (`<346.dp`). On Medium/Expanded (`WindowSizeClass` tablets/foldables) and Android TV, root tabs shift to a left `NavigationRail` / `TvNavRail` while Search remains accessible from the rail header.
- **States**: Root Tab 0 (`Home`), Root Tab 1 (`Library`), Scroll Compact (`0.84x` scale, labels retained), Search (`52 + 8 + 204 + 8 + 52`), Detail (`52 + 8 + 164 + 8 + 92`), Settings (`52 + 8 + 204 + 8 + 52` or `52 + 8 + 264`), Portrait Player (`52 + 7 + 138 + 7 + 120`), Hidden (Fullscreen landscape / locked controls).

---

### 2. Home (`Tab 0` — Apple TV + Google TV Discovery)
```text
+--------------------------------------------------+
|                              (Inbox)   (Avatar)  |
| +----------------------------------------------+ |
| |                                              | |
| |        HERO SPOTLIGHT CAROUSEL (16:10)       | |
| |        Title · Genre · Provider Badge        | |
| |        [ ▶ Play / Resume ]   [ + Watchlist ] | |
| |        • ○ ○                                 | |
| +----------------------------------------------+ |
| (All) (Movies) (Series) (Anime) (Live) (YT) (Loc)| <- Horizontal Filter Chips
|                                                  |
| CONTINUE WATCHING                          See > |
| +------------------+ +------------------+        |
| | 16:9 Still       | | 16:9 Still       |        | <- Horizontal LazyRow
| | [====----] 45%   | | [======--] 75%   |        |
| | Title · S2 E4    | | Title · 18m left |        |
| +------------------+ +------------------+        |
|                                                  |
| LIVE TV & CHANNELS                         See > |
| +------------+ +------------+ +------------+     |
| | 16:9 Logo  | | 16:9 Logo  | | 16:9 Logo  |     |
| | Ch Name    | | Ch Name    | | Ch Name    |     |
| +------------+ +------------+ +------------+     |
|                                                  |
| FOR YOU / YUMIX RAILS                      See > |
| +---------+ +---------+ +---------+              |
| | 2:3     | | 2:3     | | 2:3     |              | <- Poster cards (long-press SplitContextMenu)
| | Poster  | | Poster  | | Poster  |              |
| +---------+ +---------+ +---------+              |
+--------------------------------------------------+
```
- **Component Inventory**: `HorizontalPager` Hero Carousel, `LazyRow` Filter Chips, `LazyColumn` of Section Headers + `LazyRow` Rails (16:9 Continue Watching, 16:9 Live Channels, 2:3 Poster Rails, Upcoming Banner).
- **States**: Loading (shaped grayscale skeletons), First-Time Empty (*"Add your first source or local folder"* spotlight), Offline (Local Videos + Downloads surfaced at top), Error (inline retry banner per failed feed), Populated.

---

### 3. Library (`Tab 1` — Personal Collection & Sources)
```text
+--------------------------------------------------+
|                              (Inbox)   (Avatar)  |
| LIBRARY                                          |
| (Watchlist) (Downloads) (Local) (History) (Srcs) | <- Segmented Filter Chips
|                                                  |
| +----------------------------------------------+ |
| | [Group: Permanent / Offline / Private Vault] | | <- Grouped Pill-Rows or 2-Col Grid
| +----------------------------------------------+ |
| | Quick Access Tiles (under Sources & Sites):  | |
| | [ Sources Hub ]      [ IPTV Playlists ]      | |
| | [ Saved Websites ]   [ Telegram Channels ]   | |
| | [ Watch Together ]   [ Profile Stats ]       | |
| +----------------------------------------------+ |
+--------------------------------------------------+
```
- **Component Inventory**: Segmented section chips, 2-column adaptive grid (`Watchlist`, `Local Videos`, `History`), grouped pill-rows (`Downloads`, `Private Vault`, `Sources & Sites` tiles).
- **Responsive Rule**: On tablets/foldables, uses `ListDetailPaneScaffold` (section list + detail grid/preview pane).
- **States**: Loading skeleton, Empty per sub-tab with direct CTA (*"Browse Home"*, *"Add IPTV Playlist"*, *"Connect Home Server"*), PIN-locked `PrivateVault` prompt.

---

### 4. Media Detail Screen (`OnlineDetailScreen`)
```text
+--------------------------------------------------+
| +----------------------------------------------+ |
| |          BACKDROP ARTWORK (16:9)             | |
| |          Title · Year · Rating · Source      | |
| +----------------------------------------------+ |
| [ ▶ Play / Resume  | v ]  [ + ]  [ ↓ Download ]  | <- Split Play/Mirror + Watchlist + Download
| Synopsis (3-line expandable)                     |
|                                                  |
| MIRRORS & SOURCES (Healthy / Degraded badges)    |
| +----------------------------------------------+ |
| | Source A · 1080p · HLS · [Healthy]           | |
| +----------------------------------------------+ |
|                                                  |
| EPISODES (Season Selector)                       |
| +----------------------------------------------+ |
| | [16:9 Still] Ep 1 · Title · 24m   [↓] [✓]    | |
| | [16:9 Still] Ep 2 · Title · 24m   [↓]        | |
| +----------------------------------------------+ |
|   [ ← ]   [    Title (Center)    ]  [ Cast | ⋮ ] | <- Dock in Detail Mode
+--------------------------------------------------+
```
- **Component Inventory**: Edge-to-edge backdrop header, Split Primary CTA (`Play / Resume` + mirror picker), Watchlist toggle, Download button, `SourceSelector` list with circuit-breaker badges, Season dropdown + Episode stills `LazyColumn`.
- **Responsive Rule**: On tablets/foldables, 2-pane split: Left pane = Backdrop + Actions + Synopsis; Right pane = Mirrors + Episodes.

---

### 5. Pure Compose Video Player (`VideoPlayerScreen`)
- **Surface**: Full-bleed `PlayerSurface` (`Media3`), zero XML `PlayerView`.
- **Gestures**: Left-edge vertical swipe = Brightness bar; Right-edge vertical swipe = Volume bar (with Volume Boost); Horizontal swipe = Seek preview; Pinch = Zoom; Long-press = 2x Hold Speed.
- **Overlays**:
  - Top: Back/Minimize to Mini-Player, Title/Episode, Lock Controls, PiP, `90°` Rotate, Subtitle/Audio/Anime4K/Speed pills (all user-reorderable via `PC-1` settings).
  - Center/Bottom: `AniSkip / IntroDB` skip pill, continuous linear M3 scrubber, Play/Pause morphing pill, Portrait Player Dock (`←` | transport | `Cast · CC · ⚙`), hidden cleanly in fullscreen/locked mode.

---

### 6. Unified Search, Live TV, Sources Hub & Settings
- **Unified Search**: Dock `capCenter` hosts live query input; body displays recent searches + scoped filter chips (`All · Extensions · YouTube · Live TV · Local · Servers`) + grouped results.
- **Live TV & IPTV (`StreamScreen` / `LiveTvHub`)**: Country filter sheet, search, channel grid/list with EPG *Now/Next* strip, Playlist Market browser, WebView stream sniffer (`PageStreamFinderDialog`).
- **Sources Hub (`SourcesHubScreen`)**: 3 tabs (`Installed`, `Browse`, `Repositories`) covering CloudStream, Aniyomi, Stremio, JS, and Home Servers (Jellyfin, Plex, DLNA, WebDAV, SMB) + `SourceHealthScreen` circuit-breaker table.
- **Settings (`SettingsScreen` + Sub-Pages)**: Search bar at top, Health strip, grouped pill-rows (`24.dp` outer / `4.dp` inner corners), and **page heading inside `MorphingBottomBar` `capCenter`** (`capLeft` = `←`, `capRight` = `⋮` or `NONE`).

---

## Stage 7: Base Material 3 Expressive Design System

### 1. Theme Architecture (Single Source of Truth)
- **Base Material 3 Expressive (`MaterialExpressiveTheme` / `MaterialTheme`)**:
  - Retire `Tsuki`, `Afterglow`, `Time` day-part themes, `DreamBackdrop` canvas stars, `glass()` modifiers, and separate `LocalLiteStreamColors`.
  - **Color Source**: Android 12+ (`API 31+`) uses `dynamicDarkColorScheme` / `dynamicLightColorScheme`; pre-API 31 and fallback use clean M3 tonal dark/light schemes with optional **AMOLED Pure Black** (`background = #000000`, `surfaceContainerLowest = #000000`, `surfaceContainer = #0B0B0F`).
  - **Accent Discipline**: **1 primary accent hue** (`colorScheme.primary` / `primaryContainer`); semantic status tokens only for `error` (offline/failed/destructive), `tertiary` (healthy circuit-breaker / Live badge), and `onSurfaceVariant` (secondary metadata).
  - **Zero Decorative Gradients**: Gradients are strictly forbidden on backgrounds or cards, except functional `verticalGradient` scrims (`Color.Transparent` → `Color.Black.copy(alpha = 0.78f)`) ensuring `≥4.5:1` contrast for text over Hero and 16:9 artwork.

### 2. Surface & Elevation Hierarchy
| Surface Role | Token | Usage |
| :--- | :--- | :--- |
| **Canvas** | `colorScheme.background` | Edge-to-edge screen background |
| **Inset / Recessed** | `colorScheme.surfaceContainerLowest` | Search input well, progress track |
| **Standard Card / Pill** | `colorScheme.surfaceContainerLow` | Grouped Settings/Sources pill-rows, episode rows |
| **Floating Chrome** | `colorScheme.surfaceContainerHigh` | `MorphingBottomBar` capsules, `44.dp` top pills, `SplitContextMenu` |
| **Modal / Sheet** | `colorScheme.surfaceContainerHighest` | `ModalBottomSheet`, `SourceSelector`, `AlertDialog` |
| **Artwork Hairline** | `Black@10%` (Light) / `White@10%` (Dark) | `1.dp` inset outline on `16:9` stills & `2:3` posters |

### 3. Stated Shape & Concentric Radius Scale
- **Concentric Rule**: `outerRadius = innerRadius + padding` for nested surfaces with even padding `≤ 24.dp`.
- **Token Scale**:
  - `Radius.InnerRow = 4.dp` (middle/inner edges of grouped `PixelSettingsComponents` pill-rows)
  - `Radius.Chip = 12.dp` (compact filter pills, badge tags, inner thumbnail inside padded card)
  - `Radius.Card = 16.dp` (`16:9` Continue Watching / Live stills, `2:3` poster cards)
  - `Radius.Menu = 22.dp` (`SplitContextMenu` primary & elevated submenu cards)
  - `Radius.Group = 24.dp` (outer corners of grouped pill-rows, Hero container)
  - `Radius.Sheet = 28.dp` (bottom sheets, `PredictiveBackContainer` max corner radius)
  - `Radius.Full = CircleShape` (`MorphingBottomBar` capsules, floating top pills, Play/Resume CTA pills)

### 4. Typography Scale (Manrope Body + M3 Expressive Scale)
- **Display / Hero Title**: `displaySmall` / `headlineLarge` (`28–32.sp`, Bold, tight `-0.5.sp` tracking) for Apple TV-style Hero titles.
- **Section Headers**: `titleMedium` (`18.sp`, SemiBold) — clean left-aligned rail titles (`Continue Watching`, `Live Channels`) paired with compact `See all` text button.
- **Card Titles**: `titleSmall` (`14.sp`, SemiBold, max 1–2 lines, `TextOverflow.Ellipsis`).
- **Metadata / Captions**: `bodySmall` / `labelMedium` (`12.sp`, Medium, `tabular-nums` for durations/episodes like `S2 · E4 · 26m left`).
- **Dock & Pills**: `labelLarge` (`13.sp`–`14.sp`, SemiBold, `maxLines = 1`).

### 5. Spacing & Pixel-Calibrated Sizing Tokens
- **Grid & Gutter**: `4.dp` base unit; `16.dp` horizontal screen margin (`24.dp` on Expanded tablets); `12.dp` inter-card rail gap; `24.dp` vertical section rhythm; `2.dp` gap inside grouped pill-rows.
- **Locked Dock Geometry**: `324.dp` total zero-sum rail (`52.dp` capsule height, `10.dp` above `navigationBarsPadding()`), fit-scaled by `min(1f, (widthDp - 22f) / 324f)` on `<346.dp` viewports.
- **Touch Targets**: Minimum `48.dp × 48.dp` interactive hit area (`minimumInteractiveComponentSize()`) on every icon button, pill, and row, even when visual icon chrome is `44.dp`.

### 6. Motion & Physics Specification (`MotionScheme` + `emil-design-eng`)
- **Theme Motion**: `MaterialTheme.motionScheme` (`MotionScheme.expressive()` for hero/player/sheets; `MotionScheme.standard()` for utilitarian lists/switches).
- **Locked Dock Spring**: Critically damped `spring(dampingRatio = 0.95f, stiffness = 920f)` — zero overshoot so zero-sum capsule boundaries never collide.
- **Predictive Back**: `snapTo` 1:1 with `predictiveBackProgress` (`0f..1f`), commit at `≥ 0.36f`, spring-cancel below `0.36f`.
- **Micro-Interactions**:
  - Press feedback: `scale(0.97f)` over `160ms` `CubicBezierEasing(0.23f, 1f, 0.32f, 1f)` (`ease-out`).
  - Entry transitions: never `scale(0f)`; minimum `scale(0.95f) + alpha(0f)` over `≤ 250ms` (modals/sheets `≤ 310ms`).
  - Popovers (`SplitContextMenu`): origin-aware scaling from trigger `boundsInRoot()`, `~400ms` dwell-to-expand elevated submenu card.
  - **Reduced Motion**: Respects `Settings.Global.ANIMATOR_DURATION_SCALE == 0f` / OS reduced-motion: disables parallax/scale/shimmer, shortens splash to `0.3s`, and uses simple `150ms` opacity crossfades.

### 7. Reusable Component Catalog
1. **`MorphingBottomBar`** (Custom, locked 324dp zero-sum 3-capsule dock with `DockRouteAdapter<Screen>`)
2. **`PredictiveBackContainer`** (Custom 1:1 `PredictiveBackHandler` + M3 Shared Axis X + Container Transform)
3. **`FloatingTopPills`** (44dp `surfaceContainerHigh` circles over 34dp top feather)
4. **`SplitContextMenu`** (22dp floating menu with elevated submenu card & tap-and-drag scrub)
5. **`HeroSpotlightCarousel`** (Apple TV-style `HorizontalPager` with feathered scrim, Play/Resume pill, `+` Watchlist)
6. **`MediaRail` & `ContinueWatchingCard`** (16:9 landscape still + M3 linear progress + `1.dp` hairline outline)
7. **`PosterCard`** (2:3 poster + `1.dp` hairline outline + provider badge)
8. **`GroupedPillSection` / `PixelSettingsComponents`** (M3 Expressive segmented `ListItem` rows: `24.dp` outer / `4.dp` inner)
9. **`ComposeVideoSurface`** (Pure Compose Media3 `PlayerSurface` + gesture/HUD overlay, zero XML)
10. **`StateSkeleton` / `StateEmpty` / `StateError`** (Unified loading/empty/error states for every data view)
