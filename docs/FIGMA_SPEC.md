# Yumeiro — High-Fidelity Visual Design, Prototype & Frozen Spec

**Repository:** `skray9403/yumeiro`  
**Stage 8 Status:** Completed — High-Fidelity Visual Design Specifications (Google TV + Apple TV on Base M3 Expressive)

---

## Stage 8: High-Fidelity Visual Design

### 1. Visual World & Screen Mode
- **Surface Mode**: `Experience` + `Operate` hybrid — artwork leads on `Home`, `Detail`, and `Player` with receding floating chrome; `Library`, `SourcesHub`, `Downloads`, and `Settings` prioritize crisp scanability via grouped M3 Expressive pill-rows.
- **Theme Parity**: Every screen specifies exact `MaterialTheme.colorScheme` roles for **Light**, **Dark**, and **AMOLED** (`#000000` canvas) with `Black@10%` / `White@10%` `1.dp` artwork hairlines and `≥4.5:1` scrim contrast.

---

### 2. Screen-by-Screen High-Fidelity Specifications

#### A. Root Shell (`MorphingBottomBar` + `FloatingTopPills`)
- **Top Floating Pills** (Home & Library only):
  - `44.dp` circular `surfaceContainerHigh` buttons (`1.dp` `outlineVariant` border, `6.dp` tonal shadow), inset `16.dp` from top-end below `statusBarsPadding()` over a `34.dp` top background feather.
  - **Inbox Pill**: Bell icon + `8.dp` `primary` unread dot.
  - **Profile Avatar Pill**: `28.dp` circular user gallery photo (or `primaryContainer` monogram) inside `44.dp` hit target; opens Profile Switcher / Settings sheet.
- **Bottom Dock (`324.dp` × `52.dp`, `CircleShape`, `10.dp` above `navigationBarsPadding()`)**:
  - **Root Tab 0 (`Home`) / Tab 1 (`Library`)**: `capLeft = 0.dp`, `capCenter = 263.dp` (two equal `50%` tab slots with `primaryContainer` active pill, `onPrimaryContainer` icon+label; `onSurfaceVariant` inactive), `rightGap = 9.dp`, `capRight = 52.dp` (`Search` circle). On vertical scroll `>70px`, dock scales smoothly to `0.84x` keeping full labels.
  - **Search Mode**: `capLeft = 52.dp` (`←` morphed via `leftIconMorph = 1f`), `capCenter = 204.dp` (live `BasicTextField`), `capRight = 52.dp` (`✕` clear).
  - **Detail Mode**: `capLeft = 52.dp` (`←`), `capCenter = 164.dp` (truncated title, `14.sp` SemiBold), `capRight = 92.dp` (`Cast` + `⋮`).
  - **Settings / Sub-Page Mode**: `capLeft = 52.dp` (`←`), `capCenter = 204.dp` or `264.dp` (panel heading, zero top bar), `capRight = 52.dp` (`⋮`) or `0.dp`.
  - **Portrait Player Mode**: `capLeft = 52.dp` (`←`), `capCenter = 138.dp` (Rewind · morphing Play/Pause `44×36.dp` `12dp↔20dp` · Forward), `capRight = 120.dp` (`Cast` · `CC` · `⚙`).

#### B. Home (`HomeScreen` — Apple TV Hero + Google TV Rails)
- **Hero Spotlight (`HorizontalPager`, `420.dp` height on phone, `520.dp` on tablet)**:
  - Edge-to-edge `16:10` / `2:3` backdrop artwork with functional bottom `verticalGradient` scrim (`Transparent` → `background @ 96%`).
  - **Typography & Metadata**: Overline provider/format badge (`labelMedium`, `primaryContainer` pill) + Display Title (`headlineLarge`, `28.sp` Bold) + single-line metadata (`2026 · Action · 2h 14m · CloudStream`).
  - **Actions**: Primary `CircleShape` `FilledButton` (`▶ Play` / `▶ Resume · 42m left`, `42.dp` height, `scale(0.97f)` press) + `42.dp` `FilledTonalIconButton` (`+` / `✓` Watchlist) + centered `6.dp` pager dots.
- **Category Filter Strip**:
  - Horizontal `LazyRow` (`16.dp` horizontal padding, `8.dp` gap) of `34.dp` `FilterChip` pills: `All`, `Movies`, `Series`, `Anime`, `Live TV`, `YouTube`, `Local`.
