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
import androidx.compose.material.icons.outlined.BugReport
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
import androidx.compose.material.icons.outlined.SystemUpdate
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
import dev.asfakul.yumeiro.update.ui.UpdateSettingsCard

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
    Category.PROFILES -> Icons.Outlined.People
    Category.STATS -> Icons.Outlined.Insights
    Category.PLAYER -> Icons.Outlined.PlayCircleOutline
    Category.VIDEO_QUALITY -> Icons.Outlined.HighQuality
    Category.SUBTITLES -> Icons.Outlined.ClosedCaption
    Category.DOWNLOADS -> Icons.Outlined.Download
    Category.LIBRARY -> Icons.Outlined.Folder
    Category.SOURCES -> Icons.Outlined.Dns
    Category.NOTIFICATIONS -> Icons.Outlined.Notifications
    Category.BACKGROUND -> Icons.Outlined.BatteryChargingFull
    Category.NETWORK -> Icons.Outlined.Wifi
    Category.PRIVACY -> Icons.Outlined.Lock
    Category.BACKUP -> Icons.Outlined.Backup
    Category.UPDATES -> Icons.Outlined.SystemUpdate
    Category.CRASHES -> Icons.Outlined.BugReport
    Category.ABOUT -> Icons.Outlined.Info
    Category.GUIDE -> Icons.AutoMirrored.Outlined.MenuBook
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsHome(
    modifier: Modifier,
    onBackClick: () -> Unit,
    onOpenCategory: (Category) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var query by rememberSaveable { mutableStateOf("") }
    val statuses = rememberStatuses()
    val results = remember(query) { SettingsCatalog.search(query) }

    Scaffold(
        modifier = modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection).testTag("settings_screen_root"),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            LargeTopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick, modifier = Modifier.testTag("settings_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            item(key = "search") {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search settings") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).testTag("settings_search"),
                )
            }

            if (query.isNotBlank()) {
                if (results.isEmpty()) {
                    item(key = "empty_search") {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "No settings match '$query'",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp),
                            )
                        }
                    }
                } else {
                    itemsIndexed(results, key = { _, c -> "sr_${c.name}" }) { index, c ->
                        val st = statuses[c]
                        CategoryRow(
                            icon = iconFor(c),
                            tint = Color.Unspecified,
                            title = c.title,
                            summary = c.summary,
                            status = st?.text,
                            statusOk = st?.ok,
                            tag = "settings_cat_${c.name.lowercase()}",
                            shape = expressiveGroupShape(index, results.size),
                            onClick = { onOpenCategory(c) },
                        )
                    }
                }
            } else {
                SettingsCatalog.byGroup().forEach { (group, cats) ->
                    item(key = "grp_${group.name}") {
                        GroupLabel(group.label)
                    }
                    itemsIndexed(cats, key = { _, c -> "cat_${c.name}" }) { index, c ->
                        val st = statuses[c]
                        CategoryRow(
                            icon = iconFor(c),
                            tint = Color.Unspecified,
                            title = c.title,
                            summary = c.summary,
                            status = st?.text,
                            statusOk = st?.ok,
                            tag = "settings_cat_${c.name.lowercase()}",
                            shape = expressiveGroupShape(index, cats.size),
                            onClick = { onOpenCategory(c) },
                        )
                    }
                    item(key = "sp_${group.name}") { Spacer(Modifier.height(6.dp)) }
                }
            }

            item(key = "bottom_space") { Spacer(Modifier.height(24.dp)) }
        }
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
    Scaffold(
        modifier = modifier.fillMaxSize().testTag("settings_sub_${category.name.lowercase()}"),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text(category.title, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_sub_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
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
                Category.DOWNLOADS -> {
                    item("dl_audio") {
                        GroupLabel("Download audio quality")
                        DownloadAudioQualityCard()
                    }
                }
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
                Category.UPDATES -> item("updates") { UpdateSettingsCard() }
                Category.CRASHES -> item("crashes") { CrashReportsCard() }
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
            item("bottom_space") { Spacer(Modifier.height(24.dp)) }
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
