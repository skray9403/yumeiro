/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 * Do not remove or alter this notice.
 */
package dev.asfakul.yumeiro.ui.screens.settings
import androidx.compose.material3.OutlinedButton

import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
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
import androidx.compose.ui.focus.focusRequester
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
    searchOpen: Boolean = false,
    onSearchOpenChange: (Boolean) -> Unit = {},
) {
    var openName by rememberSaveable { mutableStateOf<String?>(null) }
    var subBackProgress by remember { mutableFloatStateOf(0f) }
    var subBackEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }

    val pending by SettingsLaunch.pending.collectAsStateWithLifecycle()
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
                searchOpen = searchOpen,
                onSearchOpenChange = onSearchOpenChange,
                onOpenCategory = { cat ->
                    onSearchOpenChange(false)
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
    val dns by NetworkSettings.dns.collectAsStateWithLifecycle()
    val lock by Privacy.lockEnabled.collectAsStateWithLifecycle()
    val incognito by Privacy.incognito.collectAsStateWithLifecycle()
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
    Category.SOURCES, Category.LIVE_TV, Category.NETWORK ->
        BadgeColors(Color(0xFFC2E7FF), Color(0xFF004A77), Color(0xFF004A77), Color(0xFFC2E7FF))
    Category.DOWNLOADS, Category.LIBRARY ->
        BadgeColors(Color(0xFFD3E3FD), Color(0xFF0842A0), Color(0xFF0842A0), Color(0xFFD3E3FD))
    Category.PLAYER, Category.VIDEO_QUALITY, Category.SUBTITLES, Category.NOTIFICATIONS ->
        BadgeColors(Color(0xFFFFD6EC), Color(0xFF8C1D56), Color(0xFF6E1442), Color(0xFFFFD6EC))
    Category.APPEARANCE, Category.MOTION ->
        BadgeColors(Color(0xFFFFDCC2), Color(0xFF7A3E00), Color(0xFF5E3000), Color(0xFFFFDCC2))
    Category.PROFILES, Category.BACKUP ->
        BadgeColors(Color(0xFFFFE599), Color(0xFF6B4F00), Color(0xFF523C00), Color(0xFFFFE599))
    else ->
        BadgeColors(Color(0xFFE6E6E2), Color(0xFF3C4043), Color(0xFF2C3036), Color(0xFFD5D8DC))
}

