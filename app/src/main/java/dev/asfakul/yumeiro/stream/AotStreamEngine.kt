/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
package dev.asfakul.yumeiro.stream

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.okhttp.OkHttpDataSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Ahead-of-Time (AOT) Streaming Engine.
 *
 * Probes the real file size via Range: bytes=0-0 (Content-Range), then downloads progressive
 * chunks sequentially ahead of playback directly into [StreamCache]'s Media3 SimpleCache
 * using a sliding ahead-of-playhead window so huge 4K files (>1 GB) never evict the current
 * playback position.
 */
@OptIn(UnstableApi::class)
object AotStreamEngine {
    private const val TAG = "AotStreamEngine"
    private const val CHUNK_BYTES = 512L * 1024L // 512 KB spans prevent SimpleCache lock contention with ExoPlayer
    private const val AHEAD_WINDOW_BYTES = 320L * 1024L * 1024L // Stay up to 320 MB ahead of playhead
    @Volatile private var playerBufferedAheadMs: Long = 10_000L

    data class State(
        val active: Boolean = false,
        val paused: Boolean = false,
        val backgroundMode: Boolean = false,
        val title: String = "",
        val url: String = "",
        val cachedBytes: Long = 0L,
        val totalBytes: Long = 0L,
        val percent: Int = 0,
        val lastProgressAtMs: Long = 0L,
        val error: String? = null,
    ) {
        val cachedMb: Int get() = (cachedBytes / (1024L * 1024L)).toInt()
        val isActivelyFlowing: Boolean
            get() = active && !paused && error == null && (System.currentTimeMillis() - lastProgressAtMs) < 6_000L
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    @Volatile private var job: Job? = null
    @Volatile private var pausedFlag: Boolean = false
    @Volatile private var activeWriter: CacheWriter? = null
    @Volatile private var estimatedPlayheadByte: Long = 0L
    @Volatile private var backgroundFlag: Boolean = false
    @Volatile private var appContextRef: Context? = null

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    fun isActiveFor(url: String?): Boolean {
        val s = _state.value
        return s.active && !url.isNullOrBlank() && s.url == url
    }

    /** Called periodically by VideoPlayerModal so the sliding AOT window tracks the user's playhead. */
    fun updatePlaybackProgress(positionMs: Long, durationMs: Long, bufferedAheadMs: Long = 10_000L) {
        playerBufferedAheadMs = bufferedAheadMs
        val total = _state.value.totalBytes
        if (total > 0L && durationMs > 0L && positionMs >= 0L) {
            val ratio = (positionMs.toDouble() / durationMs.toDouble()).coerceIn(0.0, 1.0)
            estimatedPlayheadByte = (total * ratio).toLong()
        }
    }

    private fun probeTotalBytes(url: String, headers: Map<String, String>): Long = runCatching {
        val rb = Request.Builder()
            .url(url)
            .header("Range", "bytes=0-0")
        headers.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank() && !k.equals("Range", true)) {
                rb.header(k, v)
            }
        }
        httpClient.newCall(rb.build()).execute().use { resp ->
            // Prefer Content-Range: bytes 0-0/8772470784
            val cr = resp.header("Content-Range")
            val fromRange = cr?.substringAfter('/', "")?.trim()?.toLongOrNull()
            if (fromRange != null && fromRange > 0L) return@use fromRange
            // Fallback: Content-Length on 200 OK
            if (resp.code == 200) {
                resp.header("Content-Length")?.toLongOrNull()?.takeIf { it > 0L } ?: -1L
            } else {
                -1L
            }
        }
    }.getOrDefault(-1L)

    fun start(context: Context, url: String, headers: Map<String, String> = emptyMap(), title: String = "") {
        appContextRef = context.applicationContext
        if (!url.startsWith("http://") && !url.startsWith("https://")) return
        val lower = url.lowercase()
        if (lower.contains(".m3u8") || lower.contains(".mpd") || lower.contains("playlist")) {
            stop()
            return
        }
        if (_state.value.active && _state.value.url == url) {
            if (pausedFlag) resume()
            return
        }
        stop()
        val cache = StreamCache.get(context.applicationContext) ?: return
        pausedFlag = false
        estimatedPlayheadByte = 0L
        backgroundFlag = false
        _state.value = State(
            active = true,
            paused = false,
            backgroundMode = false,
            title = title,
            url = url,
            percent = 0,
            lastProgressAtMs = System.currentTimeMillis(),
        )
        AotDownloadService.ensureRunning(context.applicationContext)

        job = scope.launch {
            try {
                val knownTotal = probeTotalBytes(url, headers)
                if (knownTotal > 0L) {
                    _state.value = _state.value.copy(totalBytes = knownTotal)
                }

                val upstreamFactory = OkHttpDataSource.Factory(httpClient).apply {
                    if (headers.isNotEmpty()) setDefaultRequestProperties(headers)
                }
                val cacheDataSource = CacheDataSource.Factory()
                    .setCache(cache)
                    .setUpstreamDataSourceFactory(upstreamFactory)
                    .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
                    .createDataSource()

                var offset = 0L
                while (isActive) {
                    while (isActive && (pausedFlag || (!backgroundFlag && playerBufferedAheadMs < 6_000L) || dev.asfakul.yumeiro.player.CinemaPrefs.shouldThrottleForBatteryOrHeat(context))) {
                        delay(350L)
                    }
                    if (!isActive) break

                    // If the user seeked far ahead, jump the AOT frontier to the playhead
                    val playByte = estimatedPlayheadByte
                    if (playByte > offset + CHUNK_BYTES) {
                        offset = (playByte / CHUNK_BYTES) * CHUNK_BYTES
                    }

                    // Sliding window cap: don't download >320 MB ahead of playhead (protects 1 GB LRU cache from evicting playhead)
                    while (isActive && !pausedFlag && !backgroundFlag && (offset - estimatedPlayheadByte) >= AHEAD_WINDOW_BYTES) {
                        delay(500L)
                    }
                    if (!isActive) break

                    val remaining = if (knownTotal > 0L) (knownTotal - offset).coerceAtLeast(0L) else CHUNK_BYTES
                    if (knownTotal > 0L && remaining <= 0L) {
                        _state.value = _state.value.copy(
                            cachedBytes = knownTotal,
                            totalBytes = knownTotal,
                            percent = 100,
                            lastProgressAtMs = System.currentTimeMillis(),
                        )
                        break
                    }
                    val stepLen = remaining.coerceAtMost(CHUNK_BYTES)
                    val spec = DataSpec.Builder()
                        .setUri(Uri.parse(url))
                        .setPosition(offset)
                        .setLength(stepLen)
                        .build()

                    val writer = CacheWriter(
                        cacheDataSource,
                        spec,
                        null,
                    ) { _, bytesCached, _ ->
                        val totalCachedNow = offset + bytesCached
                        val pct = if (knownTotal > 0L) {
                            ((totalCachedNow * 100L) / knownTotal).toInt().coerceIn(0, 100)
                        } else {
                            0
                        }
                        _state.value = _state.value.copy(
                            cachedBytes = totalCachedNow,
                            totalBytes = if (knownTotal > 0L) knownTotal else 0L,
                            percent = pct,
                            lastProgressAtMs = System.currentTimeMillis(),
                        )
                    }
                    activeWriter = writer
                    try {
                        writer.cache()
                    } catch (e: Exception) {
                        if (!isActive || pausedFlag) break
                        Log.w(TAG, "AOT chunk stopped at offset=$offset: ${e.message}")
                        _state.value = _state.value.copy(error = e.message)
                        break
                    } finally {
                        activeWriter = null
                    }

                    offset += stepLen
                    delay(40L)
                }
            } catch (t: Throwable) {
                Log.w(TAG, "AOT engine ended: ${t.message}")
            }
        }
    }

    fun pause() {
        if (!_state.value.active) return
        pausedFlag = true
        runCatching { activeWriter?.cancel() }
        _state.value = _state.value.copy(paused = true)
    }

    fun resume() {
        if (!_state.value.active) return
        pausedFlag = false
        _state.value = _state.value.copy(paused = false, lastProgressAtMs = System.currentTimeMillis())
    }

    fun setBackgroundMode(context: Context, enabled: Boolean) {
        appContextRef = context.applicationContext
        backgroundFlag = enabled
        if (_state.value.active) {
            _state.value = _state.value.copy(backgroundMode = enabled)
            if (enabled) AotDownloadService.ensureRunning(context.applicationContext)
        }
    }

    fun togglePause() {
        if (_state.value.paused) resume() else pause()
    }

    fun stop() {
        pausedFlag = false
        backgroundFlag = false
        estimatedPlayheadByte = 0L
        runCatching { activeWriter?.cancel() }
        activeWriter = null
        job?.cancel()
        job = null
        _state.value = State()
        appContextRef?.let { AotDownloadService.stopService(it) }
    }
}
