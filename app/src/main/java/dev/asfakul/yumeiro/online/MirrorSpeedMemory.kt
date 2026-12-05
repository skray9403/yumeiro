/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
package dev.asfakul.yumeiro.online

import android.content.Context
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Parallel Mirror Racing + Per-Host Speed Memory.
 *
 * Tracks per-host reliability and response latency across sessions so fast mirrors
 * (e.g. BuzzServer) automatically sort ahead of throttled/dead mirrors (e.g. expired
 * signed links), and races the top candidates with a lightweight 2.2s Range probe
 * before starting ExoPlayer.
 */
object MirrorSpeedMemory {
    private const val TAG = "MirrorSpeedMemory"
    private const val PREFS = "yumeiro_mirror_speed"

    private val scores = ConcurrentHashMap<String, Float>()
    @Volatile private var loaded = false

    private val probeClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(1800, TimeUnit.MILLISECONDS)
            .readTimeout(1800, TimeUnit.MILLISECONDS)
            .callTimeout(2200, TimeUnit.MILLISECONDS)
            .followRedirects(true)
            .build()
    }

    fun init(context: Context) {
        if (loaded) return
        loaded = true
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        p.all.forEach { (k, v) ->
            if (v is Float) scores[k] = v
        }
    }

    private fun hostOf(url: String): String =
        runCatching { Uri.parse(url).host?.lowercase().orEmpty() }.getOrDefault("")

    fun scoreOf(url: String): Float {
        val h = hostOf(url)
        return if (h.isBlank()) 0f else scores[h] ?: 0f
    }

    fun recordSuccess(context: Context, url: String, ttfbMs: Long) {
        init(context)
        val h = hostOf(url)
        if (h.isBlank()) return
        val bonus = when {
            ttfbMs < 400L -> 3.0f
            ttfbMs < 900L -> 2.0f
            ttfbMs < 1800L -> 1.0f
            else -> 0.4f
        }
        val next = ((scores[h] ?: 0f) * 0.7f + bonus).coerceIn(-10f, 10f)
        scores[h] = next
        saveHost(context, h, next)
    }

    fun recordFailure(context: Context, url: String) {
        init(context)
        val h = hostOf(url)
        if (h.isBlank()) return
        val next = ((scores[h] ?: 0f) - 3.0f).coerceIn(-10f, 10f)
        scores[h] = next
        saveHost(context, h, next)
        Log.i(TAG, "demoted host=$h score=$next")
    }

    private fun saveHost(context: Context, host: String, score: Float) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putFloat(host, score)
                .apply()
        }
    }

    /**
     * Re-orders [links] using remembered per-host speeds, then fires a lightweight parallel
     * Range probe (bytes=0-65535, 2.2s cap) on the top [maxCandidates] playable mirrors so
     * the fastest healthy mirror starts first without waiting 12-28s for dead mirrors to stall.
     */
    suspend fun raceAndRank(
        context: Context,
        links: List<OnlineLink>,
        maxCandidates: Int = 4,
    ): List<OnlineLink> {
        init(context)
        if (links.size <= 1) return links

        // First, stable-sort by remembered host score (keeping provider quality order on ties)
        val preSorted = links.withIndex()
            .sortedWith(
                compareByDescending<IndexedValue<OnlineLink>> { !it.value.audioOnly }
                    .thenByDescending { scoreOf(it.value.url) }
                    .thenBy { it.index }
            )
            .map { it.value }

        val candidates = preSorted.filter { !it.audioOnly && (it.url.startsWith("http://") || it.url.startsWith("https://")) }
            .take(maxCandidates)
        if (candidates.size <= 1) return preSorted

        data class ProbeResult(val link: OnlineLink, val ok: Boolean, val ttfbMs: Long)

        val results = withContext(Dispatchers.IO) {
            val collected = java.util.Collections.synchronizedList(mutableListOf<ProbeResult>())
            val fastChannel = Channel<ProbeResult>(candidates.size)
            withTimeoutOrNull(2500L) {
                coroutineScope {
                    val jobs = candidates.map { link ->
                        launch {
                            val t0 = System.currentTimeMillis()
                            val ok = runCatching {
                                val reqBuilder = Request.Builder()
                                    .url(link.url)
                                    .header("Range", "bytes=0-65535")
                                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/131.0.0.0 Mobile Safari/537.36")
                                link.referer?.takeIf { it.isNotBlank() }?.let { reqBuilder.header("Referer", it) }
                                link.headers.forEach { (k, v) ->
                                    if (k.isNotBlank() && v.isNotBlank() && !k.equals("Range", true)) {
                                        reqBuilder.header(k, v)
                                    }
                                }
                                probeClient.newCall(reqBuilder.build()).execute().use { resp ->
                                    val code = resp.code
                                    val okCode = code in 200..299 || code == 206
                                    if (okCode) {
                                        val buf = ByteArray(4096)
                                        val read = resp.body.byteStream().read(buf)
                                        read > 0
                                    } else {
                                        false
                                    }
                                }
                            }.getOrDefault(false)
                            val elapsed = (System.currentTimeMillis() - t0).coerceAtLeast(1L)
                            val res = ProbeResult(link, ok, elapsed)
                            collected.add(res)
                            fastChannel.trySend(res)
                        }
                    }
                    // Wait for the first healthy winner; once one responds, give peers 250ms then return immediately.
                    var doneCount = 0
                    var gotWinner = false
                    while (doneCount < candidates.size) {
                        val next = if (gotWinner) withTimeoutOrNull(250L) { fastChannel.receive() } else fastChannel.receive()
                        if (next == null) break
                        doneCount++
                        if (next.ok) gotWinner = true
                    }
                    jobs.forEach { it.cancel() }
                }
            }
            collected.toList()
        }

        val winners = results.filter { it.ok }.sortedBy { it.ttfbMs }
        val losers = results.filter { !it.ok }

        winners.forEach { recordSuccess(context, it.link.url, it.ttfbMs) }
        // Only penalize losers when at least one peer succeeded (avoids penalizing during offline blips)
        if (winners.isNotEmpty()) {
            losers.forEach { recordFailure(context, it.link.url) }
            Log.i(TAG, "mirror race winner=${winners.first().link.name} (${winners.first().ttfbMs}ms), losers=${losers.size}")
        }

        if (winners.isEmpty()) return preSorted

        val winnerUrls = winners.map { it.link.url }.toSet()
        val loserUrls = losers.map { it.link.url }.toSet()
        val rest = preSorted.filter { it.url !in winnerUrls && it.url !in loserUrls }
        return winners.map { it.link } + rest + losers.map { it.link }
    }
}
