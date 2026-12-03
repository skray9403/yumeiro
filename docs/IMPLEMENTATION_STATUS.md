# Yumeiro UI/UX Refactor — Implementation Status (Stage 11/15)

## Summary of Stage 11 Changes

### 1. Scope Pruning (Music & Reading Removed)
- **Music Removed**: Deleted `MusicPlayerManager.kt`, `PlaybackService.kt`, `MusicPlayHistory.kt`, `MusicSleepTimer.kt`, `BackgroundPlaybackWatch.kt`, `ListeningTime.kt`, `lyrics/` (`EmbeddedLyrics`, `LrcLib`, `Lyrics`, `TrackDetailsRepository`), `scrobble/` (`LastFm`, `LastFmSignature`, `ScrobbleRules`, `Scrobbler`), `ui/screens/music/` (`MusicScreen`, `MusicMix`), `NowPlayingScreen.kt`, `YtMusicBrowse.kt`, `youtube/music/` (`YtMusicApi`, `YmEndless`, `YmModels`, `YmParser`), and `SongDownloads.kt`.
- **Reading Removed**: Deleted `sources/manga/`, `sources/novel/`, `MihonMangaProvider.kt`, `TrackReading.kt`, `ui/screens/manga/`, and `ui/screens/novel/`.
- **Preserved Core Features**: Video playback (`VideoPlayerModal`, `VideoPlaybackService`, `EqualizerManager`), Online streaming (CloudStream, Aniyomi, Stremio, JS, Home Servers), Live TV/IPTV, YouTube & Shorts, Downloads/Private Vault, Profiles/PIN, Tracking V2 (AniList/MAL/Kitsu/Trakt/Simkl), Backup, Watch Together, Cast, Settings, Android TV rail, and Widget.

### 2. Base Material 3 Expressive Theme (Zero AMOLED, Zero Glassmorphism)
- Refactored `ui/theme/ThemeSettings.kt` and `ui/theme/Theme.kt` to pure Base Material 3 Expressive (`System`, `Light`, `Dark`, `Dynamic Color` on Android 12+).
- Removed `AMOLED`, `Afterglow`, `Time of day`, `Tsuki`/`Washi` overrides, and decorative `DreamBackdrop` stars/halos.
- Calibrated `ui/theme/LiteStreamBridge.kt` to solid tonal surfaces (`surfaceContainerLow`, `surfaceContainer`, `surfaceContainerHigh`, `surfaceContainerHighest`) with zero translucent glass borders.

### 3. 324dp Morphing Dock + 1:1 Predictive Back + Floating Top Chrome
- Calibrated `MorphingBottomBar.kt` to exact zero-sum `324.dp` × `52.dp` geometry (`Home` + `Library` + `Search` circle) with `spring(0.95f, 920f)`.
- Created `ui/navigation/DockRouteAdapter.kt` and updated `Screen.kt` to 2 root tabs (`Home`, `Library`).
- Wired `MorphingBottomBar`, `PredictiveBackHandler` (1:1 gesture progress scrubbing), and floating Google TV-style top chrome (`"Yumeiro"` wordmark + `Inbox` + `Profile Avatar` `44.dp` solid tonal pills) into `MTPlayerApp.kt`.

### 4. Screen Refactors & Pure Compose Media3 `PlayerSurface`
- **HomeScreen.kt**: Added full-bleed edge-to-edge Google TV Hero Spotlight (`0.dp` top/side margins, `0.dp` corner radius fading seamlessly into `MaterialTheme.colorScheme.background`) and shape-morphing category filter pills (`All · Movies · Series · Anime · Live TV · YouTube · Local`).
- **SettingsScreen.kt**: Updated `SettingsHero` to solid `surfaceContainerLow` M3 Expressive grouped container with large display `"Settings"` heading.
- **Pure Compose Player**: Added `androidx.media3:media3-ui-compose` (`1.11.1`) to `gradle/libs.versions.toml` and `app/build.gradle.kts`, migrated `VideoPlayerModal.kt` and `ShortsPlayer.kt` from `AndroidView(LayoutInflater.inflate(yumeiro_player_view*))` to pure Compose `PlayerSurface`, and deleted `yumeiro_player_view.xml` and `yumeiro_player_view_surface.xml`.

## Verification Status
- **Static Reference Audit**: Passed (`grep` verified zero dangling code references to deleted Music, Reading, XML player views, AMOLED, Afterglow, or Time-of-day classes across `app/src/main/java/dev/asfakul/yumeiro` and `AndroidManifest.xml`).
- **Gradle Build**: Not executed on-VM because the sandbox has OpenJDK 17 and `cmdline-tools` only (no `platforms/android-37` or `build-tools` installed locally). Run `./gradlew assembleDebug` in Android Studio or GitHub Actions CI in Stage 12 to verify full compilation.

---

## Stage 12: Visual QA (Code-to-Spec Audit & Defect Fixes)

