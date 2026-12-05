/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 * Do not remove or alter this notice.
 */
@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package dev.asfakul.yumeiro.ui.screens.video
import kotlinx.coroutines.CoroutineScope
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material3.IconButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.flow.first
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.navigationBarsPadding
import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.util.Rational
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.util.Consumer
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.IntentFilter
import android.provider.OpenableColumns
import androidx.compose.runtime.collectAsState
import androidx.compose.material.icons.filled.Movie
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import dev.asfakul.yumeiro.data.model.VideoItem
import dev.asfakul.yumeiro.player.PipController
import dev.asfakul.yumeiro.player.PlayerSettings
import dev.asfakul.yumeiro.service.VideoPlaybackService
import dev.asfakul.yumeiro.service.VideoSessionBridge
import dev.asfakul.yumeiro.network.DnsSource
import dev.asfakul.yumeiro.network.NetworkSettings
import dev.asfakul.yumeiro.network.SmartDns
import dev.asfakul.yumeiro.player.ErrorFacts
import dev.asfakul.yumeiro.player.PlaybackHealthMonitor
import dev.asfakul.yumeiro.player.PlaybackRecovery
import dev.asfakul.yumeiro.player.RecoveryAction
import dev.asfakul.yumeiro.stream.Resolution
import dev.asfakul.yumeiro.stream.StreamFormat
import dev.asfakul.yumeiro.stream.StreamMediaFactory
import dev.asfakul.yumeiro.stream.StreamRepository
import dev.asfakul.yumeiro.stream.StreamRequest
import dev.asfakul.yumeiro.stream.StreamResolver
import dev.asfakul.yumeiro.subtitles.mimeFor
import dev.asfakul.yumeiro.ui.theme.SpotifyGreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
/**
 * The video player always renders on black, so its overlays use the dark Midnight palette (keeping
 * the user's accent) regardless of the app theme — light-theme text would be unreadable on video.
 */
@Composable
fun VideoPlayerModal(
    video: VideoItem,
    onClose: () -> Unit,
    onProgressUpdate: (String, Long, Long) -> Unit,
    modifier: Modifier = Modifier,
    nextVideo: VideoItem? = null,
    hasPreviousVideo: Boolean = false,
    onNextVideo: () -> Unit = {},
    onPreviousVideo: () -> Unit = {},
    /** Extra UI drawn over the video (online Episodes / Sources controls). */
    overlay: (@Composable BoxScope.(controlsVisible: Boolean, player: PlayerHandle) -> Unit)? = null,
    /** Called before an error card is shown; return true when another source takes over. */
    onFatalError: ((positionMs: Long) -> Boolean)? = null,
    /**
     * Watch-page content (HiAnime / YouTube style). When set, the portrait player is docked as a
     * 16:9 box at the top and this content (details, episodes, related) fills the rest. Fullscreen,
     * landscape and PiP still use the whole screen. Device videos pass null → classic full player.
     */
    watchPage: (@Composable ColumnScope.(player: PlayerHandle) -> Unit)? = null,
    /** In-app floating player (YouTube style): the video shrinks to a draggable window. */
    minimized: Boolean = false,
    onMinimize: (() -> Unit)? = null,
    onExpand: () -> Unit = {},
    /** Space kept free under the floating player (bottom dock + mini player). */
    minimizedBottomInset: androidx.compose.ui.unit.Dp = 96.dp,
    /** Streams: called instead of showing the final error card; true when another channel takes over. */
    onGiveUp: (() -> Boolean)? = null,
) {
    // Controls over the video are dark but keep the accent of the user's theme; the watch page
    // below the docked player switches back to the full app theme (see AppThemeLayer).
    dev.asfakul.yumeiro.ui.theme.ForceDarkTheme {
        // In system picture-in-picture the activity window *is* the video, so a floating
        // (minimized) player must fill it instead of staying a small box in the corner.
        val inSystemPip by PipController.inPip.collectAsStateWithLifecycle()
        val floating = minimized && !inSystemPip
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
            val density = androidx.compose.ui.platform.LocalDensity.current
            val miniWidth = (maxWidth * 0.56f).coerceIn(180.dp, 300.dp)
            val miniHeight = miniWidth * 9f / 16f
            var drag by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
            val maxDx = with(density) { (maxWidth - miniWidth - 24.dp).toPx() }.coerceAtLeast(0f)
            val maxDy = with(density) { (maxHeight - miniHeight - minimizedBottomInset - 64.dp).toPx() }.coerceAtLeast(0f)
            // ST-21: no floating window → nothing for the message host to avoid.
            androidx.compose.runtime.DisposableEffect(floating) {
                if (!floating) dev.asfakul.yumeiro.ui.components.FloatingPlayerArea.report(null)
                onDispose { dev.asfakul.yumeiro.ui.components.FloatingPlayerArea.report(null) }
            }
            val slot = if (floating) {
                Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 12.dp, bottom = minimizedBottomInset)
                    .offset { androidx.compose.ui.unit.IntOffset(drag.x.toInt(), drag.y.toInt()) }
                    .size(miniWidth, miniHeight)
                    .shadow(18.dp, RoundedCornerShape(14.dp))
                    .clip(RoundedCornerShape(14.dp))
                    .pointerInput(maxDx, maxDy) {
                        detectDragGestures(
                            onDragEnd = {
                                drag = drag.copy(x = if (drag.x < -maxDx / 2f) -maxDx else 0f)
                            },
                            onDrag = { change, d ->
                                change.consume()
                                drag = androidx.compose.ui.geometry.Offset(
                                    (drag.x + d.x).coerceIn(-maxDx, 0f),
                                    (drag.y + d.y).coerceIn(-maxDy, 0f),
                                )
                            },
                        )
                    }
                    .onGloballyPositioned { c ->
                        // ST-21: tell the message host where the window is (dp from the window bottom).
                        val h = c.findRootCoordinates().size.height.toFloat()
                        val r = c.boundsInRoot()
                        dev.asfakul.yumeiro.ui.components.FloatingPlayerArea.report(
                            dev.asfakul.yumeiro.ui.components.FloatingPlayerArea.Edges(
                                bottomDp = ((h - r.bottom) / density.density).toInt(),
                                topDp = ((h - r.top) / density.density).toInt(),
                            ),
                        )
                    }
                    .testTag("video_floating_player")
            } else modifier
            VideoPlayerModalContent(video, onClose, onProgressUpdate, slot, nextVideo, hasPreviousVideo, onNextVideo, onPreviousVideo, overlay, onFatalError, watchPage, floating, onMinimize, onExpand, onGiveUp = onGiveUp)
        }
    }
}

