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
import java.util.concurrent.TimeUnit

/**
 * Ahead-of-Time (AOT) Streaming Engine.
 *
 * Downloads progressive video chunks sequentially ahead of playback directly into
 * [StreamCache]'s Media3 SimpleCache so ExoPlayer's CacheDataSource plays straight
 * from the local disk buffer with zero network stalls. Supports instant pause,
 * resume, and stop from the vertical player watch deck.
 */
@OptIn(UnstableApi::class)
object AotStreamEngine {
    private const val TAG = "AotStreamEngine"
    private const val CHUNK_BYTES = 2L * 1024L * 1024L // 2 MB sequential steps
    private const val MAX_AOT_BYTES = 900L * 1024L * 1024L // Stay safely under 1 GB SimpleCache cap

    data class State(
        val active: Boolean = false,
        val paused: Boolean = false,
        val url: String = "",
        val cachedBytes: Long = 0L,
        val totalBytes: Long = 0L,
        val percent: Int = 0,
        val error: String? = null,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    @Volatile private var job: Job? = null
    @Volatile private var pausedFlag: Boolean = false
    @Volatile private var activeWriter: CacheWriter? = null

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

    fun start(context: Context, url: String, headers: Map<String, String> = emptyMap()) {
        if (!url.startsWith("http://") && !url.startsWith("https://")) return
        val lower = url.lowercase()
        // Manifests (HLS/DASH) are adaptive and bypass SimpleCache in StreamCache; AOT targets progressive streams.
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
        _state.value = State(active = true, paused = false, url = url, percent = 0)

        job = scope.launch {
            try {
                val upstreamFactory = OkHttpDataSource.Factory(httpClient).apply {
                    if (headers.isNotEmpty()) setDefaultRequestProperties(headers)
                }
                val cacheDataSource = CacheDataSource.Factory()
                    .setCache(cache)
                    .setUpstreamDataSourceFactory(upstreamFactory)
                    .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
                    .createDataSource()

                var offset = 0L
                var knownTotal = -1L

                while (isActive && offset < MAX_AOT_BYTES) {
                    while (isActive && pausedFlag) {
                        delay(250L)
                    }
                    if (!isActive) break

                    val spec = DataSpec.Builder()
                        .setUri(Uri.parse(url))
                        .setPosition(offset)
                        .setLength(CHUNK_BYTES)
                        .build()

                    var chunkTotal = knownTotal
                    val writer = CacheWriter(
                        cacheDataSource,
                        spec,
                        null,
                    ) { requestLength, bytesCached, _ ->
                        val effectiveTotal = when {
                            requestLength > 0L && offset == 0L -> requestLength
                            chunkTotal > 0L -> chunkTotal
                            else -> MAX_AOT_BYTES
                        }
                        if (requestLength > 0L && offset == 0L) {
                            knownTotal = requestLength
                            chunkTotal = requestLength
                        }
                        val totalCachedNow = (offset + bytesCached).coerceAtMost(effectiveTotal)
                        val pct = if (effectiveTotal > 0L) {
                            ((totalCachedNow * 100L) / effectiveTotal).toInt().coerceIn(0, 100)
                        } else {
                            0
                        }
                        _state.value = _state.value.copy(
                            cachedBytes = totalCachedNow,
                            totalBytes = if (knownTotal > 0L) knownTotal else 0L,
                            percent = pct,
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

                    offset += CHUNK_BYTES
                    if (knownTotal > 0L && offset >= knownTotal) {
                        _state.value = _state.value.copy(
                            cachedBytes = knownTotal,
                            totalBytes = knownTotal,
                            percent = 100,
                        )
                        break
                    }
                    // Yield briefly so ExoPlayer's own reads always win bandwidth/disk I/O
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
        _state.value = _state.value.copy(paused = false)
    }

    fun togglePause() {
        if (_state.value.paused) resume() else pause()
    }

    fun stop() {
        pausedFlag = false
        runCatching { activeWriter?.cancel() }
        activeWriter = null
        job?.cancel()
        job = null
        _state.value = State()
    }
}
