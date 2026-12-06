/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 * Do not remove or alter this notice.
 */
package dev.asfakul.yumeiro.ui.screens.sources

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.lagradost.cloudstream3.MainAPI
import dev.asfakul.yumeiro.online.ExtensionManager
import dev.asfakul.yumeiro.online.ExtensionReview
import dev.asfakul.yumeiro.online.OnlineDetail
import dev.asfakul.yumeiro.online.OnlineErrors
import dev.asfakul.yumeiro.online.OnlineItem
import dev.asfakul.yumeiro.online.OnlineRepository
import dev.asfakul.yumeiro.online.OnlineRow
import dev.asfakul.yumeiro.online.OnlineRuntime
import dev.asfakul.yumeiro.online.OnlineSession
import dev.asfakul.yumeiro.sources.Bridges
import dev.asfakul.yumeiro.sources.SourceHub
import dev.asfakul.yumeiro.sources.UniversalAdd
import dev.asfakul.yumeiro.ui.components.AppMessages
import dev.asfakul.yumeiro.ui.components.SubPageHeader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Process-level scope so extension installs survive dialog dismissal and tab switches. */
internal object SourcesInstallScope {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
}

/**
 * Splits a pasted string that may contain one or more URLs (separated by newlines/spaces or
 * concatenated directly like `https://...cs3https://...cs3`) into individual items.
 */
internal fun splitMultiLinks(raw: String): List<String> {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return emptyList()
    val urlSplit = Regex("(?i)(?=https?://)")
    val byHttp = if (urlSplit.findAll(trimmed).count() > 1) {
        trimmed.split(urlSplit)
    } else {
        trimmed.split(Regex("\\s+"))
    }
    return byHttp.map { it.trim().trim('"', '\'', '<', '>') }.filter { it.isNotBlank() }
}

/**
 * App-root safety confirmation sheet for installing CloudStream (.cs3) extensions.
 */