@Composable
private fun VideoPlayerModalContent(
    videoIn: VideoItem,
    onClose: () -> Unit,
    onProgressUpdate: (String, Long, Long) -> Unit,
    modifier: Modifier = Modifier,
    nextVideo: VideoItem? = null,
    hasPreviousVideo: Boolean = false,
    onNextVideo: () -> Unit = {},
    onPreviousVideo: () -> Unit = {},
    /** Extra UI drawn over the video (online Episodes / Sources controls). */
    overlay: (@Composable BoxScope.(controlsVisible: Boolean, player: PlayerHandle) -> Unit)? = null,
    /** Called before an error card is shown; return true when another source takes over. */
    onFatalError: ((positionMs: Long) -> Boolean)? = null,
    watchPage: (@Composable ColumnScope.(player: PlayerHandle) -> Unit)? = null,
    minimized: Boolean = false,
    onMinimize: (() -> Unit)? = null,
    onExpand: () -> Unit = {},
    onGiveUp: (() -> Boolean)? = null,
) {
    val context = LocalContext.current
    remember { dev.asfakul.yumeiro.player.VideoPrefs.init(context); true }
    // Round 13: Settings → Quality and audio → Resume playback (off = always start at 0:00).
    val video = remember(videoIn) { if (dev.asfakul.yumeiro.player.VideoPrefs.resume.value) videoIn else videoIn.copy(playbackPositionMs = 0L) }
    // FINAL-1: ExoPlayer must be used on the main thread. Recovery coroutines touch the player after a
    // suspension (link refresh); pinning Main.immediate keeps that true whatever dispatcher the
    // composition runs on (a test's Unconfined dispatcher resumed them on the IO thread: run 44593053433).
    val coroutineScope = rememberCoroutineScope { kotlinx.coroutines.Dispatchers.Main.immediate }
    remember { dev.asfakul.yumeiro.ui.screens.watch.WatchPrefs.init(context); true }
    val autoNextOn by dev.asfakul.yumeiro.ui.screens.watch.WatchPrefs.autoNext.collectAsStateWithLifecycle()
    // Watch pages (Hues / YouTube / Stream) honour the Auto Play switch; device videos always start.
    val autoPlayStart = remember(video.id) { watchPage == null || dev.asfakul.yumeiro.ui.screens.watch.WatchPrefs.autoPlay.value }
    var startedOnce by remember(video.id) { mutableStateOf(false) }
    val activity = context as? Activity
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }
    // F-06: boost above 100 % (LoudnessEnhancer) when allowed in Settings and the device supports it; phones only.
    val boostSetting by dev.asfakul.yumeiro.player.PlayerSettings.volumeBoost.collectAsStateWithLifecycle()
    val boostSupported by dev.asfakul.yumeiro.player.VolumeBoost.supported.collectAsStateWithLifecycle()
    val boostAllowed = boostSetting && boostSupported && !dev.asfakul.yumeiro.Edition.isTv
    val volumeAccumulator = remember(maxVolume, boostAllowed) { VolumeAccumulator(maxVolume, boostAllowed) }
    var boostLevel by remember(video.id) { mutableFloatStateOf(0f) }

    // Playback state
    var isPlaying by remember { mutableStateOf(true) }
    var currentPositionMs by remember(video.id) { mutableLongStateOf(video.playbackPositionMs) }
    var durationMs by remember(video.id) { mutableLongStateOf(if (video.durationMs > 0) video.durationMs else 1L) }
    var isBuffering by remember(video.id) { mutableStateOf(false) }
    var isLiveStream by remember(video.id) { mutableStateOf(false) }
    var isControlsVisible by remember { mutableStateOf(true) }
    // Window y of the seek bar row's top; captions are lifted above it while the controls show.
    var seekBarTopPx by remember { mutableStateOf<Int?>(null) }
    var isUserSeeking by remember { mutableStateOf(false) }
    var sliderProgress by remember(video.id) { mutableFloatStateOf(0f) }
    // Target of the last slider seek, held on screen until the player reports it (no snap back).
    var pendingSeekMs by remember(video.id) { mutableStateOf<Long?>(null) }
    var pendingSeekAt by remember(video.id) { mutableLongStateOf(0L) }
    var playerError by remember(video.id) { mutableStateOf<String?>(null) }

    // Audio & Video Formats
    var activeVideoFormat by remember(video.id) { mutableStateOf<Format?>(null) }
    var activeAudioFormat by remember(video.id) { mutableStateOf<Format?>(null) }

    // Screen adjustments
    var resizeMode by remember { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    remember(context) { dev.asfakul.yumeiro.player.SubtitleStyleSettings.init(context); 0 }
    val subtitleStyle by dev.asfakul.yumeiro.player.SubtitleStyleSettings.style.collectAsStateWithLifecycle()
    // DEX-REG-1: the player's chrome and dialog flags live in one remembered holder, not 24 locals, so
    // VideoPlayerModalContent stays under the 224-register budget (FINAL-49; it reached 225 in CI 44997677870).
    val chrome = remember { PlayerChromeState() }
    // Pinch-to-zoom of the picture only (subtitles and controls stay put). Resets per video.
    var videoZoom by remember(video.id) { mutableStateOf(dev.asfakul.yumeiro.player.VideoZoom.State()) }
    var playerAreaSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    var currentSpeed by remember { mutableFloatStateOf(dev.asfakul.yumeiro.player.VideoPrefs.speed.value) }
    // P-2X: touch-and-hold 2x (restored on release) and the 1x / 2x quick toggle.
    val holdSpeed = remember { dev.asfakul.yumeiro.player.HoldSpeed() }
    var holdBoost by remember { mutableStateOf(false) }
    var isScreenLocked by remember { mutableStateOf(false) }
    // The player opens in the normal (portrait) layout with system bars visible. Only the
    // fullscreen button switches to landscape + immersive mode.
    // BUG-5 TV-5: TV layout always plays full screen (PlayerOrientationRule).
    val tvPlayer = false
    var isFullscreen by rememberSaveable { mutableStateOf(PlayerOrientationRule.pinnedFullscreen(tvPlayer, minimized)) }
    var isInPipMode by remember { mutableStateOf(false) }
    // Floating (minimised) or system PiP: only the picture is shown, no controls or watch page.
    val hideChrome = isInPipMode || minimized
    var swipeDownPx by remember { mutableFloatStateOf(0f) }
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current

    // Audio tracks & Subtitles state
    var audioTracksList by remember(video.id) { mutableStateOf<List<AudioTrackInfo>>(emptyList()) }
    var subtitleTracksList by remember(video.id) { mutableStateOf<List<SubtitleTrackInfo>>(emptyList()) }
    // Must match the player: captions start off when the setting says so (the CC button used to
    // think they were on, so its first tap "turned them off" and nothing ever showed).
    var isSubtitlesDisabled by remember(video.id) { mutableStateOf(!PlayerSettings.captionsDefault.value) }
    var autoPickedText by remember(video.id) { mutableStateOf(false) }
    var audioSwitchJob by remember(video.id) { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var audioSwitchRevert by remember(video.id) { mutableStateOf<(() -> Unit)?>(null) }
    var subtitleReloadJob by remember(video.id) { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    remember(video.id) { dev.asfakul.yumeiro.stream.SubtitleTiming.offsetUs = 0L; 0 }
    var externalSubtitleName by remember(video.id) { mutableStateOf<String?>(null) }
    var subtitleDelayMs by remember(video.id) { mutableLongStateOf(0L) }

    // HUD States
    var currentBrightness by remember {
        val initialWin = activity?.window?.attributes?.screenBrightness ?: -1.0f
        mutableFloatStateOf(if (initialWin > 0f) initialWin else 0.5f)
    }

    var currentVolumeLevel by remember {
        mutableIntStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC))
    }




    // Playback finished: play button becomes Replay and the next video starts after a countdown.
    var isEnded by remember(video.id) { mutableStateOf(false) }
    var autoNextCountdown by remember(video.id) { mutableIntStateOf(-1) }
    var autoNextCancelled by remember(video.id) { mutableStateOf(false) }
    var showResumePill by remember(video.id) { mutableStateOf(video.playbackPositionMs > 5000L) }

    // Dialog sheets

    val isPipSupported = remember {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    }

    fun showToast(msg: String) {
        chrome.toastMessage = msg
        chrome.isToastVisible = true
        // One timer: an older toast's timer must not hide a newer message early.
        chrome.toastJob?.cancel()
        chrome.toastJob = coroutineScope.launch {
            delay(2200L)
            chrome.isToastVisible = false
        }
    }

    // Initialize ExoPlayer
    remember(context) { PlayerSettings.init(context); PlayerSettings }
    val backgroundPlayEnabled by PlayerSettings.backgroundPlay.collectAsStateWithLifecycle()
    val autoPipEnabled by PlayerSettings.autoPip.collectAsStateWithLifecycle()
    // Subtitles that came with an online source are offered in the captions menu right away.
    var externalSubs by remember(video.id) {
        mutableStateOf(
            StreamRepository.requestFor(video.uri)?.subtitles.orEmpty().mapNotNull { sub ->
                runCatching {
                    MediaItem.SubtitleConfiguration.Builder(Uri.parse(sub.url))
                        .setMimeType(sub.mimeType ?: mimeFor(sub.url.substringBefore('?').substringAfterLast('/').substringAfterLast('.', "srt")))
                        .setLanguage(sub.language ?: "und")
                        .setLabel(sub.label)
                        .build()
                }.getOrNull()
            }
        )
    }

    // Network links whose type can't be told from the URL (no extension, redirects, IPTV lists,
    // web pages) are inspected first; everything else starts immediately as before.
    val isNetworkStream = remember(video.id) { StreamMediaFactory.isNetworkUri(video.uri) }
    val originalRequest = remember(video.id) { StreamRepository.requestFor(video.uri) ?: StreamRequest(url = video.uri, title = video.title) }
    var refreshAttempts by remember(video.id) { mutableStateOf(0) }
    // SEEK-1: the last seek (any control: bar, double tap, keys, chapters) and how often it was reopened.
    var lastSeekTargetMs by remember(video.id) { mutableStateOf<Long?>(null) }
    var lastSeekAt by remember(video.id) { mutableLongStateOf(0L) }
    var seekReopens by remember(video.id) { mutableStateOf(0) }
    // R15 (ADR-006): the player comes from the process-wide PlaybackSession (one player at a time;
    // the next video reuses it instead of building a second one next to it).
    val lease = remember(video.id) { dev.asfakul.yumeiro.player.PlaybackSession.acquire(context, video.id, video.uri) }
    val needsResolve = remember(video.id) { !lease.resumed && isNetworkStream && !StreamResolver.isConfident(originalRequest) }
    var resolving by remember(video.id) { mutableStateOf(needsResolve) }
    var errorTitle by remember(video.id) { mutableStateOf<String?>(null) }
    var errorDetail by remember(video.id) { mutableStateOf<String?>(null) }
    var errorAction by remember(video.id) { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    var pageFinder by remember(video.id) { mutableStateOf<Resolution.NeedsBrowser?>(null) }
    var waitingForNetwork by remember(video.id) { mutableStateOf(false) }
    var errorCanRetry by remember(video.id) { mutableStateOf(true) }
    var onlineQuickRetries by remember(video.id) { mutableStateOf(0) }
    var qualityList by remember(video.id) { mutableStateOf<List<QualityOption>>(emptyList()) }
    var selectedQuality by remember(video.id) { mutableStateOf<QualityOption?>(null) }
    // Round 13: qualities built by the engine when the stream itself has one rendition.
    var altQualities by remember(video.id) { mutableStateOf<List<QualityOption>>(emptyList()) }
    /** Round 2: engine-rendered level in use (null = the source's own picture). */
    var engineHeight by remember(video.id) { mutableStateOf<Int?>(null) }
    var engineUpscale by remember(video.id) { mutableStateOf(false) }
    val recovery = remember(video.id) {
        PlaybackRecovery(
            alternativeDns = { NetworkSettings.dns.value.usesAlternative },
            dnsLabel = { NetworkSettings.dns.value.provider.label },
            softwareDecoder = { dev.asfakul.yumeiro.player.VideoPrefs.decoder.value == dev.asfakul.yumeiro.player.VideoPrefs.Decoder.SOFTWARE },
        )
    }
    var qualitySwitchJob by remember(video.id) { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    val exoPlayer = remember(lease) {
        lease.player.apply {
          if (lease.resumed) {
            // Reopened before the grace ran out: same media, same place, same settings.
            playWhenReady = autoPlayStart
          } else {
            // Round 13: default speed and default quality from Settings → Quality and audio.
            dev.asfakul.yumeiro.player.VideoPrefs.speed.value.takeIf { it != 1f }?.let { playbackParameters = PlaybackParameters(it) }
            dev.asfakul.yumeiro.player.VideoPrefs.quality.value.height.takeIf { it > 0 }?.let { h ->
                trackSelectionParameters = trackSelectionParameters.buildUpon().setMaxVideoSize(Int.MAX_VALUE, h).build()
            }
            if (!PlayerSettings.captionsDefault.value) {
                trackSelectionParameters = trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build()
            }
            if (!needsResolve) {
                // Same media as every other path: the source's subtitles and separate audio come along.
                StreamMediaFactory.setMedia(this, video.uri, externalSubs, video.title)
                prepare()
                if (video.playbackPositionMs > 0L) {
                    seekTo(video.playbackPositionMs)
                }
            }
            playWhenReady = autoPlayStart
          }
        }
    }
    // ROT-1: one entry point for the rotate button, the More menu item and the reset pill.
    fun rotateVideo(to: Int) {
        val d = dev.asfakul.yumeiro.player.VideoRotation.normalize(to)
        if (d == chrome.rotation) return
        chrome.rotation = d
        chrome.rotationFor = video.id
        if (usesSurfaceRenderer()) {
            dev.asfakul.yumeiro.player.VideoRotation.gpuDegrees = d
            applyEngineLevel(exoPlayer, engineHeight, engineUpscale)
        }
        showToast(if (d == 0) "Rotation reset" else "Rotated ${d}°")
    }
    val sleepLabel: String? = null
    val enhanceLabel = "Off"
    // F-06: every video starts without boost, and closing the player frees the effect.
    DisposableEffect(exoPlayer, video.id) {
        dev.asfakul.yumeiro.player.VolumeBoost.reset()
        onDispose { dev.asfakul.yumeiro.player.VolumeBoost.reset() }
    }
    /**
     * Every user seek goes through here. A source ExoPlayer reports as unseekable (a progressive
     * file without any seek index) restarts at 0:00 on any seekTo — that was the "jump 10 min
     * forward and it plays from 00" bug — so such a seek is refused with a hint instead. While the
     * stream is still opening the target is kept and applied once the player knows the media.
     */
    var queuedSeekMs by remember(video.id) { mutableStateOf<Long?>(null) }
    fun seekPlayer(target: Long) {
        val t = target.coerceAtLeast(0L)
        val prepared = !exoPlayer.currentTimeline.isEmpty && exoPlayer.playbackState != Player.STATE_IDLE
        if (!prepared) {
            queuedSeekMs = t; currentPositionMs = t
            pendingSeekMs = t; pendingSeekAt = System.currentTimeMillis()
            return
        }
        if (!exoPlayer.isCurrentMediaItemSeekable && !exoPlayer.isCurrentMediaItemLive) {
            showToast("This source can't skip ahead — try another source to jump")
            currentPositionMs = exoPlayer.currentPosition
            return
        }
        exoPlayer.seekTo(t)
        currentPositionMs = t
        pendingSeekMs = t
        pendingSeekAt = System.currentTimeMillis()
    }
    androidx.compose.runtime.DisposableEffect(lease) {
        onDispose {}
    }
    val healthMonitor = remember(lease) {
        PlaybackHealthMonitor(exoPlayer, onLowBandwidth = { action ->
            showToast(
                when (action) {
                    PlaybackHealthMonitor.LowBandwidthAction.REVERTED_TO_AUTO -> "Slow connection — quality set to Auto"
                    PlaybackHealthMonitor.LowBandwidthAction.CAPPED_BITRATE -> "Slow connection — lowering quality"
                }
            )
        })
    }

    fun showErrorCard(title: String, detail: String, canRetry: Boolean = true, action: Pair<String, () -> Unit>? = null) {
        if (onFatalError != null && canRetry && onFatalError(exoPlayer.currentPosition.coerceAtLeast(video.playbackPositionMs))) return
        // Streams with Auto Next on: a channel that can't be opened hands over to the next one.
        if (onFatalError == null && onGiveUp?.invoke() == true) return
        // Online sources: the header hints are for hand-entered streams; give advice that fits.
        val shown = if (onFatalError != null && ("Headers & DRM" in detail)) onlineRefusedDetail(title) else detail
        errorTitle = title; errorDetail = shown; errorCanRetry = canRetry; errorAction = action
        playerError = shown
        isBuffering = false
        resolving = false
    }

    fun clearErrorCard() {
        playerError = null; errorTitle = null; errorDetail = null; errorAction = null; errorCanRetry = true
    }

    /** Plays [request] (the resolved form of the link the player was opened with). */
    fun startResolved(request: StreamRequest, positionMs: Long) {
        dev.asfakul.yumeiro.player.StartTimeline.mark("stream resolved", request.url.substringBefore('?').takeLast(40))
        StreamRepository.register(video.uri, request)
        resolving = false
        // R15: the start position goes in with the media (one load at the right place) instead
        // of prepare-then-seek, which loaded the start of the new stream first and then threw it away.
        StreamMediaFactory.setMedia(exoPlayer, video.uri, externalSubs, video.title, startPositionMs = if (positionMs > 0L && !exoPlayer.isCurrentMediaItemLive) positionMs else C.TIME_UNSET)
        exoPlayer.prepare()
        // First start follows Auto Play; recoveries keep playing.
        exoPlayer.playWhenReady = if (startedOnce) true else autoPlayStart
        startedOnce = true
    }

    /**
     * R15: one quality switch at a time (a second tap cancels the first); the old picture keeps
     * playing while the new stream is built off the main thread, the new one starts where playback
     * is *now*, and only a real failure says so (a Yumix source switch returns null on success).
     */
    fun switchToAlt(alt: dev.asfakul.yumeiro.player.QualityEngine.Alt, pos: Long) {
        showToast("Quality: ${alt.label}")
        qualitySwitchJob?.cancel()
        qualitySwitchJob = coroutineScope.launch {
            val r = runCatching { alt.open(context, pos) }
                .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
            val req = r.getOrNull()
            when {
                req != null -> startResolved(req, exoPlayer.currentPosition.takeIf { it > 0L } ?: pos)
                alt.selfSwitch && r.isSuccess -> Unit
                else -> showToast("Couldn't switch to ${alt.label} — still playing the current quality")
            }
        }
    }

    fun handleResolution(r: Resolution, positionMs: Long) {
        when (r) {
            is Resolution.Playable -> startResolved(r.request, positionMs)
            is Resolution.Playlist -> {
                StreamRepository.setPlaylist(r.name, r.channels)
                showErrorCard(
                    "Channel list opened",
                    "This link is an IPTV playlist with ${r.channels.size} channel${if (r.channels.size == 1) "" else "s"}, not a single stream. The channels are now listed in Videos → Live TV under Opened list — pick one there.",
                    canRetry = false,
                )
            }
            // Round 10: the link finder opens right here (it used to send the user to Live TV or out
            // to a browser). Known file hosts start straight away in auto mode.
            is Resolution.NeedsBrowser -> {
                if (r.auto) pageFinder = r
                showErrorCard(
                    r.title ?: "This is a web page",
                    r.reason,
                    canRetry = false,
                    action = "Find the video" to { pageFinder = r },
                )
            }
            is Resolution.Handoff -> showErrorCard(
                "Open in ${r.platform}",
                r.reason,
                canRetry = false,
                action = "Open in app" to {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(r.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        .onFailure { showToast("No app can open this link") }
                    Unit
                },
            )
            is Resolution.Failed -> showErrorCard(r.title, r.message)
        }
    }

    fun resolveAndPlay(request: StreamRequest, positionMs: Long, thorough: Boolean) {
        resolving = true
        isBuffering = true
        // The player only accepts calls on the main thread, so the result is always handled there.
        coroutineScope.launch(kotlinx.coroutines.Dispatchers.Main.immediate) {
            val r = runCatching { StreamResolver.resolve(context, request, thorough) }
                .getOrElse { Resolution.Failed("Couldn't open the link", (it.message?.takeIf { m -> m.isNotBlank() } ?: "Check the link and try again.")) }
            handleResolution(r, positionMs)
        }
    }

    LaunchedEffect(video.id) {
        if (needsResolve) resolveAndPlay(originalRequest, video.playbackPositionMs, thorough = false)
    }

    // Round 13: when the stream has no quality ladder of its own, ask the engine for one
    // (YouTube resolutions, or other sources of this episode by resolution). Runs off the main thread.
    // BUG-4 (F2): every new source, the PLAYING phase and a source switch rebuild the list. It was
    // keyed on links.size / 5, so sources 2–4 arriving after the first frame never showed up.
    val onlineLinkCount = 0
    val onlinePhase: Any? = null
    val onlinePlayingUrl: String? = null
    val playingHeight = activeVideoFormat?.let { f -> minOf(f.width, f.height).takeIf { f.width > 0 && f.height > 0 } } ?: 0
    LaunchedEffect(video.id, onlineLinkCount, onlinePhase, onlinePlayingUrl, playingHeight, engineHeight) {
        // Round 2: local files too (engine levels), and YouTube / Yumix share the downloader's list.
        // BUG-4 (F1): YouTube plays a file:// manifest, so the registered request decides, not the URI scheme.
        val req = dev.asfakul.yumeiro.player.QualityEngine.requestForList(StreamRepository.requestFor(video.uri), originalRequest, isNetworkStream)
        val alts = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            runCatching { dev.asfakul.yumeiro.player.QualityEngine.alternatives(context, req, playingHeight, engineHeight) }.getOrDefault(emptyList())
        }
        altQualities = alts.map { a -> QualityOption(a.label, -1, -1, a.height, 0, alt = a, note = if (a.current) "Playing now" else a.note) }
    }

    // Online sources: a link that never shows a picture (stuck loading, or audio without video)
    // hands over to the next source instead of leaving a black screen.
    if (onFatalError != null) {
        LaunchedEffect(video.id) {
            // Gives up only on a source that is really stuck: no picture after 12 s *and* nothing
            // new downloaded for the last 10 s, or no picture after 45 s (paused time doesn't count).
            // ADR-006 step 3b: the clock itself is a tested state machine (SourceWatch.kt).
            val watch = dev.asfakul.yumeiro.player.StartWatch(minWaitMs = 5_000L, stallMs = 5_000L, maxWaitMs = 20_000L)
            while (true) {
                delay(1_000L)
                val v = watch.tick(
                    firstFrame = dev.asfakul.yumeiro.player.PlaybackDiagnostics.state.value.firstFrame,
                    failed = playerError != null,
                    counting = exoPlayer.playWhenReady && !resolving,
                    bufferedMs = exoPlayer.totalBufferedDuration,
                )
                if (v == dev.asfakul.yumeiro.player.StartWatch.Verdict.STARTED) return@LaunchedEffect
                if (v == dev.asfakul.yumeiro.player.StartWatch.Verdict.GIVE_UP) break
            }
            val d = dev.asfakul.yumeiro.player.PlaybackDiagnostics.state.value
            if (!d.firstFrame && playerError == null) {
                val tracks = exoPlayer.currentTracks
                val audioOnly = tracks.groups.any { it.type == androidx.media3.common.C.TRACK_TYPE_AUDIO } && tracks.groups.none { it.type == androidx.media3.common.C.TRACK_TYPE_VIDEO }
                showToast(if (audioOnly) "This source has no picture — trying another" else "This source isn't responding — trying another")
                if (!onFatalError(exoPlayer.currentPosition.coerceAtLeast(video.playbackPositionMs))) {
                    if (audioOnly) showToast("Only an audio version is available")
                    else showErrorCard("Couldn't start this video", "The source didn't send any picture. Try another source or episode.", canRetry = false)
                }
            }
        }
        // Round 13: a source that started but then buffers forever (dead CDN, expired token
        // mid-file) also moves on to the next source, at the same position.
        LaunchedEffect(video.id) {
            val watch = dev.asfakul.yumeiro.player.StallWatch(stuckMs = 10_000L)
            while (true) {
                delay(1_000L)
                val dead = watch.tick(
                    buffering = exoPlayer.playbackState == Player.STATE_BUFFERING && exoPlayer.playWhenReady && !resolving && !waitingForNetwork,
                    firstFrame = dev.asfakul.yumeiro.player.PlaybackDiagnostics.state.value.firstFrame,
                    online = dev.asfakul.yumeiro.network.Connectivity.online.value,
                    bufferedPositionMs = exoPlayer.bufferedPosition,
                )
                if (dead) {
                    showToast("This source stopped sending video — trying another")
                    if (onFatalError(exoPlayer.currentPosition)) return@LaunchedEffect
                }
            }
        }
    }

    /** Applies error-specific, bounded recovery for network streams. */
    fun recoverFrom(error: PlaybackException) {
        lease.cancel("stable")
        val facts = ErrorFacts.from(error)
        // SEEK-1: an error caused by a seek reopens the same link at the seek target before any source-level step.
        val seekStep = dev.asfakul.yumeiro.player.SeekRecovery.decide(
            errorCode = error.errorCode, networkStream = isNetworkStream, online = dev.asfakul.yumeiro.network.Connectivity.online.value,
            seekTargetMs = lastSeekTargetMs, msSinceSeek = System.currentTimeMillis() - lastSeekAt,
            attemptsForThisSeek = seekReopens, durationMs = exoPlayer.duration.takeIf { it > 0L } ?: durationMs,
        )
        if (seekStep is dev.asfakul.yumeiro.player.SeekRecovery.Decision.Reopen) {
            seekReopens = seekStep.attempt
            android.util.Log.w("VideoPlayer", "SEEK-1 ${error.errorCodeName} (HTTP ${facts.httpStatus}) after a seek → reopen at ${seekStep.positionMs} ms, attempt ${seekStep.attempt}")
            isBuffering = true
            val again = StreamRepository.requestFor(video.uri) ?: originalRequest
            lease.schedule("retry", seekStep.delayMs) { startResolved(again, seekStep.positionMs) }
            return
        }
        val current = StreamRepository.requestFor(video.uri) ?: originalRequest
        // Where the viewer actually is (they may have rewound before the resume point); the
        // resume point only stands in while the player hasn't reported a position yet.
        val pos0 = queuedSeekMs ?: exoPlayer.currentPosition.takeIf { it > 0L } ?: video.playbackPositionMs
        // ADR-006 step 3b: the order of the steps is RecoveryRouter (pure, unit-tested); this
        // function only performs the step it returns.
        val step = dev.asfakul.yumeiro.player.RecoveryRouter.route(
            dev.asfakul.yumeiro.player.RecoveryRouter.Input(
                facts = facts,
                gpuEffectFailed = error.errorCode == PlaybackException.ERROR_CODE_VIDEO_FRAME_PROCESSING_FAILED && dev.asfakul.yumeiro.player.VideoPrefs.anime4k.value,
                networkStream = isNetworkStream,
                online = dev.asfakul.yumeiro.network.Connectivity.online.value,
                canRefresh = dev.asfakul.yumeiro.stream.StreamRefreshers.find(originalRequest) != null,
                refreshAttempts = refreshAttempts,
                onlineSource = onFatalError != null,
                quickRetries = onlineQuickRetries,
                accessCodes = emptySet(),
            ),
        ) {
            null
        }
        android.util.Log.i("VideoPlayer", "${error.errorCodeName} (HTTP ${facts.httpStatus}) → ${step::class.simpleName}")
        when (step) {
            dev.asfakul.yumeiro.player.RecoveryRouter.Step.DropGpuEffect -> {
                // The GPU enhancement can't run on this video (HDR, protected or a GPU that
                // refuses the shader): play without it instead of failing.
                runCatching { dev.asfakul.yumeiro.stream.StreamMediaFactory.setEffects(exoPlayer, emptyList()) }
                if (dev.asfakul.yumeiro.player.VideoRotation.gpuDegrees != 0) { dev.asfakul.yumeiro.player.VideoRotation.gpuDegrees = 0; chrome.rotation = 0 }
                showToast("Anime4K is off for this video (not supported here)")
                exoPlayer.prepare(); exoPlayer.playWhenReady = true
                return
            }
            dev.asfakul.yumeiro.player.RecoveryRouter.Step.LocalFailure -> {
                if (onFatalError?.invoke(exoPlayer.currentPosition) == true) return
                playerError = when {
                    error.errorCodeName.contains("FILE_NOT_FOUND") -> "This file was moved or deleted."
                    error.errorCodeName.contains("NO_PERMISSION") -> "Yumeiro can't read this file. Allow media access in Settings."
                    error.errorCodeName.contains("DECOD") || error.errorCodeName.contains("FORMAT") -> "This phone can't decode this video's format. It may play in another app or after converting to MP4."
                    else -> "This video couldn't play (${error.errorCodeName.removePrefix("ERROR_CODE_").lowercase().replace('_', ' ')})."
                }
                isBuffering = false
                return
            }
            dev.asfakul.yumeiro.player.RecoveryRouter.Step.WaitForNetwork -> {
                // The connection is gone (not the source): wait for it instead of burning attempts.
                waitingForNetwork = true
                isBuffering = true
                showToast("You're offline — playback resumes when the connection is back")
                return
            }
            dev.asfakul.yumeiro.player.RecoveryRouter.Step.RefreshLink -> {
                // Signed URLs expire (YouTube): fetch a fresh one, keep the position.
                refreshAttempts++
                isBuffering = true
                showToast("Refreshing the stream link")
                coroutineScope.launch {
                    val fresh = runCatching { dev.asfakul.yumeiro.stream.StreamRefreshers.refresh(context, originalRequest) }.getOrNull()
                    if (lease.revoked) return@launch
                    if (fresh != null) startResolved(fresh, pos0) else showErrorCard("Couldn't refresh the stream", "The video's link expired and a new one couldn't be fetched. Check your connection and retry.")
                }
                return
            }
            is dev.asfakul.yumeiro.player.RecoveryRouter.Step.HeaderVariant -> { return }
            dev.asfakul.yumeiro.player.RecoveryRouter.Step.QuickRetry -> {
                onlineQuickRetries++
                isBuffering = true
                lease.schedule("retry", 800L) { exoPlayer.prepare(); exoPlayer.playWhenReady = true }
                return
            }
            is dev.asfakul.yumeiro.player.RecoveryRouter.Step.NextSource -> {
                if (step.refused) {
                    if (onFatalError?.invoke(pos0) == true) return
                    showErrorCard("Access denied (HTTP ${facts.httpStatus})", onlineRefusedDetail("Access denied (HTTP ${facts.httpStatus})"), canRetry = false)
                    return
                }
                showToast("This source failed — trying the next one")
                if (onFatalError?.invoke(pos0) == true) return
                // No other source: the generic recovery below gets its chance.
            }
            dev.asfakul.yumeiro.player.RecoveryRouter.Step.Generic -> Unit
        }
        val action = recovery.decide(facts, canRefresh = true, autoFormat = originalRequest.format == StreamFormat.AUTO || originalRequest.formatFromSource)
        val pos = exoPlayer.currentPosition
        when (action) {
            is RecoveryAction.Retry -> {
                isBuffering = true
                showToast("${action.reason} (attempt ${action.attempt} of ${action.maxAttempts})")
                lease.schedule("retry", action.delayMs) {
                    exoPlayer.prepare()
                    exoPlayer.playWhenReady = true
                }
            }
            is RecoveryAction.Refresh -> {
                showToast(action.reason)
                // A page-based stream is re-resolved from its page; otherwise the original link is re-opened.
                val source = current.pageUrl?.takeIf { originalRequest.pageUrl == null }?.let { current.copy(url = it, format = StreamFormat.AUTO) } ?: originalRequest
                resolveAndPlay(source, pos, thorough = true)
            }
            RecoveryAction.JumpToLive -> {
                showToast("Rejoining the live stream")
                exoPlayer.seekToDefaultPosition()
                exoPlayer.prepare()
            }
            RecoveryAction.Reprobe -> resolveAndPlay(current.copy(format = StreamFormat.AUTO), pos, thorough = true)
            is RecoveryAction.Fail -> showErrorCard(action.title, action.message)
        }
    }

    LaunchedEffect(waitingForNetwork) {
        if (!waitingForNetwork) return@LaunchedEffect
        dev.asfakul.yumeiro.network.Connectivity.online.first { it }
        delay(800L) // let DNS / routes settle after a Wi-Fi ↔ mobile switch
        waitingForNetwork = false
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    /** Adds a side-loaded subtitle, keeps the current position and turns captions on. */
    fun addExternalSubtitle(uri: Uri, mimeType: String, language: String, label: String) {
        externalSubtitleName = label
        val config = MediaItem.SubtitleConfiguration.Builder(uri)
            .setMimeType(mimeType)
            .setLanguage(language)
            .setLabel(label)
            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT or C.SELECTION_FLAG_FORCED)
            .build()
        externalSubs = externalSubs + config
        val curPos = exoPlayer.currentPosition
        val curPlaying = exoPlayer.playWhenReady
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .setPreferredTextLanguage(language)
            .build()
        isSubtitlesDisabled = false
        StreamMediaFactory.setMedia(exoPlayer, video.uri, externalSubs, video.title, curPos)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = curPlaying
    }

    /**
     * Turns on a caption track explicitly. Just re-enabling the text type wasn't enough: the track
     * selector only auto-picks tracks flagged default/forced or in the phone's language, so most
     * sources' subtitles never appeared.
     */
    fun pickBestTextTrack(tracks: Tracks = exoPlayer.currentTracks): Boolean {
        val candidates = buildList {
            tracks.groups.forEachIndexed { gi, g ->
                if (g.type != C.TRACK_TYPE_TEXT) return@forEachIndexed
                for (i in 0 until g.length) {
                    if (!g.isTrackSupported(i, /* allowExceedsCapabilities = */ true)) continue
                    val f = g.getTrackFormat(i)
                    add(dev.asfakul.yumeiro.player.TrackPicks.Text(gi, i, f.language, f.label,
                        forced = f.selectionFlags and C.SELECTION_FLAG_FORCED != 0, isDefault = f.selectionFlags and C.SELECTION_FLAG_DEFAULT != 0))
                }
            }
        }
        val prefs = listOfNotNull(
            androidx.core.os.LocaleListCompat.getAdjustedDefault().takeIf { it.size() > 0 }?.get(0)?.toLanguageTag(),
            java.util.Locale.getDefault().toLanguageTag(),
        )
        val best = dev.asfakul.yumeiro.player.TrackPicks.bestText(candidates, prefs) ?: return false
        val group = tracks.groups[best.group]
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, best.index))
            .build()
        return true
    }

    fun setCaptionsEnabled(enabled: Boolean) {
        isSubtitlesDisabled = !enabled
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !enabled)
            .build()
        if (enabled) {
            val hasSelected = exoPlayer.currentTracks.groups.any { it.type == C.TRACK_TYPE_TEXT && it.isSelected }
            val picked = hasSelected || pickBestTextTrack()
            showToast(if (picked) "Captions on" else "No captions in this video — load a file or search online")
        } else showToast("Captions off")
    }

    /**
     * Switches audio and keeps it in step with the picture: a seek to the current position flushes
     * the decoders so the new track starts aligned. If the track doesn't start within 10 s (or
     * fails), the previous one comes back instead of leaving a frozen black screen.
     */
    fun switchAudio(groupIndex: Int, trackIndex: Int) {
        val tracks = exoPlayer.currentTracks
        if (groupIndex !in 0 until tracks.groups.size) return
        val group = tracks.groups[groupIndex]
        val format = group.getTrackFormat(trackIndex)
        if (!group.isTrackSupported(trackIndex) && !dev.asfakul.yumeiro.stream.YumeiroRenderersFactory.ffmpegSupports(format.sampleMimeType)) {
            showToast("This audio format (${format.sampleMimeType?.substringAfter('/') ?: "unknown"}) can't play on this phone")
            return
        }
        val previous = exoPlayer.trackSelectionParameters
        exoPlayer.trackSelectionParameters = previous.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, trackIndex))
            .apply { format.language?.let { setPreferredAudioLanguage(it) } }
            .build()
        if (!exoPlayer.isCurrentMediaItemLive && exoPlayer.isCurrentMediaItemSeekable) exoPlayer.seekTo(exoPlayer.currentPosition)
        val revert = {
            exoPlayer.trackSelectionParameters = previous
            if (exoPlayer.playbackState == Player.STATE_IDLE) exoPlayer.prepare()
            if (!exoPlayer.isCurrentMediaItemLive && exoPlayer.isCurrentMediaItemSeekable) exoPlayer.seekTo(exoPlayer.currentPosition)
            showToast("That audio track didn't load — switched back")
        }
        audioSwitchRevert = revert
        audioSwitchJob?.cancel()
        audioSwitchJob = coroutineScope.launch {
            delay(10_000)
            val stuck = exoPlayer.playbackState == Player.STATE_BUFFERING && exoPlayer.playWhenReady
            if (stuck && audioSwitchRevert === revert) revert()
            audioSwitchRevert = null
        }
        showToast("Switched audio track")
    }

    /** Round 13: language picks from the source list land here (same video, other audio track). */
    fun selectAudioByKey(key: String): Boolean {
        val groups = exoPlayer.currentTracks.groups
        val audio = groups.withIndex().filter { it.value.type == C.TRACK_TYPE_AUDIO }
            .flatMap { (gi, g) -> (0 until g.length).map { ti -> Triple(gi, ti, g.getTrackFormat(ti).language) } }
        if (audio.size < 2) return false
        val hit = audio.indexOfFirst { it.third?.equals(key, ignoreCase = true) == true }.takeIf { it >= 0 } ?: return false
        val (gi, ti) = audio[hit].let { it.first to it.second }
        if (groups[gi].isTrackSelected(ti)) return true
        switchAudio(gi, ti)
        return true
    }


    /** Re-reads subtitle files with the new delay (cues are timed when they're parsed). */
    fun applySubtitleDelay(ms: Long) {
        dev.asfakul.yumeiro.stream.SubtitleTiming.offsetUs = ms * 1000
        subtitleReloadJob?.cancel()
        subtitleReloadJob = coroutineScope.launch {
            delay(700)
            if (externalSubs.isEmpty() || resolving || playerError != null) return@launch
            val pos = exoPlayer.currentPosition
            val playing = exoPlayer.playWhenReady
            StreamMediaFactory.setMedia(exoPlayer, video.uri, externalSubs, video.title, pos)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = playing
        }
    }

    // External Subtitle Picker
    val subtitlePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {}

            val filename = queryDisplayName(context, uri) ?: uri.lastPathSegment ?: "subtitle"
            addExternalSubtitle(uri, mimeFor(filename.substringAfterLast('.', "srt")), "und", filename)
            showToast("Subtitle loaded: $filename")
        }
    }

    // Function to parse current tracks
    fun updateTracksList(tracks: Tracks) {
        val audios = mutableListOf<AudioTrackInfo>()
        val subs = mutableListOf<SubtitleTrackInfo>()

        for (groupIndex in 0 until tracks.groups.size) {
            val group = tracks.groups[groupIndex]
            val trackType = group.type

            for (trackIndex in 0 until group.length) {
                val format = group.getTrackFormat(trackIndex)
                val isSelected = group.isTrackSelected(trackIndex)

                if (trackType == C.TRACK_TYPE_AUDIO) {
                    audios.add(
                        AudioTrackInfo(
                            groupIndex = groupIndex,
                            trackIndex = trackIndex,
                            language = format.language,
                            label = format.label,
                            channels = format.channelCount,
                            sampleRate = format.sampleRate,
                            isSelected = isSelected,
                            supported = group.isTrackSupported(trackIndex) || dev.asfakul.yumeiro.stream.YumeiroRenderersFactory.ffmpegSupports(format.sampleMimeType),
                            codec = codecName(format.sampleMimeType ?: format.codecs),
                        )
                    )
                    if (isSelected) {
                        activeAudioFormat = format
                    }
                } else if (trackType == C.TRACK_TYPE_TEXT) {
                    subs.add(
                        SubtitleTrackInfo(
                            groupIndex = groupIndex,
                            trackIndex = trackIndex,
                            language = format.language,
                            label = format.label,
                            isSelected = isSelected
                        )
                    )
                } else if (trackType == C.TRACK_TYPE_VIDEO && isSelected) {
                    activeVideoFormat = format
                }
            }
        }
        val kept = dev.asfakul.yumeiro.player.TrackPicks.dedupeAudio(audios.map {
            dev.asfakul.yumeiro.player.TrackPicks.Audio(it.groupIndex, it.trackIndex, it.language, it.label, it.channels, it.codec, it.supported, it.isSelected)
        }).map { it.group to it.index }.toSet()
        audioTracksList = audios.filter { (it.groupIndex to it.trackIndex) in kept }
        subtitleTracksList = subs
    }

    val isTablet = androidx.compose.ui.platform.LocalConfiguration.current.smallestScreenWidthDp >= 600

    // F-12 (ADR-056): vertical mode. A tall video on a phone goes full screen in portrait, cropped
    // to fill, with swipe up / down in the centre for the queue. Leaving it (Back or the fullscreen
    // button) returns to the normal layout, and the player stays out of it for this session.
    val verticalModeOn = remember(context) {
        dev.asfakul.yumeiro.FeatureFlags.on(context, dev.asfakul.yumeiro.FeatureFlags.Flag.SHORTS_VERTICAL) &&
            dev.asfakul.yumeiro.FeatureFlags.on(context, dev.asfakul.yumeiro.FeatureFlags.Flag.VERTICAL_MODE)
    }
    var verticalMode by remember { mutableStateOf(false) }
    var verticalLeft by remember { mutableStateOf(false) }
    val portraitVideo = activeVideoFormat?.let { VerticalMode.isPortrait(it.width, it.height, it.rotationDegrees, it.pixelWidthHeightRatio) } == true
    LaunchedEffect(portraitVideo, minimized, isInPipMode, verticalModeOn) {
        if (VerticalMode.autoEnter(verticalModeOn, tvPlayer, isTablet, minimized, isInPipMode, portraitVideo, verticalLeft, verticalMode)) {
            verticalMode = true
            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            isFullscreen = true
            if (dev.asfakul.yumeiro.BuildConfig.DEBUG) android.util.Log.i("YuF12V", "vertical mode on ${activeVideoFormat?.width}x${activeVideoFormat?.height}")
        } else if (verticalMode && activeVideoFormat != null && !portraitVideo) {
            // The next item in the queue is a normal (landscape) video: back to the normal layout.
            verticalMode = false
            if (resizeMode == AspectRatioFrameLayout.RESIZE_MODE_ZOOM) resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
            isFullscreen = false
        }
    }
    LaunchedEffect(isFullscreen) {
        if (!isFullscreen && verticalMode) {
            verticalMode = false
            verticalLeft = true
            if (resizeMode == AspectRatioFrameLayout.RESIZE_MODE_ZOOM) resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
            if (dev.asfakul.yumeiro.BuildConfig.DEBUG) android.util.Log.i("YuF12V", "vertical mode off (left by the user)")
        }
    }

    var wantsPlay by remember(lease) { mutableStateOf(exoPlayer.playWhenReady) }
    VideoPlayerSystemEffects(
        context = context,
        activity = activity,
        videoUri = video.uri,
        videoTitle = video.title,
        isFullscreen = isFullscreen,
        isInPipMode = isInPipMode,
        isTablet = isTablet,
        tvPlayer = tvPlayer,
        activeVideoFormat = activeVideoFormat,
        isPlaying = isPlaying,
        isBuffering = isBuffering,
        wantsPlay = wantsPlay,
        isEnded = isEnded,
        backgroundPlayEnabled = backgroundPlayEnabled,
        onPipChanged = { isInPipMode = it },
    )

    // Round 13: Settings → Quality and audio → Default player. "Another app" hands the stream to
    // an installed player (VLC, MX Player, mpv) once it is known to load; "Ask" offers both.
    var externalChecked by remember(video.id) { mutableStateOf(false) }
    var askPlayer by remember(video.id) { mutableStateOf(false) }
    val closeNow by rememberUpdatedState(onClose)
    val currentOnProgressUpdateForHandOff by rememberUpdatedState(onProgressUpdate)
    fun handOffExternal() {
        val cfg = exoPlayer.currentMediaItem?.localConfiguration ?: return
        val mime = cfg.mimeType?.takeIf { it.startsWith("video/") || it.startsWith("application/") } ?: "video/*"
        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
        // F-07: the stream's own headers and subtitles go with it, in the chosen app's extras.
        val req = runCatching { dev.asfakul.yumeiro.stream.StreamRepository.requestFor(cfg.uri.toString()) }.getOrNull()
        val headers = buildMap { req?.userAgent?.takeIf { it.isNotBlank() }?.let { put("User-Agent", it) }; req?.requestHeaders()?.let { putAll(it) } }
        val subs = (req?.subtitles?.map { dev.asfakul.yumeiro.player.ExternalPlayers.Sub(it.url, it.label) }.orEmpty() +
            cfg.subtitleConfigurations.map { dev.asfakul.yumeiro.player.ExternalPlayers.Sub(it.uri.toString(), it.label ?: it.language ?: "Subtitle") })
            .distinctBy { it.url }.filter { it.url.startsWith("http") || it.url.startsWith("content:") }
        val selectedLang = exoPlayer.currentTracks.groups.firstOrNull { it.type == androidx.media3.common.C.TRACK_TYPE_TEXT && it.isSelected }?.mediaTrackGroup?.getFormat(0)?.label
        val selected = subs.indexOfFirst { it.name == selectedLang }.takeIf { it >= 0 }
        val pkg = dev.asfakul.yumeiro.player.VideoPrefs.externalApp.value
        val app = dev.asfakul.yumeiro.player.ExternalPlayers.App.entries.firstOrNull { it.pkg == pkg }
            ?.takeIf { a -> dev.asfakul.yumeiro.player.ExternalPlayers.installed(context).contains(a) }
        val extras = dev.asfakul.yumeiro.player.ExternalPlayers.extras(app, video.title, pos, headers, subs, selected)
        val i = dev.asfakul.yumeiro.player.ExternalPlayers.toIntent(app, cfg.uri, mime, extras, customPkg = pkg)
        val id = video.id
        val report = currentOnProgressUpdateForHandOff
        val onBack: (dev.asfakul.yumeiro.player.ExternalPlayers.Watched) -> Unit = { w -> if (w.durationMs > 0) report(id, w.positionMs, w.durationMs) }
        var ok = dev.asfakul.yumeiro.player.ExternalPlayerHost.launch(context, i, if (app == null) "Play with" else null, onBack)
        // VLC renamed its player activity once; fall back to the package without a component.
        if (!ok && app != null) ok = dev.asfakul.yumeiro.player.ExternalPlayerHost.launch(context, i.setComponent(null), null, onBack)
        if (!ok) { showToast("No other video player is installed"); return }
        if (headers.isNotEmpty() && !dev.asfakul.yumeiro.player.ExternalPlayers.passesHeaders(app)) showToast("${app?.label ?: "That app"} can't receive this link's headers; it may not play there")
        exoPlayer.pause()
        closeNow()
    }
    if (askPlayer) dev.asfakul.yumeiro.ui.components.TsukiDialog(
        onDismissRequest = { askPlayer = false; exoPlayer.play() },
        title = { Text("Play with") },
        text = { Text("Watch in Yumeiro, or open this video in another player app.") },
        confirmButton = { androidx.compose.material3.TextButton(onClick = { askPlayer = false; exoPlayer.play() }, modifier = Modifier.testTag("ask_player_yumeiro")) { Text("Yumeiro") } },
        dismissButton = { androidx.compose.material3.TextButton(onClick = { askPlayer = false; handOffExternal() }, modifier = Modifier.testTag("ask_player_external")) { Text("Another app") } },
    )

    // ExoPlayer listener lifecycle
    val currentOnProgressUpdate by rememberUpdatedState(onProgressUpdate)
    DisposableEffect(lease) {
        dev.asfakul.yumeiro.player.PlaybackDiagnostics.reset(video.uri, video.sizeBytes)
        dev.asfakul.yumeiro.player.StartTimeline.mark("player view")
        // BUG-1 (D3): the lease's numbers (frozen once the player moves on); ResumeRules skips a
        // player that has not loaded.
        fun saveResumePoint() {
            if (exoPlayer.currentTimeline.isEmpty) return
            currentOnProgressUpdate(video.id, lease.positionMs, lease.durationMs)
        }
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                dev.asfakul.yumeiro.player.StartTimeline.mark("first frame")
                dev.asfakul.yumeiro.player.PlaybackDiagnostics.update { it.copy(firstFrame = true) }
            }

            override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    chrome.videoWidth = videoSize.width
                    chrome.videoHeight = videoSize.height
                    chrome.pixelRatio = videoSize.pixelWidthHeightRatio.takeIf { it > 0f } ?: 1f
                }
                dev.asfakul.yumeiro.player.PlaybackDiagnostics.update { it.copy(width = videoSize.width, height = videoSize.height) }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) dev.asfakul.yumeiro.player.StartTimeline.mark("player ready")
                dev.asfakul.yumeiro.player.PlaybackDiagnostics.update { prev ->
                    val nextState = when (playbackState) { Player.STATE_BUFFERING -> "BUFFERING"; Player.STATE_READY -> "READY"; Player.STATE_ENDED -> "ENDED"; else -> "IDLE" }
                    val rebuf = if (playbackState == Player.STATE_BUFFERING && prev.firstFrame && prev.state != "BUFFERING") prev.rebufferCount + 1 else prev.rebufferCount
                    val ahead = (exoPlayer.bufferedPosition - exoPlayer.currentPosition).coerceAtLeast(0L)
                    prev.copy(state = nextState, positionMs = exoPlayer.currentPosition, bufferedAheadMs = ahead, rebufferCount = rebuf)
                }
                isBuffering = playbackState == Player.STATE_BUFFERING
                isEnded = playbackState == Player.STATE_ENDED
                if (isEnded) {
                    currentPositionMs = durationMs
                    currentOnProgressUpdate(video.id, durationMs, durationMs)
                }
                if (playbackState == Player.STATE_READY && !externalChecked) {
                    externalChecked = true
                    when (dev.asfakul.yumeiro.player.VideoPrefs.defaultPlayer.value) {
                        dev.asfakul.yumeiro.player.VideoPrefs.DefaultPlayer.EXTERNAL -> handOffExternal()
                        dev.asfakul.yumeiro.player.VideoPrefs.DefaultPlayer.ASK -> { exoPlayer.pause(); askPlayer = true }
                        dev.asfakul.yumeiro.player.VideoPrefs.DefaultPlayer.YUMEIRO -> Unit
                    }
                }
                if (playbackState == Player.STATE_READY) {
                    // The header variant that got past the refusal is remembered for this host.
                                clearErrorCard()
                    // SEEK-1: the one quick retry and the link refreshes are per bad spell, not per video: a blip an
                    // hour later used to go straight to the next source.
                    lease.schedule("stable", PlaybackRecovery.STABLE_RESET_MS) { recovery.onStablePlayback(); onlineQuickRetries = 0; refreshAttempts = 0 }
                    if (exoPlayer.duration > 0) {
                        durationMs = exoPlayer.duration
                    }
                    queuedSeekMs?.let { q -> queuedSeekMs = null; seekPlayer(q) }
                }
            }

            // The duration is known as soon as the media is parsed, well before READY: the bar
            // shows the real length instead of a placeholder while the first frames buffer.
            override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
                if (exoPlayer.duration > 0) durationMs = exoPlayer.duration
                isLiveStream = exoPlayer.isCurrentMediaItemLive
                dev.asfakul.yumeiro.player.PlaybackDiagnostics.update {
                    it.copy(durationMs = exoPlayer.duration.takeIf { d -> d > 0 && d != C.TIME_UNSET } ?: it.durationMs, live = exoPlayer.isCurrentMediaItemLive)
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                wantsPlay = playWhenReady
                // BUG-1 (D3): save on pause, not only every 5 s while playing.
                if (!playWhenReady) saveResumePoint()
            }

            override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) {
                // BUG-1 (D3): a seek is saved at once; "seek, then the process dies" kept the old spot.
                if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                    saveResumePoint()
                    // SEEK-1: a seek to a new spot gets its own recovery count; a reopen at the same spot keeps it.
                    val now = System.currentTimeMillis()
                    val same = lastSeekTargetMs?.let { kotlin.math.abs(newPosition.positionMs - it) <= 1_500L } == true &&
                        now - lastSeekAt <= dev.asfakul.yumeiro.player.SeekRecovery.WINDOW_MS
                    if (!same) seekReopens = 0
                    lastSeekTargetMs = newPosition.positionMs; lastSeekAt = now
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                updateTracksList(tracks)
                dev.asfakul.yumeiro.player.PlaybackDiagnostics.update { dev.asfakul.yumeiro.player.PlaybackFacts.fromTracks(it, tracks) }
                // Captions on by default: make sure one is actually shown.
                if (!isSubtitlesDisabled && !autoPickedText && tracks.groups.any { it.type == C.TRACK_TYPE_TEXT }) {
                    autoPickedText = true
                    if (tracks.groups.none { it.type == C.TRACK_TYPE_TEXT && it.isSelected }) pickBestTextTrack(tracks)
                }
                // The new audio track is playing: no need to switch back.
                if (audioSwitchRevert != null && exoPlayer.playbackState == Player.STATE_READY) { audioSwitchRevert = null; audioSwitchJob?.cancel() }
                qualityList = qualityOptions(tracks)
                // Override removed (new stream, or the health monitor went back to Auto).
                if (exoPlayer.trackSelectionParameters.overrides.values.none { it.type == C.TRACK_TYPE_VIDEO }) selectedQuality = null
            }

            override fun onPlayerError(error: PlaybackException) {
                dev.asfakul.yumeiro.player.PlaybackDiagnostics.update { it.copy(error = "${error.errorCodeName}: ${error.cause?.message ?: error.message}") }
                // The audio track the user just picked broke playback: go back to the one that worked.
                audioSwitchRevert?.let { revert -> audioSwitchRevert = null; audioSwitchJob?.cancel(); revert(); return }
                recoverFrom(error)
            }
        }
        lease.addListener(listener)
        healthMonitor.attach(lease)

        VideoSessionBridge.player = exoPlayer
        onDispose {
            lease.removeListener(listener)
            healthMonitor.detach(lease)
            lease.cancel("retry")
            lease.cancel("stable")
            if (VideoSessionBridge.player === exoPlayer) VideoSessionBridge.player = null
            context.stopService(Intent(context, VideoPlaybackService::class.java))
            // The lease's own numbers: if the player already moved on to the next video, these
            // are this video's last position and length (frozen at the handover).
            val finalPos = lease.positionMs
            val finalDur = lease.durationMs
            currentOnProgressUpdate(video.id, finalPos, finalDur)
            dev.asfakul.yumeiro.player.PlaybackSession.detach(lease)
        }
    }

    // Background play (media notification) and picture-in-picture
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentBackgroundPlay by rememberUpdatedState(backgroundPlayEnabled)
    val currentIsInPip by rememberUpdatedState(isInPipMode)
    // Media session + notification for background play. Android 12+ forbids promoting a
    // service to foreground once the app is already in the background, so the session is
    // connected while the player is visible (as soon as playback starts) and kept until the
    // player closes or background play is turned off in Settings.
    DisposableEffect(lease, backgroundPlayEnabled) {
        var controllerFuture: ListenableFuture<MediaController>? = null
        val connect = {
            if (controllerFuture == null && android.os.Build.FINGERPRINT != "robolectric") {
                controllerFuture = runCatching {
                    val token = SessionToken(context, ComponentName(context, VideoPlaybackService::class.java))
                    MediaController.Builder(context, token).buildAsync()
                }.getOrNull()
            }
        }
        val sessionListener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying && backgroundPlayEnabled) connect()
            }
        }
        if (backgroundPlayEnabled) {
            if (exoPlayer.isPlaying || exoPlayer.playWhenReady) connect()
            lease.addListener(sessionListener)
        }
        onDispose {
            lease.removeListener(sessionListener)
            controllerFuture?.let { runCatching { MediaController.releaseFuture(it) } }
            controllerFuture = null
            runCatching { context.stopService(Intent(context, VideoPlaybackService::class.java)) }
        }
    }

    DisposableEffect(lifecycleOwner, lease) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                // Save the position now: after ON_STOP the system may kill the process at any time
                // (low memory, force-stop, battery saver) and the 5 s tick would lose the last seconds.
                val pos = exoPlayer.currentPosition
                if (pos > 0L && !exoPlayer.currentTimeline.isEmpty) currentOnProgressUpdate(video.id, pos, exoPlayer.duration.takeIf { it > 0L } ?: durationMs)
                val inPip = activity?.let { Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && it.isInPictureInPictureMode } == true
                // Background play disabled: pause when the app leaves the screen (unless in PiP).
                if (!inPip && !currentIsInPip && exoPlayer.isPlaying && !currentBackgroundPlay) {
                    exoPlayer.pause()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // PiP: auto-enter on Home (Android 12+ natively, older via onUserLeaveHint) + remote actions
    val pipSupported = remember { PipController.isSupported(context) }
    LaunchedEffect(isPlaying, autoPipEnabled, activeVideoFormat, pipSupported) {
        val act = activity ?: return@LaunchedEffect
        if (!pipSupported || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return@LaunchedEffect
        val w = activeVideoFormat?.width?.takeIf { it > 0 } ?: video.width
        val h = activeVideoFormat?.height?.takeIf { it > 0 } ?: video.height
        runCatching { act.setPictureInPictureParams(PipController.params(context, w, h, isPlaying, autoPipEnabled && isPlaying, hasNext = nextVideo != null)) }
        PipController.onUserLeaveHint = if (autoPipEnabled && isPlaying && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            { isControlsVisible = false; PipController.enter(act, w, h, true) }
        } else null
    }
    DisposableEffect(lease) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                when (intent?.getIntExtra(PipController.EXTRA_CONTROL, 0)) {
                    PipController.CONTROL_PLAY_PAUSE -> if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                    PipController.CONTROL_REWIND -> seekPlayer((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                    PipController.CONTROL_FORWARD -> seekPlayer(
                        dev.asfakul.yumeiro.player.SeekMath.forward(exoPlayer.currentPosition, 10_000L, dev.asfakul.yumeiro.player.SeekMath.known(exoPlayer.duration, durationMs)),
                    )
                    PipController.CONTROL_NEXT -> if (nextVideo != null) onNextVideo()
                }
            }
        }
        ContextCompat.registerReceiver(context, receiver, IntentFilter(PipController.ACTION_PIP_CONTROL), ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
            PipController.onUserLeaveHint = null
            if (pipSupported && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching { activity?.setPictureInPictureParams(PipController.params(context, 16, 9, false, false)) }
            }
        }
    }

    // Round 2 (heat): the phone got hot during playback, so drop the Anime4K GPU pass (the
    // picture stays at its engine level); it comes back when the phone cools down.
    val heat by dev.asfakul.yumeiro.player.HeatGuard.level.collectAsStateWithLifecycle()
    var heatTouched by remember(lease) { mutableStateOf(false) }
    LaunchedEffect(lease, heat) {
        val gpuWanted = dev.asfakul.yumeiro.player.VideoPrefs.anime4k.value || engineHeight != null
        if (!gpuWanted) return@LaunchedEffect
        if (heat == dev.asfakul.yumeiro.player.HeatGuard.Level.HOT || heatTouched) {
            heatTouched = true
            applyEngineLevel(exoPlayer, engineHeight, upscale = false)
        }
    }

    val isAnyDialogOpen = chrome.showMoreMenu || chrome.showSleepSheet || chrome.showEnhanceSheet || chrome.showQualityDialog || chrome.showSpeedDialog || chrome.showAudioTrackDialog || chrome.showSubtitleDialog || chrome.showSubtitleStyleDialog || chrome.showVideoInfoDialog || playerError != null
    val keyDriven = androidx.compose.ui.platform.LocalInputModeManager.current.inputMode == androidx.compose.ui.input.InputMode.Keyboard
    var keyTick by remember { mutableIntStateOf(0) }
    VideoPlayerRuntimeEffects(
        lease = lease,
        exoPlayer = exoPlayer,
        videoId = video.id,
        videoResumeMs = video.playbackPositionMs,
        isPlaying = isPlaying,
        isBuffering = isBuffering,
        isUserSeeking = isUserSeeking,
        isControlsVisible = isControlsVisible,
        isAnyDialogOpen = isAnyDialogOpen,
        isScreenLocked = isScreenLocked,
        isEnded = isEnded,
        playerError = playerError,
        hasNextVideo = nextVideo != null,
        nextVideoId = nextVideo?.id,
        autoNextCancelled = autoNextCancelled,
        autoNextOn = autoNextOn,
        showResumePill = showResumePill,
        keyTick = keyTick,
        durationMs = durationMs,
        pendingSeekMs = pendingSeekMs,
        pendingSeekAt = pendingSeekAt,
        onSetDuration = { durationMs = it },
        onSetPosition = { currentPositionMs = it },
        onClearPendingSeek = { pendingSeekMs = null },
        onProgressUpdate = { id, pos, dur -> currentOnProgressUpdate(id, pos, dur) },
        onHideControls = { isControlsVisible = false },
        onShowControls = { isControlsVisible = true },
        onHideResumePill = { showResumePill = false },
        onSetAutoNextCountdown = { autoNextCountdown = it },
        onNextVideo = onNextVideo,
        onFatalError = onFatalError,
        onBlackFrameRecover = { recoverFrom(it) },
    )

    fun replayFromStart() {
        autoNextCancelled = true
        exoPlayer.seekTo(0L)
        currentPositionMs = 0L
        isEnded = false
        exoPlayer.play()
    }

    val backAction by PlayerSettings.backAction.collectAsStateWithLifecycle()
    // Back never just kills the video. Default (Floating player): it shrinks into an in-app
    // window over the pages so the app stays usable (browse, search, scroll). Leaving the app
    // (Home / recents) then turns that window into Android's picture-in-picture over everything.
    val leavePlayer: () -> Unit = {
        val w = activeVideoFormat?.width?.takeIf { it > 0 } ?: video.width
        val h = activeVideoFormat?.height?.takeIf { it > 0 } ?: video.height
        when (PlayerBackRule.leave(error = playerError != null, backAction = backAction, pipReady = isPipSupported && activity != null && isPlaying, canMinimize = onMinimize != null)) {
            PlayerBackRule.Leave.PIP -> {
                isControlsVisible = false
                if (!PipController.enter(activity!!, w, h, true)) { if (onMinimize != null) onMinimize() else onClose() }
            }
            PlayerBackRule.Leave.MINIMIZE -> { isControlsVisible = false; onMinimize?.invoke() }
            PlayerBackRule.Leave.CLOSE -> onClose()
        }
    }
    var playerBackProgress by remember { mutableFloatStateOf(0f) }
    var playerBackEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }
    var showCastSheet by remember { mutableStateOf(false) }
    PredictiveBackHandler(enabled = !minimized) { progressFlow ->
        try {
            progressFlow.collect { event ->
                playerBackProgress = event.progress
                playerBackEdge = event.swipeEdge
            }
            playerBackProgress = 0f
            if (verticalMode && !isScreenLocked) {
                val next = VerticalMode.afterBack(
                    VerticalMode.State(verticalMode, isFullscreen, verticalLeft),
                    holdBack = dev.asfakul.yumeiro.FeatureFlags.on(context, dev.asfakul.yumeiro.FeatureFlags.Flag.VERTICAL_BACK_LEAVES),
                )
                if (!next.vertical && resizeMode == AspectRatioFrameLayout.RESIZE_MODE_ZOOM) resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                verticalMode = next.vertical; verticalLeft = next.userLeft; isFullscreen = next.fullscreen
            } else {
                val backStep = PlayerBackRule.step(
                    keyDriven = keyDriven, controlsVisible = isControlsVisible, locked = isScreenLocked, ended = isEnded,
                    error = playerError != null, chromeHidden = hideChrome, fullscreen = isFullscreen && !tvPlayer, onWatchPage = watchPage != null,
                )
                when (backStep) {
                    PlayerBackRule.Step.HIDE_CONTROLS -> isControlsVisible = false
                    PlayerBackRule.Step.EXIT_FULLSCREEN -> isFullscreen = false
                    PlayerBackRule.Step.SHOW_UNLOCK -> {
                        chrome.isLockedUnlockPillVisible = true
                        coroutineScope.launch {
                            delay(3000L)
                            chrome.isLockedUnlockPillVisible = false
                        }
                    }
                    PlayerBackRule.Step.LEAVE -> leavePlayer()
                }
            }
        } catch (_: kotlinx.coroutines.CancellationException) {
            playerBackProgress = 0f
        }
    }
    pageFinder?.let { pf ->
        dev.asfakul.yumeiro.ui.screens.stream.PageStreamFinderDialog(
            pageUrl = pf.pageUrl,
            reason = pf.reason,
            base = pf.base,
            // The found stream replaces this item in the same player (one player, never two).
            onPlay = { req -> pageFinder = null; dev.asfakul.yumeiro.stream.IncomingMedia.open(context, req) },
            onDismiss = { pageFinder = null },
            auto = pf.auto,
        )
    }
    // D-pad / remote: the player surface holds focus while the controls are hidden.
    //  OK / Enter → play-pause and show the controls (focus on play-pause) · Left / Right → −/+10 s
    //  Up / Down → show the controls · media keys work at any time · Back closes the controls first.
    val rootFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    val playFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    var rootFocused by remember { mutableStateOf(false) }
    // With a remote, the player opens with focus on play-pause (nothing focused = keys go nowhere).
    var focusPlayPending by remember { mutableStateOf(keyDriven) }
    LaunchedEffect(isControlsVisible, focusPlayPending, minimized) {
        if (minimized || !keyDriven) return@LaunchedEffect
        androidx.compose.runtime.withFrameNanos { }
        if (isControlsVisible && focusPlayPending) {
            // The controls may still be composing (first frame, loading spinner): retry briefly.
            for (i in 0 until 12) {
                if (runCatching { playFocus.requestFocus() }.isSuccess) break
                delay(80)
            }
            focusPlayPending = false
        }
        else if (!isControlsVisible) runCatching { rootFocus.requestFocus() }
    }
    fun keyRewind() {
        seekPlayer(dev.asfakul.yumeiro.player.SeekMath.rewind(exoPlayer.currentPosition, SEEK_STEP_MS))
        chrome.isDoubleTapForwardVisible = false; chrome.isDoubleTapRewindVisible = true
        chrome.doubleTapHideJob?.cancel(); chrome.doubleTapHideJob = coroutineScope.launch { delay(700L); chrome.isDoubleTapRewindVisible = false }
    }
    fun keyForward() {
        seekPlayer(dev.asfakul.yumeiro.player.SeekMath.forward(exoPlayer.currentPosition, SEEK_STEP_MS,
            dev.asfakul.yumeiro.player.SeekMath.known(exoPlayer.duration, durationMs)))
        chrome.isDoubleTapRewindVisible = false; chrome.isDoubleTapForwardVisible = true
        chrome.doubleTapHideJob?.cancel(); chrome.doubleTapHideJob = coroutineScope.launch { delay(700L); chrome.isDoubleTapForwardVisible = false }
    }
    fun keyPlayPause() { if (isEnded) replayFromStart() else if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() }
    val onPlayerKey: (androidx.compose.ui.input.key.KeyEvent) -> Boolean = handler@{ e ->
        if (e.type != androidx.compose.ui.input.key.KeyEventType.KeyDown || minimized || hideChrome) return@handler false
        val k = e.key
        val K = androidx.compose.ui.input.key.Key
        // Media keys (remote transport buttons, headset) whatever has focus.
        when (k) {
            K.MediaPlayPause, K.HeadsetHook -> { keyPlayPause(); return@handler true }
            K.MediaPlay -> { if (isEnded) replayFromStart() else exoPlayer.play(); return@handler true }
            K.MediaPause -> { exoPlayer.pause(); return@handler true }
            K.MediaFastForward -> { keyForward(); return@handler true }
            K.MediaRewind -> { keyRewind(); return@handler true }
            K.MediaNext -> { if (nextVideo != null) onNextVideo() else showToast("No next video"); return@handler true }
            K.MediaPrevious -> { if (hasPreviousVideo) onPreviousVideo() else { exoPlayer.seekTo(0L); currentPositionMs = 0L }; return@handler true }
        }
        if (isAnyDialogOpen) return@handler false
        val dpad = k == K.DirectionCenter || k == K.Enter || k == K.NumPadEnter || k == K.DirectionLeft ||
            k == K.DirectionRight || k == K.DirectionUp || k == K.DirectionDown
        if (!dpad) return@handler false
        if (isScreenLocked) {
            chrome.isLockedUnlockPillVisible = true
            coroutineScope.launch { delay(3000L); chrome.isLockedUnlockPillVisible = false }
            return@handler false // let focus reach the unlock button
        }
        keyTick++
        if (!rootFocused) return@handler false // focus is on a control: normal D-pad navigation
        when (k) {
            K.DirectionLeft -> keyRewind()
            K.DirectionRight -> keyForward()
            K.DirectionUp, K.DirectionDown -> { isControlsVisible = true; focusPlayPending = true }
            else -> { keyPlayPause(); isControlsVisible = true; focusPlayPending = true }
        }
        true
    }
    // An error while floating opens the full player so the suggestions are readable.
    LaunchedEffect(playerError, minimized) { if (minimized && playerError != null) onExpand() }
    // R15: the app can move the video to the floating player by itself ("View downloads"). Leave
    // full screen / landscape / screen lock first, or the floating window would keep the rotated,
    // bar-less screen of the full-screen player.
    LaunchedEffect(minimized) {
        if (minimized) { isFullscreen = false; isScreenLocked = false; isControlsVisible = false }
        // TV: back from the floating window is full screen again (no watch-page layout on a TV).
        else if (PlayerOrientationRule.pinnedFullscreen(tvPlayer, minimized)) isFullscreen = true
    }

    val isLandscapeNow = androidx.compose.ui.platform.LocalConfiguration.current.orientation ==
        android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val docked = watchPage != null && !isFullscreen && !hideChrome && !isLandscapeNow
    // The user's own theme (Settings → Appearance) for everything that is not drawn over video.
    val appPalette = dev.asfakul.yumeiro.ui.theme.LocalAppPalette.current ?: dev.asfakul.yumeiro.ui.theme.LocalMtPalette.current
    // Yumeiro v3.5 Cinema & Smart Playback orchestrator (DRC, Mirror Switcher, AOT Buffer Gate, Trakt Scrobble, Series Memory, Watch Together)
    CinemaSessionEffects(
        context = context,
        exoPlayer = exoPlayer,
        videoId = video.id,
        videoTitle = video.title,
        isPlaying = isPlaying,
        isBuffering = isBuffering,
        isEnded = isEnded,
        currentPositionMs = currentPositionMs,
        durationMs = durationMs,
        currentSpeed = currentSpeed,
        onApplySpeed = { spd ->
            currentSpeed = spd
            exoPlayer.playbackParameters = PlaybackParameters(spd)
        },
        onToast = { msg -> showToast(msg) },
    )


    // Status bar sits over the dark player top, so always keep status bar icons light;
    // navigation bar matches the page background beneath the video.
    LaunchedEffect(docked, appPalette.isDark) {
        activity?.window?.let { win ->
            val c = WindowCompat.getInsetsController(win, win.decorView)
            c.isAppearanceLightStatusBars = false
            c.isAppearanceLightNavigationBars = docked && !appPalette.isDark
        }
    }
    Column(
        modifier = modifier
            // BUG-5 TV-2 (run 43908926085, tv-api34): the open player sits over the tab pages in the
            // same window, so D-pad Down from its top row moved focus to home_setup_card behind the
            // video and the remote seemed dead. The open player is a closed focus group; the
            // floating window is not (the page under it stays usable).
            .then(if (!minimized) Modifier
                .focusProperties { onExit = { cancelFocusChange() } }
                .focusGroup() else Modifier)
            .fillMaxSize()
            .graphicsLayer {
                val p = playerBackProgress.coerceIn(0f, 1f)
                if (p > 0f) {
                    val s = 1f - (0.09f * p)
                    scaleX = s; scaleY = s
                    val dir = if (playerBackEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
                    translationX = dir * 28.dp.toPx() * p
                }
            }
            .clip(RoundedCornerShape((26f * playerBackProgress.coerceIn(0f, 1f)).dp))
            .background(if (docked) appPalette.background else Color.Black)
    ) {
    if (docked && !isFullscreen && !hideChrome) {
        // Dark status-bar spacer directly above the 16:9 video (no white PlayerBrandBar, no bottom gesture cutoff).
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black)
                .statusBarsPadding()
        )
    }
    // FINAL-49: the player surface and its controls are a separate composable lambda, not inline in
    // VideoPlayerModalContent. Inline, that one dex method needed 262 registers and R8 (AGP 9.5.1)
    // gave it invalid register types: ART rejected the class and the 1.9.0 player crashed on open
    // (upgrade check 44700731576). scripts/dex_register_budget.py now holds every method under 224.
    val playerSurface: @Composable () -> Unit = {
    val surfaceTransform = remember { dev.asfakul.yumeiro.player.VideoRotation.SurfaceTransform() }
    LaunchedEffect(video.id) {
        // ROT-1: each video starts upright; drop a GPU turn left from the one before.
        if (chrome.rotationFor != null && chrome.rotationFor != video.id) {
            chrome.rotationFor = null
            val hadGpu = dev.asfakul.yumeiro.player.VideoRotation.gpuDegrees != 0
            chrome.rotation = 0
            dev.asfakul.yumeiro.player.VideoRotation.gpuDegrees = 0
            if (hadGpu) applyEngineLevel(exoPlayer, engineHeight, engineUpscale)
        }
    }
    Box(
        modifier = (if (docked) Modifier.fillMaxWidth().aspectRatio(16f / 9f) else Modifier.fillMaxSize())
            .graphicsLayer {
                if (swipeDownPx > 0f) {
                    translationY = swipeDownPx * 0.55f
                    val k = (1f - swipeDownPx / (size.height * 1.6f)).coerceIn(0.82f, 1f)
                    scaleX = k; scaleY = k
                } else if (docked && chrome.swipeUpPx > 0f) {
                    val p = (chrome.swipeUpPx / (size.height * 0.85f).coerceAtLeast(1f)).coerceIn(0f, 1f)
                    translationY = -chrome.swipeUpPx * 0.22f
                    val k = 1f + (0.09f * p)
                    scaleX = k; scaleY = k
                }
            }
            .background(Color.Black)
            .onSizeChanged { playerAreaSize = it }
            .onPreviewKeyEvent(onPlayerKey)
            .onFocusChanged { rootFocused = it.isFocused }
            .focusRequester(rootFocus)
            .focusable()
            .testTag("video_player_root")
    ) {
        if (verticalMode) Box(Modifier.size(1.dp).testTag("video_vertical_mode"))
        // Pure Jetpack Compose Media3 PlayerSurface with true aspect-ratio & resizeMode math
        val useSurface = usesSurfaceRenderer(rotation = chrome.rotation, gpuEnhance = engineHeight != null || engineUpscale)
        val z = if (docked || hideChrome) dev.asfakul.yumeiro.player.VideoZoom.State() else videoZoom
        androidx.compose.foundation.layout.BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds(),
            contentAlignment = Alignment.Center,
        ) {
            val vw = chrome.videoWidth.takeIf { it > 0 } ?: activeVideoFormat?.width?.takeIf { it > 0 } ?: video.width
            val vh = chrome.videoHeight.takeIf { it > 0 } ?: activeVideoFormat?.height?.takeIf { it > 0 } ?: video.height
            val cw = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val ch = constraints.maxHeight.toFloat().coerceAtLeast(1f)
            val density = androidx.compose.ui.platform.LocalDensity.current
            val videoAspect = if (vw > 0 && vh > 0) (vw.toFloat() * chrome.pixelRatio) / vh.toFloat() else (cw / ch)
            val containerAspect = cw / ch

            val surfaceModifier = when (resizeMode) {
                AspectRatioFrameLayout.RESIZE_MODE_FILL -> Modifier.fillMaxSize()
                AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> {
                    val targetW: Float
                    val targetH: Float
                    if (videoAspect > containerAspect) {
                        targetH = ch
                        targetW = ch * videoAspect
                    } else {
                        targetW = cw
                        targetH = cw / videoAspect
                    }
                    with(density) { Modifier.requiredSize(targetW.toDp(), targetH.toDp()) }
                }
                AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH -> {
                    if (vw > 0 && vh > 0) {
                        with(density) { Modifier.requiredSize((vw * chrome.pixelRatio).toDp(), vh.toDp()) }
                    } else {
                        Modifier.fillMaxSize()
                    }
                }
                else -> { // RESIZE_MODE_FIT (letterbox / pillarbox preserving true aspect ratio)
                    val targetW: Float
                    val targetH: Float
                    if (videoAspect > containerAspect) {
                        targetW = cw
                        targetH = cw / videoAspect
                    } else {
                        targetH = ch
                        targetW = ch * videoAspect
                    }
                    with(density) { Modifier.size(targetW.toDp(), targetH.toDp()) }
                }
            }

            androidx.media3.ui.compose.PlayerSurface(
                player = exoPlayer,
                surfaceType = if (useSurface) androidx.media3.ui.compose.SURFACE_TYPE_SURFACE_VIEW else androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW,
                modifier = surfaceModifier
                    .graphicsLayer {
                        scaleX = z.scale
                        scaleY = z.scale
                        translationX = z.offsetX
                        translationY = z.offsetY
                        rotationZ = if (useSurface) 0f else chrome.rotation.toFloat()
                    }
            )
        }

        // Gesture Overlay Layer (handles Taps, Double Taps, Horizontal Scrub, Vertical Brightness & Volume)
        if (!hideChrome) {
            VideoGestureOverlay(
                // Swipe down from the centre: leave fullscreen, or shrink to the floating player.
                onSwipeDown = when {
                    isScreenLocked -> null
                    verticalMode -> when (VerticalMode.swipeDown(hasPreviousVideo, isScreenLocked)) {
                        VerticalMode.Swipe.PREVIOUS -> ({ onPreviousVideo() })
                        VerticalMode.Swipe.LEAVE -> ({ isFullscreen = false })
                        else -> null
                    }
                    isFullscreen -> ({ isFullscreen = false })
                    onMinimize != null -> ({ isControlsVisible = false; onMinimize() })
                    else -> null
                },
                onSwipeDownProgress = { if (!verticalMode) swipeDownPx = it },
                onSwipeUp = when {
                    docked && !isScreenLocked -> ({ chrome.swipeUpPx = 0f; isFullscreen = true })
                    verticalMode && VerticalMode.swipeUp(nextVideo != null, isScreenLocked) == VerticalMode.Swipe.NEXT -> ({ onNextVideo() })
                    else -> null
                },
                onSwipeUpProgress = { if (docked) chrome.swipeUpPx = it },
                disableVolumeBrightness = docked,
                // YouTube style: touch and hold the video, then slide down → picture-in-picture
                // (the in-app floating player where system PiP isn't available).
                onHoldSwipeDown = when {
                    isScreenLocked -> null
                    isPipSupported && activity != null -> ({
                        val w = activeVideoFormat?.width?.takeIf { it > 0 } ?: video.width
                        val h = activeVideoFormat?.height?.takeIf { it > 0 } ?: video.height
                        isControlsVisible = false
                        if (!PipController.enter(activity, w, h, true)) onMinimize?.invoke()
                    })
                    onMinimize != null -> ({ isControlsVisible = false; onMinimize() })
                    else -> null
                },
                onHoldStart = {
                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                    // P-2X: play at 2x while the finger stays down (not for live streams).
                    val boost = holdSpeed.start(currentSpeed, exoPlayer.isCurrentMediaItemLive)
                    if (dev.asfakul.yumeiro.BuildConfig.DEBUG) android.util.Log.d("YuGesture", "hold start speed=$currentSpeed live=${exoPlayer.isCurrentMediaItemLive} -> $boost")
                    boost?.let { exoPlayer.playbackParameters = PlaybackParameters(it); holdBoost = true }
                },
                onHoldEnd = { holdSpeed.end()?.let { exoPlayer.playbackParameters = PlaybackParameters(it) }; holdBoost = false },
                holdEnabled = !isScreenLocked,
                onPinch = if (isScreenLocked || docked) null else ({ zoomBy, pan ->
                    videoZoom = dev.asfakul.yumeiro.player.VideoZoom.step(videoZoom, zoomBy, pan.x, pan.y,
                        playerAreaSize.width.toFloat(), playerAreaSize.height.toFloat())
                    chrome.zoomHintJob?.cancel()
                    chrome.zoomHintVisible = true
                }),
                onPinchEnd = {
                    val before = videoZoom.zoomed
                    videoZoom = dev.asfakul.yumeiro.player.VideoZoom.settle(videoZoom)
                    if (before && !videoZoom.zoomed) haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    chrome.zoomHintJob?.cancel()
                    chrome.zoomHintJob = coroutineScope.launch { delay(900L); chrome.zoomHintVisible = false }
                },
                isScreenLocked = isScreenLocked,
                onSingleTap = {
                    isControlsVisible = !isControlsVisible
                },
                onDoubleTapLeft = {
                    val stepMs = dev.asfakul.yumeiro.player.CinemaPrefs.state.value.doubleTapSeekSec * 1000L
                    seekPlayer((exoPlayer.currentPosition - stepMs).coerceAtLeast(0L))
                    chrome.isDoubleTapForwardVisible = false
                    chrome.isDoubleTapRewindVisible = true
                    chrome.doubleTapHideJob?.cancel()
                    chrome.doubleTapHideJob = coroutineScope.launch {
                        delay(700L)
                        chrome.isDoubleTapRewindVisible = false
                    }
                },
                onDoubleTapRight = {
                    val stepMs = dev.asfakul.yumeiro.player.CinemaPrefs.state.value.doubleTapSeekSec * 1000L
                    val target = dev.asfakul.yumeiro.player.SeekMath.forward(exoPlayer.currentPosition, stepMs,
                        dev.asfakul.yumeiro.player.SeekMath.known(exoPlayer.duration, durationMs))
                    seekPlayer(target)
                    chrome.isDoubleTapRewindVisible = false
                    chrome.isDoubleTapForwardVisible = true
                    chrome.doubleTapHideJob?.cancel()
                    chrome.doubleTapHideJob = coroutineScope.launch {
                        delay(700L)
                        chrome.isDoubleTapForwardVisible = false
                    }
                },
                onDoubleTapCenter = {
                    if (isPlaying) exoPlayer.pause() else exoPlayer.play()
                },
                onScrubStart = {
                    chrome.scrubStartTimeMs = exoPlayer.currentPosition
                    chrome.scrubTargetTimeMs = chrome.scrubStartTimeMs
                    chrome.scrubDeltaMs = 0L
                    chrome.isScrubHUDVisible = true
                },
                onScrubDelta = { deltaX ->
                    // 1 pixel = ~120ms of scrub
                    val deltaMs = (deltaX * 120f).toLong()
                    val newDelta = chrome.scrubDeltaMs + deltaMs
                    val newTarget = dev.asfakul.yumeiro.player.SeekMath.clamp(chrome.scrubStartTimeMs + newDelta,
                        dev.asfakul.yumeiro.player.SeekMath.known(exoPlayer.duration, durationMs))
                    chrome.scrubDeltaMs = newTarget - chrome.scrubStartTimeMs
                    chrome.scrubTargetTimeMs = newTarget
                },
                onScrubCommit = {
                    seekPlayer(chrome.scrubTargetTimeMs)
                },
                onBrightnessDelta = { delta ->
                    val sens = dev.asfakul.yumeiro.player.CinemaPrefs.state.value.gestureSensitivity
                    val newBrightness = (currentBrightness + delta * sens).coerceIn(0.02f, 1.0f)
                    currentBrightness = newBrightness
                    activity?.window?.attributes = activity?.window?.attributes?.apply {
                        screenBrightness = newBrightness
                    }
                    chrome.isBrightnessHUDVisible = true
                },
                onVolumeDelta = { delta ->
                    if (!volumeAccumulator.active) {
                        // Sync with hardware-button changes made since the last swipe.
                        currentVolumeLevel = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                        volumeAccumulator.begin(currentVolumeLevel, boostLevel)
                    }
                    val volSens = dev.asfakul.yumeiro.player.CinemaPrefs.state.value.gestureSensitivity
                    val newVol = volumeAccumulator.add(delta * volSens, currentVolumeLevel)
                    if (newVol != currentVolumeLevel) {
                        currentVolumeLevel = newVol
                        runCatching { audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, newVol, 0) }
                    }
                    val b = volumeAccumulator.boost
                    if (b != boostLevel) {
                        boostLevel = b
                        dev.asfakul.yumeiro.player.VolumeBoost.set(exoPlayer.audioSessionId, b)
                    }
                    chrome.isVolumeHUDVisible = true
                },
                onGestureEnd = {
                    volumeAccumulator.end()
                    coroutineScope.launch {
                        delay(900L)
                        chrome.isBrightnessHUDVisible = false
                        chrome.isVolumeHUDVisible = false
                        chrome.isScrubHUDVisible = false
                    }
                },
                onLockedTap = {
                    chrome.isLockedUnlockPillVisible = true
                    coroutineScope.launch {
                        delay(3000L)
                        chrome.isLockedUnlockPillVisible = false
                    }
                }
            )
        }

        // P-2X: a small "2x" pill while the hold boost is on (fast-forward look, no layout shift).
        androidx.compose.animation.AnimatedVisibility(
            visible = holdBoost && !hideChrome,
            enter = fadeIn(), exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter).padding(top = if (docked) 12.dp else 56.dp),
        ) {
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.6f))
                    .padding(horizontal = 14.dp, vertical = 6.dp).testTag("video_hold_2x"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("2x", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                androidx.compose.foundation.layout.Spacer(Modifier.padding(start = 4.dp))
                Icon(androidx.compose.material.icons.Icons.Default.FastForward, null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }

        // Pinch-to-zoom: live percentage while pinching, and a reset pill while zoomed.
        if (!hideChrome && !docked) {
            androidx.compose.animation.AnimatedVisibility(
                visible = chrome.zoomHintVisible,
                enter = fadeIn(), exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 56.dp),
            ) {
                Text(
                    dev.asfakul.yumeiro.player.VideoZoom.label(videoZoom.scale),
                    color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.6f))
                        .padding(horizontal = 16.dp, vertical = 8.dp).testTag("video_zoom_hint"),
                )
            }
            // ROT-1f: an online player puts its action chips (Source, More, ...) at statusBars + 60 dp in full screen
            // (OnlinePlayerOverlay). The reset pills went at 56 dp, under those chips, so a tap on "Reset rotation"
            // hit "Source" / "More" (device-check 45477633204, shot rot_fs_reset_pill). Below the chips there.
            // Same top inset as that chip row (it uses statusBarsPadding too); elsewhere the pills stay at 56 dp.
            val belowChips = overlay != null && !LocalPlayerDocked.current
            val pillTop = if (belowChips) 104.dp else 56.dp
            val pillInset = if (belowChips) Modifier.statusBarsPadding() else Modifier
            androidx.compose.animation.AnimatedVisibility(
                visible = videoZoom.zoomed && isControlsVisible && !isScreenLocked && !chrome.zoomHintVisible,
                enter = fadeIn(), exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter).then(pillInset).padding(top = pillTop),
            ) {
                Text(
                    "Reset zoom · ${dev.asfakul.yumeiro.player.VideoZoom.label(videoZoom.scale)}",
                    color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.6f))
                        .clickable(role = androidx.compose.ui.semantics.Role.Button) { videoZoom = dev.asfakul.yumeiro.player.VideoZoom.State() }
                        .heightIn(min = 40.dp).padding(horizontal = 16.dp, vertical = 10.dp).testTag("video_zoom_reset"),
                )
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = chrome.rotation != 0 && !videoZoom.zoomed && isControlsVisible && !isScreenLocked,
                enter = fadeIn(), exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter).then(pillInset).padding(top = pillTop),
            ) {
                Text(
                    "Reset rotation · ${dev.asfakul.yumeiro.player.VideoRotation.label(chrome.rotation)}",
                    color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.6f))
                        .clickable(role = androidx.compose.ui.semantics.Role.Button) { rotateVideo(0) }
                        .heightIn(min = 40.dp).padding(horizontal = 16.dp, vertical = 10.dp).testTag("video_rotate_reset"),
                )
            }
        }

        // Live Fetching / Buffering Status Pill (covers both buffering and pause->resume reconnect gap)
        val isFetchingStream = ((wantsPlay && !isPlaying && !isEnded) || isBuffering) && playerError == null
        if (isFetchingStream) {
            androidx.compose.material3.Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xD912151C),
                modifier = Modifier
                    .align(Alignment.Center)
                    .testTag("video_fetching_pill"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = SpotifyGreen,
                        strokeWidth = 2.4.dp,
                    )
                    Text(
                        text = if (isBuffering || !startedOnce) "Fetching stream…" else "Resuming…",
                        color = Color(0xFFF4F6FA),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        // On-screen HUD Overlays
        BrightnessHUD(
            brightness = currentBrightness,
            isVisible = chrome.isBrightnessHUDVisible,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 20.dp, top = 28.dp, bottom = 28.dp)
                .fillMaxHeight(0.62f)
                .heightIn(max = 220.dp)
        )

        VolumeHUD(
            volumeLevel = currentVolumeLevel,
            maxVolume = maxVolume,
            isVisible = chrome.isVolumeHUDVisible,
            boost = if (currentVolumeLevel >= maxVolume) boostLevel else 0f,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 20.dp, top = 28.dp, bottom = 28.dp)
                .fillMaxHeight(0.62f)
                .heightIn(max = 220.dp)
        )

        HdrAwareSubtitleOverlay(
            exoPlayer = exoPlayer,
            isHdr = isHdrFormat(activeVideoFormat),
            hdrSdrClamp = dev.asfakul.yumeiro.player.CinemaPrefs.state.value.hdrSdrSubtitles,
            subtitlesDisabled = isSubtitlesDisabled,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = if (docked) 14.dp else 44.dp),
        )

        ScrubPreviewBubble(
            visible = chrome.isScrubHUDVisible,
            targetPositionMs = chrome.scrubTargetTimeMs,
            deltaMs = chrome.scrubDeltaMs,
            posterUrl = dev.asfakul.yumeiro.online.OnlineSession.state.value?.detail?.posterUrl,
            videoUri = video.uri,
            modifier = Modifier.align(Alignment.Center),
        )

        SkipIntroAndNextPill(
            isSeriesEpisode = dev.asfakul.yumeiro.online.OnlineSession.state.value?.episodes?.size?.let { it > 1 } == true,
            currentPositionMs = currentPositionMs,
            durationMs = durationMs,
            hasNext = nextVideo != null,
            isScreenLocked = isScreenLocked,
            onSkipIntro = { seekPlayer((exoPlayer.currentPosition + 85_000L).coerceAtMost(durationMs.coerceAtLeast(0L))) },
            onNextEpisode = onNextVideo,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = if (docked) 48.dp else 88.dp),
        )

        DoubleTapFeedback(
            isForward = false,
            isVisible = chrome.isDoubleTapRewindVisible,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 64.dp)
        )

        DoubleTapFeedback(
            isForward = true,
            isVisible = chrome.isDoubleTapForwardVisible,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 64.dp)
        )

        // App-wide rule: messages sit at the bottom, never the top. Lifted above the seek bar.
        ToastHUD(
            message = chrome.toastMessage,
            isVisible = chrome.isToastVisible,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = if (isControlsVisible) 132.dp else 40.dp)
        )

        // Locked Unlock Button
        LockedFloatingUnlockButton(
            isVisible = isScreenLocked && chrome.isLockedUnlockPillVisible,
            onUnlock = {
                isScreenLocked = false
                chrome.isLockedUnlockPillVisible = false
                isControlsVisible = true
                showToast("Screen unlocked")
            },
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 24.dp, top = 24.dp)
        )

        // Overlay Playback Controls (fades in/out)
        androidx.compose.animation.AnimatedVisibility(
            visible = isControlsVisible && !isScreenLocked && !hideChrome,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.80f),
                                Color.Black.copy(alpha = 0.20f),
                                Color.Black.copy(alpha = 0.88f)
                            )
                        )
                    )
            ) {
                // Top App Bar
                VideoPlayerTopBar(
                    video = video,
                    currentSpeed = currentSpeed,
                    isPipSupported = isPipSupported && autoPipEnabled,
                    onBackClick = onClose,
                    onAudioTrackClick = { chrome.showAudioTrackDialog = true },
                    onSubtitleClick = { chrome.showSubtitleDialog = true },
                    onSpeedClick = { chrome.showSpeedDialog = true },
                    onSpeedLongClick = {
                        val next = dev.asfakul.yumeiro.player.HoldSpeed.toggle(currentSpeed)
                        currentSpeed = next
                        exoPlayer.playbackParameters = PlaybackParameters(next)
                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        showToast("Speed: ${next}x")
                    },
                    captionsOn = !isSubtitlesDisabled,
                    onCaptionsToggle = { setCaptionsEnabled(isSubtitlesDisabled) },
                    onAspectRatioClick = {
                        val modes = listOf(
                            AspectRatioFrameLayout.RESIZE_MODE_FIT to "Fit",
                            AspectRatioFrameLayout.RESIZE_MODE_ZOOM to "Crop / Fill",
                            AspectRatioFrameLayout.RESIZE_MODE_FILL to "Stretch",
                            AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH to "100% Original",
                        )
                        val curIdx = modes.indexOfFirst { it.first == resizeMode }.coerceAtLeast(0)
                        val next = modes[(curIdx + 1) % modes.size]
                        resizeMode = next.first
                        showToast("Aspect ratio: ${next.second}")
                    },
                    onPipClick = {
                        isControlsVisible = false
                        val w = activeVideoFormat?.width?.takeIf { it > 0 } ?: video.width
                        val h = activeVideoFormat?.height?.takeIf { it > 0 } ?: video.height
                        // A refused request used to do nothing at all; say so instead.
                        val ok = activity?.let { PipController.enter(it, w, h, isPlaying) } == true
                        if (!ok) dev.asfakul.yumeiro.ui.components.AppMessages.error(context, "Picture-in-picture isn't available right now")
                    },
                    onInfoClick = { chrome.showVideoInfoDialog = true },
                    // Round 13: every video has a quality button (tracks, engine-built or the one it has).
                    qualityLabel = run {
                        val h = activeVideoFormat?.let { f -> minOf(f.width, f.height).takeIf { f.width > 0 && f.height > 0 } }
                        when {
                            qualityList.size > 1 -> selectedQuality?.label ?: h?.let { "Auto · ${it}p" } ?: "Auto"
                            altQualities.isNotEmpty() -> altQualities.firstOrNull { it.alt?.current == true }?.label ?: "Quality"
                            h != null -> dev.asfakul.yumeiro.player.QualityEngine.label(dev.asfakul.yumeiro.player.QualityEngine.snap(h))
                            else -> null
                        }
                    },
                    onQualityClick = { chrome.showQualityDialog = true },
                    onLockClick = {
                        isScreenLocked = true
                        isControlsVisible = false
                        chrome.isLockedUnlockPillVisible = true
                        coroutineScope.launch {
                            delay(3000L)
                            chrome.isLockedUnlockPillVisible = false
                        }
                    },
                    modifier = Modifier.align(Alignment.TopCenter),
                    compact = docked,
                    onMinimizeToPip = {
                        isControlsVisible = false
                        if (onMinimize != null) {
                            onMinimize.invoke()
                        } else {
                            val w = activeVideoFormat?.width?.takeIf { it > 0 } ?: video.width
                            val h = activeVideoFormat?.height?.takeIf { it > 0 } ?: video.height
                            activity?.let { PipController.enter(it, w, h, isPlaying) }
                        }
                    },
                    sleepLabel = sleepLabel,
                    onSleepTimerClick = { chrome.showSleepSheet = true },
                    enhanceLabel = enhanceLabel,
                    onEnhanceClick = { chrome.showEnhanceSheet = true },
                    rotationDegrees = chrome.rotation,
                    onRotateClick = { rotateVideo(dev.asfakul.yumeiro.player.VideoRotation.next(chrome.rotation)) },
                    onRotateReset = { rotateVideo(0) },
                    onMoreMenuClick = { overflow ->
                        chrome.moreMenuOverflow = overflow
                        chrome.showMoreMenu = true
                    },
                )

                // Round 13: Settings → Player → Player info overlay ("Stats for nerds").
                val infoOverlay by dev.asfakul.yumeiro.player.VideoPrefs.infoOverlay.collectAsStateWithLifecycle()
                if (infoOverlay && !docked) PlayerInfoOverlay(exoPlayer, video.title, Modifier.align(Alignment.TopStart).padding(start = 16.dp, top = 76.dp))

                // Center playback controls (Rewind, Play/Pause, Forward). Not under an error card:
                // the dimmed buttons showed through it and could take D-pad focus.
                if (playerError == null) VideoPlayerCenterControls(
                    isPlaying = isPlaying,
                    isEnded = isEnded,
                    hasPrevious = hasPreviousVideo,
                    hasNext = nextVideo != null,
                    onPrevious = {
                        if (hasPreviousVideo) onPreviousVideo()
                        else { exoPlayer.seekTo(0L); currentPositionMs = 0L; showToast("Start of the list") }
                    },
                    onNext = {
                        if (nextVideo != null) onNextVideo() else showToast("No next video")
                    },
                    onRewind10s = {
                        seekPlayer(dev.asfakul.yumeiro.player.SeekMath.rewind(exoPlayer.currentPosition, SEEK_STEP_MS))
                    },
                    onPlayPause = {
                        if (isEnded) {
                            replayFromStart()
                        } else if (isPlaying) {
                            exoPlayer.pause()
                        } else {
                            exoPlayer.play()
                        }
                    },
                    onForward10s = {
                        // Was coerceAtMost(durationMs): with the 1L "unknown" placeholder that sent
                        // fast forward back to 0:00. SeekMath only caps at a real duration.
                        val target = dev.asfakul.yumeiro.player.SeekMath.forward(exoPlayer.currentPosition, SEEK_STEP_MS,
                            dev.asfakul.yumeiro.player.SeekMath.known(exoPlayer.duration, durationMs))
                        seekPlayer(target)
                    },
                    modifier = Modifier.align(Alignment.Center),
                    compact = docked,
                    playFocus = playFocus,
                )

                // Bottom Scrubber Bar
                VideoPlayerBottomBar(
                    currentPositionMs = currentPositionMs,
                    durationMs = durationMs,
                    sliderProgress = sliderProgress,
                    isLive = isLiveStream,
                    isLoading = isBuffering || resolving,
                    isUserSeeking = isUserSeeking,
                    onSeekProgressChange = { newProgress ->
                        isUserSeeking = true
                        sliderProgress = newProgress
                    },
                    isFullscreen = isFullscreen,
                    onToggleFullscreen = { isFullscreen = !isFullscreen },
                    showFullscreenButton = !tvPlayer,
                    onSeekProgressFinish = {
                        val seekPos = dev.asfakul.yumeiro.player.SeekMath.positionFor(sliderProgress,
                            dev.asfakul.yumeiro.player.SeekMath.known(exoPlayer.duration, durationMs))
                        if (seekPos != null) seekPlayer(seekPos)
                        isUserSeeking = false
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                        .trackWindowTop { seekBarTopPx = it },
                    compact = docked,
                )
            }
        }

        // Resume notice: centered, fully opaque, drawn above the controls overlay and lifted
        // over the seek bar while controls are visible so nothing overlaps or dims it.
        if (showResumePill && !isScreenLocked && !hideChrome) {
            val pillBottom by androidx.compose.animation.core.animateDpAsState(
                if (isControlsVisible) 132.dp else 40.dp, label = "resumePillLift"
            )
            ResumePill(
                playbackPositionMs = video.playbackPositionMs,
                onRestart = {
                    exoPlayer.seekTo(0L)
                    currentPositionMs = 0L
                    showResumePill = false
                    showToast("Restarted from beginning")
                },
                onDismiss = { showResumePill = false },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = pillBottom, start = 16.dp, end = 16.dp)
            )
        }

        SkipIntroPill(
            videoId = video.id,
            videoTitle = video.title,
            visible = !minimized && !isScreenLocked && !hideChrome,
            isControlsVisible = isControlsVisible,
            currentPositionMs = currentPositionMs,
            durationMs = durationMs,
            onSkip = {
                exoPlayer.seekTo((exoPlayer.currentPosition + 85_000L).coerceAtMost(durationMs - 1_000L))
                showToast("Skipped intro (+85s)")
            },
        )

        val handle = remember(lease) {
            PlayerHandle(positionMs = { exoPlayer.currentPosition }, durationMs = { exoPlayer.duration.takeIf { it > 0 } ?: 0L }, seekTo = { exoPlayer.seekTo(it) }, pause = { exoPlayer.pause() }, selectAudio = { k -> selectAudioByKey(k) })
        }
        androidx.compose.runtime.CompositionLocalProvider(LocalPlayerDocked provides docked) {
            overlay?.invoke(this, isControlsVisible && !isScreenLocked && !hideChrome, handle)
        }

        if (minimized) {
            FloatingPlayerChrome(
                isPlaying = isPlaying,
                progress = if (durationMs > 1L) (currentPositionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f,
                onExpand = onExpand,
                onPlayPause = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() },
                onClose = onClose,
            )
        }

        // Up next countdown after the video finishes
        if (isEnded && nextVideo != null && autoNextCountdown > 0 && !isScreenLocked && !hideChrome) {
            UpNextCard(
                next = nextVideo,
                secondsLeft = autoNextCountdown,
                onPlayNow = { autoNextCountdown = -1; onNextVideo() },
                onCancel = { autoNextCancelled = true },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 132.dp, start = 16.dp, end = 16.dp)
            )
        }

        // Unsupported Format / Playback Error Banner
        playerError?.let { err ->
            PlaybackErrorOverlay(
                errorMessage = err,
                onRetry = {
                    clearErrorCard()
                    recovery.onStablePlayback() // a manual retry gets a fresh retry budget
                    val pos = exoPlayer.currentPosition
                    if (exoPlayer.mediaItemCount == 0) {
                        resolveAndPlay(originalRequest, video.playbackPositionMs, thorough = true)
                    } else {
                        exoPlayer.prepare()
                        exoPlayer.seekTo(pos)
                        exoPlayer.play()
                    }
                },
                onClose = onClose,
                onNextVideo = if (nextVideo != null) onNextVideo else null,
                modifier = Modifier.align(Alignment.Center),
                title = errorTitle ?: "Can't play this video",
                detail = errorDetail,
                actionLabel = errorAction?.first,
                onAction = errorAction?.second,
                showRetry = errorCanRetry,
            )
        }

        // Round 9: the pickers follow the user's theme (light or dark) instead of a fixed dark
        // sheet, so the player's popups match the rest of the app.
        VideoPlayerMoreAndCastHost(
            chrome = chrome,
            video = video,
            exoPlayer = exoPlayer,
            context = context,
            activity = activity,
            coroutineScope = coroutineScope,
            activeVideoFormat = activeVideoFormat,
            qualityList = qualityList,
            selectedQuality = selectedQuality,
            altQualities = altQualities,
            currentSpeed = currentSpeed,
            isSubtitlesDisabled = isSubtitlesDisabled,
            sleepLabel = sleepLabel,
            enhanceLabel = enhanceLabel,
            resizeMode = resizeMode,
            isPlaying = isPlaying,
            boostLevel = boostLevel,
            showCastSheet = showCastSheet,
            onSetCaptionsEnabled = { setCaptionsEnabled(it) },
            onSetResizeMode = { resizeMode = it },
            onHideControls = { isControlsVisible = false },
            onLockScreen = { isScreenLocked = true; isControlsVisible = false },
            onRotateVideo = { rotateVideo(it) },
            onShowCastSheet = { showCastSheet = it },
            onSetBoostLevel = { boostLevel = it },
            onApplySubtitleDelay = { applySubtitleDelay(it) },
            onToast = { showToast(it) },
        )
        dev.asfakul.yumeiro.ui.theme.AppThemeLayer {
        VideoPlayerQualityDialogHost(
            chrome = chrome,
            exoPlayer = exoPlayer,
            qualityList = qualityList,
            selectedQuality = selectedQuality,
            altQualities = altQualities,
            activeVideoFormat = activeVideoFormat,
            engineHeight = engineHeight,
            onSetEngine = { h, u -> engineHeight = h; engineUpscale = u },
            onSelectQuality = { selectedQuality = it },
            onSwitchToAlt = { alt, pos -> switchToAlt(alt, pos) },
            onToast = { showToast(it) },
        )

        VideoPlayerSecondaryDialogsHost(
            chrome = chrome,
            video = video,
            exoPlayer = exoPlayer,
            currentSpeed = currentSpeed,
            audioTracksList = audioTracksList,
            subtitleTracksList = subtitleTracksList,
            isSubtitlesDisabled = isSubtitlesDisabled,
            externalSubtitleName = externalSubtitleName,
            subtitleDelayMs = subtitleDelayMs,
            activeVideoFormat = activeVideoFormat,
            activeAudioFormat = activeAudioFormat,
            isNetworkStream = isNetworkStream,
            healthMonitor = healthMonitor,
            onSetSpeed = { speed -> currentSpeed = speed; exoPlayer.playbackParameters = PlaybackParameters(speed) },
            onSwitchAudio = { g, t -> switchAudio(g, t) },
            onPickExternalSub = { subtitlePickerLauncher.launch(arrayOf("*/*", "text/plain", "application/x-subrip", "text/vtt")) },
            onSetSubtitlesDisabled = { isSubtitlesDisabled = it },
            onSetSubtitleDelay = { d -> subtitleDelayMs = d; applySubtitleDelay(d) },
            onAddExternalSubtitle = { uri, mime, lang, lbl -> addExternalSubtitle(uri, mime, lang, lbl) },
            onToast = { showToast(it) },
        )
        }
    }
    }
    playerSurface()
    if (docked) {
        val dockHandle = remember(lease) {
            PlayerHandle(positionMs = { exoPlayer.currentPosition }, durationMs = { exoPlayer.duration.takeIf { it > 0 } ?: 0L }, seekTo = { exoPlayer.seekTo(it) }, pause = { exoPlayer.pause() }, selectAudio = { k -> selectAudioByKey(k) })
        }
        Box(Modifier.fillMaxWidth().weight(1f).background(appPalette.background).testTag("watch_page")) {
            VerticalAmbientGlow(
                enabled = dev.asfakul.yumeiro.player.CinemaPrefs.state.value.ambientModeVertical,
                docked = docked,
                posterUrl = dev.asfakul.yumeiro.online.OnlineSession.state.value?.detail?.posterUrl,
                seedKey = video.id,
                pageBg = appPalette.background,
                modifier = Modifier.align(Alignment.TopCenter),
            )
            dev.asfakul.yumeiro.ui.theme.AppThemeLayer {
                Column(Modifier.fillMaxSize()) { watchPage?.invoke(this, dockHandle) }
            }
        }
    }
    }
}


