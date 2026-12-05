/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
package dev.asfakul.yumeiro.online

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Keyless fetcher for Letterboxd (/5.0) and Rotten Tomatoes Tomatometer (%) ratings
 * used on the title detail screen instead of IMDb scores.
 */
object CinemaRatings {
    data class Scores(
        val letterboxd: Double? = null,
        val rottenTomatoes: Int? = null,
    )

    private val cache = ConcurrentHashMap<String, Scores>()

    private val http by lazy { YumeiroHttp.derived(8_000L, 10_000L) }

    fun clearCaches() { cache.clear() }

    private const val UA =
        "Mozilla/5.0 (Linux; Android 15; Pixel 8a) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    private val LB_META_RX = Regex("""twitter:data2"\s+content="([0-9.]+)\s+out\s+of\s+5""", RegexOption.IGNORE_CASE)
    private val LB_LD_RX = Regex(""""ratingValue"\s*:\s*([0-9.]+)""")
    private val RT_CRITICS_RX = Regex(""""criticsScore"\s*:\s*\{[^}]*"score"\s*:\s*"?(\d{1,3})"?""")
    private val RT_TOMATO_RX = Regex(""""tomatometerScore"\s*:\s*\{[^}]*"value"\s*:\s*(\d{1,3})""")
    private val RT_LD_RX = Regex("""AggregateRating[^}]*"ratingValue"\s*:\s*"?(\d{1,3})"?""")

    private fun slugify(raw: String, sep: String): String = raw
        .lowercase()
        .replace(Regex("""\(\d{4}\)"""), " ")
        .replace("'", "")
        .replace("&", "and")
        .replace(Regex("""[^a-z0-9]+"""), sep)
        .trim(sep[0])

    suspend fun fetch(
        title: String,
        year: Int? = null,
        imdbId: String? = null,
        isSeries: Boolean = false,
    ): Scores = withContext(Dispatchers.IO) {
        val cleanTitle = title.replace(Regex("""\s*\(\d{4}\)$"""), "").trim()
        if (cleanTitle.isBlank()) return@withContext Scores()
        val key = "${cleanTitle.lowercase()}|${year ?: ""}|${imdbId.orEmpty()}|$isSeries"
        cache[key]?.let { return@withContext it }

        val scores = coroutineScope {
            val lb = async { fetchLetterboxd(cleanTitle, year, imdbId) }
            val rt = async { fetchRottenTomatoes(cleanTitle, year, isSeries) }
            Scores(letterboxd = lb.await(), rottenTomatoes = rt.await())
        }
        if (cache.size > 240) cache.clear()
        cache[key] = scores
        scores
    }

    private fun fetchLetterboxd(title: String, year: Int?, imdbId: String?): Double? {
        val slug = slugify(title, "-")
        val urls = buildList {
            if (!imdbId.isNullOrBlank() && imdbId.startsWith("tt")) {
                add("https://letterboxd.com/imdb/$imdbId/")
            }
            if (slug.isNotBlank()) {
                if (year != null) add("https://letterboxd.com/film/$slug-$year/")
                add("https://letterboxd.com/film/$slug/")
            }
        }
        for (url in urls) {
            val html = getHtml(url) ?: continue
            val raw = LB_META_RX.find(html)?.groupValues?.get(1)
                ?: LB_LD_RX.find(html)?.groupValues?.get(1)
            val v = raw?.toDoubleOrNull()
            if (v != null && v in 0.1..5.0) return v
        }
        return null
    }

    private fun fetchRottenTomatoes(title: String, year: Int?, isSeries: Boolean): Int? {
        val slug = slugify(title, "_")
        if (slug.isBlank()) return null
        val prefix = if (isSeries) "tv" else "m"
        val urls = buildList {
            if (year != null && !isSeries) add("https://www.rottentomatoes.com/$prefix/${slug}_$year")
            add("https://www.rottentomatoes.com/$prefix/$slug")
        }
        for (url in urls) {
            val html = getHtml(url) ?: continue
            val raw = RT_CRITICS_RX.find(html)?.groupValues?.get(1)
                ?: RT_TOMATO_RX.find(html)?.groupValues?.get(1)
                ?: RT_LD_RX.find(html)?.groupValues?.get(1)
            val pct = raw?.toIntOrNull()
            if (pct != null && pct in 0..100) return pct
        }
        return null
    }

    private fun getHtml(url: String): String? = runCatching {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", UA)
            .header("Accept", "text/html,application/xhtml+xml")
            .build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            resp.body?.string()?.takeIf { it.isNotBlank() }
        }
    }.getOrNull()
}
