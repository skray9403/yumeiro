# Yumeiro — UX Audit

**Stage:** 2/15 — UX Audit  
**Scope:** Existing `MTPlayerApp.kt`, navigation chrome (`MTTopBar`, `MTBottomBar`), unwired `ui/components/litestream/`, theme system (`Theme.kt`, `DesignSystem.kt`), and primary feature screens (`HomeScreen`, `VideoScreen`, `OnlineHomeScreen`, `OnlineDetailScreen`, `StreamScreen`, `LibraryScreen`, `SettingsScreen`, `VideoPlayerModal`).

---

## 1. Existing Usability Strengths (Preserve)
1. **Rich Feature Depth & Resilience**: Offline-first Continue Watching, skeleton loading states (`SKELETON-2`) with reduced-motion awareness, customizable player controls (`PC-1`), and resilient stream recovery.
2. **Pre-Ported Morphing Infrastructure**: `ui/components/litestream/` already contains `MorphingBottomBar.kt`, `PredictiveBackContainer.kt`, `PixelSettingsComponents.kt`, and `SplitContextMenu.kt` ready to be unified and wired.
3. **Accessibility & Device Test Coverage**: Dedicated `AccessibilityDeviceTest`, `RtlLayoutDeviceTest`, and `TouchTargetTest` exist to validate regressions.

---

## 2. Prioritised Issue Register

### Critical
1. **Unwired Morphing Dock & Predictive Back**
   - **Screen / Component**: `MTPlayerApp.kt`, `MTBottomBar.kt`, `ui/components/litestream/MorphingBottomBar.kt`, `PredictiveBackContainer.kt`
   - **Observed Problem**: `MTPlayerApp.kt` still uses a `Scaffold` with a static 4-tab `MTBottomBar` (`68.dp`), stacked `MiniPlayerBar` (`68.dp`), and `BackHandler`, while `MorphingBottomBar` and `PredictiveBackContainer` sit unused.
   - **Why it is a UX problem**: Users get two stacked 68dp bottom bars (136dp+ vertical loss), abrupt `BackHandler` pops instead of 1:1 spatial predictive back, and no morphing transition between root tabs, search, detail, and settings.
   - **Recommended Correction**: Mount a single root-level `MorphingBottomBar` + `PredictiveBackContainer` above the navigation stack, consolidating root tabs to `Home` and `Library` + trailing `Search` circle.
   - **Expected User Benefit**: Instant spatial continuity, 1:1 thumb-tracked back gestures, and ~50% less bottom chrome clutter.

2. **Dead-Weight Navigation & Feature Bloat (Music & Reading)**
   - **Screen / Component**: `Screen.kt`, `MTPlayerApp.kt`, `HomeScreen.kt`, `LibraryScreen.kt`, 23 Music/Lyrics/Scrobble files, 26 Manga/Novel/Reading files
   - **Observed Problem**: Music streaming/lyrics/scrobbling and Manga/Novel reading tabs, shortcuts, and backends compete with video/streaming discovery on Home and Library.
   - **Why it is a UX problem**: Cognitive overload across unrelated media modalities; clutters Home rails, Search suggestions, and Library tabs.
   - **Recommended Correction**: Remove Music tab/backend and Reading frontend/backend completely, focusing Yumeiro 100% on Video, Anime, Live TV, YouTube, and Home Servers.
   - **Expected User Benefit**: Faster cold start, cleaner 2-tab IA (`Home` + `Library`), and focused Google TV / Apple TV discovery.

### High
3. **Legacy XML Player Views vs. Pure Compose**
   - **Screen / Component**: `app/src/main/res/layout/yumeiro_player_view.xml`, `yumeiro_player_view_surface.xml`, `VideoPlayerModal.kt`
   - **Observed Problem**: Video rendering still relies on XML `PlayerView` inflation rather than pure Compose Media3 `PlayerSurface`.
   - **Why it is a UX problem**: Causes surface-sync flickers during container transforms, rotation, and floating mini-player transitions.
   - **Recommended Correction**: Migrate video rendering to pure Compose Media3 `PlayerSurface` (`media3-ui-compose`) and Glance Compose for `ContinueWidget`.
   - **Expected User Benefit**: Smooth container transforms, zero XML inflation overhead, and glitch-free rotation/PiP.