@Composable
private fun VideoPlayerSystemEffects(
    context: Context,
    activity: Activity?,
    videoUri: String,
    videoTitle: String,
    isFullscreen: Boolean,
    isInPipMode: Boolean,
    isTablet: Boolean,
    tvPlayer: Boolean,
    activeVideoFormat: Format?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    wantsPlay: Boolean,
    isEnded: Boolean,
    backgroundPlayEnabled: Boolean,
    onPipChanged: (Boolean) -> Unit,
) {
    DisposableEffect(Unit) {
        val originalOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        val originalBrightness = activity?.window?.attributes?.screenBrightness ?: -1.0f
        val originalLightStatusBars = activity?.window?.let { win ->
            WindowCompat.getInsetsController(win, win.decorView).isAppearanceLightStatusBars
        } ?: false
        activity?.window?.let { win ->
            WindowCompat.getInsetsController(win, win.decorView).isAppearanceLightStatusBars = false
        }
        val compActivity = activity as? ComponentActivity
        val pipListener = Consumer<PictureInPictureModeChangedInfo> { info ->
            onPipChanged(info.isInPictureInPictureMode)
            PipController.inPip.value = info.isInPictureInPictureMode
        }
        compActivity?.addOnPictureInPictureModeChangedListener(pipListener)
        onDispose {
            compActivity?.removeOnPictureInPictureModeChangedListener(pipListener)
            PipController.inPip.value = false
            activity?.requestedOrientation = originalOrientation
            activity?.window?.let { win ->
                val insetsController = WindowCompat.getInsetsController(win, win.decorView)
                insetsController.show(WindowInsetsCompat.Type.systemBars())
                insetsController.isAppearanceLightStatusBars = originalLightStatusBars
                win.attributes = win.attributes.apply { screenBrightness = originalBrightness }
            }
        }
    }

    LaunchedEffect(isFullscreen, isInPipMode) {
        if (isInPipMode) return@LaunchedEffect
        val act = activity ?: return@LaunchedEffect
        val win = act.window
        val insetsController = WindowCompat.getInsetsController(win, win.decorView)
        runCatching {
            if (isFullscreen) {
                val format = activeVideoFormat
                val isVerticalVideo = format != null && format.height > format.width && format.width > 0
                PlayerOrientationRule.request(tvPlayer, fullscreen = true, verticalVideo = isVerticalVideo, tablet = isTablet).let { o -> if (act.requestedOrientation != o) act.requestedOrientation = o }
                insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                insetsController.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                PlayerOrientationRule.request(tvPlayer, fullscreen = false, verticalVideo = false, tablet = isTablet).let { o -> if (act.requestedOrientation != o) act.requestedOrientation = o }
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    val hostView = androidx.compose.ui.platform.LocalView.current
    val keepAwake = dev.asfakul.yumeiro.player.ScreenWake.shouldKeepOn(isPlaying, isBuffering, wantsPlay, isEnded)
    val isHdrStream = androidx.media3.common.ColorInfo.isTransferHdr(activeVideoFormat?.colorInfo)
    val videoFps = activeVideoFormat?.frameRate?.takeIf { it > 10f && it <= 120f } ?: 0f
    LaunchedEffect(isHdrStream, videoFps, activity) {
        dev.asfakul.yumeiro.player.PlaybackDiagnostics.update { it.copy(isHdr = isHdrStream) }
        if (activity != null) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                activity.window.colorMode = if (isHdrStream) android.content.pm.ActivityInfo.COLOR_MODE_HDR else android.content.pm.ActivityInfo.COLOR_MODE_DEFAULT
            }
            if (videoFps > 10f) {
                val lp = activity.window.attributes
                if (lp.preferredRefreshRate != videoFps) {
                    lp.preferredRefreshRate = videoFps
                    activity.window.attributes = lp
                }
            }
        }
    }

    val aotEnabledPref by dev.asfakul.yumeiro.online.download.DownloaderPrefs.aotEnabled.collectAsStateWithLifecycle()
    LaunchedEffect(videoUri, aotEnabledPref) {
        dev.asfakul.yumeiro.online.download.DownloaderPrefs.init(context.applicationContext)
        if (aotEnabledPref) {
            val req = dev.asfakul.yumeiro.stream.StreamRepository.requestFor(videoUri)
            dev.asfakul.yumeiro.stream.AotStreamEngine.start(context.applicationContext, videoUri, req?.requestHeaders().orEmpty(), title = videoTitle)
            dev.asfakul.yumeiro.stream.AotStreamEngine.setBackgroundMode(context.applicationContext, false)
        } else {
            dev.asfakul.yumeiro.stream.AotStreamEngine.stop()
        }
    }

    DisposableEffect(activity) {
        onDispose {
            if (dev.asfakul.yumeiro.stream.AotStreamEngine.state.value.active) {
                if (backgroundPlayEnabled) {
                    dev.asfakul.yumeiro.stream.AotStreamEngine.setBackgroundMode(context.applicationContext, true)
                } else {
                    dev.asfakul.yumeiro.stream.AotStreamEngine.stop()
                }
            }
            if (activity != null) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    activity.window.colorMode = android.content.pm.ActivityInfo.COLOR_MODE_DEFAULT
                }
                val lp = activity.window.attributes
                if (lp.preferredRefreshRate != 0f) {
                    lp.preferredRefreshRate = 0f
                    activity.window.attributes = lp
                }
            }
        }
    }
    DisposableEffect(hostView, keepAwake) {
        hostView.keepScreenOn = keepAwake
        onDispose { hostView.keepScreenOn = false }
    }
}

