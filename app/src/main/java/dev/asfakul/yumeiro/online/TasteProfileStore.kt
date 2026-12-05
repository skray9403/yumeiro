/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
package dev.asfakul.yumeiro.online

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persists user Taste Profile signals (Like, Dislike, Watched) and per-series track memory
 * (preferred audio language, subtitle language, playback speed) 100% on-device.
 */
object TasteProfileStore {
    private const val PREFS = "yumeiro_taste_profile_v1"
    private const val KEY_LIKED = "liked_keys"
    private const val KEY_DISLIKED = "disliked_keys"
    private const val KEY_WATCHED = "watched_keys"
    private const val KEY_RECENT_LIKED_TITLES = "recent_liked_titles"
    private const val KEY_SERIES_PREFS = "series_track_prefs"

    data class SeriesTrackPref(
        val audioLang: String? = null,
        val subtitleLang: String? = null,
        val speed: Float? = null,
    )

    data class Snapshot(
        val liked: Set<String> = emptySet(),
        val disliked: Set<String> = emptySet(),
        val watched: Set<String> = emptySet(),
        val recentLikedTitles: List<String> = emptyList(),
    )

    private val _state = MutableStateFlow(Snapshot())
    val state: StateFlow<Snapshot> = _state.asStateFlow()

    @Volatile private var loaded = false
    private val seriesCache = HashMap<String, SeriesTrackPref>()

    fun init(context: Context) {
        if (loaded) return
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val liked = p.getStringSet(KEY_LIKED, emptySet()).orEmpty().toSet()
        val disliked = p.getStringSet(KEY_DISLIKED, emptySet()).orEmpty().toSet()
        val watched = p.getStringSet(KEY_WATCHED, emptySet()).orEmpty().toSet()
        val recent = parseList(p.getString(KEY_RECENT_LIKED_TITLES, null))
        parseSeriesPrefs(p.getString(KEY_SERIES_PREFS, null))
        _state.value = Snapshot(liked, disliked, watched, recent)
        loaded = true
    }

    fun isLiked(key: String): Boolean = key in _state.value.liked
    fun isDisliked(key: String): Boolean = key in _state.value.disliked
    fun isWatched(key: String): Boolean = key in _state.value.watched

    fun toggleLike(context: Context, key: String, title: String): Boolean {
        init(context)
        val cur = _state.value
        val nowLiked = key !in cur.liked
        val nextLiked = if (nowLiked) cur.liked + key else cur.liked - key
        val nextDisliked = if (nowLiked) cur.disliked - key else cur.disliked
        val nextRecent = if (nowLiked && title.isNotBlank()) {
            (listOf(title.trim()) + cur.recentLikedTitles.filterNot { it.equals(title.trim(), true) }).take(12)
        } else {
            cur.recentLikedTitles
        }
        _state.value = cur.copy(liked = nextLiked, disliked = nextDisliked, recentLikedTitles = nextRecent)
        persist(context)
        return nowLiked
    }

    fun toggleDislike(context: Context, key: String): Boolean {
        init(context)
        val cur = _state.value
        val nowDisliked = key !in cur.disliked
        val nextDisliked = if (nowDisliked) cur.disliked + key else cur.disliked - key
        val nextLiked = if (nowDisliked) cur.liked - key else cur.liked
        _state.value = cur.copy(liked = nextLiked, disliked = nextDisliked)
        persist(context)
        return nowDisliked
    }

    fun toggleWatched(context: Context, key: String, title: String = ""): Boolean {
        init(context)
        val cur = _state.value
        val nowWatched = key !in cur.watched
        val nextWatched = if (nowWatched) cur.watched + key else cur.watched - key
        val nextRecent = if (nowWatched && title.isNotBlank() && cur.recentLikedTitles.isEmpty()) {
            listOf(title.trim())
        } else {
            cur.recentLikedTitles
        }
        _state.value = cur.copy(watched = nextWatched, recentLikedTitles = nextRecent)
        persist(context)
        return nowWatched
    }

    fun seriesPref(context: Context, seriesKey: String): SeriesTrackPref? {
        init(context)
        return seriesCache[seriesKey.lowercase().trim()]
    }

    fun saveSeriesPref(
        context: Context,
        seriesKey: String,
        audioLang: String? = null,
        subtitleLang: String? = null,
        speed: Float? = null,
    ) {
        init(context)
        val k = seriesKey.lowercase().trim()
        if (k.isBlank()) return
        val prev = seriesCache[k] ?: SeriesTrackPref()
        seriesCache[k] = SeriesTrackPref(
            audioLang = audioLang ?: prev.audioLang,
            subtitleLang = subtitleLang ?: prev.subtitleLang,
            speed = speed ?: prev.speed,
        )
        val obj = JSONObject()
        seriesCache.forEach { (key, pref) ->
            val inner = JSONObject()
            pref.audioLang?.let { inner.put("a", it) }
            pref.subtitleLang?.let { inner.put("s", it) }
            pref.speed?.let { inner.put("sp", it.toDouble()) }
            obj.put(key, inner)
        }
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_SERIES_PREFS, obj.toString()).apply()
    }

    private fun persist(context: Context) {
        val s = _state.value
        val arr = JSONArray()
        s.recentLikedTitles.forEach { arr.put(it) }
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_LIKED, s.liked)
            .putStringSet(KEY_DISLIKED, s.disliked)
            .putStringSet(KEY_WATCHED, s.watched)
            .putString(KEY_RECENT_LIKED_TITLES, arr.toString())
            .apply()
    }

    private fun parseList(raw: String?): List<String> = runCatching {
        if (raw.isNullOrBlank()) return emptyList()
        val arr = JSONArray(raw)
        List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }
    }.getOrDefault(emptyList())

    private fun parseSeriesPrefs(raw: String?) {
        runCatching {
            if (raw.isNullOrBlank()) return
            val obj = JSONObject(raw)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val inner = obj.optJSONObject(k) ?: continue
                seriesCache[k] = SeriesTrackPref(
                    audioLang = inner.optString("a").takeIf { it.isNotBlank() },
                    subtitleLang = inner.optString("s").takeIf { it.isNotBlank() },
                    speed = if (inner.has("sp")) inner.optDouble("sp").toFloat() else null,
                )
            }
        }
    }
}
