/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 * Do not remove or alter this notice.
 */
package dev.asfakul.yumeiro.online

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Native Trakt-like TMDB intelligence:
 * 1. Official YouTube trailer lookup (`/movie/{id}/videos`, `/tv/{id}/videos`).
 * 2. "Drops This Week" episode airing calendar (`/tv/{id}` -> `next_episode_to_air` / `last_episode_to_air`).
 * 3. Daily [EpisodeDropWorker] local notification when a tracked show drops a new episode today.
 */
object TmdbTracker {
    private const val TAG = "TmdbTracker"
    private const val BASE = "https://api.themoviedb.org/3"
    private const val IMG = "https://image.tmdb.org/t/p/w500"
    private const val PREFS = "yumeiro_tmdb_tracker_v1"

    @Immutable
    data class AiringDrop(
        val tmdbId: Int,
        val showTitle: String,
        val episodeCode: String,
        val episodeTitle: String,
        val airDate: String,
        val posterUrl: String?,
        val daysDelta: Int, // 0 = today, +1..+7 = upcoming, -1..-3 = just dropped
    ) {
        val badge: String
            get() = when {
                daysDelta == 0 -> "Drops today · $episodeCode"
                daysDelta > 0 -> "In ${daysDelta}d · $episodeCode"
                else -> "Dropped ${-daysDelta}d ago · $episodeCode"
            }
    }

    private val trailerCache = ConcurrentHashMap<String, String>()
    private val tmdbIdCache = ConcurrentHashMap<String, Int>()

    private fun apiKey(context: Context): String {
        DiscoveryEngine.init(context)
        return DiscoveryEngine.config.value.tmdbApiKey.trim()
    }

    /** Resolves official YouTube trailer URL for a title using TMDB `/videos`. */
    suspend fun fetchTrailerUrl(context: Context, title: String, isTv: Boolean): String? = withContext(Dispatchers.IO) {
        val key = apiKey(context)
        if (key.isBlank() || title.isBlank()) return@withContext null
        val cacheKey = "${if (isTv) "tv" else "m"}:${title.lowercase(Locale.US)}"
        trailerCache[cacheKey]?.let { return@withContext it.ifEmpty { null } }

        runCatching {
            val tmdbId = resolveTmdbId(key, title, isTv) ?: return@runCatching null
            val kind = if (isTv) "tv" else "movie"
            val url = "$BASE/$kind/$tmdbId/videos?api_key=$key&language=en-US"
            val json = httpGet(url) ?: return@runCatching null
            val results = JSONObject(json).optJSONArray("results") ?: return@runCatching null
            var fallbackKey: String? = null
            for (i in 0 until results.length()) {
                val v = results.optJSONObject(i) ?: continue
                if (!v.optString("site").equals("YouTube", ignoreCase = true)) continue
                val ytKey = v.optString("key").ifBlank { continue }
                val type = v.optString("type")
                if (type.equals("Trailer", ignoreCase = true) && v.optBoolean("official", false)) {
                    val yt = "https://www.youtube.com/watch?v=$ytKey"
                    trailerCache[cacheKey] = yt
                    return@runCatching yt
                }
                if (fallbackKey == null && (type.equals("Trailer", true) || type.equals("Teaser", true))) {
                    fallbackKey = ytKey
                }
            }
            val yt = fallbackKey?.let { "https://www.youtube.com/watch?v=$it" }
            trailerCache[cacheKey] = yt.orEmpty()
            yt
        }.getOrNull()
    }