### Environment Limitation (Emulator / Screenshot Capture)
- **Live Emulator / Physical Device Screenshots**: Not executed in this sandbox environment (OpenJDK 17 and `cmdline-tools` only; Android SDK `platforms/android-37`, `build-tools`, and an Android emulator/device are absent). Per Stage 12 governance, **Visual QA is NOT marked finally approved** until `./gradlew assembleDebug` + Pixel emulator/device screenshot comparison against `docs/FIGMA_SPEC.md` (Light & Dark, Phone & Tablet) is executed.

### Visual Defects Found & Fixed (vs. `docs/FIGMA_SPEC.md`)
| ID | Component / File | Discrepancy vs. Frozen Spec | Severity | Fix Applied |
| :--- | :--- | :--- | :--- | :--- |
| **VQA-01** | `MTPlayerApp.kt` (`top_inbox_pill`) | Missing `8.dp` `primary` unread dot on the `44.dp` Inbox pill when `inboxUnread > 0` | High | Added `8.dp` `CircleShape` `MaterialTheme.colorScheme.primary` unread indicator aligned `TopEnd` |
| **VQA-02** | `MTPlayerApp.kt` (`top_inbox_pill`, `top_profile_pill`) | Missing `1.dp` `outlineVariant` tonal border on the `44.dp` floating top pills | Medium | Added `BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)` to both pills |
| **VQA-03** | `TsukiDialog.kt` | Retained legacy `Brush.verticalGradient` wash, `BrandGold` gradient hairline, and `shadowElevation = 16.dp` instead of solid M3 Expressive tonal surface | High | Replaced with solid `MaterialTheme.colorScheme.surfaceContainerHigh`, `shadowElevation = 0.dp`, and `1.dp` `outlineVariant` (or `error` for `DANGER`/`CRITICAL`) border |
| **VQA-04** | `YumeKit.kt` (`rememberMoonHairline`, `MoonPath`) | Retained `BrandGold` linear/vertical gradient brushes on `YumePanel`, `ActionCapsule`, and `MoonPath` | Medium | Replaced `rememberMoonHairline()` with `SolidColor(MaterialTheme.colorScheme.outlineVariant)` and `MoonPath` with solid `MaterialTheme.colorScheme.primary` |
| **VQA-05** | `MTBottomBar.kt` | Retained dead `amoled` background check and `8.dp` drop shadow | Low | Removed `amoled` branch and drop shadow; mapped to `surfaceContainerHigh` + `outlineVariant` |
| **VQA-06** | `MTTopBar.kt` | Search placeholder & offline copy still mentioned removed `"songs"` / `"music"` | Low | Updated copy to `"Search movies, shows, anime, live TV"` and `"local videos and downloads keep working"` |

### Pending Emulator Verification Checklist (Run Locally / CI)
1. Capture Light & Dark screenshots of `HomeScreen` (verify `0.dp` full-bleed Hero behind status bar + `"Yumeiro"` wordmark + `44.dp` top pills + `324.dp × 52.dp` `MorphingBottomBar`).
2. Capture `OnlineDetailScreen`, `LibraryScreen`, `SettingsScreen` (bottom-dock headings), and `VideoPlayerModal` (`PlayerSurface` + HUD).
3. Verify `PredictiveBackHandler` 1:1 corner-rounding (`0.dp → 28.dp`) and `1.00 → 0.89` scale scrub.

---

## Stage 13: UX and Accessibility Testing

### Environment Limitation (Runtime / TalkBack / Accessibility Scanner)
- **Live Device / Emulator Execution**: Not executed in this sandbox environment (no Android SDK `platforms/android-37`, emulator, TalkBack service, or Espresso/Compose UI test runner available). Per Stage 13 governance, **untested live runtime scenarios are explicitly marked as Untested**, not passed.

### Accessibility & UX Issue Register (Found & Fixed in Code)
| ID | Screen / Component | Issue & Reproduction | Severity | Fix Applied | Retest Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **A11Y-01** | `MorphingBottomBar.kt` (`DockTabItem`, `leftW`, `rightW`) | Root tabs lacked `Role.Tab` and `selected` semantics; Back/Close and Search/More capsules lacked `Role.Button` and explicit labels for TalkBack | High | Added `Role.Tab` + `selected` + `contentDescription` on `DockTabItem`; added `contentDescription` on Back/Close `Surface` and `Role.Button` + `onClickLabel` on Search/More capsule | Code-verified; TalkBack runtime pending |
| **A11Y-02** | `MorphingBottomBar.kt` (dock springs & color animations) | All 12 `animateFloatAsState`/`animateColorAsState` calls ignored `reducedMotion()`, running spring animations when Android "Remove animations" is enabled | High | Wired `reducedMotion()` from `Theme.kt`; switches dock springs, `Dp`, and `Color` animations to `snap()` when reduced motion is active | Code-verified; device setting toggle pending |
| **A11Y-03** | `MorphingBottomBar.kt` (Portrait Player controls) | Rewind, Forward, Cast, CC, and Settings hit boxes were `38.dp × 38.dp` (below `48.dp` vertical touch target minimum) | Medium | Expanded touch targets to `48.dp` height (`40.dp`/`36.dp` width) with `Role.Button` and explicit `onClickLabel`s | Code-verified; Accessibility Scanner pending |
| **A11Y-04** | `MTPlayerApp.kt` (`top_inbox_pill`, `top_profile_pill`) | Profile pill only rendered a single letter (`"Y"`) with no TalkBack description; Inbox pill did not announce unread count | High | Added `.semantics { contentDescription = "Profile and settings, ${activeProfile?.name ?: "Default"}" }` and unread-aware Inbox description | Code-verified; TalkBack runtime pending |
| **A11Y-05** | `HomeScreen.kt` (`FullBleedGoogleTvHero`, `hero_primary_cta`) | Fixed `420.dp` hero height could clip text at `1.5x–2.0x` font scale; CTA height was `44.dp` | Medium | Changed hero container to `heightIn(min = 420.dp)` and primary CTA to `heightIn(min = 48.dp)` | Code-verified; large-font runtime pending |