- **Content Rails (`24.dp` vertical spacing)**:
  - **Continue Watching**: `16:9` landscape cards (`236.dp × 133.dp`, `16.dp` radius, `1.dp` hairline outline), bottom `4.dp` `LinearProgressIndicator` (`primary` track on `surfaceContainerLowest`), `titleSmall` title + `bodySmall` `tabular-nums` subtitle (`S2 · E4 · 26m left`).
  - **Live TV & Channels**: `16:9` channel cards (`180.dp × 101.dp`, `16.dp` radius) with `LIVE` `tertiary` badge + EPG *Now Playing* line.
  - **For You / Yumix & Upcoming**: `2:3` poster cards (`128.dp × 192.dp`, `16.dp` radius, `1.dp` hairline outline), crisp title + source tag below (no heavy card container around posters). Long-press opens `SplitContextMenu` (`22.dp` radius, tap-and-drag scrub: *Play*, *Add to Watchlist*, *Download*, *Pin Source*, *Hide*).

#### C. Library (`LibraryScreen` — Google TV Collection + M3 Segmented Lists)
- **Header**: Clean `headlineMedium` (`"Library"`) + horizontal segmented chips (`Watchlist`, `Downloads`, `Local`, `History`, `Sources`).
- **Watchlist / Local / History**: 2-column adaptive grid (`3–5` columns on tablet) of `16:9` / `2:3` cards with `1.dp` hairline outline and quick-resume badge.
- **Downloads & Private Vault**: Grouped M3 Expressive pill-rows (`24.dp` outer / `4.dp` inner, `2.dp` gap, `surfaceContainerLow`) showing active progress bars, `Permanent` vs `Offline` badges, storage meter (`DiskFullGuard`), and PIN-locked `Private Vault` row.
- **Sources & Sites Hub**: 2-column expressive action tiles (`surfaceContainerLow`, `20.dp` radius) linking to `SourcesHub` (CloudStream, Aniyomi, Stremio, JS, Jellyfin/Plex/DLNA/WebDAV/SMB), `IPTV Playlists & Market`, `Saved Websites`, `Telegram Channels`, `Watch Together`, and `Profile Stats`.

#### D. Media Detail (`OnlineDetailScreen`)
- **Backdrop & Header**: Full-bleed `280.dp` `16:9` artwork with bottom `verticalGradient` scrim, title, year, rating, AniList/MAL/Trakt sync status chip.
- **Action Row**: `SplitButton` (`42.dp` height: `▶ Play / Resume` | `▾ Mirror`) + `42.dp` Watchlist `+` + `42.dp` Download `↓`.
- **Mirrors & Circuit-Breaker Health**: Compact `SourceSelector` pill-rows showing provider name, quality (`1080p` / `4K` / `HLS`), and health dot (`tertiary` Healthy, `error` Tripped/Degraded).
- **Episodes**: Season selector chip + `16:9` episode still rows (`120.dp × 68.dp`, `12.dp` radius, `1.dp` hairline) with watched check, progress bar, and per-episode download icon.
- **Tablet/Foldable**: `ListDetailPaneScaffold` places Backdrop + Actions + Synopsis on the left (`40%`) and Mirrors + Episodes on the right (`60%`).

#### E. Pure Compose Video Player (`VideoPlayerScreen`)
- **Video Surface**: Pure Compose Media3 `PlayerSurface` (`Modifier.fillMaxSize()`), zero XML `PlayerView`.
- **HUD & Gestures**:
  - Translucent dark scrim (`Black@45%`) on tap; auto-hides after `3s` idle.
  - Top bar: Minimize to Mini-Player (`⌄`), Title/Episode, Lock (`🔒`), PiP, Rotate (`90°`), Anime4K V2 badge, Speed (`1.0x`), Overflow (`⋮` for player button customization `PC-1`).
  - Edge vertical pills for Brightness (left) & Volume/Boost (right); `AniSkip / IntroDB` floating pill (`surfaceContainerHigh`, `CircleShape`); continuous M3 linear scrubber with chapter/skip markers.

#### F. Unified Search, Sources Hub, Live TV & Settings
- **Unified Search**: Category scope chips (`All · Online · YouTube · Live · Local · Servers`) + recent query chips + grouped results with instant Play / Detail actions.
- **Sources Hub**: 3-tab pill switcher (`Installed`, `Browse`, `Repositories`) + `SourceHealthScreen` circuit-breaker table.
- **Live TV (`StreamScreen`)**: Country filter pill, EPG *Now/Next* grouped pill-rows, Playlist Market cards, WebView sniffer (`PageStreamFinderDialog`).
- **Settings (`SettingsScreen`)**: Top search pill, System Health strip, grouped `PixelSettingsComponents` pill-rows (`Appearance`, `Video Player`, `Network & Proxy`, `Privacy & Tracking V2`, `Backup`, `YouTube`, `User Guide & Updates`), and **panel heading rendered inside `MorphingBottomBar` `capCenter`**.

