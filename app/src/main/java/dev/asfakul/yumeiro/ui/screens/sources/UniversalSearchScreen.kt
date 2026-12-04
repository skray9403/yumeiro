/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
package dev.asfakul.yumeiro.ui.screens.sources

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import dev.asfakul.yumeiro.online.ExtensionManager
import dev.asfakul.yumeiro.online.OnlineItem
import dev.asfakul.yumeiro.online.OnlineRepository
import dev.asfakul.yumeiro.online.OnlineSession
import dev.asfakul.yumeiro.ui.theme.LocalMtPalette
import dev.asfakul.yumeiro.ui.theme.pastelTopWash
import dev.asfakul.yumeiro.ui.theme.rememberArtBrush
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun UniversalSearchScreen(
    onBack: () -> Unit,
    onOpenSources: () -> Unit,
    onOpenOnline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appCtx = remember(context) { context.applicationContext }
    val palette = LocalMtPalette.current
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<OnlineItem>>(emptyList()) }
    var searchJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(Unit) { ExtensionManager.ensureLoaded(appCtx) }

    fun runSearch(q: String) {
        val trimmed = q.trim()
        searchJob?.cancel()
        if (trimmed.isEmpty()) {
            results = emptyList()
            searching = false
            return
        }
        val apis = ExtensionManager.providers()
        if (apis.isEmpty()) {
            searching = false
            return
        }
        searching = true
        results = emptyList()
        searchJob = scope.launch {
            val acc = LinkedHashMap<String, OnlineItem>()
            runCatching {
                OnlineRepository.search(trimmed, apis).collect { update ->
                    update.items.forEach { acc[it.key] = it }
                    results = acc.values.toList()
                }
            }
            searching = false
        }
    }

    val pillBg = if (palette.isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.85f)
    val cardBg = if (palette.isDark) Color(0xFF1B1E27) else Color.White.copy(alpha = 0.94f)
    val borderColor = if (palette.isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.06f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .pastelTopWash(palette.isDark)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Top Search Bar
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(pillBg)
                    .border(1.dp, borderColor, CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(20.dp))
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(pillBg)
                    .border(1.dp, borderColor, CircleShape)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Outlined.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text("Search all installed sources...", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { runSearch(query) }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (query.isNotEmpty()) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "Clear",
                        modifier = Modifier.size(18.dp).clickable { query = ""; results = emptyList() },
                    )
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (searching) {
                item(key = "searching") {
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Searching across all enabled extensions...", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (query.isBlank() && results.isEmpty()) {
                item(key = "quick_genres") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Quick search", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        val chips = listOf("Batman", "Inception", "Dune", "Anime", "Thriller", "Sci-Fi")
                        chips.chunked(2).forEach { pair ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                pair.forEach { term ->
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = cardBg,
                                        modifier = Modifier
                                            .weight(1f)
                                            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
                                            .clip(RoundedCornerShape(20.dp))
                                            .clickable { query = term; runSearch(term) },
                                    ) {
                                        Text(
                                            text = term,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                items(results, key = { it.key }) { item ->
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = cardBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, borderColor, RoundedCornerShape(22.dp))
                            .clip(RoundedCornerShape(22.dp))
                            .clickable {
                                OnlineSession.open(appCtx, item) { onOpenOnline() }
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                Modifier.size(54.dp, 68.dp).clip(RoundedCornerShape(14.dp)).background(rememberArtBrush(item.key)),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (!item.posterUrl.isNullOrBlank()) {
                                    AsyncImage(model = item.posterUrl, contentDescription = item.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(item.name, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(
                                    listOfNotNull(item.api, item.type, item.quality).joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Play", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}