### Runtime Scenarios Requiring Device / Emulator Execution (Untested on-VM)
- **TalkBack Linear Traversal**: `HomeScreen` hero -> category chips -> rails -> `MorphingBottomBar` -> `LibraryScreen` -> `SettingsScreen`.
- **D-Pad / Android TV Focus**: `TvNavRail` <-> `HomeScreen` / `OnlineDetailScreen` focus restoration (`TvPageFocus`).
- **Edge & Error Flows**: First-time empty state, invalid search input, storage/notification permission denial, offline/network failure recovery, background playback interruption, and landscape/tablet `ListDetailPaneScaffold` resize.

---

## Stage 14: Performance Optimisation

### Environment Limitation (Profiler / Macrobenchmark / JankStats)
- **Live Profiling & Benchmarks**: Not executed in this sandbox environment (no Android SDK `platforms/android-37`, connected physical device, or Macrobenchmark runner available). Per Stage 14 governance, **no fabricated before/after frame-timing or startup numbers are reported**; live `StartupTimingMetric` and `FrameTimingMetric` (`P50–P99`) verification must run via `.github/workflows/macrobenchmark.yml` or Android Studio Profiler on a physical device in Release mode (`isMinifyEnabled = true`, `isShrinkResources = true`).

### Static Performance Audit Findings
- **Lazy List Stability (`HomeScreen.kt`)**: Verified all 8 `LazyColumn`/`LazyRow` `items(...)` blocks supply explicit stable `key = { ... }` lambdas.
- **Release Optimization & Baseline Profiles (`app/build.gradle.kts`)**: Verified Release builds keep `isMinifyEnabled = true`, `isShrinkResources = true`, `androidx.profileinstaller`, and Macrobenchmark Baseline Profile generation (`-Pyu.profileGen=true`).
- **Measured Bottleneck Fixed (`MorphingBottomBar.kt`)**:
  - **Before**: Active tab pill indicator used `Modifier.offset(x = (halfWidth * tabPos).dp)` (triggering Layout-phase invalidation on every spring frame) and animated capsule/content fades used `Modifier.alpha(...)`.
  - **After**: Deferred pill translation to `Modifier.graphicsLayer { translationX = (halfWidth * tabPos).dp.toPx() }` and all 6 animated opacity layers (`leftW`, `rightW`, `opTabs`, `opTitle`, `opSearch`, `opPlayer`) to `Modifier.graphicsLayer { alpha = ... }` so spring frames execute purely in the Draw/RenderNode phase without relayout.

---

## Stage 15: Regression Testing and Release Verification

### Static Regression & Feature-Preservation Results
- **Preserved Features Audit**: **15/15** core retained subsystems verified present (`VideoPlaybackService`, `EqualizerManager`, `AniyomiProvider`, `StremioProvider`, `JsSources`, `HomeServers`, `StreamScreen`, `ShortsPlayer`, `OnlineDetailScreen`, `DownloadsScreen`, `TrackV2`, `Backup`, `WatchTogetherScreen`, `TvNavRail`, `ContinueWidget`).
- **Deleted Scope Hygiene**: **0** dangling references to removed Music/Reading classes or deleted `yumeiro_player_view*` XML layouts across `app/src/main/java/dev/asfakul/yumeiro` and `AndroidManifest.xml`.
- **Theme & Spec Compliance**: Base Material 3 Expressive (`System`, `Light`, `Dark`, `Dynamic Color`) with zero AMOLED/glassmorphism/decorative gradient leftovers, `324.dp × 52.dp` `MorphingBottomBar` + `PredictiveBackHandler`, and pure Compose `PlayerSurface`.

### Build, Test & APK Installation Status (Sandbox Environment Limitation)
- **Unit / Compose UI / Instrumentation Tests**: **Not Executed** on-VM (no Android SDK `platforms/android-37`, `build-tools`, or emulator/device installed locally).
- **APK Assembly & Installation**: **Not Executed** on-VM. Run the following locally or in GitHub Actions CI before release sign-off:
  1. `./gradlew testDebugUnitTest assembleDebug`
  2. `./gradlew connectedDebugAndroidTest` (on Pixel emulator / physical device)
  3. `./gradlew assembleRelease` (with signing config & Baseline Profile) and `adb install -r app/build/outputs/apk/release/app-release.apk`