@Composable
private fun VideoPlayerRuntimeEffects(
    lease: dev.asfakul.yumeiro.player.PlaybackSession.Lease,
    exoPlayer: androidx.media3.exoplayer.ExoPlayer,
    videoId: String,
    videoResumeMs: Long,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isUserSeeking: Boolean,
    isControlsVisible: Boolean,
    isAnyDialogOpen: Boolean,
    isScreenLocked: Boolean,
    isEnded: Boolean,
    playerError: String?,
    hasNextVideo: Boolean,
    nextVideoId: String?,
    autoNextCancelled: Boolean,
    autoNextOn: Boolean,
    showResumePill: Boolean,
    keyTick: Int,
    durationMs: Long,
    pendingSeekMs: Long?,
    pendingSeekAt: Long,
    onSetDuration: (Long) -> Unit,
    onSetPosition: (Long) -> Unit,
    onClearPendingSeek: () -> Unit,
    onProgressUpdate: (String, Long, Long) -> Unit,
    onHideControls: () -> Unit,
    onShowControls: () -> Unit,
    onHideResumePill: () -> Unit,
    onSetAutoNextCountdown: (Int) -> Unit,
    onNextVideo: () -> Unit,
    onFatalError: ((Long) -> Boolean)?,
    onBlackFrameRecover: (PlaybackException) -> Unit,
) {
    val blackWatch = remember(lease) { dev.asfakul.yumeiro.player.BlackFrameWatchdog() }
    LaunchedEffect(lease, isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        while (true) {
            delay(1_000L)
            val counters = exoPlayer.videoDecoderCounters
            counters?.ensureUpdated()
            val action = blackWatch.observe(
                positionMs = exoPlayer.currentPosition,
                renderedFrames = counters?.renderedOutputBufferCount?.toLong() ?: -1L,
                hasVideo = exoPlayer.videoFormat != null && counters != null,
                playing = exoPlayer.isPlaying,
            )
            when (action) {
                dev.asfakul.yumeiro.player.BlackFrameWatchdog.Action.NUDGE -> {
                    android.util.Log.i("VideoPlayer", "No video frames while playing: flushing decoder")
                    exoPlayer.seekTo(exoPlayer.currentPosition)
                }
                dev.asfakul.yumeiro.player.BlackFrameWatchdog.Action.FAIL -> {
                    android.util.Log.w("VideoPlayer", "Video stayed black: trying another source")
                    val pos = exoPlayer.currentPosition
                    if (onFatalError?.invoke(pos) != true) {
                        onBlackFrameRecover(PlaybackException("The picture stopped (black screen)", null, PlaybackException.ERROR_CODE_DECODING_FAILED))
                    }
                }
                dev.asfakul.yumeiro.player.BlackFrameWatchdog.Action.NONE -> Unit
            }
        }
    }

    LaunchedEffect(isPlaying, isUserSeeking) {
        var ticks = 0
        while (true) {
            if (exoPlayer.duration > 0 && exoPlayer.duration != durationMs) onSetDuration(exoPlayer.duration)
            if (isPlaying && !isUserSeeking) {
                val now = System.currentTimeMillis()
                val pos = exoPlayer.currentPosition
                val disp = dev.asfakul.yumeiro.player.SeekMath.displayed(pos, pendingSeekMs, pendingSeekAt, now)
                onSetPosition(disp)
                if (dev.asfakul.yumeiro.player.SeekMath.settled(pos, pendingSeekMs, pendingSeekAt, now)) onClearPendingSeek()
                val dur = if (exoPlayer.duration > 0) exoPlayer.duration else durationMs
                if (exoPlayer.duration > 0) onSetDuration(exoPlayer.duration)
                if (++ticks % 20 == 0) onProgressUpdate(videoId, disp, dur)
                if (ticks % 4 == 0) {
                    val ahead = (exoPlayer.bufferedPosition - exoPlayer.currentPosition).coerceAtLeast(0L)
                    dev.asfakul.yumeiro.player.PlaybackDiagnostics.update { it.copy(bufferedAheadMs = ahead, positionMs = pos) }
                }
            }
            delay(dev.asfakul.yumeiro.player.HeatGuard.interval(if (isControlsVisible) 250L else 1_000L))
        }
    }

    val inputModeManager = androidx.compose.ui.platform.LocalInputModeManager.current
    val keyDriven = inputModeManager.inputMode == androidx.compose.ui.input.InputMode.Keyboard
    LaunchedEffect(isControlsVisible, isPlaying, isAnyDialogOpen, isScreenLocked, keyTick) {
        if (isControlsVisible && isPlaying && !isAnyDialogOpen && !isScreenLocked) {
            delay(if (keyDriven) 5000L else 3500L)
            onHideControls()
        }
    }

    val currentOnNextVideo by rememberUpdatedState(onNextVideo)
    LaunchedEffect(isEnded) { if (isEnded) { onShowControls(); onHideResumePill() } }
    LaunchedEffect(isEnded, nextVideoId, autoNextCancelled, autoNextOn) {
        if (isEnded && hasNextVideo && !autoNextCancelled && autoNextOn) {
            for (sec in 3 downTo 1) {
                onSetAutoNextCountdown(sec)
                delay(1000L)
            }
            onSetAutoNextCountdown(-1)
            currentOnNextVideo()
        } else {
            onSetAutoNextCountdown(-1)
        }
    }

    LaunchedEffect(showResumePill) {
        if (showResumePill) {
            delay(6000L)
            onHideResumePill()
        }
    }

    // Fast 6.5s 0-byte / 8s buffered silent-stall failover watchdog
    LaunchedEffect(videoId, isBuffering, playerError, isEnded) {
        if (isBuffering && onFatalError != null && playerError == null && !isEnded) {
            val startPos = exoPlayer.currentPosition
            val zeroBuffered = exoPlayer.bufferedPosition <= startPos + 500L
            delay(if (zeroBuffered) 6_500L else 8_000L)
            val aotFlowing = dev.asfakul.yumeiro.stream.AotStreamEngine.state.value.isActivelyFlowing
            val stillZero = exoPlayer.bufferedPosition <= startPos + 500L
            if ((!aotFlowing || stillZero) && exoPlayer.playbackState == Player.STATE_BUFFERING && exoPlayer.currentPosition == startPos) {
                onFatalError(startPos.coerceAtLeast(videoResumeMs))
            }
        }
    }
}

