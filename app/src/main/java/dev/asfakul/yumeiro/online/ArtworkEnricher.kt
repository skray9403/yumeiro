/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
package dev.asfakul.yumeiro.online

import androidx.compose.runtime.Immutable
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Keyless artwork enrichment (auto poster backfill, 16:9 backdrop, and Metahub clearlogo PNG)
 * plus fast mirror latency probing for the Servers list.
 */
object ArtworkEnricher {
    @Immutable
    data class Art(
        val posterUrl: String? = null,
        val backdropUrl: String? = null,
        val clearLogoUrl: String? = null,
        val imdbId: String? = null,
    )

    private val YEAR_SUFFIX_RX = Regex("""\s*\(\d{4}\)$""")
    private val IMDB_RX = Regex("tt\\d{6,}")

    private val artCache = ConcurrentHashMap<String, Art>()
    private val pingCache = ConcurrentHashMap<String, Int>()

    private val http by lazy { YumeiroHttp.derived(6_000L, 8_000L) }
    private val pingHttp by lazy { YumeiroHttp.derived(2_200L, 2_200L) }

    fun clearCaches() {
        artCache.clear()
        pingCache.clear()
    }

    suspend fun enrich(
        title: String,
        url: String = "",
        existingPoster: String? = null,
        imdbIdHint: String? = null,
        isSeries: Boolean = false,
    ): Art = withContext(Dispatchers.IO) {
        val cleanTitle = title.replace(YEAR_SUFFIX_RX, "").trim()
        if (cleanTitle.isBlank()) return@withContext Art(posterUrl = existingPoster)
        val cacheKey = "${cleanTitle.lowercase()}|${imdbIdHint.orEmpty()}|$isSeries"
        artCache[cacheKey]?.let { cached ->
            return@withContext cached.copy(posterUrl = existingPoster?.takeIf { it.isNotBlank() } ?: cached.posterUrl)
        }

        val directImdb = imdbIdHint?.takeIf { it.startsWith("tt") }
            ?: IMDB_RX.find(url)?.value

        if (directImdb != null) {
            val art = Art(
                posterUrl = existingPoster?.takeIf { it.isNotBlank() }
                    ?: "https://images.metahub.space/poster/medium/$directImdb/img",
                backdropUrl = "https://images.metahub.space/background/medium/$directImdb/img",
                clearLogoUrl = "https://images.metahub.space/logo/medium/$directImdb/img",
                imdbId = directImdb,
            )
            artCache[cacheKey] = art
            return@withContext art
        }

        val kind = if (isSeries) "series" else "movie"
        val resolved = runCatching {
            val enc = URLEncoder.encode(cleanTitle, "UTF-8")
            val req = Request.Builder()
                .url("https://v3-cinemeta.strem.io/catalog/$kind/top/search=$enc.json")
                .build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val metas = JSONObject(resp.body?.string().orEmpty()).optJSONArray("metas") ?: return@use null
                val first = metas.optJSONObject(0) ?: return@use null
                val id = first.optString("id").takeIf { it.startsWith("tt") }
                val poster = first.optString("poster").takeIf { it.startsWith("http") }
                    ?: id?.let { "https://images.metahub.space/poster/medium/$it/img" }
                val bg = first.optString("background").takeIf { it.startsWith("http") }
                    ?: id?.let { "https://images.metahub.space/background/medium/$it/img" }
                val logo = id?.let { "https://images.metahub.space/logo/medium/$it/img" }
                Art(
                    posterUrl = existingPoster?.takeIf { it.isNotBlank() } ?: poster,
                    backdropUrl = bg,
                    clearLogoUrl = logo,
                    imdbId = id,
                )
            }
        }.getOrNull() ?: Art(posterUrl = existingPoster)

        if (artCache.size > 240) artCache.clear()
        artCache[cacheKey] = resolved
        resolved
    }

    /** Fast lightweight HEAD/Range ping in milliseconds for the live Servers list. */
    suspend fun probeLatencyMs(url: String, headers: Map<String, String> = emptyMap()): Int? =
        withContext(Dispatchers.IO) {
            if (!url.startsWith("http://") && !url.startsWith("https://")) return@withContext null
            pingCache[url]?.let { return@withContext it }
            val ms = runCatching {
                val rb = Request.Builder()
                    .url(url)
                    .head()
                headers.forEach { (k, v) ->
                    if (k.isNotBlank() && v.isNotBlank()) rb.header(k, v)
                }
                val t0 = SystemClock.elapsedRealtime()
                pingHttp.newCall(rb.build()).execute().use { resp ->
                    val dt = (SystemClock.elapsedRealtime() - t0).toInt().coerceAtLeast(1)
                    if (resp.code in 200..499) dt else null
                }
            }.getOrNull()
            if (ms != null) {
                if (pingCache.size > 160) pingCache.clear()
                pingCache[url] = ms
            }
            ms
        }
}
