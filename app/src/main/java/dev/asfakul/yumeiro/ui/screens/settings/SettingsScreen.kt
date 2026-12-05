/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 * Do not remove or alter this notice.
 */
package dev.asfakul.yumeiro.ui.screens.settings

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.graphicsLayer
import dev.asfakul.yumeiro.ui.theme.YumeiroMotion
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.LiveTv
import dev.asfakul.yumeiro.online.download.DownloaderPrefs
import dev.asfakul.yumeiro.online.download.ExternalDownloader
import dev.asfakul.yumeiro.ui.theme.LocalMtPalette
import dev.asfakul.yumeiro.ui.theme.MotionPreset
import dev.asfakul.yumeiro.ui.theme.ThemeSettings
import dev.asfakul.yumeiro.ui.theme.TopScrollFeather
import kotlinx.coroutines.CancellationException
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import dev.asfakul.yumeiro.network.NetworkSettings
import dev.asfakul.yumeiro.player.AudioQuality
import dev.asfakul.yumeiro.security.Privacy
import dev.asfakul.yumeiro.ui.screens.extras.PermissionCenter
import dev.asfakul.yumeiro.ui.screens.settings.SettingsCatalog.Category

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    onRescanClick: () -> Unit,
    onNavigateToEqualizer: () -> Unit = {},
    modifier: Modifier = Modifier,
    onClearWatchHistory: () -> Unit = {},
    onClearListeningHistory: () -> Unit = {},
    onOpenPage: (String) -> Unit = {},
    onSubpageChanged: (Boolean) -> Unit = {},
    showBack: Boolean = true,
) {
    var openName by rememberSaveable { mutableStateOf<String?>(null) }
    var subBackProgress by remember { mutableFloatStateOf(0f) }
    var subBackEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }

    val pending by SettingsLaunch.pending.collectAsState()
    LaunchedEffect(pending) {
        val target = pending ?: return@LaunchedEffect
        openName = target
        SettingsLaunch.consume(target)
    }

    val open = SettingsCatalog.fromName(openName)
    LaunchedEffect(open) { onSubpageChanged(open != null) }
    DisposableEffect(Unit) { onDispose { onSubpageChanged(false) } }
    PredictiveBackHandler(enabled = open != null) { progressFlow ->
        try {
            progressFlow.collect { event ->
                subBackProgress = event.progress
                subBackEdge = event.swipeEdge
            }
            subBackProgress = 0f
            openName = null
        } catch (_: CancellationException) {
            subBackProgress = 0f
        }
    }

    AnimatedContent(
        targetState = open,
        transitionSpec = {
            if (targetState != null) {
                (slideInHorizontally(animationSpec = YumeiroMotion.defaultSpatialSpec()) { it / 4 } +
                    fadeIn(animationSpec = YumeiroMotion.defaultEffectsSpec())) togetherWith
                    (slideOutHorizontally(animationSpec = YumeiroMotion.defaultSpatialSpec()) { -it / 10 } +
                        fadeOut(animationSpec = YumeiroMotion.fastEffectsSpec()))
            } else {
                (slideInHorizontally(animationSpec = YumeiroMotion.defaultSpatialSpec()) { -it / 10 } +
                    fadeIn(animationSpec = YumeiroMotion.defaultEffectsSpec())) togetherWith
                    (slideOutHorizontally(animationSpec = YumeiroMotion.defaultSpatialSpec()) { it / 4 } +
                        fadeOut(animationSpec = YumeiroMotion.fastEffectsSpec()))
            }
        },
        label = "settings_category_transition",
    ) { category ->
        if (category == null) {
            SettingsHome(
                modifier = modifier,
                showBack = showBack,
                onBackClick = onBackClick,
                onOpenCategory = { cat ->
                    val r = cat.route
                    if (r != null) onOpenPage(r) else openName = cat.name
                },
            )
        } else {
            val predictiveMod = modifier
                .graphicsLayer {
                    val p = subBackProgress.coerceIn(0f, 1f)
                    val scale = 1f - (0.08f * p)
                    scaleX = scale
                    scaleY = scale
                    val dir = if (subBackEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
                    translationX = dir * 28.dp.toPx() * p
                }
                .clip(RoundedCornerShape((28f * subBackProgress.coerceIn(0f, 1f)).dp))
            SettingsCategoryPage(
                category = category,
                modifier = predictiveMod,
                onBack = { openName = null },
                onRescanClick = onRescanClick,
                onClearWatchHistory = onClearWatchHistory,
                onClearListeningHistory = onClearListeningHistory,
                onOpenCategory = { cat ->
                    val r = cat.route
                    if (r != null) onOpenPage(r) else openName = cat.name
                },
            )
        }
    }
}