@Composable
private fun BoxScope.SkipIntroPill(
    videoId: String,
    videoTitle: String,
    visible: Boolean,
    isControlsVisible: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    onSkip: () -> Unit,
) {
    var skipIntroDismissed by remember(videoId) { mutableStateOf(false) }
    val isEpisodic = remember(videoTitle) {
        Regex("""(?:S\d+\s*E\d+|Episode\s*\d+|Ep\.?\s*\d+)""", RegexOption.IGNORE_CASE).containsMatchIn(videoTitle)
    }
    if (isEpisodic && !skipIntroDismissed && visible && currentPositionMs in 10_000L..360_000L && durationMs > 420_000L) {
        Surface(
            onClick = {
                skipIntroDismissed = true
                onSkip()
            },
            shape = RoundedCornerShape(999.dp),
            color = Color.Black.copy(alpha = 0.72f),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = if (isControlsVisible) 132.dp else 40.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Default.FastForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Text("Skip Intro +85s", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
        }
    }
}

@Composable
private fun VideoPlayerQualityDialogHost(
    chrome: PlayerChromeState,
    exoPlayer: androidx.media3.exoplayer.ExoPlayer,
    qualityList: List<QualityOption>,
    selectedQuality: QualityOption?,
    altQualities: List<QualityOption>,
    activeVideoFormat: Format?,
    engineHeight: Int?,
    onSetEngine: (Int?, Boolean) -> Unit,
    onSelectQuality: (QualityOption?) -> Unit,
    onSwitchToAlt: (dev.asfakul.yumeiro.player.QualityEngine.Alt, Long) -> Unit,
    onToast: (String) -> Unit,
) {
    if (chrome.showQualityDialog && qualityList.size <= 1) {
        val h = activeVideoFormat?.let { f -> minOf(f.width, f.height).takeIf { f.width > 0 && f.height > 0 } }
        val only = h?.let { listOf(QualityOption(dev.asfakul.yumeiro.player.QualityEngine.label(dev.asfakul.yumeiro.player.QualityEngine.snap(it)), -1, -1, it, activeVideoFormat?.bitrate ?: 0, note = "The quality this stream has")) }.orEmpty()
        QualityDialog(
            options = altQualities.ifEmpty { only },
            selected = null,
            autoLabel = null,
            footer = when {
                altQualities.any { it.alt?.engineHeight != null } -> "This source sends one quality. Yumeiro renders the other levels from it on your GPU."
                altQualities.isEmpty() -> "Quality options appear when the first frame is shown."
                else -> null
            },
            onSelect = { option ->
                val alt = option?.alt ?: return@QualityDialog
                if (alt.current) return@QualityDialog
                val pos = exoPlayer.currentPosition
                if (alt.engineHeight != null || (engineHeight != null && alt.note == "Original from the source")) {
                    applyEngineLevel(exoPlayer, alt.engineHeight, alt.upscale)
                    onSetEngine(alt.engineHeight, alt.upscale)
                    onToast("Quality: ${alt.label}")
                    return@QualityDialog
                }
                onSwitchToAlt(alt, pos)
            },
            onDismiss = { chrome.showQualityDialog = false },
        )
    }
    if (chrome.showQualityDialog && qualityList.size > 1) {
        val extras = dev.asfakul.yumeiro.player.QualityEngine.extraHeights(qualityList.filter { it.playable }.map { it.height }, altQualities.mapNotNull { it.alt })
            .map { a -> QualityOption(a.label, -1, -1, a.height, 0, alt = a, note = a.note ?: "Another stream of this video") }
        QualityDialog(
            options = (qualityList.filterNot { q -> !q.playable && extras.any { it.label == q.label } } + extras).sortedByDescending { it.height },
            selected = selectedQuality,
            autoLabel = "Auto",
            onSelect = { option ->
                option?.alt?.let { alt -> if (!alt.current) onSwitchToAlt(alt, exoPlayer.currentPosition); return@QualityDialog }
                if (option != null && !option.playable) return@QualityDialog
                val builder = exoPlayer.trackSelectionParameters.buildUpon()
                    .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                    .setMaxVideoBitrate(Int.MAX_VALUE)
                val group = option?.let { exoPlayer.currentTracks.groups.getOrNull(it.groupIndex) }
                if (option != null && group != null) {
                    builder.setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex))
                }
                exoPlayer.trackSelectionParameters = builder.build()
                val nextSelected = if (group != null) option else null
                onSelectQuality(nextSelected)
                onToast("Quality: ${nextSelected?.label ?: "Auto"}")
            },
            onDismiss = { chrome.showQualityDialog = false },
        )
    }
}

