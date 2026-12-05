/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
package dev.asfakul.yumeiro.online

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Treats Letterboxd, Trakt, TMDB, and Cinemeta strictly as metadata/catalogue sources —
 * NEVER as streaming repos. When a user opens a title from one of these catalogues,
 * this resolver searches the user's installed streaming providers (CloudStream / Stremio /
 * Aniyomi) for the matching playable entry, and falls back to Cinemeta rich metadata
 * (poster, backdrop, plot, year, genres, IMDb ID) when no installed repo has a match yet.
 */
object CatalogResolver {
    private val CATALOG_APIS = setOf(
        LetterboxdSync.API_NAME,
        "Letterboxd",
        "Trakt",
        "TMDB",
        "Cinemeta",
    )

    private val http by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    fun isCatalogOnly(api: String): Boolean = CATALOG_APIS.any { it.equals(api.trim(), ignoreCase = true) }

    private fun normalizeTitle(raw: String): String = raw
        .lowercase()
        .replace(Regex("""\(\d{4}\)"""), " ")
        .replace(Regex("""[^a-z0-9]+"""), " ")
        .trim()

    private fun scoreMatch(queryNorm: String, candidateName: String): Int {
        val cand = normalizeTitle(candidateName)
        if (cand.isBlank()) return 0
        if (cand == queryNorm) return 100
        if (cand.startsWith(queryNorm) || queryNorm.startsWith(cand)) return 80
        val qTokens = queryNorm.split(' ').filter { it.length > 1 }.toSet()
        val cTokens = cand.split(' ').filter { it.length > 1 }.toSet()
        if (qTokens.isEmpty() || cTokens.isEmpty()) return 0
        val overlap = qTokens.intersect(cTokens).size
        return (overlap * 65) / maxOf(qTokens.size, cTokens.size)
    }

    /**
     * Resolves a catalogue item into a real playable [OnlineDetail] from installed streaming
     * providers, or rich Cinemeta metadata if no installed streaming repo returned a hit.
     */
    suspend fun resolve(context: Context, item: OnlineItem): OnlineDetail? = withContext(Dispatchers.IO) {
        val cleanName = item.name.replace(Regex("""\s*\(\d{4}\)$"""), "").trim()
        val queryNorm = normalizeTitle(cleanName)
        val installed = runCatching { ExtensionManager.providers() }.getOrDefault(emptyList())
            .filterNot { isCatalogOnly(it.name) }

        if (installed.isNotEmpty() && cleanName.isNotBlank()) {
            val candidates = mutableListOf<Pair<Int, OnlineItem>>()
            withTimeoutOrNull(11_000L) {
                OnlineRepository.search(cleanName, installed.take(10)).collect { update ->
                    for (hit in update.items.take(6)) {
                        val s = scoreMatch(queryNorm, hit.name)
                        if (s >= 55) candidates.add(s to hit)
                    }
                    // Fast exit once we have an exact match from an installed repo
                    if (candidates.any { it.first >= 95 }) return@collect
                }
            }
            val orderedHits = candidates.sortedByDescending { it.first }.map { it.second }.distinctBy { it.key }
            for (hit in orderedHits.take(4)) {
                val prov = ExtensionManager.provider(hit.api) ?: continue
                val loaded = runCatching { OnlineRepository.load(prov, hit.url) }.getOrNull()
                if (loaded != null) {
                    return@withContext loaded.copy(
                        posterUrl = loaded.posterUrl?.takeIf { it.isNotBlank() } ?: item.posterUrl,
                    )
                }
            }
        }

        // Fallback: load rich metadata from keyless Cinemeta so the detail page never fails with
        // "Couldn't load details from Letterboxd".
        fetchCinemetaDetail(item, cleanName)
    }

    private fun fetchCinemetaDetail(item: OnlineItem, cleanName: String): OnlineDetail? = runCatching {
        val isSeries = item.type?.contains("series", ignoreCase = true) == true ||
            item.type?.contains("tv", ignoreCase = true) == true
        val kindStr = if (isSeries) "series" else "movie"
        val imdbFromUrl = Regex("tt\\d{6,}").find(item.url)?.value
        val imdbId = imdbFromUrl ?: run {
            val enc = URLEncoder.encode(cleanName, "UTF-8")
            val searchUrl = "https://v3-cinemeta.strem.io/catalog/$kindStr/top/search=$enc.json"
            http.newCall(Request.Builder().url(searchUrl).build()).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val metas = JSONObject(resp.body?.string().orEmpty()).optJSONArray("metas") ?: return@use null
                if (metas.length() == 0) return@use null
                metas.optJSONObject(0)?.optString("id")?.takeIf { it.startsWith("tt") }
            }
        } ?: return@runCatching null

        val metaUrl = "https://v3-cinemeta.strem.io/meta/$kindStr/$imdbId.json"
        http.newCall(Request.Builder().url(metaUrl).build()).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            val meta = JSONObject(resp.body?.string().orEmpty()).optJSONObject("meta") ?: return@use null
            val genres = buildList {
                val arr = meta.optJSONArray("genres")
                if (arr != null) for (i in 0 until arr.length()) arr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
            }
            val yearInt = meta.optString("releaseInfo").take(4).toIntOrNull()
                ?: meta.optString("year").take(4).toIntOrNull()
            val rating = meta.optString("imdbRating").toDoubleOrNull()
            val runtimeMin = Regex("(\\d+)").find(meta.optString("runtime"))?.groupValues?.get(1)?.toIntOrNull()
            OnlineDetail(
                api = "${item.api} Catalogue",
                url = item.url,
                name = meta.optString("name").ifBlank { cleanName },
                kind = if (isSeries) OnlineKind.SERIES else OnlineKind.MOVIE,
                type = if (isSeries) "TV series" else "Movie",
                posterUrl = meta.optString("poster").takeIf { it.startsWith("http") } ?: item.posterUrl,
                backgroundUrl = meta.optString("background").takeIf { it.startsWith("http") },
                posterHeaders = emptyMap(),
                plot = meta.optString("description").takeIf { it.isNotBlank() },
                year = yearInt,
                tags = genres,
                durationMin = runtimeMin,
                score = rating,
                contentRating = null,
                playData = null,
                episodes = emptyMap(),
                seasonNames = emptyMap(),
                recommendations = emptyList(),
                imdbId = imdbId,
            )
        }
    }.getOrNull()
}