4. **Opaque / Glass Top Bar Chrome Competing with Content**
   - **Screen / Component**: `MTTopBar.kt`, `HomeScreen.kt`, `SettingsScreen.kt`
   - **Observed Problem**: Screens use `MTTopBar` with glassmorphism slabs, greeting text, notification bell, search icon, and settings gear all crowded at the top.
   - **Why it is a UX problem**: Breaks full-bleed Apple TV / Google TV hero immersion and duplicates Search (which belongs in the bottom dock) and Settings (which belongs under the Profile avatar).
   - **Recommended Correction**: Replace `MTTopBar` slabs with lightweight floating pill chrome (`44.dp–48.dp` circles over a `34.dp` top gradient feather) and place Settings panel headings inside `capCenter` of `MorphingBottomBar`.
   - **Expected User Benefit**: Full-bleed edge-to-edge hero artwork and uncluttered top viewport.

5. **Theme & Surface Fragmentation**
   - **Screen / Component**: `Theme.kt`, `DesignSystem.kt`, `DreamBackdrop.kt`, `LiteStreamBridge.kt`
   - **Observed Problem**: 6 custom theme modes (`Tsuki`, `Afterglow`, `Time`, etc.), `sparkleField` canvas stars, `glass()` modifiers, and separate `LocalLiteStreamColors` coexist.
   - **Why it is a UX problem**: Inconsistent contrast, non-standard surface hierarchy, and visual noise behind poster art.
   - **Recommended Correction**: Standardize on **base Material 3 Expressive** (`MaterialTheme.colorScheme` with Dynamic Color + Light/Dark/AMOLED, `surfaceContainerLow`/`High` hierarchy, and `MotionScheme.expressive()`).
   - **Expected User Benefit**: Native Android 16/17 look-and-feel, predictable contrast, and zero visual clutter.

### Medium
6. **Dock Geometry & Token Alignment**
   - **Screen / Component**: `MorphingBottomBar.kt`, `LiteStreamBridge.kt`
   - **Observed Problem**: Ported `MorphingBottomBar` uses `364.dp` rail width and `58.dp` height, and `LiteStreamModels.kt` still references `ScreenRoute` / LiteStream-specific modes.
   - **Why it is a UX problem**: Risk of horizontal clipping on narrower viewports (<386dp) and inconsistent touch-target rhythm.
   - **Recommended Correction**: Align dock rail geometry with fit-scale safeguard (`min(1f, (frameWidthDp - 22f) / railWidthDp)`) and adapt `DockRouteAdapter` cleanly to Yumeiro's `Screen` routes.
   - **Expected User Benefit**: Zero clipping across phone/foldable widths and consistent capsule alignment.

7. **Fragmented Video/Online/Live Discovery**
   - **Screen / Component**: `HomeScreen.kt`, `OnlineHomeScreen.kt`, `VideoScreen.kt`, `StreamScreen.kt`
   - **Observed Problem**: Discovery is split across 4 separate entry screens with inconsistent card aspect ratios (mixed square, 2:3, 16:9) and heavy card borders.
   - **Why it is a UX problem**: Users have to hunt across tabs/sub-pages to find Continue Watching, Live TV, or Extension picks.
   - **Recommended Correction**: Unify Home into an Apple TV / Google TV editorial layout: full-bleed feathered Hero Spotlight carousel, horizontal 16:9 *Continue Watching* rail, *Live & Channels* rail, *For You* / *Yumix* rails, and compact category filter pills (*All · Movies · Series · Anime · Live TV · YouTube · Local*).
   - **Expected User Benefit**: Immediate visual clarity, 1-tap resume, and cohesive browsing.

### Low
8. **Missing Optical & Concentric Radius Polish**
   - **Screen / Component**: `MediaComponents.kt`, `SettingsControls.kt`, `TsukiDialog.kt`
   - **Observed Problem**: Nested cards and buttons often share identical corner radii, and press states lack unified `0.97` tactile scale feedback.
   - **Why it is a UX problem**: Subtle visual friction and inconsistent tactile response.
   - **Recommended Correction**: Enforce concentric radius math (`outer = inner + padding`), `0.97` press scale (`160ms` ease-out), and `scale(0.95) + alpha` minimum entry transitions.
   - **Expected User Benefit**: Crisp, studio-grade Material 3 Expressive polish.
