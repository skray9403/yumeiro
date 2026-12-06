/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
package dev.asfakul.yumeiro.ui.screens.sources
import kotlinx.coroutines.launch
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.rememberCoroutineScope

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.app.Activity
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import dev.asfakul.yumeiro.online.ExtensionManager
import dev.asfakul.yumeiro.online.OnlineBookmarks
import dev.asfakul.yumeiro.online.OnlineDetail
import dev.asfakul.yumeiro.online.OnlineItem
import dev.asfakul.yumeiro.online.OnlineRepository
import dev.asfakul.yumeiro.online.OnlineRuntime
import dev.asfakul.yumeiro.online.OnlineSession
import dev.asfakul.yumeiro.sources.Bridges
import dev.asfakul.yumeiro.ui.components.AppMessages
import dev.asfakul.yumeiro.ui.theme.LocalMtPalette
import dev.asfakul.yumeiro.ui.theme.rememberArtBrush
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

/**
 * 1:1 Google TV detail page: opens instantaneously on poster tap without hanging or bouncing to
 * Extensions, with poster-tinted dark canvas, full-bleed backdrop fade, floating circular actions,
 * full-width poster-tinted "Watch now" pill with live stream resolution state, 4-icon action bar,
 * and episodes list.
 */
@Composable
fun GoogleTvDetailScreen(
    item: OnlineItem,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appCtx = remember(context) { context.applicationContext }
    val palette = LocalMtPalette.current
    val watchlist by OnlineBookmarks.items.collectAsStateWithLifecycle()
    val session by OnlineSession.state.collectAsStateWithLifecycle()
    val isWatchlisted = remember(watchlist, item.key) { watchlist.any { it.key == item.key } }

    var detail by remember(item.key) { mutableStateOf(OnlineSession.cachedDetail(item)) }
    var loading by remember(item.key) { mutableStateOf(detail == null) }
    var loadError by remember(item.key) { mutableStateOf<String?>(null) }
    var retryTick by remember(item.key) { mutableIntStateOf(0) }
    var pendingAutoPlay by remember(item.key) { mutableStateOf(false) }

    val tasteSnap by dev.asfakul.yumeiro.online.TasteProfileStore.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { dev.asfakul.yumeiro.online.TasteProfileStore.init(appCtx) }
    val watchedIt = item.key in tasteSnap.watched
    val liked = item.key in tasteSnap.liked
    val disliked = item.key in tasteSnap.disliked
    var expandedSynopsis by remember(item.key) { mutableStateOf(false) }

    val isThisSession = session?.detail?.url == item.url && session?.detail?.api == item.api
    val isResolving = isThisSession && session?.phase == OnlineSession.Phase.RESOLVING
    val sessionError = if (isThisSession && session?.phase == OnlineSession.Phase.FAILED) session?.message else null
    val resolvingEpIdx = if (isResolving) (session?.index ?: -1) else -1

    // Poster-derived bespoke dark palette (blush-rose, slate-blue, amber-noir, sage-dusk)
    val accentScheme = remember(item.key) {
        val palettes = listOf(
            Triple(Color(0xFF140E10), Color(0xFFF4C4C8), Color(0xFF361317)),
            Triple(Color(0xFF0E1218), Color(0xFFC4D7F2), Color(0xFF112238)),
            Triple(Color(0xFF16110D), Color(0xFFF0D1B0), Color(0xFF331E0C)),
            Triple(Color(0xFF0E1512), Color(0xFFC3E4CF), Color(0xFF102B1B)),
        )
        palettes[abs(item.key.hashCode()) % palettes.size]
    }
    val tintBg = accentScheme.first
    val tintPill = accentScheme.second
    val tintPillInk = accentScheme.third

    val activity = context as? Activity
    LaunchedEffect(Unit) {
        activity?.window?.let { win ->
            val ctrl = WindowCompat.getInsetsController(win, win.decorView)
            ctrl.isAppearanceLightStatusBars = false
            ctrl.isAppearanceLightNavigationBars = false
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            activity?.window?.let { win ->
                val ctrl = WindowCompat.getInsetsController(win, win.decorView)
                ctrl.isAppearanceLightStatusBars = !palette.isDark
                ctrl.isAppearanceLightNavigationBars = !palette.isDark
            }
        }
    }

    LaunchedEffect(item.key, retryTick) {
        if (detail == null) {
            loading = true
            loadError = null
            val loaded = withContext(Dispatchers.IO) {
                runCatching { OnlineRuntime.init(appCtx) }
                runCatching { Bridges.start(appCtx) }
                runCatching { ExtensionManager.ensureLoaded(appCtx) }
                OnlineSession.cachedDetail(item) ?: run {
                    if (dev.asfakul.yumeiro.online.CatalogResolver.isCatalogOnly(item.api)) {
                        dev.asfakul.yumeiro.online.CatalogResolver.resolve(appCtx, item)
                    } else {
                        val provider = ExtensionManager.provider(item.api)
                        provider?.let { p -> runCatching { OnlineRepository.load(p, item.url) }.getOrNull() }
                            ?: dev.asfakul.yumeiro.online.CatalogResolver.resolve(appCtx, item)
                    }
                }
            }
            if (loaded != null) {
                OnlineSession.cacheDetail(item, loaded)
                detail = loaded
                if (pendingAutoPlay) {
                    pendingAutoPlay = false
                    val ver = OnlineSession.defaultVersion(loaded.versions)
                    val eps = OnlineSession.episodesOf(loaded, ver)
                    val epIdx = if (eps.isNotEmpty()) 0 else -1
                    OnlineSession.play(appCtx, loaded, ver, epIdx)
                }
            } else {
                pendingAutoPlay = false
                loadError = "Couldn't load details from ${item.api}. Tap to retry."
            }
            loading = false
        }
    }

    val episodes = remember(detail) {
        detail?.let { d -> OnlineSession.episodesOf(d, OnlineSession.defaultVersion(d.versions)) } ?: emptyList()
    }

    var cinemaRatings by remember(item.key) { mutableStateOf(dev.asfakul.yumeiro.online.CinemaRatings.Scores()) }
    var trailerUrl by remember(item.key) { mutableStateOf<String?>(null) }
    val syncSnap by dev.asfakul.yumeiro.online.LocalTraktSync.state.collectAsStateWithLifecycle()
    val detailScope = rememberCoroutineScope()
    LaunchedEffect(item.key) {
        dev.asfakul.yumeiro.online.LocalTraktSync.init(context.applicationContext)
        val isTvGuess = item.type.equals("TvSeries", true) || item.type.equals("Anime", true)
        trailerUrl = dev.asfakul.yumeiro.online.TmdbTracker.fetchTrailerUrl(context.applicationContext, item.name, isTvGuess)
    }
    LaunchedEffect(item.key, detail?.name, detail?.year, detail?.imdbId) {
        val titleToLookup = detail?.name?.takeIf { it.isNotBlank() } ?: item.name
        val isSeries = detail?.kind == dev.asfakul.yumeiro.online.OnlineKind.SERIES ||
            item.type?.contains("series", ignoreCase = true) == true
        cinemaRatings = dev.asfakul.yumeiro.online.CinemaRatings.fetch(
            title = titleToLookup,
            year = detail?.year,
            imdbId = detail?.imdbId,
            isSeries = isSeries,
            context = appCtx,
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tintBg),
    ) {
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 44.dp + navBottom),
        ) {
            item(key = "detail_hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize().background(rememberArtBrush(item.name)))
                    val heroImg = detail?.backgroundUrl?.takeIf { it.isNotBlank() }
                        ?: detail?.posterUrl?.takeIf { it.isNotBlank() }
                        ?: item.posterUrl
                    if (!heroImg.isNullOrBlank()) {
                        AsyncImage(
                            model = heroImg,
                            contentDescription = item.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color(0x5A0A0B0E),
                                    0.36f to Color(0x200A0B0E),
                                    0.80f to tintBg.copy(alpha = 0.93f),
                                    1.0f to tintBg,
                                )
                            ),
                    )
                }
            }

            item(key = "detail_content") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    var detailArt by remember(item.key) { mutableStateOf(dev.asfakul.yumeiro.online.ArtworkEnricher.Art()) }
                    var detailLogoFailed by remember(item.key) { mutableStateOf(false) }
                    LaunchedEffect(item.key, detail?.name, detail?.imdbId) {
                        detailArt = dev.asfakul.yumeiro.online.ArtworkEnricher.enrich(
                            title = detail?.name?.takeIf { it.isNotBlank() } ?: item.name,
                            url = detail?.url ?: item.url,
                            existingPoster = detail?.posterUrl ?: item.posterUrl,
                            imdbIdHint = detail?.imdbId,
                            isSeries = detail?.kind == dev.asfakul.yumeiro.online.OnlineKind.SERIES,
                        )
                    }
                    val detLogo = detailArt.clearLogoUrl?.takeIf { it.isNotBlank() && !detailLogoFailed }
                    if (detLogo != null) {
                        AsyncImage(
                            model = detLogo,
                            contentDescription = detail?.name ?: item.name,
                            contentScale = ContentScale.Fit,
                            onError = { detailLogoFailed = true },
                            modifier = Modifier.height(62.dp).fillMaxWidth(0.78f),
                        )
                    } else {
                        Text(
                            text = detail?.name?.ifBlank { item.name } ?: item.name,
                            color = Color(0xFFF9F1F2),
                            fontSize = 29.sp,
                            lineHeight = 33.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Spacer(Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        cinemaRatings.letterboxd?.let { lb ->
                            Text(
                                text = "LB ${"%.1f".format(lb)}",
                                color = Color(0xFF00E054),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        cinemaRatings.rottenTomatoes?.let { rt ->
                            Text(
                                text = "🍅 ${rt}%",
                                color = if (rt >= 60) Color(0xFFFF6B4A) else Color(0xFF8CD17D),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.Transparent,
                            modifier = Modifier.border(
                                width = 1.dp,
                                color = Color.White.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(6.dp),
                            ),
                        ) {
                            Text(
                                text = detail?.api?.takeIf { it.isNotBlank() } ?: item.api,
                                color = Color(0xFFE7D7D9),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                        val meta = listOfNotNull(
                            detail?.year?.toString(),
                            detail?.durationMin?.takeIf { it > 0 }?.let { "${it}m" },
                            if (episodes.isNotEmpty()) "${episodes.size} eps" else null,
                        ).joinToString(" · ")
                        if (meta.isNotBlank()) {
                            Text(
                                text = meta,
                                color = Color(0xFFD6C7C9),
                                fontSize = 12.5.sp,
                            )
                        }
                    }

                    val synopsis = detail?.plot?.takeIf { it.isNotBlank() }
                    if (synopsis != null) {
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedSynopsis = !expandedSynopsis },
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = synopsis,
                                color = Color(0xFFE4D8DA),
                                fontSize = 13.5.sp,
                                lineHeight = 19.sp,
                                maxLines = if (expandedSynopsis) 12 else 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = if (expandedSynopsis) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                                contentDescription = "Toggle synopsis",
                                tint = tintPill,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Full-width Google TV poster-tinted "Watch now" pill (always responsive!)
                    val busy = loading || isResolving
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                when {
                                    isResolving -> {
                                        AppMessages.info(context, "Finding best mirror from ${item.api}…")
                                    }
                                    loading -> {
                                        pendingAutoPlay = true
                                        AppMessages.info(context, "Will start playback as soon as ready…")
                                    }
                                    detail == null -> {
                                        pendingAutoPlay = true
                                        retryTick++
                                    }
                                    else -> {
                                        val d = detail!!
                                        val ver = OnlineSession.defaultVersion(d.versions)
                                        val epIdx = if (episodes.isNotEmpty()) 0 else -1
                                        OnlineSession.play(appCtx, d, ver, epIdx)
                                    }
                                }
                            },
                        shape = RoundedCornerShape(999.dp),
                        color = tintPill,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(tintPillInk.copy(alpha = 0.86f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (busy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = tintPill,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = when {
                                        isResolving -> "Finding streams…"
                                        loading && pendingAutoPlay -> "Starting playback…"
                                        loading -> "Preparing…"
                                        loadError != null -> "Retry"
                                        else -> "Watch now"
                                    },
                                    color = tintPillInk,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    text = when {
                                        isResolving -> {
                                            val count = session?.links?.size ?: 0
                                            if (count > 0) "$count mirrors found · opening player"
                                            else "Extracting links from ${item.api}"
                                        }
                                        loadError != null -> loadError!!
                                        loading -> "Loading details from ${item.api}"
                                        episodes.isNotEmpty() -> "${item.api} · ${episodes.size} episodes ready"
                                        else -> "${item.api} · Ready to stream"
                                    },
                                    color = tintPillInk.copy(alpha = 0.78f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    // Trailer + Mark Watched (Local + GitHub Sync) quick pills
                    val isTvItem = episodes.isNotEmpty() || item.type.equals("TvSeries", true) || item.type.equals("Anime", true)
                    val titleWatched = remember(syncSnap.entries, item.name, isTvItem) {
                        dev.asfakul.yumeiro.online.LocalTraktSync.isWatched(item.name, isTv = isTvItem)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            onClick = {
                                val next = !titleWatched
                                dev.asfakul.yumeiro.online.LocalTraktSync.markWatched(
                                    context.applicationContext,
                                    title = item.name,
                                    isTv = isTvItem,
                                    posterUrl = detail?.posterUrl ?: item.posterUrl,
                                    watched = next,
                                )
                                AppMessages.info(context, if (next) "Marked as watched" else "Removed watched mark")
                                if (dev.asfakul.yumeiro.online.LocalTraktSync.state.value.config.let { it.configured && it.autoSync }) {
                                    detailScope.launch { dev.asfakul.yumeiro.online.LocalTraktSync.syncWithGitHub(context.applicationContext) }
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = if (titleWatched) tintPill.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.10f),
                            modifier = Modifier.weight(1f).height(42.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = if (titleWatched) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = if (titleWatched) tintPill else Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (titleWatched) "Watched" else "Mark watched",
                                    color = Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        if (!trailerUrl.isNullOrBlank()) {
                            Surface(
                                onClick = {
                                    runCatching {
                                        val i = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(trailerUrl))
                                        context.startActivity(i)
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.10f),
                                modifier = Modifier.weight(1f).height(42.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Trailer", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    if (sessionError != null) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0x33EF4444),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = sessionError,
                                color = Color(0xFFFCA5A5),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // 4-icon Google TV action bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        DetailActionIcon(
                            icon = if (isWatchlisted) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            label = if (isWatchlisted) "Watchlisted" else "Watchlist",
                            active = isWatchlisted,
                            activeTint = tintPill,
                            onClick = { OnlineBookmarks.toggle(appCtx, item) },
                        )
                        DetailActionIcon(
                            icon = Icons.Outlined.CheckCircle,
                            label = if (watchedIt) "Watched" else "Watched it?",
                            active = watchedIt,
                            activeTint = tintPill,
                            onClick = { dev.asfakul.yumeiro.online.TasteProfileStore.toggleWatched(appCtx, item.key, item.name) },
                        )
                        DetailActionIcon(
                            icon = Icons.Outlined.ThumbUp,
                            label = "Like",
                            active = liked,
                            activeTint = tintPill,
                            onClick = { dev.asfakul.yumeiro.online.TasteProfileStore.toggleLike(appCtx, item.key, item.name) },
                        )
                        DetailActionIcon(
                            icon = Icons.Outlined.ThumbDown,
                            label = "Dislike",
                            active = disliked,
                            activeTint = tintPill,
                            onClick = { dev.asfakul.yumeiro.online.TasteProfileStore.toggleDislike(appCtx, item.key) },
                        )
                    }
                }
            }

            if (episodes.isNotEmpty()) {
                item(key = "ep_header") {
                    Text(
                        text = "Episodes (${episodes.size})",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 8.dp),
                    )
                }
                itemsIndexed(episodes, key = { idx, ep -> "${idx}_${ep.data}" }) { idx, ep ->
                    val epBusy = isResolving && resolvingEpIdx == idx
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                detail?.let { d ->
                                    OnlineSession.play(appCtx, d, OnlineSession.defaultVersion(d.versions), idx)
                                }
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = if (epBusy) tintPill.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.08f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            val epCode = dev.asfakul.yumeiro.online.LocalTraktSync.episodeCode(ep.season, ep.episode ?: (idx + 1))
                            val epWatched = remember(syncSnap.entries, item.name, epCode) {
                                dev.asfakul.yumeiro.online.LocalTraktSync.isWatched(item.name, isTv = true, epCode = epCode)
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (epWatched) tintPill else tintPill.copy(alpha = 0.22f))
                                    .clickable {
                                        dev.asfakul.yumeiro.online.LocalTraktSync.markWatched(
                                            context.applicationContext,
                                            title = item.name,
                                            isTv = true,
                                            posterUrl = detail?.posterUrl ?: item.posterUrl,
                                            epCode = epCode,
                                            watched = !epWatched,
                                        )
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (epWatched) {
                                    Icon(Icons.Filled.Check, contentDescription = "Watched", tint = tintPillInk, modifier = Modifier.size(16.dp))
                                } else {
                                    Text(
                                        text = "${ep.episode ?: (idx + 1)}",
                                        color = tintPill,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ep.name.orEmpty().ifBlank { "Episode ${ep.episode ?: (idx + 1)}" },
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (epBusy) "Finding streams…" else (ep.season?.let { "Season $it" } ?: item.api),
                                    color = if (epBusy) tintPill else Color.White.copy(alpha = 0.65f),
                                    fontSize = 11.5.sp,
                                )
                            }
                            if (epBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = tintPill,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = "Play episode",
                                    tint = tintPill,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating circular Google TV top buttons
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DetailCircleButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                bg = tintPill.copy(alpha = 0.92f),
                fg = tintPillInk,
                contentDescription = "Back",
                onClick = onBack,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailCircleButton(
                    icon = Icons.Outlined.Share,
                    bg = tintPill.copy(alpha = 0.92f),
                    fg = tintPillInk,
                    contentDescription = "Share",
                    onClick = {
                        runCatching {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "${item.name} — ${item.url}")
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(Intent.createChooser(share, "Share title"))
                        }
                    },
                )
                DetailCircleButton(
                    icon = Icons.Outlined.MoreVert,
                    bg = tintPill.copy(alpha = 0.92f),
                    fg = tintPillInk,
                    contentDescription = "More",
                    onClick = { AppMessages.info(context, "Source: ${item.api}") },
                )
            }
        }
    }
}

@Composable
private fun DetailCircleButton(
    icon: ImageVector,
    bg: Color,
    fg: Color,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = bg,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, tint = fg, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun DetailActionIcon(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeTint: Color,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) activeTint else Color(0xFFE0D2D4),
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            color = if (active) activeTint else Color(0xFFD5C5C7),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}