    /** Checks tracked TV shows (from [LocalTraktSync] + [OnlineHistory]) for episodes airing within -3..+7 days. */
    suspend fun fetchAiringDrops(context: Context): List<AiringDrop> = withContext(Dispatchers.IO) {
        val key = apiKey(context)
        if (key.isBlank()) return@withContext emptyList()
        LocalTraktSync.init(context)

        val candidates = LinkedHashMap<String, Pair<Int?, String?>>() // title -> (tmdbId, posterUrl)
        LocalTraktSync.state.value.entries.values
            .filter { it.isTv && it.status != LocalTraktSync.Status.DROPPED }
            .sortedByDescending { it.updatedAt }
            .take(12)
            .forEach { candidates[it.title] = it.tmdbId to it.posterUrl }

        OnlineHistory.entries.value
            .filter { !it.episodeData.isNullOrBlank() || it.type.equals("TvSeries", true) || it.type.equals("Anime", true) }
            .take(10)
            .forEach { if (it.name !in candidates) candidates[it.name] = null to it.posterUrl }

        if (candidates.isEmpty()) return@withContext emptyList()

        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayStr = sdf.format(Date())
        val todayMs = runCatching { sdf.parse(todayStr)?.time }.getOrNull() ?: System.currentTimeMillis()
        val drops = mutableListOf<AiringDrop>()

        for ((title, meta) in candidates.entries.take(12)) {
            runCatching {
                val id = meta.first ?: resolveTmdbId(key, title, isTv = true) ?: return@runCatching
                val json = httpGet("$BASE/tv/$id?api_key=$key") ?: return@runCatching
                val obj = JSONObject(json)
                val poster = obj.optString("poster_path").takeIf { it.isNotBlank() }?.let { "$IMG$it" } ?: meta.second
                val epObj = obj.optJSONObject("next_episode_to_air") ?: obj.optJSONObject("last_episode_to_air") ?: return@runCatching
                val airDate = epObj.optString("air_date").ifBlank { return@runCatching }
                val airMs = sdf.parse(airDate)?.time ?: return@runCatching
                val deltaDays = ((airMs - todayMs) / 86_400_000L).toInt()
                if (deltaDays in -3..7) {
                    val s = epObj.optInt("season_number", 1)
                    val e = epObj.optInt("episode_number", 1)
                    drops.add(
                        AiringDrop(
                            tmdbId = id,
                            showTitle = obj.optString("name", title).ifBlank { title },
                            episodeCode = LocalTraktSync.episodeCode(s, e),
                            episodeTitle = epObj.optString("name", ""),
                            airDate = airDate,
                            posterUrl = poster,
                            daysDelta = deltaDays,
                        )
                    )
                }
            }.onFailure { Log.d(TAG, "airing check skipped for $title: ${it.message}") }
        }
        drops.sortedBy { it.daysDelta }
    }

    private fun resolveTmdbId(apiKey: String, title: String, isTv: Boolean): Int? {
        val clean = title.replace(Regex("\\(\\d{4}\\)"), "").trim()
        val ck = "${if (isTv) "tv" else "m"}:${clean.lowercase(Locale.US)}"
        tmdbIdCache[ck]?.let { return it.takeIf { id -> id > 0 } }
        val kind = if (isTv) "tv" else "movie"
        val q = URLEncoder.encode(clean, "UTF-8")
        val json = httpGet("$BASE/search/$kind?api_key=$apiKey&query=$q&page=1") ?: return null
        val first = JSONObject(json).optJSONArray("results")?.optJSONObject(0)
        val id = first?.optInt("id", 0) ?: 0
        tmdbIdCache[ck] = id
        return id.takeIf { it > 0 }
    }

    private fun httpGet(url: String): String? {
        val req = Request.Builder().url(url).build()
        return YumeiroHttp.shared.newCall(req).execute().use { resp ->
            if (resp.isSuccessful) resp.body?.string() else null
        }
    }

    fun scheduleDailyEpisodeCheck(context: Context) {
        val req = PeriodicWorkRequestBuilder<EpisodeDropWorker>(12, TimeUnit.HOURS).build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniquePeriodicWork("yumeiro_episode_drops", ExistingPeriodicWorkPolicy.KEEP, req)
    }

    internal fun notifyDropsToday(context: Context, drops: List<AiringDrop>) {
        val today = drops.filter { it.daysDelta == 0 }
        if (today.isEmpty()) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channelId = "yumeiro_episode_drops"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(channelId, "New Episode Drops", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        today.forEach { d ->
            val dedupKey = "notified_${d.tmdbId}_${d.episodeCode}"
            if (prefs.getBoolean(dedupKey, false)) return@forEach
            val n = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle("New episode today: ${d.showTitle}")
                .setContentText("${d.episodeCode}${if (d.episodeTitle.isNotBlank()) " · ${d.episodeTitle}" else ""}")
                .setAutoCancel(true)
                .build()
            runCatching { nm.notify((d.tmdbId * 31) + d.episodeCode.hashCode(), n) }
            prefs.edit().putBoolean(dedupKey, true).apply()
        }
    }
}

class EpisodeDropWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return runCatching {
            val drops = TmdbTracker.fetchAiringDrops(applicationContext)
            TmdbTracker.notifyDropsToday(applicationContext, drops)
            Result.success()
        }.getOrElse { Result.retry() }
    }
}
