/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
package dev.asfakul.yumeiro.online

import androidx.compose.runtime.Immutable
import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * Keyless fetcher for Letterboxd (/5.0) and Rotten Tomatoes Tomatometer (%) ratings
 * with a 24-hour persistent disk cache so revisited titles show scores instantaneously.
 */
object CinemaRatings {
    @Immutable
    data class Scores(
        val letterboxd: Double? = null,
        val rottenTomatoes: Int? = null,
    )

    private const val PREFS_NAME = "yumeiro_cinema_ratings_v1"
    private const val TTL_MS = 24L * 60L * 60L * 1000L

    private val cache = ConcurrentHashMap<String, Scores>()
    @Volatile private var prefs: SharedPreferences? = null

    private val http by lazy { YumeiroHttp.derived(8_000L, 10_000L) }

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    fun clearCaches() { cache.clear() }

    private const val UA =
        "Mozilla/5.0 (Linux; Android 15; Pixel 8a) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    private val YEAR_PAREN_RX = Regex("""\(\d{4}\)""")
    private val YEAR_SUFFIX_RX = Regex("""\s*\(\d{4}\)$""")
    private val NON_ALNUM_RX = Regex("""[^a-z0-9]+""")
    private val LB_META_RX = Regex("""twitter:data2"\s+content="([0-9.]+)\s+out\s+of\s+5""", RegexOption.IGNORE_CASE)
    private val LB_LD_RX = Regex(""""ratingValue"\s*:\s*([0-9.]+)""")
    private val RT_CRITICS_RX = Regex(""""criticsScore"\s*:\s*\{[^}]*"score"\s*:\s*"?(\d{1,3})"?""")
    private val RT_TOMATO_RX = Regex(""""tomatometerScore"\s*:\s*\{[^}]*"value"\s*:\s*(\d{1,3})""")
    private val RT_LD_RX = Regex("""AggregateRating[^}]*"ratingValue"\s*:\s*"?(\d{1,3})"?""")

    private fun slugify(raw: String, sep: String): String = raw
        .lowercase()
        .replace(YEAR_PAREN_RX, " ")
        .replace("'", "")
        .replace("&", "and")
        .replace(NON_ALNUM_RX, sep)
        .trim(sep[0])

    private fun readDisk(key: String): Scores? {
        val raw = prefs?.getString(key, null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            val ts = o.optLong("ts", 0L)
            if (System.currentTimeMillis() - ts > TTL_MS) return null
            val lb = if (o.has("lb") && !o.isNull("lb")) o.optDouble("lb") else null
            val rt = if (o.has("rt") && !o.isNull("rt")) o.optInt("rt") else null
            if (lb == null && rt == null) null else Scores(letterboxd = lb, rottenTomatoes = rt)
        }.getOrNull()
    }

    private fun writeDisk(key: String, scores: Scores) {
        if (scores.letterboxd == null && scores.rottenTomatoes == null) return
        val p = prefs ?: return
        runCatching {
            val o = JSONObject().put("ts", System.currentTimeMillis())
            scores.letterboxd?.let { o.put("lb", it) }
            scores.rottenTomatoes?.let { o.put("rt", it) }
            p.edit().putString(key, o.toString()).apply()
        }
    }

    suspend fun fetch(
        title: String,
        year: Int? = null,
        imdbId: String? = null,
        isSeries: Boolean = false,
        context: Context? = null,
    ): Scores = withContext(Dispatchers.IO) {
        if (context != null) init(context)
        val cleanTitle = title.replace(YEAR_SUFFIX_RX, "").trim()
        if (cleanTitle.isBlank()) return@withContext Scores()
        val key = "${cleanTitle.lowercase()}|${year ?: ""}|${imdbId.orEmpty()}|$isSeries"
        cache[key]?.let { return@withContext it }
        readDisk(key)?.let { disk ->
            cache[key] = disk
            return@withContext disk
        }

        val scores = coroutineScope {
            val lb = async { fetchLetterboxd(cleanTitle, year, imdbId) }
            val rt = async { fetchRottenTomatoes(cleanTitle, year, isSeries) }
            Scores(letterboxd = lb.await(), rottenTomatoes = rt.await())
        }
        if (cache.size > 240) cache.clear()
        cache[key] = scores
        writeDisk(key, scores)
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
