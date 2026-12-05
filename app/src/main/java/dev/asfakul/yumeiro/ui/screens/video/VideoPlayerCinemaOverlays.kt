/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
@file:OptIn(androidx.media3.common.util.UnstableApi::class)
package dev.asfakul.yumeiro.ui.screens.video

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import androidx.compose.foundation.Image
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.style.TextAlign
import androidx.media3.common.Tracks
import androidx.media3.common.text.CueGroup
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import dev.asfakul.yumeiro.online.DiscoveryEngine
import dev.asfakul.yumeiro.online.OnlineSession
import dev.asfakul.yumeiro.online.TasteProfileStore
import dev.asfakul.yumeiro.player.CinemaPrefs
import dev.asfakul.yumeiro.player.NightModeDrcController
import dev.asfakul.yumeiro.stream.AotStreamEngine
import dev.asfakul.yumeiro.stream.SeamlessMirrorSwitcher
import dev.asfakul.yumeiro.stream.SubtitleTiming
import dev.asfakul.yumeiro.stream.YumeiroNectarBridge
import dev.asfakul.yumeiro.ui.theme.rememberArtBrush
import kotlin.math.abs

/**
 * YouTube-style Ambient Mode bloom rendered ONLY in vertical/docked player mode.
 * Never shown in fullscreen so OLED black bars remain pure black.
 */
@Composable
fun VerticalAmbientGlow(
    enabled: Boolean,
    docked: Boolean,
    posterUrl: String?,
    seedKey: String,
    pageBg: Color,
    modifier: Modifier = Modifier,
) {
    if (!enabled || !docked) return
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp),
    ) {
        if (!posterUrl.isNullOrBlank()) {
            AsyncImage(
                model = posterUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .blur(42.dp)
                    .alpha(0.42f),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .background(rememberArtBrush(seedKey))
                    .blur(36.dp)
                    .alpha(0.32f),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.55f to pageBg.copy(alpha = 0.72f),
                        1.0f to pageBg,
                    )
                ),
        )
    }
}

/**
 * Keyframe / scene scrub preview bubble displayed while dragging the seek bar or gesture-scrubbing.
 */
