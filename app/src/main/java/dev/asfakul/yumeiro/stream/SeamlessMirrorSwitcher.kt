/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
package dev.asfakul.yumeiro.stream

import android.content.Context
import android.util.Log
import dev.asfakul.yumeiro.online.MirrorSpeedMemory
import dev.asfakul.yumeiro.online.OnlineLink
import dev.asfakul.yumeiro.online.OnlineSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Seamless Mid-Playback Mirror Switcher with Quality Step-Down.
 *
 * Monitors playback micro-stalls: if 2+ stalls happen within 30 seconds on the current mirror,
 * probes other same-quality mirrors in the background (1.5s Range probe) and hot-swaps at the
 * exact playback timestamp. If no same-quality mirror responds cleanly, steps down one quality
 * tier (2160p -> 1080p -> 720p -> 480p) automatically.
 */
object SeamlessMirrorSwitcher {
    private const val TAG = "SeamlessSwitch"
    private const val STALL_WINDOW_MS = 30_000L
    private const val COOLDOWN_MS = 18_000L

    private val stallTimes = ArrayDeque<Long>()
    @Volatile private var lastSwitchAtMs = 0L
    @Volatile private var probing = false

    private val probeClient by lazy {
        dev.asfakul.yumeiro.online.YumeiroHttp.shared.newBuilder()
            .connectTimeout(1300, TimeUnit.MILLISECONDS)
            .readTimeout(1300, TimeUnit.MILLISECONDS)
            .callTimeout(1600, TimeUnit.MILLISECONDS)
            .build()
    }

    fun reset() {
        stallTimes.clear()
        probing = false
    }

    /** Records a rebuffer stall and returns true if background peer probing should trigger now. */
    fun recordStallAndShouldProbe(): Boolean {
        val now = System.currentTimeMillis()
        if (probing || now - lastSwitchAtMs < COOLDOWN_MS) return false
        stallTimes.addLast(now)
        while (stallTimes.isNotEmpty() && now - stallTimes.first() > STALL_WINDOW_MS) {
            stallTimes.removeFirst()
        }
        return stallTimes.size >= 2
    }

    /**
     * Probes alternate mirrors in the background and seamlessly switches via [OnlineSession.switchSource]
     * if a healthier mirror is found (preferring same quality first, then stepping down one tier).
     * Returns the chosen mirror label if switched, or null if no better mirror was found.
     */
    suspend fun probeAndSwitchIfBetter(context: Context, positionMs: Long): String? {
        if (probing) return null
        val session = OnlineSession.state.value ?: return null
        val links = session.links
        if (links.size <= 1) return null
        val currentIdx = session.linkIndex
        val currentLink = links.getOrNull(currentIdx) ?: return null
        val currentQuality = currentLink.quality

        probing = true
        return try {
            val candidates = links.withIndex()
                .filter { (idx, link) ->
                    idx != currentIdx &&
                        !link.audioOnly &&
                        (link.url.startsWith("http://") || link.url.startsWith("https://"))
                }

            // Tier 1: Same quality (within ±120p)
            val sameQuality = candidates.filter { kotlin.math.abs(it.value.quality - currentQuality) <= 120 }
            // Tier 2: One quality tier lower (e.g. 2160 -> 1080 -> 720 -> 480)
            val stepDown = candidates
                .filter { it.value.quality in 1 until (currentQuality - 120) }
                .sortedByDescending { it.value.quality }

            val winner = findFastestHealthy(sameQuality.take(4))
                ?: findFastestHealthy(stepDown.take(4))

            if (winner != null) {
                val (winIdx, winLink, ttfb) = winner
                lastSwitchAtMs = System.currentTimeMillis()
                stallTimes.clear()
                MirrorSpeedMemory.recordFailure(context, currentLink.url)
                MirrorSpeedMemory.recordSuccess(context, winLink.url, ttfb)
                AotStreamEngine.stop()
                Log.i(TAG, "Seamless switch -> ${winLink.name} (${winLink.qualityLabel}, ${ttfb}ms) at ${positionMs}ms")
                withContext(Dispatchers.Main.immediate) {
                    OnlineSession.switchSource(context, winIdx, positionMs.coerceAtLeast(0L))
                }
                "${winLink.name} (${winLink.qualityLabel})"
            } else {
                null
            }
        } finally {
            probing = false
        }
    }

    private data class ProbeHit(val index: Int, val link: OnlineLink, val ttfbMs: Long)

    private suspend fun findFastestHealthy(pool: List<IndexedValue<OnlineLink>>): ProbeHit? =
        withContext(Dispatchers.IO) {
            if (pool.isEmpty()) return@withContext null
            withTimeoutOrNull(2000L) {
                var best: ProbeHit? = null
                for (entry in pool) {
                    val link = entry.value
                    val t0 = System.currentTimeMillis()
                    val ok = runCatching {
                        val rb = Request.Builder()
                            .url(link.url)
                            .header("Range", "bytes=0-32767")
                            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/131.0.0.0 Mobile Safari/537.36")
                        link.referer?.takeIf { it.isNotBlank() }?.let { rb.header("Referer", it) }
                        link.headers.forEach { (k, v) ->
                            if (k.isNotBlank() && v.isNotBlank() && !k.equals("Range", true)) rb.header(k, v)
                        }
                        probeClient.newCall(rb.build()).execute().use { resp ->
                            if (resp.code in 200..299 || resp.code == 206) {
                                val buf = ByteArray(2048)
                                (resp.body?.byteStream()?.read(buf) ?: 0) > 0
                            } else false
                        }
                    }.getOrDefault(false)
                    if (ok) {
                        val elapsed = (System.currentTimeMillis() - t0).coerceAtLeast(1L)
                        val hit = ProbeHit(entry.index, link, elapsed)
                        if (best == null || elapsed < best.ttfbMs) best = hit
                        if (elapsed < 450L) break // Fast enough—switch immediately!
                    }
                }
                best
            }
        }
}