private data class Status(val text: String, val ok: Boolean?)

@Composable
private fun rememberStatuses(): Map<Category, Status> {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) { tick++; onPauseOrDispose { } }
    remember(context) { NetworkSettings.init(context); 0 }
    val dns by NetworkSettings.dns.collectAsState()
    val lock by Privacy.lockEnabled.collectAsState()
    val incognito by Privacy.incognito.collectAsState()
    return remember(tick, dns, lock, incognito) {
        val notif = PermissionCenter.notificationsAllowed(context)
        val battery = PermissionCenter.batteryUnrestricted(context)
        buildMap {
            put(Category.NOTIFICATIONS, if (notif) Status("On", true) else Status("Off", false))
            put(Category.BACKGROUND, if (battery) Status("Unrestricted", true) else Status("Optimised", null))
            put(Category.NETWORK, Status(if (dns.usesAlternative) dns.provider.label else if (dns.auto) "Auto" else "System", if (dns.auto || dns.usesAlternative) true else null))
            listOfNotNull(if (lock) "Locked" else null, if (incognito) "Incognito" else null)
                .takeIf { it.isNotEmpty() }
                ?.let { put(Category.PRIVACY, Status(it.joinToString(" · "), true)) }
        }
    }
}

private fun iconFor(c: Category): ImageVector = when (c) {
    Category.APPEARANCE -> Icons.Outlined.Palette
    Category.MOTION -> Icons.Outlined.Animation
    Category.PROFILES -> Icons.Outlined.People
    Category.STATS -> Icons.Outlined.Insights
    Category.PLAYER -> Icons.Outlined.PlayCircleOutline
    Category.VIDEO_QUALITY -> Icons.Outlined.HighQuality
    Category.SUBTITLES -> Icons.Outlined.ClosedCaption
    Category.DOWNLOADS -> Icons.Outlined.Download
    Category.LIBRARY -> Icons.Outlined.Folder
    Category.SOURCES -> Icons.Outlined.Dns
    Category.LIVE_TV -> Icons.Outlined.LiveTv
    Category.NOTIFICATIONS -> Icons.Outlined.Notifications
    Category.BACKGROUND -> Icons.Outlined.BatteryChargingFull
    Category.NETWORK -> Icons.Outlined.Wifi
    Category.PRIVACY -> Icons.Outlined.Lock
    Category.BACKUP -> Icons.Outlined.Backup
    Category.ABOUT -> Icons.Outlined.Info
    Category.GUIDE -> Icons.AutoMirrored.Outlined.MenuBook
}

private data class BadgeColors(val lightBg: Color, val lightFg: Color, val darkBg: Color, val darkFg: Color)

private fun badgeColorsFor(c: Category): BadgeColors = when (c) {
    Category.PROFILES -> BadgeColors(Color(0xFFEFE8D5), Color(0xFF5D4D28), Color(0xFF342E22), Color(0xFFD8C79E))
    Category.STATS -> BadgeColors(Color(0xFFE6E8E4), Color(0xFF3C423B), Color(0xFF282B28), Color(0xFFC2C8BF))
    Category.SOURCES -> BadgeColors(Color(0xFFDCE9EE), Color(0xFF264A57), Color(0xFF213036), Color(0xFFA7C8D4))
    Category.LIVE_TV -> BadgeColors(Color(0xFFDDE8EE), Color(0xFF29485A), Color(0xFF212E36), Color(0xFFA8C6D6))
    Category.DOWNLOADS -> BadgeColors(Color(0xFFE2E6F2), Color(0xFF33446B), Color(0xFF252A38), Color(0xFFB5C1DF))
    Category.PLAYER -> BadgeColors(Color(0xFFEEE2EA), Color(0xFF5F3550), Color(0xFF33262E), Color(0xFFD9B6CB))
    Category.VIDEO_QUALITY -> BadgeColors(Color(0xFFEDE2E8), Color(0xFF5D374B), Color(0xFF32252C), Color(0xFFD6B5C6))
    Category.SUBTITLES -> BadgeColors(Color(0xFFECE2EE), Color(0xFF55365C), Color(0xFF302633), Color(0xFFD1B7D6))
    Category.APPEARANCE -> BadgeColors(Color(0xFFF0E5DA), Color(0xFF63452A), Color(0xFF362C22), Color(0xFFDEC1A4))
    Category.MOTION -> BadgeColors(Color(0xFFEFE6DC), Color(0xFF60462C), Color(0xFF352C23), Color(0xFFDBC2A7))
    Category.NOTIFICATIONS -> BadgeColors(Color(0xFFEEE3E8), Color(0xFF5E384A), Color(0xFF33272D), Color(0xFFD7B7C5))
    Category.NETWORK -> BadgeColors(Color(0xFFDDE9EB), Color(0xFF294B52), Color(0xFF213033), Color(0xFFA9C9CF))
    else -> BadgeColors(Color(0xFFE7E8E5), Color(0xFF3F433E), Color(0xFF292B29), Color(0xFFC2C6C0))
}