@Composable
private fun VideoPlayerMoreAndCastHost(
    chrome: PlayerChromeState,
    video: VideoItem,
    exoPlayer: ExoPlayer,
    context: Context,
    activity: Activity?,
    coroutineScope: CoroutineScope,
    activeVideoFormat: androidx.media3.common.Format?,
    qualityList: List<QualityOption>,
    selectedQuality: QualityOption?,
    altQualities: List<QualityOption>,
    currentSpeed: Float,
    isSubtitlesDisabled: Boolean,
    sleepLabel: String?,
    enhanceLabel: String?,
    resizeMode: Int,
    isPlaying: Boolean,
    boostLevel: Float,
    showCastSheet: Boolean,
    onSetCaptionsEnabled: (Boolean) -> Unit,
    onSetResizeMode: (Int) -> Unit,
    onHideControls: () -> Unit,
    onLockScreen: () -> Unit,
    onRotateVideo: (Int) -> Unit,
    onShowCastSheet: (Boolean) -> Unit,
    onSetBoostLevel: (Float) -> Unit,
    onApplySubtitleDelay: (Long) -> Unit,
    onToast: (String) -> Unit,
) {
    if (chrome.showMoreMenu) {
        val moreQualityLabel = run {
            val h = activeVideoFormat?.let { f -> minOf(f.width, f.height).takeIf { f.width > 0 && f.height > 0 } }
            when {
                qualityList.size > 1 -> selectedQuality?.label ?: h?.let { "Auto · ${it}p" } ?: "Auto"
                altQualities.isNotEmpty() -> altQualities.firstOrNull { it.alt?.current == true }?.label ?: "Quality"
                h != null -> dev.asfakul.yumeiro.player.QualityEngine.label(dev.asfakul.yumeiro.player.QualityEngine.snap(h))
                else -> null
            }
        }
        VideoPlayerMoreMenuSheet(
            overflow = chrome.moreMenuOverflow,
            qualityLabel = moreQualityLabel,
            currentSpeed = currentSpeed,
            captionsOn = !isSubtitlesDisabled,
            sleepLabel = sleepLabel,
            onDismiss = { chrome.showMoreMenu = false },
            onQualityClick = { chrome.showQualityDialog = true },
            onAudioTrackClick = { chrome.showAudioTrackDialog = true },
            onCaptionsToggle = { onSetCaptionsEnabled(isSubtitlesDisabled) },
            onSubtitleClick = { chrome.showSubtitleDialog = true },
            onSpeedClick = { chrome.showSpeedDialog = true },
            onAspectRatioClick = {
                val modes = listOf(
                    AspectRatioFrameLayout.RESIZE_MODE_FIT to "Fit",
                    AspectRatioFrameLayout.RESIZE_MODE_ZOOM to "Crop / Fill",
                    AspectRatioFrameLayout.RESIZE_MODE_FILL to "Stretch",
                    AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH to "100% Original",
                )
                val curIdx = modes.indexOfFirst { it.first == resizeMode }.coerceAtLeast(0)
                val next = modes[(curIdx + 1) % modes.size]
                onSetResizeMode(next.first)
                onToast("Aspect ratio: ${next.second}")
            },
            onPipClick = {
                onHideControls()
                val w = activeVideoFormat?.width?.takeIf { it > 0 } ?: video.width
                val h = activeVideoFormat?.height?.takeIf { it > 0 } ?: video.height
                val ok = activity?.let { PipController.enter(it, w, h, isPlaying) } == true
                if (!ok) dev.asfakul.yumeiro.ui.components.AppMessages.error(context, "Picture-in-picture isn't available right now")
            },
            onInfoClick = { chrome.showVideoInfoDialog = true },
            onLockClick = {
                onLockScreen()
                chrome.isLockedUnlockPillVisible = true
                coroutineScope.launch {
                    delay(3000L)
                    chrome.isLockedUnlockPillVisible = false
                }
            },
            onSleepTimerClick = { chrome.showSleepSheet = true },
            enhanceLabel = enhanceLabel,
            onEnhanceClick = { chrome.showEnhanceSheet = true },
            rotationDegrees = chrome.rotation,
            onRotateClick = { onRotateVideo(dev.asfakul.yumeiro.player.VideoRotation.next(chrome.rotation)) },
            onRotateReset = { onRotateVideo(0) },
            onCastClick = { onShowCastSheet(true) },
            dialogueBoostOn = boostLevel > 0.05f,
            onDialogueBoostToggle = {
                val nextBoost = if (boostLevel > 0.05f) 0f else 0.45f
                onSetBoostLevel(nextBoost)
                onToast(if (nextBoost > 0f) "Dialogue boost on (+45%)" else "Dialogue boost off")
            },
            nightModeOn = dev.asfakul.yumeiro.player.CinemaPrefs.state.value.nightModeDrc,
            onNightModeToggle = {
                val next = !dev.asfakul.yumeiro.player.CinemaPrefs.state.value.nightModeDrc
                dev.asfakul.yumeiro.player.CinemaPrefs.update(context) { it.copy(nightModeDrc = next) }
                onToast(if (next) "Smart Night Mode (DRC) on" else "Smart Night Mode off")
            },
            ambientVerticalOn = dev.asfakul.yumeiro.player.CinemaPrefs.state.value.ambientModeVertical,
            onAmbientVerticalToggle = {
                val next = !dev.asfakul.yumeiro.player.CinemaPrefs.state.value.ambientModeVertical
                dev.asfakul.yumeiro.player.CinemaPrefs.update(context) { it.copy(ambientModeVertical = next) }
                onToast(if (next) "Vertical Ambient Mode on" else "Vertical Ambient Mode off")
            },
            subtitleDelayMs = dev.asfakul.yumeiro.player.CinemaPrefs.state.value.subtitleDelayMs,
            onSubtitleDelayNudge = { delta ->
                val nextDelay = if (delta == 0L) 0L else dev.asfakul.yumeiro.player.CinemaPrefs.state.value.subtitleDelayMs + delta
                dev.asfakul.yumeiro.player.CinemaPrefs.update(context) { it.copy(subtitleDelayMs = nextDelay) }
                onApplySubtitleDelay(nextDelay)
                onToast("Subtitle sync: %+.2fs".format(nextDelay / 1000.0))
            },
        )
    }
    if (showCastSheet) {
        val onlineNow = dev.asfakul.yumeiro.online.OnlineSession.state.value
        val req = dev.asfakul.yumeiro.stream.StreamRepository.requestFor(video.uri)
        DlnaCastSheet(
            title = onlineNow?.title ?: video.title,
            activeStreamUrl = video.uri,
            activeHeaders = req?.requestHeaders().orEmpty(),
            currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L),
            mirrors = onlineNow?.links.orEmpty(),
            activeMirrorIndex = onlineNow?.linkIndex ?: 0,
            onDismiss = { onShowCastSheet(false) },
        )
    }
}