@Composable
fun ScrubPreviewBubble(
    visible: Boolean,
    targetPositionMs: Long,
    deltaMs: Long,
    posterUrl: String?,
    videoUri: String = "",
    modifier: Modifier = Modifier,
) {
    var frameBmp by remember(videoUri) { mutableStateOf<Bitmap?>(null) }
    val bucketSec = (targetPositionMs / 2000L) * 2L
    LaunchedEffect(visible, videoUri, bucketSec) {
        if (!visible || videoUri.isBlank() || videoUri.contains(".m3u8", true) || videoUri.contains(".mpd", true)) return@LaunchedEffect
        delay(180L)
        val bmp = withContext(Dispatchers.IO) {
            val r = MediaMetadataRetriever()
            runCatching {
                if (videoUri.startsWith("http://") || videoUri.startsWith("https://")) {
                    r.setDataSource(videoUri, emptyMap())
                } else {
                    r.setDataSource(videoUri.removePrefix("file://"))
                }
                val raw = r.getFrameAtTime(targetPositionMs.coerceAtLeast(0L) * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                raw?.let { Bitmap.createScaledBitmap(it, 248, 140, true) }
            }.getOrNull().also { runCatching { r.release() } }
        }
        if (bmp != null) frameBmp = bmp
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xE614161D),
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(124.dp)
                        .height(70.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF1F2330)),
                    contentAlignment = Alignment.Center,
                ) {
                    val liveFrame = frameBmp
                    if (liveFrame != null) {
                        Image(
                            bitmap = liveFrame.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize(),
                        )
                    } else if (!posterUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = posterUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize().alpha(0.82f),
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f),
                    ) {
                        Text(
                            text = formatScrubTime(targetPositionMs),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                if (abs(deltaMs) >= 1000L) {
                    Spacer(Modifier.height(3.dp))
                    val sign = if (deltaMs >= 0L) "+" else "-"
                    Text(
                        text = "$sign${abs(deltaMs) / 1000L}s",
                        color = Color(0xD8E0E0E0),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

/**
 * Chapter-style Skip Intro pill (20s..95s on episodes) & subtle Next Episode countdown card.
 */
@Composable
fun SkipIntroAndNextPill(
    isSeriesEpisode: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    hasNext: Boolean,
    isScreenLocked: Boolean,
    onSkipIntro: () -> Unit,
    onNextEpisode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (isScreenLocked) return
    val showSkipIntro = isSeriesEpisode && currentPositionMs in 20_000L..95_000L && durationMs > 300_000L
    val remainingMs = (durationMs - currentPositionMs).coerceAtLeast(0L)
    val showNext = hasNext && durationMs > 120_000L && remainingMs in 1_000L..25_000L

    Box(modifier = modifier) {
        AnimatedVisibility(visible = showSkipIntro, enter = fadeIn(), exit = fadeOut()) {
            Surface(
                shape = CircleShape,
                color = Color(0xD9161922),
                modifier = Modifier.clickable(onClick = onSkipIntro),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Outlined.FastForward, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text("Skip Intro", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        AnimatedVisibility(visible = !showSkipIntro && showNext, enter = fadeIn(), exit = fadeOut()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xE0161922),
                modifier = Modifier.clickable(onClick = onNextEpisode),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                ) {
                    Icon(Icons.Default.SkipNext, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Next episode in ${(remainingMs / 1000L).coerceAtLeast(1L)}s",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

/**
 * Returns true if the active ExoPlayer video format uses HDR10 / HLG / Dolby Vision transfer.
 */
fun isHdrFormat(format: Format?): Boolean {
    val tr = format?.colorInfo?.colorTransfer ?: return false
    return tr == C.COLOR_TRANSFER_ST2084 || tr == C.COLOR_TRANSFER_HLG
}

/**
 * Side-effect orchestrator for Yumeiro v3.5 cinema & smart playback features.
 * Kept out of VideoPlayerModalContent to respect the 224 dex register budget.
 */
@Composable
fun CinemaSessionEffects(
    context: Context,
    exoPlayer: ExoPlayer,
    videoId: String,
    videoTitle: String,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isEnded: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    currentSpeed: Float,
    onApplySpeed: (Float) -> Unit,
    onToast: (String) -> Unit,
) {
    val appCtx = remember(context) { context.applicationContext }
    val cinema by CinemaPrefs.state.collectAsState()
    val nectar by YumeiroNectarBridge.state.collectAsState()
    val drc = remember { NightModeDrcController() }
    var lastSyncHandledAt by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        CinemaPrefs.init(appCtx)
        TasteProfileStore.init(appCtx)
        DiscoveryEngine.init(appCtx)
    }

    // 1. Smart Night Mode (Audio DRC via DynamicsProcessing)
    LaunchedEffect(cinema.nightModeDrc, videoId, isPlaying) {
        val sid = exoPlayer.audioSessionId
        if (sid != C.AUDIO_SESSION_ID_UNSET && sid != 0) {
            drc.apply(sid, cinema.nightModeDrc)
        }
    }
    DisposableEffect(Unit) {
        onDispose { drc.release() }
    }

    // 2. Live Subtitle Timing Nudge sync
    LaunchedEffect(cinema.subtitleDelayMs) {
        SubtitleTiming.offsetUs = cinema.subtitleDelayMs * 1000L
    }

    // 3. AOT Contention Tuning: report real buffered-ahead ms alongside position
    LaunchedEffect(currentPositionMs, durationMs) {
        val bufferedAhead = (exoPlayer.bufferedPosition - currentPositionMs).coerceAtLeast(0L)
        AotStreamEngine.updatePlaybackProgress(currentPositionMs, durationMs, bufferedAhead)
    }

    // 4. Seamless Mid-Playback Mirror Switching on 2+ micro-stalls in 30s
    LaunchedEffect(videoId) { SeamlessMirrorSwitcher.reset() }
    LaunchedEffect(videoId, isBuffering, isEnded) {
        if (isBuffering && !isEnded && OnlineSession.state.value != null) {
            if (SeamlessMirrorSwitcher.recordStallAndShouldProbe()) {
                val switched = SeamlessMirrorSwitcher.probeAndSwitchIfBetter(
                    context = appCtx,
                    positionMs = exoPlayer.currentPosition.coerceAtLeast(0L),
                )
                if (switched != null) {
                    onToast("Switched to faster mirror: $switched")
                }
            }
        }
    }

    // 5. Series Track Memory: restore preferred speed, audio language & subtitle language per show
    val seriesKey = remember(videoTitle) {
        OnlineSession.state.value?.detail?.url ?: videoTitle.substringBefore(" - S").substringBefore(" S0").trim()
    }
    LaunchedEffect(videoId) {
        val pref = TasteProfileStore.seriesPref(appCtx, seriesKey)
        val savedSpeed = pref?.speed
        if (savedSpeed != null && abs(savedSpeed - currentSpeed) > 0.05f && savedSpeed in 0.5f..2.5f) {
            onApplySpeed(savedSpeed)
        }
        if (pref != null && (!pref.audioLang.isNullOrBlank() || !pref.subtitleLang.isNullOrBlank())) {
            val b = exoPlayer.trackSelectionParameters.buildUpon()
            pref.audioLang?.takeIf { it.isNotBlank() }?.let { b.setPreferredAudioLanguage(it) }
            pref.subtitleLang?.takeIf { it.isNotBlank() }?.let { b.setPreferredTextLanguage(it) }
            exoPlayer.trackSelectionParameters = b.build()
        }
    }
    DisposableEffect(exoPlayer, seriesKey) {
        val listener = object : Player.Listener {
            override fun onTracksChanged(tracks: Tracks) {
                if (seriesKey.isBlank()) return
                var audioLang: String? = null
                var subLang: String? = null
                for (g in tracks.groups) {
                    if (!g.isSelected) continue
                    for (i in 0 until g.length) {
                        if (!g.isTrackSelected(i)) continue
                        val lang = g.getTrackFormat(i).language?.takeIf { it.isNotBlank() && it != "und" }
                        if (g.type == C.TRACK_TYPE_AUDIO && lang != null) audioLang = lang
                        if (g.type == C.TRACK_TYPE_TEXT && lang != null) subLang = lang
                    }
                }
                if (audioLang != null || subLang != null) {
                    TasteProfileStore.saveSeriesPref(appCtx, seriesKey, audioLang = audioLang, subtitleLang = subLang)
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }
    LaunchedEffect(currentSpeed) {
        if (seriesKey.isNotBlank()) {
            TasteProfileStore.saveSeriesPref(appCtx, seriesKey, speed = currentSpeed)
        }
    }

    // 6. Trakt Two-Way Scrobbling (start / pause / stop)
    LaunchedEffect(videoId, isPlaying, isEnded) {
        val pct = if (durationMs > 0L) (currentPositionMs.toFloat() / durationMs.toFloat() * 100f) else 0f
        val action = when {
            isEnded -> "stop"
            isPlaying -> "start"
            else -> "pause"
        }
        val title = OnlineSession.state.value?.title ?: videoTitle
        DiscoveryEngine.scrobbleTrakt(context = appCtx, action = action, title = title, progressPercent = pct)
    }

    // 7. LAN Watch-Together Sync (broadcast local play/pause + apply remote peer events)
    LaunchedEffect(isPlaying, nectar.watchTogetherPeer?.deviceId) {
        if (nectar.watchTogetherPeer != null) {
            YumeiroNectarBridge.broadcastWatchTogetherState(
                action = if (isPlaying) "play" else "pause",
                positionMs = exoPlayer.currentPosition.coerceAtLeast(0L),
                isPlaying = isPlaying,
            )
        }
    }
    LaunchedEffect(nectar.lastSyncEvent?.receivedAtMs) {
        val ev = nectar.lastSyncEvent ?: return@LaunchedEffect
        if (ev.receivedAtMs <= lastSyncHandledAt) return@LaunchedEffect
        lastSyncHandledAt = ev.receivedAtMs
        if (abs(exoPlayer.currentPosition - ev.positionMs) > 1500L) {
            exoPlayer.seekTo(ev.positionMs.coerceAtLeast(0L))
        }
        if (ev.isPlaying && !exoPlayer.isPlaying) exoPlayer.play()
        if (!ev.isPlaying && exoPlayer.isPlaying) exoPlayer.pause()
    }
}

/**
 * Live HDR-aware subtitle overlay rendered directly over PlayerSurface.
 * Automatically clamps white captions to soft off-white (#D8E0E0E0) during HDR10/HLG/DV playback.
 */
@Composable
fun HdrAwareSubtitleOverlay(
    exoPlayer: ExoPlayer,
    isHdr: Boolean,
    hdrSdrClamp: Boolean,
    subtitlesDisabled: Boolean,
    modifier: Modifier = Modifier,
) {
    var cueText by remember(exoPlayer) { mutableStateOf("") }
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onCues(cueGroup: CueGroup) {
                cueText = cueGroup.cues.mapNotNull { it.text?.toString()?.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }
    if (subtitlesDisabled || cueText.isBlank()) return
    val textColor = if (isHdr && hdrSdrClamp) Color(0xD8E0E0E0) else Color.White
    Box(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color.Black.copy(alpha = 0.62f),
        ) {
            Text(
                text = cueText,
                color = textColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            )
        }
    }
}

private fun formatScrubTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0L) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}


/**
 * Compact in-app progress bar shown when the video is closed while AOT continues
 * downloading in the background, with direct Pause/Resume and Cancel buttons.
 */
@Composable
fun AotBackgroundProgressBanner(modifier: Modifier = Modifier) {
    val s by AotStreamEngine.state.collectAsState()
    if (!s.active || !s.backgroundMode) return
    val totalMb = if (s.totalBytes > 0L) (s.totalBytes / (1024L * 1024L)).toInt() else 0
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF1F2430),
        shadowElevation = 8.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = (if (s.paused) "AOT Paused · " else "AOT Downloading · ") + s.title.ifBlank { "Video" },
                        color = Color(0xFFF3F5FA),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                    Text(
                        text = if (totalMb > 0) "${s.cachedMb} / $totalMb MB (${s.percent}%)" else "${s.cachedMb} MB cached",
                        color = Color(0xFFC6CCD8),
                        fontSize = 11.sp,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF333B4F),
                        modifier = Modifier.clickable { AotStreamEngine.togglePause() },
                    ) {
                        Text(
                            text = if (s.paused) "Resume" else "Pause",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF4A252B),
                        modifier = Modifier.clickable { AotStreamEngine.stop() },
                    ) {
                        Text(
                            text = "Cancel",
                            color = Color(0xFFFFB4B4),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
            if (s.totalBytes > 0L) {
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { (s.percent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(999.dp)),
                    color = Color(0xFF7CB4FF),
                    trackColor = Color(0xFF333948),
                )
            } else {
                androidx.compose.material3.LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(999.dp)),
                    color = Color(0xFF7CB4FF),
                    trackColor = Color(0xFF333948),
                )
            }
        }
    }
}