@Composable
private fun GoogleSettingsRow(
    category: Category,
    status: Status?,
    shape: androidx.compose.ui.graphics.Shape,
    onClick: () -> Unit,
) {
    val palette = LocalMtPalette.current
    val motion by ThemeSettings.motion.collectAsState()
    val colors = badgeColorsFor(category)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = YumeiroMotion.fastSpatialSpec(motion),
        label = "gsetPress",
    )
    val rowBg = if (palette.isDark) Color(0xEB1B1E27) else Color(0xF5FFFFFF)
    val borderColor = if (palette.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)

    Surface(
        shape = shape,
        color = rowBg,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .border(1.dp, borderColor, shape)
            .clip(shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .testTag("settings_cat_${category.name.lowercase()}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (palette.isDark) colors.darkBg else colors.lightBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = iconFor(category),
                    contentDescription = null,
                    tint = if (palette.isDark) colors.darkFg else colors.lightFg,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = status?.text?.let { "$it · ${category.summary}" } ?: category.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun SettingsHome(
    modifier: Modifier,
    showBack: Boolean,
    onBackClick: () -> Unit,
    onOpenCategory: (Category) -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalMtPalette.current
    var query by rememberSaveable { mutableStateOf("") }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    val statuses = rememberStatuses()
    val results = remember(query) { SettingsCatalog.search(query) }
    val activeMotion by ThemeSettings.motion.collectAsState()
    val activeDl by DownloaderPrefs.selectedPkg.collectAsState()

    LaunchedEffect(Unit) { DownloaderPrefs.init(context.applicationContext) }

    val pillBg = if (palette.isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.80f)
    val pillBorder = if (palette.isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.06f)

    val pageBg = MaterialTheme.colorScheme.background
    val listState = rememberLazyListState()
    val scrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 14 }
    }

    Box(modifier = modifier.fillMaxSize().background(pageBg)) {
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("settings_screen_root"),
        contentPadding = PaddingValues(start = 15.dp, end = 15.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(2.5.dp),
    ) {
        item(key = "gset_header") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (showBack) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(pillBg)
                                .border(1.dp, pillBorder, CircleShape)
                                .clickable(onClick = onBackClick)
                                .testTag("settings_back"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(20.dp))
                        }
                    }
                    Column {
                        Text("Settings", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                        Text(
                            "Profile, sources, Live TV & ${activeMotion.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(pillBg)
                        .border(1.dp, pillBorder, CircleShape)
                        .clickable { searchOpen = !searchOpen; if (!searchOpen) query = "" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(if (searchOpen) Icons.Default.Close else Icons.Default.Search, contentDescription = "Search settings", modifier = Modifier.size(20.dp))
                }
            }
        }

        if (searchOpen) {
            item(key = "search_bar") {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search settings") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = pillBg,
                        focusedContainerColor = pillBg,
                        unfocusedBorderColor = pillBorder,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag("settings_search"),
                )
            }
        }

        if (query.isNotBlank()) {
            itemsIndexed(results, key = { _, c -> "sr_${c.name}" }) { index, c ->
                GoogleSettingsRow(
                    category = c,
                    status = statuses[c],
                    shape = expressiveGroupShape(index, results.size),
                    onClick = { onOpenCategory(c) },
                )
            }
        } else {
            SettingsCatalog.byGroup().forEach { (group, cats) ->
                item(key = "sp_top_${group.name}") { Spacer(Modifier.height(10.dp)) }
                itemsIndexed(cats, key = { _, c -> "cat_${c.name}" }) { index, c ->
                    val dynamicStatus = when (c) {
                        Category.MOTION -> Status(activeMotion.label, true)
                        Category.DOWNLOADS -> Status(ExternalDownloader.label(activeDl), true)
                        else -> statuses[c]
                    }
                    GoogleSettingsRow(
                        category = c,
                        status = dynamicStatus,
                        shape = expressiveGroupShape(index, cats.size),
                        onClick = { onOpenCategory(c) },
                    )
                }
            }
        }
    }
    TopScrollFeather(
        visible = scrolled,
        color = pageBg,
        modifier = Modifier.align(Alignment.TopCenter),
    )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsCategoryPage(
    category: Category,
    modifier: Modifier,
    onBack: () -> Unit,
    onRescanClick: () -> Unit,
    onClearWatchHistory: () -> Unit,
    onClearListeningHistory: () -> Unit,
    onOpenCategory: (Category) -> Unit,
) {
    val context = LocalContext.current
    val pageBg = MaterialTheme.colorScheme.background
    val listState = rememberLazyListState()
    val scrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 14 }
    }
    Scaffold(
        modifier = modifier.fillMaxSize().testTag("settings_sub_${category.name.lowercase()}"),
        containerColor = pageBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(category.title, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_sub_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = pageBg,
                    scrolledContainerColor = pageBg,
                ),
            )
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (category) {
                Category.APPEARANCE -> item("appearance") { AppearanceSettingsCard() }
                Category.PROFILES -> item("profiles") {
                    SettingsCard {
                        dev.asfakul.yumeiro.ui.screens.profiles.ProfilesSettings(context as? android.app.Activity)
                    }
                }
                Category.PLAYER -> {
                    item("player") { VideoPlayerSettingsCard() }
                    item("controls") { GroupLabel("Player controls"); SettingsCard { PlayerControlsCard() } }
                    item("info") { GroupLabel("Player info overlay"); PlayerInfoOverlayCard() }
                }
                Category.VIDEO_QUALITY -> {
                    item("quality") { QualityAndAudioCard() }
                    item("torrent") { GroupLabel("Torrent streaming"); TorrServerCard() }
                }
                Category.SUBTITLES -> item("subtitles") {
                    GroupLabel("Captions")
                    SubtitleDisplayCard()
                }
                Category.MOTION -> {
                    item("motion_presets") {
                        val activeMotion by ThemeSettings.motion.collectAsState()
                        SettingsCard {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Animation & transition preset", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Applies live across the expanding dock, screen transitions, cards, and settings rows.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(6.dp))
                                MotionPreset.entries.forEach { preset ->
                                    val selected = activeMotion == preset
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else Color.Transparent)
                                            .clickable { ThemeSettings.setMotion(context.applicationContext, preset) }
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        RadioButton(selected = selected, onClick = { ThemeSettings.setMotion(context.applicationContext, preset) })
                                        Column(Modifier.weight(1f)) {
                                            Text(preset.label, fontWeight = FontWeight.Bold)
                                            Text(preset.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
                Category.DOWNLOADS -> {
                    item("video_downloader") {
                        val appCtx = context.applicationContext
                        val activePkg by DownloaderPrefs.selectedPkg.collectAsState()
                        val fastStart by DownloaderPrefs.fastStart.collectAsState()
                        LaunchedEffect(Unit) { DownloaderPrefs.init(appCtx) }
                        val installedApps = remember(appCtx) { ExternalDownloader.installed(appCtx) }
                        val options = remember(installedApps) {
                            buildList {
                                add(ExternalDownloader.CHOOSER to "Ask each time (Android chooser)")
                                installedApps.forEach { add(it.pkg to "${it.label} (Installed)") }
                                ExternalDownloader.KNOWN.filter { k -> installedApps.none { it.pkg == k.pkg } }.forEach {
                                    add(it.pkg to it.label)
                                }
                                add(ExternalDownloader.IN_APP to "Yumeiro built-in")
                            }
                        }
                        SettingsCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("External video downloader", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Send stream URLs with Referer, User-Agent, and Cookies straight to ADM or 1DM.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                options.forEach { (pkg, label) ->
                                    val chosen = activePkg == pkg
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { DownloaderPrefs.setDownloader(appCtx, pkg) }
                                            .padding(vertical = 8.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        RadioButton(selected = chosen, onClick = { DownloaderPrefs.setDownloader(appCtx, pkg) })
                                        Spacer(Modifier.width(8.dp))
                                        Text(label, fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal)
                                    }
                                }
                            }
                        }
                    }
                    item("fast_start_buffer") {
                        val appCtx = context.applicationContext
                        val fastStart by DownloaderPrefs.fastStart.collectAsState()
                        SettingsCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text("Fast-start playback (500ms buffer)", fontWeight = FontWeight.Bold)
                                    Text(
                                        "Starts streams 3x faster instead of waiting 1500ms before first frame.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(checked = fastStart, onCheckedChange = { DownloaderPrefs.setFastStart(appCtx, it) })
                            }
                        }
                    }
                }
                Category.LIVE_TV -> Unit
                Category.LIBRARY -> item("library") {
                    SettingsCard {
                        SettingsActionRow(
                            title = "Rescan this device",
                            subtitle = "Look for new local videos right now",
                            testTag = "setting_manual_rescan",
                            onClick = onRescanClick,
                        )
                    }
                }
                Category.NOTIFICATIONS -> {
                    item("notif") { NotificationSettingsCard() }
                    item("push") { GroupLabel("On-time alerts"); PushAlertsCard() }
                }
                Category.BACKGROUND -> item("bg") { BackgroundActivityCard() }
                Category.NETWORK -> {
                    item("net") { NetworkSettingsCard() }
                    if (dev.asfakul.yumeiro.FeatureFlags.on(context, dev.asfakul.yumeiro.FeatureFlags.Flag.APP_PROXY)) {
                        item("proxy") { GroupLabel("Proxy"); ProxySettingsCard() }
                    }
                }
                Category.PRIVACY -> {
                    item("lock") { PrivacyLockSections() }
                    item("perm") { GroupLabel("Permissions"); PermissionsCard(onMediaGranted = onRescanClick) }
                    item("data") {
                        GroupLabel("Clear data")
                        PrivacyDataCard(
                            onClearWatchHistory = onClearWatchHistory,
                            onClearListeningHistory = onClearListeningHistory,
                        )
                    }
                }
                Category.ABOUT -> {
                    item("dev") { DeveloperCard() }
                    item("social") { GroupLabel("Community"); SocialMediaCard() }
                }
                Category.GUIDE -> item("guide") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GuideCard(SetupGuides.stremio)
                        GuideCard(SetupGuides.aniyomi)
                    }
                }
                else -> item("jump") {
                    SettingsCard {
                        SettingsActionRow(
                            title = "Open ${category.title}",
                            subtitle = category.summary,
                            testTag = "settings_open_${category.name.lowercase()}",
                            onClick = { onOpenCategory(category) },
                        )
                    }
                }
            }
            item("bottom_space") { Spacer(Modifier.height(28.dp)) }
        }
        TopScrollFeather(
            visible = scrolled,
            color = pageBg,
            modifier = Modifier.align(Alignment.TopCenter),
        )
        }
    }
}