@Composable
fun ExtensionReviewHost() {
    DisposableEffect(Unit) {
        ExtensionReview.hostAttached = true
        onDispose { ExtensionReview.hostAttached = false }
    }
    val req by ExtensionReview.pending.collectAsState()
    val current = req ?: return
    AlertDialog(
        onDismissRequest = { ExtensionReview.answer(false) },
        icon = { Icon(Icons.Outlined.Extension, contentDescription = null) },
        title = {
            Text(
                text = if (current.isUpdate) "Update ${current.name}?" else "Install ${current.name}?",
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = current.report.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                current.report.findings.take(4).forEach { finding ->
                    Text(
                        text = "• ${finding.title}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = "Source: ${current.source}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        confirmButton = {
            Button(onClick = { ExtensionReview.answer(true) }) {
                Text(if (current.isUpdate) "Update" else "Install")
            }
        },
        dismissButton = {
            TextButton(onClick = { ExtensionReview.answer(false) }) {
                Text("Cancel")
            }
        },
    )
}

/**
 * Material 3 Expressive CloudStream (.cs3) management tab inside SourcesHubScreen.
 */
@Composable
internal fun CloudStreamTab(onBrowseProvider: (String?) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snapshot by ExtensionManager.state.collectAsState()
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var statusError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        OnlineRuntime.init(context.applicationContext)
        ExtensionManager.ensureLoaded(context.applicationContext)
    }

    fun installInput() {
        val links = splitMultiLinks(input)
        if (links.isEmpty() || busy) return
        busy = true
        statusError = null
        val appCtx = context.applicationContext
        SourcesInstallScope.scope.launch {
            val installed = mutableListOf<String>()
            val failures = mutableListOf<String>()
            for (link in links) {
                val res = UniversalAdd.add(appCtx, link)
                res.onSuccess { installed += it.message }
                    .onFailure { err ->
                        if (err !is CancellationException && err !is ExtensionReview.Declined) {
                            failures += OnlineErrors.friendly(err)
                        }
                    }
            }
            busy = false
            if (installed.isNotEmpty()) {
                input = ""
                AppMessages.show(
                    appCtx,
                    if (installed.size == 1) installed.first() else "${installed.size} added",
                )
            }
            if (failures.isNotEmpty()) {
                statusError = failures.distinct().joinToString("\n")
            }
        }
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + navBottom),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Add CloudStream (.cs3) or repository",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Paste one or more .cs3 links, a repo.json URL, or a short code.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it; statusError = null },
                        placeholder = { Text("https://.../Moviesmod.cs3") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 4,
                        shape = RoundedCornerShape(16.dp),
                    )
                    if (statusError != null) {
                        Text(
                            text = statusError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = { installInput() },
                            enabled = input.isNotBlank() && !busy,
                        ) {
                            if (busy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Installing...")
                            } else {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Install")
                            }
                        }
                        if (snapshot.installed.isNotEmpty()) {
                            FilledTonalButton(onClick = { onBrowseProvider(null) }) {
                                Icon(Icons.Outlined.Movie, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Browse all")
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Installed extensions (${snapshot.installed.size})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        if (snapshot.installed.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "No CloudStream extensions installed yet. Paste a .cs3 link above to install.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        } else {
            items(snapshot.installed, key = { it.key }) { ext ->
                val loadInfo = snapshot.runtime[ext.key]
                val subtitle = when {
                    !ext.enabled -> "Disabled"
                    loadInfo?.error != null -> "Error: ${loadInfo.error}"
                    loadInfo?.loaded == true -> {
                        val count = loadInfo.providers.size
                        if (count > 0) "v${ext.version} · ${loadInfo.providers.joinToString(", ")}" else "v${ext.version} · Loaded"
                    }
                    else -> "v${ext.version} · ${ext.repoName}"
                }
                val firstProvider = loadInfo?.providers?.firstOrNull()
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(bottom = 8.dp)) {
                        ListItem(
                            headlineContent = { Text(ext.name, fontWeight = FontWeight.SemiBold) },
                            supportingContent = {
                                Text(
                                    text = subtitle,
                                    color = if (loadInfo?.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            trailingContent = {
                                Switch(
                                    checked = ext.enabled,
                                    onCheckedChange = { enabled ->
                                        scope.launch {
                                            ExtensionManager.setEnabled(context.applicationContext, ext.key, enabled)
                                        }
                                    },
                                )
                            },
                            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        )
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (ext.enabled && firstProvider != null) {
                                FilledTonalButton(onClick = { onBrowseProvider(firstProvider) }) {
                                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Browse")
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        ExtensionManager.uninstall(context.applicationContext, ext.key)
                                        AppMessages.show(context, "${ext.name} removed")
                                    }
                                },
                            ) {
                                Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Remove")
                            }
                        }
                    }
                }
            }
        }

        if (snapshot.repos.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Repositories (${snapshot.repos.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    TextButton(
                        onClick = {
                            scope.launch {
                                runCatching { ExtensionManager.sync(context.applicationContext, force = true) }
                                    .onSuccess { AppMessages.show(context, "Repositories refreshed") }
                                    .onFailure { AppMessages.error(context, OnlineErrors.friendly(it)) }
                            }
                        },
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Sync")
                    }
                }
            }
            items(snapshot.repos, key = { it.url }) { repo ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ListItem(
                        headlineContent = { Text(repo.name, fontWeight = FontWeight.Medium) },
                        supportingContent = {
                            Text(repo.url, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        },
                        trailingContent = {
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        ExtensionManager.removeRepository(context.applicationContext, repo.url)
                                    }
                                },
                            ) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Remove repository")
                            }
                        },
                        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    )
                }
            }
        }
    }
}

/**
 * Material 3 Expressive catalog browser for installed CloudStream (.cs3) & bridged extensions.
 */
@Composable
fun OnlineCatalogScreen(
    initialProvider: String? = null,
    onBack: () -> Unit,
    onOpenSources: () -> Unit,
    onOpenDetail: ((OnlineItem) -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snapshot by ExtensionManager.state.collectAsState()
    val hubState by SourceHub.state.collectAsState()
    val session by OnlineSession.state.collectAsState()

    LaunchedEffect(Unit) {
        val appCtx = context.applicationContext
        OnlineRuntime.init(appCtx)
        Bridges.start(appCtx)
        ExtensionManager.ensureLoaded(appCtx)
    }

    val providers = remember(snapshot.generation, snapshot.installed, snapshot.runtime, hubState) {
        ExtensionManager.providers()
    }
    var selectedProviderName by remember(initialProvider, providers) {
        mutableStateOf(
            initialProvider?.takeIf { n -> providers.any { it.name == n } }
                ?: providers.firstOrNull()?.name,
        )
    }
    val selectedApi: MainAPI? = remember(selectedProviderName, providers) {
        providers.firstOrNull { it.name == selectedProviderName } ?: providers.firstOrNull()
    }

    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<OnlineItem>?>(null) }
    var homeRows by remember { mutableStateOf<List<OnlineRow>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var activeDetail by remember { mutableStateOf<OnlineDetail?>(null) }
    var loadingDetail by remember { mutableStateOf(false) }

    LaunchedEffect(selectedApi?.name) {
        val api = selectedApi ?: return@LaunchedEffect
        searchResults = null
        loading = true
        errorMsg = null
        runCatching {
            OnlineRepository.home(api) { partial -> homeRows = partial }
        }.onSuccess { rows ->
            homeRows = rows
            loading = false
        }.onFailure { err ->
            errorMsg = OnlineErrors.friendly(err)
            loading = false
        }
    }

    fun runSearch() {
        val q = searchQuery.trim()
        val api = selectedApi ?: return
        if (q.isBlank()) {
            searchResults = null
            return
        }
        loading = true
        errorMsg = null
        scope.launch {
            val found = mutableListOf<OnlineItem>()
            runCatching {
                OnlineRepository.search(q, listOf(api)).collect { update ->
                    found.clear()
                    found.addAll(update.items)
                    searchResults = found.toList()
                }
            }.onFailure { err ->
                errorMsg = OnlineErrors.friendly(err)
            }
            loading = false
        }
    }

    fun openItem(item: OnlineItem) {
        if (onOpenDetail != null) {
            onOpenDetail(item)
            return
        }
        val api = ExtensionManager.provider(item.api) ?: selectedApi ?: return
        loadingDetail = true
        errorMsg = null
        scope.launch {
            runCatching { OnlineRepository.load(api, item.url) }
                .onSuccess { detail ->
                    activeDetail = detail
                    loadingDetail = false
                }
                .onFailure { err ->
                    loadingDetail = false
                    AppMessages.error(context, OnlineErrors.friendly(err))
                }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        val detail = activeDetail
        SubPageHeader(
            title = detail?.name ?: "Extensions",
            subtitle = detail?.api ?: selectedApi?.name ?: "CloudStream & online sources",
            onBack = {
                if (activeDetail != null) activeDetail = null else onBack()
            },
        ) {
            TextButton(onClick = onOpenSources) { Text("Sources") }
        }

        // Live link-resolution progress bar when starting playback
        if (session != null && session!!.phase == OnlineSession.Phase.RESOLVING) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        if (session != null && session!!.phase == OnlineSession.Phase.FAILED && !session!!.message.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(
                    text = session!!.message!!,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        if (detail != null) {
            OnlineDetailPane(
                detail = detail,
                onPlay = { version, epIndex ->
                    OnlineSession.play(context, detail, version = version, episodeIndex = epIndex)
                    AppMessages.show(context, "Loading stream...")
                },
            )
            return
        }

        if (providers.isEmpty() && !snapshot.ready) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return
        }

        if (providers.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Extension,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "No extensions loaded yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Install CloudStream .cs3 plugins or other sources to browse and watch here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(onClick = onOpenSources) {
                        Text("Open Sources")
                    }
                }
            }
            return
        }

        // Provider chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(providers, key = { it.name }) { api ->
                FilterChip(
                    selected = api.name == selectedApi?.name,
                    onClick = { selectedProviderName = api.name },
                    label = { Text(api.name) },
                )
            }
        }

        // Search field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = {
                searchQuery = it
                if (it.isBlank()) searchResults = null
            },
            placeholder = { Text("Search ${selectedApi?.name ?: "extensions"}...") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { searchQuery = ""; searchResults = null }) {
                        Icon(Icons.Outlined.Clear, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { runSearch() }),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
        )

        if (loading || loadingDetail) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
        }
        if (errorMsg != null) {
            Text(
                text = errorMsg!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }

        val results = searchResults
        if (results != null) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(results, key = { it.key }) { item ->
                    OnlineItemListCard(item = item, onClick = { openItem(item) })
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(homeRows, key = { "${it.api}|${it.title}" }) { row ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = row.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(row.items, key = { it.key }) { item ->
                                OnlinePosterCard(item = item, onClick = { openItem(item) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlinePosterCard(item: OnlineItem, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(124.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f),
        ) {
            if (!item.posterUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.posterUrl,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Movie, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Text(
            text = item.name,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun OnlineItemListCard(item: OnlineItem, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(width = 56.dp, height = 80.dp),
            ) {
                if (!item.posterUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = item.posterUrl,
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 2)
                val meta = listOfNotNull(item.type, item.quality, item.api).joinToString(" · ")
                if (meta.isNotBlank()) {
                    Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun OnlineDetailPane(
    detail: OnlineDetail,
    onPlay: (version: String, episodeIndex: Int) -> Unit,
) {
    val versions = detail.versions
    var selectedVersion by remember(detail.url) { mutableStateOf(versions.firstOrNull().orEmpty()) }
    val allEpisodes = detail.episodes[selectedVersion].orEmpty()
    val seasons = remember(detail.url, selectedVersion) { detail.seasons(selectedVersion) }
    var selectedSeason by remember(detail.url, selectedVersion) { mutableStateOf(seasons.firstOrNull()?.number) }
    val shownEpisodes = remember(allEpisodes, selectedSeason) {
        if (seasons.size <= 1) allEpisodes else allEpisodes.filter { it.season == selectedSeason }
    }

    val detailNavBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + detailNavBottom),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(width = 112.dp, height = 164.dp),
                ) {
                    val img = detail.posterUrl ?: detail.backgroundUrl
                    if (!img.isNullOrBlank()) {
                        AsyncImage(
                            model = img,
                            contentDescription = detail.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(detail.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    val meta = listOfNotNull(
                        detail.year?.toString(),
                        detail.type.takeIf { it.isNotBlank() },
                        detail.durationMin?.let { "${it}m" },
                    ).joinToString(" · ")
                    if (meta.isNotBlank()) {
                        Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (!detail.plot.isNullOrBlank()) {
                        Text(
                            text = detail.plot,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 5,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    if (allEpisodes.isEmpty() && !detail.playData.isNullOrBlank()) {
                        Button(onClick = { onPlay(selectedVersion, -1) }) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Play")
                        }
                    } else if (allEpisodes.isNotEmpty()) {
                        Button(onClick = { onPlay(selectedVersion, 0) }) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Play E1")
                        }
                    }
                }
            }
        }

        if (versions.size > 1) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(versions) { v ->
                        FilterChip(
                            selected = v == selectedVersion,
                            onClick = { selectedVersion = v },
                            label = { Text(v.ifBlank { "Default" }) },
                        )
                    }
                }
            }
        }

        if (seasons.size > 1) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(seasons) { s ->
                        FilterChip(
                            selected = s.number == selectedSeason,
                            onClick = { selectedSeason = s.number },
                            label = { Text(s.title) },
                        )
                    }
                }
            }
        }

        if (shownEpisodes.isNotEmpty()) {
            item {
                Text(
                    text = "Episodes (${shownEpisodes.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            itemsIndexed(shownEpisodes, key = { idx, ep -> "${ep.data}_$idx" }) { _, ep ->
                val fullIdx = allEpisodes.indexOf(ep).coerceAtLeast(0)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onPlay(selectedVersion, fullIdx) },
                ) {
                    ListItem(
                        headlineContent = { Text(ep.label, fontWeight = FontWeight.Medium) },
                        supportingContent = ep.description?.takeIf { it.isNotBlank() }?.let { desc ->
                            { Text(desc, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                        },
                        trailingContent = {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = "Play")
                        },
                        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    )
                }
            }
        }
    }
}