---

## Stage 9: Interactive Prototyping

- **Interactive Prototype**: `yumeiro_ui_prototype.html` (standalone HTML/CSS/JS interactive Pixel-framed prototype).
- **Verified Interactive Flows**:
  1. **Root 2-Tab Navigation**: `Home` ↔ `Library` inside the locked `324.dp` zero-sum 3-capsule `MorphingBottomBar`, plus Safari-style scroll compaction (`0.84x` on scroll `>70px`).
  2. **Theme Parity**: Live switching across **M3 Dark**, **M3 Light**, and **AMOLED**.
  3. **1:1 Predictive Back Scrubbing**: Interactive `0%–100%` scrub slider driving outgoing screen scale (`1.00 → 0.89`), `28.dp` corner rounding, and live underlying screen reveal.
  4. **Apple TV Hero + Google TV Category Filtering**: Carousel slide switching, Watchlist `+` toggle, and live category filtering (`All · Movies · Series · Anime · Live TV · YouTube · Local`).
  5. **Detail, Player & Settings**: Split Play/Mirror button, circuit-breaker mirror health badges, `90°` video rotation & `AniSkip` pill, Portrait Player dock (`12px ↔ 20px` Play/Pause morph), and bottom-dock Settings headings.
  6. **Layered `SplitContextMenu`**: `22.dp` floating card with elevated submenu expansion (`>` → `⌄`) and dimmed parent context.
- **Unimplemented in HTML Prototype (Deferred to Stage 11 Compose)**: Real Media3 video decoding, TDLib/QuickJS extension network calls, and hardware touch-drag pointer velocity.

---

## Stage 10: Design Approval and Specification Freeze

**Status:** **FROZEN FOR IMPLEMENTATION (Stage 11)**  
**Audit Result:** **0 Critical**, **0 High** unresolved issues.

### 1. Final Pre-Freeze Amendments (User-Approved)
1. **AMOLED Theme Removed**: Design system supports **Material 3 Expressive Dynamic Color** (API 31+) with **Light** and **Dark** tonal schemes only (`AMOLED` pure-black mode removed).
2. **Full-Bleed Google TV Hero**: Home Hero Spotlight renders edge-to-edge from `0.dp` top (`statusBarsPadding()` overlaid) with `0.dp` side margins and `0.dp` corner radius, fading seamlessly via a bottom `verticalGradient` scrim into `colorScheme.background`, with top-left `"Yumeiro"` wordmark and top-right solid tonal `Inbox` + `Profile Avatar` `44.dp` pills.
3. **Pure Material 3 Expressive Surfaces**: Zero glassy/translucent borders or drop-shadow halos; solid `surfaceContainerLow` / `surfaceContainerHigh` / `surfaceContainerHighest` tonal elevation, shape-morphing `FilterChip` pills (`12.dp` ↔ `CircleShape`), `SplitButton`, and segmented `ListItem` pill-rows (`24.dp` outer / `4.dp` inner).

### 2. Frozen Implementation Handoff Checklist
- **Scope**: Remove Music tab + all music streaming/lyrics/scrobble/music-EQ code; remove all Reading (Manga/Novel) frontend + backend; migrate XML player views (`yumeiro_player_view*.xml`) to pure Compose Media3 `PlayerSurface`.
- **Root Navigation**: Single root `MorphingBottomBar` (`324.dp × 52.dp`, critically damped `spring(0.95f, 920f)`, 2 tabs `Home` + `Library` + trailing `Search` circle) paired 1:1 with `PredictiveBackContainer` (`PredictiveBackHandler`, commit `≥ 0.36f`).
- **Screen Architecture**:
  - `HomeScreen`: Full-bleed Google TV Hero + Category Pills (`All · Movies · Series · Anime · Live TV · YouTube · Local`) + `16:9` *Continue Watching* + *Live TV* + `2:3` *For You / Yumix* rails + `SplitContextMenu`.
  - `LibraryScreen`: `Watchlist`, `Downloads & Private Vault`, `Local Videos`, `History`, and `Sources & Sites` (`SourcesHub`, `IPTV Playlists`, `Saved Websites`, `Telegram Channels`, `Watch Together`, `Stats`).
  - `OnlineDetailScreen`, `VideoPlayerScreen` (`PlayerSurface`), `OnlineSearchScreen`, `SettingsScreen` (bottom-dock headings).
- **Change Control**: Any post-freeze UI change requires updating this `FIGMA_SPEC.md` first.