@Composable
private fun VideoPlayerSecondaryDialogsHost(
    chrome: PlayerChromeState,
    video: VideoItem,
    exoPlayer: ExoPlayer,
    currentSpeed: Float,
    audioTracksList: List<AudioTrackInfo>,
    subtitleTracksList: List<SubtitleTrackInfo>,
    isSubtitlesDisabled: Boolean,
    externalSubtitleName: String?,
    subtitleDelayMs: Long,
    activeVideoFormat: androidx.media3.common.Format?,
    activeAudioFormat: androidx.media3.common.Format?,
    isNetworkStream: Boolean,
    healthMonitor: dev.asfakul.yumeiro.player.PlaybackHealthMonitor,
    onSetSpeed: (Float) -> Unit,
    onSwitchAudio: (Int, Int) -> Unit,
    onPickExternalSub: () -> Unit,
    onSetSubtitlesDisabled: (Boolean) -> Unit,
    onSetSubtitleDelay: (Long) -> Unit,
    onAddExternalSubtitle: (Uri, String, String, String) -> Unit,
    onToast: (String) -> Unit,
) {
    if (chrome.showSpeedDialog) {
        PlaybackSpeedDialog(
            currentSpeed = currentSpeed,
            onSpeedSelect = { speed ->
                onSetSpeed(speed)
                onToast("Speed: ${speed}x")
            },
            onDismiss = { chrome.showSpeedDialog = false },
        )
    }
    if (chrome.showAudioTrackDialog) {
        AudioTrackDialog(
            audioTracks = audioTracksList,
            onSelectTrack = { groupIndex, trackIndex -> onSwitchAudio(groupIndex, trackIndex) },
            onDismiss = { chrome.showAudioTrackDialog = false },
        )
    }
    if (chrome.showSubtitleDialog) {
        SubtitleOptionsDialog(
            subtitleTracks = subtitleTracksList,
            isSubtitlesDisabled = isSubtitlesDisabled,
            externalSubtitleName = externalSubtitleName,
            subtitleDelayMs = subtitleDelayMs,
            onPickExternalFile = onPickExternalSub,
            onSearchOnline = {
                chrome.showSubtitleDialog = false
                chrome.showOnlineSubtitleDialog = true
            },
            onSelectInternalTrack = { groupIndex, trackIndex ->
                onSetSubtitlesDisabled(false)
                val tracks = exoPlayer.currentTracks
                if (groupIndex in 0 until tracks.groups.size) {
                    val group = tracks.groups[groupIndex]
                    val override = TrackSelectionOverride(group.mediaTrackGroup, trackIndex)
                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                        .buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                        .setOverrideForType(override)
                        .build()
                    onToast("Selected subtitle track")
                }
            },
            onDisableSubtitles = {
                onSetSubtitlesDisabled(true)
                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                    .buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .build()
                onToast("Subtitles turned off")
            },
            moreFromSource = emptyList(),
            onAdjustDelay = { newDelayMs ->
                onSetSubtitleDelay(newDelayMs)
                onToast("Subtitle delay: ${if (newDelayMs >= 0) "+$newDelayMs" else "$newDelayMs"} ms")
            },
            onOpenStyle = { chrome.showSubtitleDialog = false; chrome.showSubtitleStyleDialog = true },
            onDismiss = { chrome.showSubtitleDialog = false },
        )
    }
    if (chrome.showSubtitleStyleDialog) {
        SubtitleStyleDialog(onDismiss = { chrome.showSubtitleStyleDialog = false })
    }
    if (chrome.showOnlineSubtitleDialog) {
        OnlineSubtitleDialog(
            videoTitle = video.title,
            videoUri = video.uri,
            onLoaded = { sub ->
                chrome.showOnlineSubtitleDialog = false
                onAddExternalSubtitle(sub.uri, sub.mimeType, sub.language, sub.label)
                onToast("Subtitle loaded: ${sub.label}")
            },
            onDismiss = { chrome.showOnlineSubtitleDialog = false },
        )
    }
    if (chrome.showVideoInfoDialog) {
        VideoInfoDialog(
            video = video,
            videoFormat = activeVideoFormat,
            audioFormat = activeAudioFormat,
            onDismiss = { chrome.showVideoInfoDialog = false },
            health = if (isNetworkStream) ({ healthMonitor.snapshot() }) else null,
            dnsSource = { host ->
                when (SmartDns.lastSourceFor(host)) {
                    DnsSource.SYSTEM -> "System DNS"
                    DnsSource.ALTERNATIVE -> NetworkSettings.dns.value.let { "${it.provider.label} · ${it.transport.label}" }
                    null -> null
                }
            },
        )
    }
}