@Composable
private fun GoogleSettingsRow(
    category: Category,
    status: Status?,
    shape: androidx.compose.ui.graphics.Shape,
    onClick: () -> Unit,
) {
    val palette = LocalMtPalette.current
    val motion by ThemeSettings.motion.collectAsStateWithLifecycle()
    val colors = badgeColorsFor(category)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = YumeiroMotion.fastSpatialSpec(motion),
        label = "gsetPress",
    )
    val rowBg = if (palette.isDark) MaterialTheme.colorScheme.surfaceContainer else Color(0xFFFFFFFF)

    Surface(
        shape = shape,
        color = rowBg,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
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
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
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
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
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
    searchOpen: Boolean,
    onSearchOpenChange: (Boolean) -> Unit,
    onOpenCategory: (Category) -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalMtPalette.current
    val statuses = rememberStatuses()
    val activeMotion by ThemeSettings.motion.collectAsStateWithLifecycle()
    val activeDl by DownloaderPrefs.selectedPkg.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val searchResults = remember(query) { SettingsCatalog.search(query) }
    val searchFocus = remember { androidx.compose.ui.focus.FocusRequester() }

    LaunchedEffect(Unit) { DownloaderPrefs.init(context.applicationContext) }
    LaunchedEffect(searchOpen) {
        if (searchOpen) {
            runCatching { searchFocus.requestFocus() }
        } else {
            query = ""
        }
    }

    val pillBg = if (palette.isDark) Color(0xFF1C1F26) else Color(0xFFFFFFFF)

    val pageBg = if (palette.isDark) Color(0xFF0D0F14) else Color(0xFFF2F1EC)
    val navBarBottom = androidx.compose.foundation.layout.WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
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
            .testTag("settings_screen_root"),
        contentPadding = PaddingValues(start = 15.dp, end = 15.dp, top = 12.dp, bottom = 132.dp + navBarBottom),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item(key = "gset_header", contentType = "header") {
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
                                                                .clickable(onClick = onBackClick)
                                .testTag("settings_back"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(20.dp))
                        }
                    }
                    Column {
                        Text(
                            "Settings",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            "Profile, sources, Live TV & ${activeMotion.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }


        if (searchOpen) {
            item(key = "settings_inline_search", contentType = "search") {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search settings...") },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = null,
                        )
                    },
                    trailingIcon = {
                        androidx.compose.material3.IconButton(
                            onClick = {
                                if (query.isNotEmpty()) query = "" else onSearchOpenChange(false)
                            },
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Close search",
                            )
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = pillBg,
                        focusedContainerColor = pillBg,
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 10.dp)
                        .focusRequester(searchFocus)
                        .testTag("settings_search"),
                )
            }
        }

        if (searchOpen && query.isNotBlank()) {
            if (searchResults.isEmpty()) {
                item(key = "settings_search_empty") {
                    Text(
                        text = "No settings match \"$query\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 16.dp),
                    )
                }
            } else {
                itemsIndexed(searchResults, key = { _, c -> "sr_${c.name}" }, contentType = { _, _ -> "settings_row" }) { index, c ->
                    val dynamicStatus = when (c) {
                        Category.MOTION -> Status(activeMotion.label, true)
                        Category.DOWNLOADS -> Status(ExternalDownloader.label(activeDl), true)
                        else -> statuses[c]
                    }
                    GoogleSettingsRow(
                        category = c,
                        status = dynamicStatus,
                        shape = expressiveGroupShape(index, searchResults.size),
                        onClick = { onOpenCategory(c) },
                    )
                }
            }
        } else {
            SettingsCatalog.byGroup().forEach { (group, cats) ->
                item(key = "sp_top_${group.name}", contentType = "group_header") {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = group.label.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 6.dp, bottom = 6.dp),
                    )
                }
                itemsIndexed(cats, key = { _, c -> "cat_${c.name}" }, contentType = { _, _ -> "settings_row" }) { index, c ->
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
        val catNavBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp + catNavBarBottom),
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
                        val activeMotion by ThemeSettings.motion.collectAsStateWithLifecycle()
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
                        val activePkg by DownloaderPrefs.selectedPkg.collectAsStateWithLifecycle()
                        val fastStart by DownloaderPrefs.fastStart.collectAsStateWithLifecycle()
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
                        val fastStart by DownloaderPrefs.fastStart.collectAsStateWithLifecycle()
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
                    item("aot_streaming_toggle") {
                        val appCtx = context.applicationContext
                        val aotEnabled by DownloaderPrefs.aotEnabled.collectAsStateWithLifecycle()
                        LaunchedEffect(Unit) { DownloaderPrefs.init(appCtx) }
                        SettingsCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text("Ahead-of-Time (AOT) streaming", fontWeight = FontWeight.Bold)
                                    Text(
                                        "Downloads progressive streams ahead into local cache while playing (shows AOT · XX% badge with Pause/Stop controls).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = aotEnabled,
                                    onCheckedChange = {
                                        DownloaderPrefs.setAotEnabled(appCtx, it)
                                        if (!it) dev.asfakul.yumeiro.stream.AotStreamEngine.stop()
                                    },
                                )
                            }
                        }
                    }
                    item("default_download_location") {
                        val appCtx = context.applicationContext
                        val dlDir by DownloaderPrefs.downloadDir.collectAsStateWithLifecycle()
                        LaunchedEffect(Unit) { DownloaderPrefs.init(appCtx) }
                        SettingsCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text("Default download location", fontWeight = FontWeight.Bold)
                                    Text(
                                        dlDir,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                TextButton(onClick = { DownloaderPrefs.setDownloadDir(appCtx, DownloaderPrefs.defaultDownloadsPath()) }) {
                                    Text("Downloads")
                                }
                            }
                        }
                    }
                }
                Category.LIVE_TV -> Unit
                Category.LIBRARY -> {
                    item("letterboxd_settings_sync") {
                        val appCtx = context.applicationContext
                        val scope = rememberCoroutineScope()
                        val lbState by dev.asfakul.yumeiro.online.LetterboxdSync.state.collectAsStateWithLifecycle()
                        var lbUser by remember { mutableStateOf("") }
                        var lbListUrl by remember { mutableStateOf("") }
                        var lbListName by remember { mutableStateOf("") }
                        val csvPicker = androidx.activity.compose.rememberLauncherForActivityResult(
                            contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
                        ) { uri ->
                            if (uri != null) {
                                scope.launch {
                                    val text = appCtx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                                    if (text.isNotBlank()) {
                                        dev.asfakul.yumeiro.online.LetterboxdSync.importCsv(
                                            appCtx,
                                            text,
                                            listLabel = lbListName.trim().ifBlank { "Private List" },
                                        )
                                        lbListName = ""
                                    }
                                }
                            }
                        }
                        LaunchedEffect(Unit) { dev.asfakul.yumeiro.online.LetterboxdSync.init(appCtx) }
                        SettingsCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Letterboxd Accounts & Private Lists", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    lbState.error ?: if (lbState.accounts.isNotEmpty()) {
                                        "${lbState.accounts.size} source(s) · ${lbState.lastCount} films in catalogue"
                                    } else {
                                        "Add multiple Letterboxd accounts, unlisted/private list URLs, or import private CSV exports (catalogue only — streams resolve from your installed repos)."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (lbState.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                lbState.accounts.forEach { acc ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(acc.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                "${acc.filmCount} films · ${if (acc.isPrivateCsv) "Private CSV" else "Synced list"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            if (!acc.isPrivateCsv) {
                                                TextButton(
                                                    enabled = !lbState.syncing,
                                                    onClick = { scope.launch { dev.asfakul.yumeiro.online.LetterboxdSync.sync(appCtx, acc.target, acc.label) } },
                                                ) { Text("Sync") }
                                            }
                                            TextButton(
                                                enabled = !lbState.syncing,
                                                onClick = { dev.asfakul.yumeiro.online.LetterboxdSync.removeAccount(appCtx, acc.id) },
                                            ) { Text("Remove") }
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = lbUser,
                                    onValueChange = { lbUser = it },
                                    singleLine = true,
                                    label = { Text("Add Letterboxd username") },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = lbListUrl,
                                    onValueChange = { lbListUrl = it },
                                    singleLine = true,
                                    label = { Text("Or private / unlisted list URL") },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = lbListName,
                                    onValueChange = { lbListName = it },
                                    singleLine = true,
                                    label = { Text("Optional label (e.g. Friend's List / Private)") },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), modifier = Modifier.fillMaxWidth()) {
                                    if (lbState.accounts.any { !it.isPrivateCsv }) {
                                        TextButton(
                                            enabled = !lbState.syncing,
                                            onClick = { scope.launch { dev.asfakul.yumeiro.online.LetterboxdSync.syncAll(appCtx) } },
                                        ) { Text("Sync all") }
                                    }
                                    androidx.compose.material3.OutlinedButton(
                                        enabled = !lbState.syncing,
                                        onClick = { csvPicker.launch(arrayOf("text/*", "text/csv", "application/octet-stream")) },
                                    ) { Text("Import CSV") }
                                    Button(
                                        enabled = !lbState.syncing && (lbUser.isNotBlank() || lbListUrl.isNotBlank()),
                                        onClick = {
                                            scope.launch {
                                                val target = lbListUrl.ifBlank { lbUser }
                                                dev.asfakul.yumeiro.online.LetterboxdSync.sync(appCtx, target, customLabel = lbListName.ifBlank { null })
                                                lbUser = ""
                                                lbListUrl = ""
                                                lbListName = ""
                                            }
                                        },
                                    ) { Text(if (lbState.syncing) "Syncing…" else "Add & Sync") }
                                }
                            }
                        }
                    }
                    item("trakt_tmdb_settings") {
                        val appCtx = context.applicationContext
                        val cfg by dev.asfakul.yumeiro.online.DiscoveryEngine.config.collectAsStateWithLifecycle()
                        var traktId by remember(cfg.traktClientId) { mutableStateOf(cfg.traktClientId) }
                        var traktTok by remember(cfg.traktOAuthToken) { mutableStateOf(cfg.traktOAuthToken) }
                        var tmdbKey by remember(cfg.tmdbApiKey) { mutableStateOf(cfg.tmdbApiKey) }
                        LaunchedEffect(Unit) { dev.asfakul.yumeiro.online.DiscoveryEngine.init(appCtx) }
                        SettingsCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Trakt, TMDB & Discovery", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Cinemeta, OpenSubtitles v3 & Internet Archive work out-of-the-box. Add Trakt / TMDB keys for personalized genre/language rows & two-way scrobbling.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                OutlinedTextField(value = traktId, onValueChange = { traktId = it }, singleLine = true, label = { Text("Trakt Client ID") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = traktTok, onValueChange = { traktTok = it }, singleLine = true, label = { Text("Trakt OAuth Access Token (Scrobbling)") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = tmdbKey, onValueChange = { tmdbKey = it }, singleLine = true, label = { Text("TMDB API Key (v3)") }, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                    Button(onClick = {
                                        dev.asfakul.yumeiro.online.DiscoveryEngine.saveConfig(appCtx, traktId, traktTok, tmdbKey)
                                        dev.asfakul.yumeiro.ui.components.AppMessages.info(appCtx, "Trakt & TMDB settings saved")
                                    }) { Text("Save keys") }
                                }
                            }
                        }
                    }
                    item("github_watch_sync") {
                        val appCtx = context.applicationContext
                        val syncSnap by dev.asfakul.yumeiro.online.LocalTraktSync.state.collectAsStateWithLifecycle()
                        val scope = rememberCoroutineScope()
                        var ghToken by remember(syncSnap.config.githubToken) { mutableStateOf(syncSnap.config.githubToken) }
                        var ghGistId by remember(syncSnap.config.gistId) { mutableStateOf(syncSnap.config.gistId) }
                        var ghAuto by remember(syncSnap.config.autoSync) { mutableStateOf(syncSnap.config.autoSync) }
                        LaunchedEffect(Unit) { dev.asfakul.yumeiro.online.LocalTraktSync.init(appCtx) }
                        SettingsCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Private GitHub Watch Sync", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    if (syncSnap.config.lastSyncNote.isNotBlank()) syncSnap.config.lastSyncNote
                                    else "${syncSnap.entries.size} tracked locally. Paste a GitHub token (gist scope) to sync watched checkmarks & resume positions privately across devices.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                OutlinedTextField(value = ghToken, onValueChange = { ghToken = it }, singleLine = true, label = { Text("GitHub Personal Access Token (gist scope)") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = ghGistId, onValueChange = { ghGistId = it }, singleLine = true, label = { Text("Private Gist ID (optional — auto-created)") }, modifier = Modifier.fillMaxWidth())
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("Auto-sync on watch updates", style = MaterialTheme.typography.bodyMedium)
                                    Switch(checked = ghAuto, onCheckedChange = { ghAuto = it })
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(onClick = {
                                        dev.asfakul.yumeiro.online.LocalTraktSync.saveConfig(appCtx, ghToken, ghGistId, ghAuto)
                                        dev.asfakul.yumeiro.ui.components.AppMessages.info(appCtx, "GitHub sync settings saved")
                                    }) { Text("Save") }
                                    Button(
                                        enabled = !syncSnap.syncing,
                                        onClick = {
                                            dev.asfakul.yumeiro.online.LocalTraktSync.saveConfig(appCtx, ghToken, ghGistId, ghAuto)
                                            scope.launch {
                                                val res = dev.asfakul.yumeiro.online.LocalTraktSync.syncWithGitHub(appCtx)
                                                res.onSuccess { dev.asfakul.yumeiro.ui.components.AppMessages.info(appCtx, it) }
                                                    .onFailure { dev.asfakul.yumeiro.ui.components.AppMessages.error(appCtx, it.message ?: "Sync failed") }
                                            }
                                        },
                                    ) { Text(if (syncSnap.syncing) "Syncing…" else "Sync now") }
                                }
                            }
                        }
                    }
                    item("cinema_v35_settings") {
                        val appCtx = context.applicationContext
                        val c by dev.asfakul.yumeiro.player.CinemaPrefs.state.collectAsStateWithLifecycle()
                        LaunchedEffect(Unit) { dev.asfakul.yumeiro.player.CinemaPrefs.init(appCtx) }
                        SettingsCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Cinema, Gestures & Continuity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Double-tap seek interval", style = MaterialTheme.typography.labelLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(5, 10, 15, 30).forEach { sec ->
                                        androidx.compose.material3.FilterChip(
                                            selected = c.doubleTapSeekSec == sec,
                                            onClick = { dev.asfakul.yumeiro.player.CinemaPrefs.update(appCtx) { it.copy(doubleTapSeekSec = sec) } },
                                            label = { Text("${sec}s") },
                                        )
                                    }
                                }
                                Text("Fullscreen brightness/volume gesture curve", style = MaterialTheme.typography.labelLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("Precision" to 0.65f, "Balanced" to 1.0f, "Fast" to 1.4f).forEach { (lbl, mult) ->
                                        androidx.compose.material3.FilterChip(
                                            selected = kotlin.math.abs(c.gestureSensitivity - mult) < 0.05f,
                                            onClick = { dev.asfakul.yumeiro.player.CinemaPrefs.update(appCtx) { it.copy(gestureSensitivity = mult) } },
                                            label = { Text(lbl) },
                                        )
                                    }
                                }
                                SettingsToggleRow(
                                    title = "Ambient Mode (Vertical player only)",
                                    subtitle = "Soft YouTube-style bloom below the docked video; off in fullscreen",
                                    checked = c.ambientModeVertical,
                                    onCheckedChange = { on -> dev.asfakul.yumeiro.player.CinemaPrefs.update(appCtx) { it.copy(ambientModeVertical = on) } },
                                    testTag = "setting_ambient_vertical",
                                )
                                SettingsToggleRow(
                                    title = "Smart Night Mode (Audio DRC)",
                                    subtitle = "Compresses loud explosions while lifting quiet dialogue",
                                    checked = c.nightModeDrc,
                                    onCheckedChange = { on -> dev.asfakul.yumeiro.player.CinemaPrefs.update(appCtx) { it.copy(nightModeDrc = on) } },
                                    testTag = "setting_night_mode_drc",
                                )
                                SettingsToggleRow(
                                    title = "SDR-clamped HDR subtitles",
                                    subtitle = "Soft off-white (#D8E0E0E0) captions during HDR10 / DV playback",
                                    checked = c.hdrSdrSubtitles,
                                    onCheckedChange = { on -> dev.asfakul.yumeiro.player.CinemaPrefs.update(appCtx) { it.copy(hdrSdrSubtitles = on) } },
                                    testTag = "setting_hdr_sdr_subtitles",
                                )
                                SettingsToggleRow(
                                    title = "Battery & Thermal Auto-Guard",
                                    subtitle = "Pauses AOT prefetch below 15% battery or when Pixel runs warm",
                                    checked = c.batteryThermalGuard,
                                    onCheckedChange = { on -> dev.asfakul.yumeiro.player.CinemaPrefs.update(appCtx) { it.copy(batteryThermalGuard = on) } },
                                    testTag = "setting_battery_thermal_guard",
                                )
                                SettingsToggleRow(
                                    title = "NectarLink & LAN Watch Together",
                                    subtitle = "Discover nearby Yumeiro devices on Wi-Fi for handoff & synced playback",
                                    checked = c.nectarLinkEnabled,
                                    onCheckedChange = { on -> dev.asfakul.yumeiro.player.CinemaPrefs.update(appCtx) { it.copy(nectarLinkEnabled = on) } },
                                    testTag = "setting_nectar_link",
                                )
                            }
                        }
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
    val wifi by AudioQuality.wifi.collectAsStateWithLifecycle()
    val mobile by AudioQuality.mobile.collectAsStateWithLifecycle()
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