/**
 * Strictly for downloading — no audio streaming options, no YouTube Music, no Kanji badges.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DownloadAudioQualityCard() {
    val context = LocalContext.current
    remember(context) { AudioQuality.init(context); 0 }
    val wifi by AudioQuality.wifi.collectAsState()
    val mobile by AudioQuality.mobile.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val selected = if (tab == 0) wifi else mobile
    val tiers = remember {
        AudioQuality.Tier.entries.filter { it != AudioQuality.Tier.YOUTUBE }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Applies strictly when downloading media files. Local files always play in their original format.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            listOf("Wi-Fi", "Mobile data").forEachIndexed { idx, label ->
                val isSel = tab == idx
                val shape = if (idx == 0) {
                    RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp, topEnd = 6.dp, bottomEnd = 6.dp)
                } else {
                    RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 24.dp, bottomEnd = 24.dp)
                }
                Surface(
                    shape = shape,
                    color = if (isSel) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(shape)
                        .clickable { tab = idx },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSel) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            tiers.forEachIndexed { index, tier ->
                val isSelected = tier == selected
                val shape = expressiveGroupShape(index, tiers.size)
                Surface(
                    shape = shape,
                    color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .clickable {
                            if (tab == 0) AudioQuality.setWifi(context, tier)
                            else AudioQuality.setMobile(context, tier)
                        },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = tier.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = tier.spec,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        RadioButton(
                            selected = isSelected,
                            onClick = {
                                if (tab == 0) AudioQuality.setWifi(context, tier)
                                else AudioQuality.setMobile(context, tier)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    enabled: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 4.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
    )
}

object SettingsLaunch {
    private val _pending = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    val pending: kotlinx.coroutines.flow.StateFlow<String?> = _pending
    fun request(category: SettingsCatalog.Category) { _pending.value = category.name }
    fun take(): String? = _pending.value.also { _pending.value = null }
    fun consume(name: String) { _pending.compareAndSet(name, null) }
}