private const val SEEK_STEP_MS = 10_000L

private fun queryDisplayName(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) c.getString(0) else null
    }
}.getOrNull()

/** Error text when every link of an online title was refused (401/403). */
internal fun onlineRefusedDetail(title: String): String =
    "Every source for this video refused playback ($title). Yumeiro already retried each link with browser, site and player " +
        "headers, re-extracted fresh links and tried the site's own page. The host is blocking this title right now: retry later, " +
        "pick another episode, or update the extension under Online → Extensions."

/** True while the player is docked at the top of a watch page (not fullscreen / landscape / PiP). */
val LocalPlayerDocked = androidx.compose.runtime.staticCompositionLocalOf { false }

/** What overlays (online controls, skip buttons) may read from / do to the player. */
class PlayerHandle(
    val positionMs: () -> Long,
    val durationMs: () -> Long,
    val seekTo: (Long) -> Unit,
    val pause: () -> Unit = {},
    /** Round 13: switches the audio track of the playing video to filter key / language; false when it has none. */
    val selectAudio: (String) -> Boolean = { false },
)


/** Tap-to-expand layer, play/pause + close and a thin progress line for the floating player. */
@Composable
private fun BoxScope.FloatingPlayerChrome(
    isPlaying: Boolean,
    progress: Float,
    onExpand: () -> Unit,
    onPlayPause: () -> Unit,
    onClose: () -> Unit,
) {
    var showPills by remember { mutableStateOf(true) }
    LaunchedEffect(showPills, isPlaying) {
        if (showPills && isPlaying) {
            kotlinx.coroutines.delay(3_200L)
            showPills = false
        }
    }
    Box(
        Modifier.matchParentSize()
            .background(
                if (showPills) Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.50f), Color.Transparent, Color.Black.copy(alpha = 0.38f)))
                else Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.25f)))
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { showPills = !showPills },
                    onDoubleTap = { onExpand() },
                )
            }
            .testTag("floating_expand")
    )
    if (showPills) {
        Row(
            Modifier.align(Alignment.TopEnd).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            IconButton(onClick = onExpand, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Fullscreen, "Expand", tint = Color.White, modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = onPlayPause, modifier = Modifier.size(32.dp).testTag("floating_play_pause")) {
                Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, if (isPlaying) "Pause" else "Play", tint = Color.White, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onClose, modifier = Modifier.size(32.dp).testTag("floating_close")) {
                Icon(Icons.Default.Close, "Close", tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
    }
    Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(Color.White.copy(alpha = 0.25f))) {
        Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(dev.asfakul.yumeiro.ui.theme.LocalMtPalette.current.accent))
    }
}

/** Short codec name for the audio menu. */
internal fun codecName(mime: String?): String? {
    val m = mime?.lowercase() ?: return null
    return when {
        "mp4a" in m || "aac" in m -> "AAC"
        "eac3-joc" in m -> "Dolby Atmos"
        "eac3" in m || "ec-3" in m -> "E-AC-3"
        "ac3" in m || "ac-3" in m -> "AC-3"
        "true-hd" in m || "truehd" in m -> "TrueHD"
        "dts" in m -> "DTS"
        "opus" in m -> "Opus"
        "vorbis" in m -> "Vorbis"
        "flac" in m -> "FLAC"
        "mpeg" in m -> "MP3"
        else -> m.substringAfter('/').uppercase().take(10)
    }
}

/** Reports the window y of this element's top edge (rounded), only when it changes. */
private fun Modifier.trackWindowTop(onTop: (Int) -> Unit): Modifier =
    this.then(Modifier.onGloballyPositioned { onTop(it.positionInWindow().y.toInt()) })


/**
 * Round 2: renders an engine quality level from the playing stream. Lower levels are scaled down
 * on the GPU (media3 Presentation), the upper level is scaled up and sharpened with Anime4K.
 * [height] null = back to the source picture (keeping Anime4K if the user turned it on).
 * Video is briefly disabled and re-enabled so the renderer rebuilds its pipeline with the effects.
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal fun applyEngineLevel(player: androidx.media3.exoplayer.ExoPlayer, height: Int?, upscale: Boolean) {
    val prefs = dev.asfakul.yumeiro.player.VideoPrefs
    val fx = buildList<androidx.media3.common.Effect> {
        if (height != null) add(androidx.media3.effect.Presentation.createForHeight(height))
        // ROT-1: SurfaceView renderer only (TextureView turns the view). Media3 turns counter-clockwise.
        val turn = dev.asfakul.yumeiro.player.VideoRotation.gpuDegrees
        if (turn != 0) add(androidx.media3.effect.ScaleAndRotateTransformation.Builder().setRotationDegrees((360 - turn).toFloat()).build())
    }
    runCatching {
        // R15 (device run 43622442191: second level switch → picture froze, then ERROR_CODE_TIMEOUT on
        // both emulators). Media3 builds the effect graph only when the video renderer is enabled, so
        // the first time effects are attached the video track is re-selected to enable it again. Once
        // the graph exists, setVideoEffects re-registers the stream live; re-selecting the track on top
        // of a live graph stalled the playback thread until the surface detach timed out.
        val graphLive = dev.asfakul.yumeiro.stream.StreamMediaFactory.usedEffects(player)
        dev.asfakul.yumeiro.stream.StreamMediaFactory.setEffects(player, fx)
        if (!graphLive && fx.isNotEmpty()) {
            val p = player.trackSelectionParameters
            player.trackSelectionParameters = p.buildUpon().setTrackTypeDisabled(androidx.media3.common.C.TRACK_TYPE_VIDEO, true).build()
            player.trackSelectionParameters = p
        }
    }
}

/** DEX-REG-1: chrome / HUD / dialog flags of the video player, one remembered object (same snapshot state as before). */
internal class PlayerChromeState {
    var showSpeedDialog by mutableStateOf(false)
    var showAudioTrackDialog by mutableStateOf(false)
    var showSubtitleDialog by mutableStateOf(false)
    var showVideoInfoDialog by mutableStateOf(false)
    var showSubtitleStyleDialog by mutableStateOf(false)
    var showOnlineSubtitleDialog by mutableStateOf(false)
    var showQualityDialog by mutableStateOf(false)
    var showMoreMenu by mutableStateOf(false)
    var moreMenuOverflow by mutableStateOf<List<dev.asfakul.yumeiro.player.VideoPrefs.Control>>(emptyList())
    var videoWidth by mutableIntStateOf(0)
    var videoHeight by mutableIntStateOf(0)
    var pixelRatio by mutableFloatStateOf(1f)
    var showSleepSheet by mutableStateOf(false)
    var showEnhanceSheet by mutableStateOf(false)
    var isScrubHUDVisible by mutableStateOf(false)
    var swipeUpPx by mutableFloatStateOf(0f)
    var scrubTargetTimeMs by mutableLongStateOf(0L)
    var scrubDeltaMs by mutableLongStateOf(0L)
    var scrubStartTimeMs by mutableLongStateOf(0L)
    var isDoubleTapRewindVisible by mutableStateOf(false)
    var isDoubleTapForwardVisible by mutableStateOf(false)
    var doubleTapHideJob by mutableStateOf<kotlinx.coroutines.Job?>(null)
    var toastMessage by mutableStateOf("")
    var isToastVisible by mutableStateOf(false)
    var toastJob by mutableStateOf<kotlinx.coroutines.Job?>(null)
    var isBrightnessHUDVisible by mutableStateOf(false)
    var isVolumeHUDVisible by mutableStateOf(false)
    var zoomHintVisible by mutableStateOf(false)
    var zoomHintJob by mutableStateOf<kotlinx.coroutines.Job?>(null)
    var isLockedUnlockPillVisible by mutableStateOf(false)
    /** ROT-1: clockwise turn of the picture, 0 / 90 / 180 / 270. */
    var rotation by mutableIntStateOf(0)
    /** The video [rotation] was set for; another video starts upright. */
    var rotationFor: String? = null
}

/** True when the player draws on a SurfaceView (Settings › Video renderer; Auto = SurfaceView on TV only). */
internal fun usesSurfaceRenderer(rotation: Int = 0, gpuEnhance: Boolean = false): Boolean = when (dev.asfakul.yumeiro.player.VideoPrefs.renderer.value) {
    dev.asfakul.yumeiro.player.VideoPrefs.Renderer.SURFACE -> true
    dev.asfakul.yumeiro.player.VideoPrefs.Renderer.TEXTURE -> false
    // Use SurfaceView by default on phones too so 10-bit HDR10/HLG streams bypass TextureView SDR clipping;
    // only fall back to TextureView when rotating the video or applying Anime4K GPU shaders.
    dev.asfakul.yumeiro.player.VideoPrefs.Renderer.AUTO -> rotation == 0 && !gpuEnhance
}
