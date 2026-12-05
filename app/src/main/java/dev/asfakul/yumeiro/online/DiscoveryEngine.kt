/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
package dev.asfakul.yumeiro.online

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Unified Open Discovery & Metadata Engine:
 * - Trakt API v2 (Genre + Language + Format Home filtering, /related "Because you watched", 2-way Scrobbling)
 * - TMDB API (Discover + /recommendations + crisp artwork)
 * - Cinemeta keyless catalog fallback (works out-of-the-box with zero API keys!)
 * - OpenSubtitles v3 keyless subtitle lookup
 * - Public Domain / Internet Archive classic cinema catalog
 * - Local Taste Profile re-ranker for "Top picks for you"
 */
object DiscoveryEngine {
    private const val PREFS = "yumeiro_discovery_prefs"
    private const val KEY_TRAKT_CLIENT = "trakt_client_id"
    private const val KEY_TRAKT_TOKEN = "trakt_oauth_token"
    private const val KEY_TMDB_KEY = "tmdb_api_key"

    enum class HomeFilter(
        val label: String,
        val mediaType: String, // "all", "movie", "series"
        val traktGenre: String? = null,
        val tmdbGenreId: Int? = null,
        val language: String? = null,
    ) {
        ALL("All", "all"),
        MOVIES("Movies", "movie"),
        TV_SHOWS("TV Shows", "series"),
        ENGLISH("English", "all", language = "en"),
        HINDI("Hindi", "all", language = "hi"),
        ACTION("Action", "all", traktGenre = "action", tmdbGenreId = 28),
        COMEDY("Comedy", "all", traktGenre = "comedy", tmdbGenreId = 35),
        THRILLER("Thriller", "all", traktGenre = "thriller", tmdbGenreId = 53),
        SCI_FI("Sci-Fi", "all", traktGenre = "science-fiction", tmdbGenreId = 878),
        ANIME("Anime", "series", traktGenre = "anime", tmdbGenreId = 16, language = "ja"),
    }

    data class Config(
        val traktClientId: String = "",
        val traktOAuthToken: String = "",
        val tmdbApiKey: String = "",
    )

    private val _config = MutableStateFlow(Config())
    val config: StateFlow<Config> = _config.asStateFlow()

    @Volatile private var loaded = false

    private val http by lazy { YumeiroHttp.derived(10_000L, 12_000L) }

    fun init(context: Context) {
        if (loaded) return
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        _config.value = Config(
            traktClientId = p.getString(KEY_TRAKT_CLIENT, "").orEmpty(),
            traktOAuthToken = p.getString(KEY_TRAKT_TOKEN, "").orEmpty(),
            tmdbApiKey = p.getString(KEY_TMDB_KEY, "").orEmpty(),
        )
        loaded = true
    }

    fun saveConfig(context: Context, traktClientId: String, traktToken: String, tmdbKey: String) {
        val clean = Config(traktClientId.trim(), traktToken.trim(), tmdbKey.trim())
        _config.value = clean
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TRAKT_CLIENT, clean.traktClientId)
            .putString(KEY_TRAKT_TOKEN, clean.traktOAuthToken)
            .putString(KEY_TMDB_KEY, clean.tmdbApiKey)
            .apply()
    }

    /** Re-ranks candidates using TasteProfileStore + OnlineBookmarks (including Letterboxd) + OnlineHistory. */
    fun rankForUser(context: Context, items: List<OnlineItem>): List<OnlineItem> {
        TasteProfileStore.init(context)
        val taste = TasteProfileStore.state.value
        val bookmarks = OnlineBookmarks.items.value.map { it.name.lowercase() }.toSet()
        val likedWords = taste.recentLikedTitles
            .flatMap { it.lowercase().split(Regex("\\W+")) }
            .filter { it.length >= 4 }
            .toSet()

        return items
            .filterNot { it.key in taste.disliked }
            .sortedByDescending { item ->
                var score = item.score ?: 6.5
                if (item.key in taste.liked) score += 4.0
                if (item.key in taste.watched) score -= 2.5
                val lower = item.name.lowercase()
                if (lower in bookmarks) score += 2.5
                if (likedWords.any { w -> w in lower }) score += 1.2
                score
            }
    }

    /** Fetches genre/language filtered shelf via Trakt (if key set) -> TMDB (if key set) -> Cinemeta (keyless). */
    suspend fun fetchFilteredShelf(context: Context, filter: HomeFilter): List<OnlineItem> = withContext(Dispatchers.IO) {
        init(context)
        if (filter.traktGenre == "anime") {
            val ani = fetchFromAniList()
            if (ani.isNotEmpty()) return@withContext ani
        }
        val cfg = _config.value
        if (cfg.traktClientId.isNotBlank()) {
            val trakt = fetchFromTrakt(cfg.traktClientId, filter)
            if (trakt.isNotEmpty()) return@withContext trakt
        }
        if (cfg.tmdbApiKey.isNotBlank()) {
            val tmdb = fetchFromTmdb(cfg.tmdbApiKey, filter)
            if (tmdb.isNotEmpty()) return@withContext tmdb
        }
        fetchFromCinemeta(filter)
    }

    /** "Because you watched [seedTitle]" shelf via Trakt /related, TMDB /recommendations, or Cinemeta search. */
    suspend fun fetchBecauseYouWatched(context: Context, seedTitle: String): List<OnlineItem> = withContext(Dispatchers.IO) {
        init(context)
        val cfg = _config.value
        val encoded = URLEncoder.encode(seedTitle.trim(), "UTF-8")
        if (cfg.traktClientId.isNotBlank()) {
            val res = runCatching {
                val searchReq = Request.Builder()
                    .url("https://api.trakt.tv/search/movie,show?query=$encoded&limit=1")
                    .header("trakt-api-version", "2")
                    .header("trakt-api-key", cfg.traktClientId)
                    .build()
                val first = http.newCall(searchReq).execute().use { r ->
                    if (!r.isSuccessful) return@runCatching emptyList()
                    JSONArray(r.body?.string().orEmpty()).optJSONObject(0)
                } ?: return@runCatching emptyList()
                val type = first.optString("type", "movie")
                val obj = first.optJSONObject(type) ?: return@runCatching emptyList()
                val slug = obj.optJSONObject("ids")?.optString("slug").orEmpty()
                if (slug.isBlank()) return@runCatching emptyList()
                val endpoint = if (type == "show") "shows" else "movies"
                val relReq = Request.Builder()
                    .url("https://api.trakt.tv/$endpoint/$slug/related?limit=15")
                    .header("trakt-api-version", "2")
                    .header("trakt-api-key", cfg.traktClientId)
                    .build()
                http.newCall(relReq).execute().use { r ->
                    if (!r.isSuccessful) emptyList()
                    else parseTraktArray(JSONArray(r.body?.string().orEmpty()), if (type == "show") "TV series" else "Movie")
                }
            }.getOrDefault(emptyList())
            if (res.isNotEmpty()) return@withContext res
        }
        if (cfg.tmdbApiKey.isNotBlank()) {
            val res = runCatching {
                val sReq = Request.Builder()
                    .url("https://api.themoviedb.org/3/search/multi?api_key=${cfg.tmdbApiKey}&query=$encoded")
                    .build()
                val first = http.newCall(sReq).execute().use { r ->
                    if (!r.isSuccessful) return@runCatching emptyList()
                    JSONObject(r.body?.string().orEmpty()).optJSONArray("results")?.optJSONObject(0)
                } ?: return@runCatching emptyList()
                val id = first.optInt("id", 0)
                val mt = first.optString("media_type", "movie").takeIf { it == "movie" || it == "tv" } ?: "movie"
                if (id == 0) return@runCatching emptyList()
                val recReq = Request.Builder()
                    .url("https://api.themoviedb.org/3/$mt/$id/recommendations?api_key=${cfg.tmdbApiKey}")
                    .build()
                http.newCall(recReq).execute().use { r ->
                    if (!r.isSuccessful) emptyList()
                    else parseTmdbResults(JSONObject(r.body?.string().orEmpty()).optJSONArray("results"), mt == "tv")
                }
            }.getOrDefault(emptyList())
            if (res.isNotEmpty()) return@withContext res
        }
        emptyList()
    }

    /** Public Domain / Open Cinema shelf from Internet Archive (legal, zero-key classic movies). */
    suspend fun fetchPublicDomainClassics(): List<OnlineItem> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://archive.org/advancedsearch.php?q=collection%3Afeature_films+AND+mediatype%3Amovies&fl[]=identifier,title,year&sort[]=downloads+desc&rows=14&page=1&output=json"
            val req = Request.Builder().url(url).build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching emptyList()
                val docs = JSONObject(resp.body?.string().orEmpty()).optJSONObject("response")?.optJSONArray("docs")
                    ?: return@runCatching emptyList()
                List(docs.length()) { i ->
                    val d = docs.getJSONObject(i)
                    val id = d.optString("identifier")
                    val title = d.optString("title").ifBlank { id }
                    OnlineItem(
                        name = title,
                        url = "https://archive.org/details/$id",
                        api = "Archive.org",
                        posterUrl = "https://archive.org/services/img/$id",
                        type = "Movie",
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    /** Trakt Two-Way Scrobble (start / pause / stop) when user has connected a Trakt OAuth token. */
    suspend fun scrobbleTrakt(
        context: Context,
        action: String, // "start", "pause", "stop"
        title: String,
        progressPercent: Float,
        isSeries: Boolean = false,
    ) = withContext(Dispatchers.IO) {
        init(context)
        val cfg = _config.value
        if (cfg.traktClientId.isBlank() || cfg.traktOAuthToken.isBlank() || title.isBlank()) return@withContext
        runCatching {
            val payload = JSONObject().apply {
                put("progress", progressPercent.coerceIn(0f, 100f).toDouble())
                val key = if (isSeries) "show" else "movie"
                put(key, JSONObject().put("title", title))
            }
            val req = Request.Builder()
                .url("https://api.trakt.tv/scrobble/$action")
                .header("trakt-api-version", "2")
                .header("trakt-api-key", cfg.traktClientId)
                .header("Authorization", "Bearer ${cfg.traktOAuthToken}")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()
            http.newCall(req).execute().close()
        }
    }

    /** OpenSubtitles v3 keyless subtitle lookup by IMDb ID (e.g. tt1877830). */
    suspend fun fetchOpenSubtitlesV3(imdbId: String, isSeries: Boolean = false, season: Int = 1, episode: Int = 1): List<OnlineSubtitle> =
        withContext(Dispatchers.IO) {
            if (!imdbId.startsWith("tt")) return@withContext emptyList()
            runCatching {
                val path = if (isSeries) "subtitles/series/$imdbId:$season:$episode.json" else "subtitles/movie/$imdbId.json"
                val req = Request.Builder().url("https://opensubtitles-v3.strem.io/$path").build()
                http.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching emptyList()
                    val arr = JSONObject(resp.body?.string().orEmpty()).optJSONArray("subtitles") ?: return@runCatching emptyList()
                    buildList {
                        for (i in 0 until arr.length().coerceAtMost(20)) {
                            val o = arr.optJSONObject(i) ?: continue
                            val url = o.optString("url")
                            val lang = o.optString("lang", "English")
                            if (url.startsWith("http")) {
                                add(OnlineSubtitle(language = "$lang (OpenSubtitles v3)", url = url, headers = emptyMap()))
                            }
                        }
                    }
                }
            }.getOrDefault(emptyList())
        }

    private fun fetchFromTrakt(clientId: String, filter: HomeFilter): List<OnlineItem> = runCatching {
        val kind = if (filter.mediaType == "series") "shows" else "movies"
        val params = buildList {
            add("limit=18")
            filter.traktGenre?.let { add("genres=$it") }
            filter.language?.let { add("languages=$it") }
        }.joinToString("&")
        val req = Request.Builder()
            .url("https://api.trakt.tv/$kind/popular?$params")
            .header("trakt-api-version", "2")
            .header("trakt-api-key", clientId)
            .build()
        http.newCall(req).execute().use { r ->
            if (!r.isSuccessful) return@runCatching emptyList()
            parseTraktArray(JSONArray(r.body?.string().orEmpty()), if (kind == "shows") "TV series" else "Movie")
        }
    }.getOrDefault(emptyList())

    private fun parseTraktArray(arr: JSONArray, typeLabel: String): List<OnlineItem> = buildList {
        for (i in 0 until arr.length()) {
            val raw = arr.optJSONObject(i) ?: continue
            val obj = raw.optJSONObject("movie") ?: raw.optJSONObject("show") ?: raw
            val title = obj.optString("title").trim()
            val ids = obj.optJSONObject("ids")
            val imdb = ids?.optString("imdb").orEmpty()
            val slug = ids?.optString("slug").orEmpty().ifBlank { title.lowercase().replace(" ", "-") }
            if (title.isBlank()) continue
            val poster = if (imdb.startsWith("tt")) "https://images.metahub.space/poster/medium/$imdb/img" else null
            add(
                OnlineItem(
                    name = title,
                    url = "https://trakt.tv/${if (typeLabel == "Movie") "movies" else "shows"}/$slug",
                    api = "Trakt",
                    posterUrl = poster,
                    type = typeLabel,
                ),
            )
        }
    }

    private fun fetchFromTmdb(apiKey: String, filter: HomeFilter): List<OnlineItem> = runCatching {
        val isTv = filter.mediaType == "series"
        val endpoint = if (isTv) "tv" else "movie"
        val params = buildList {
            add("api_key=$apiKey")
            add("sort_by=popularity.desc")
            filter.tmdbGenreId?.let { add("with_genres=$it") }
            filter.language?.let { add("with_original_language=$it") }
        }.joinToString("&")
        val req = Request.Builder().url("https://api.themoviedb.org/3/discover/$endpoint?$params").build()
        http.newCall(req).execute().use { r ->
            if (!r.isSuccessful) return@runCatching emptyList()
            parseTmdbResults(JSONObject(r.body?.string().orEmpty()).optJSONArray("results"), isTv)
        }
    }.getOrDefault(emptyList())

    private fun parseTmdbResults(arr: JSONArray?, isTv: Boolean): List<OnlineItem> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length().coerceAtMost(18)) {
                val o = arr.optJSONObject(i) ?: continue
                val title = o.optString(if (isTv) "name" else "title").ifBlank { o.optString("title") }.trim()
                val id = o.optInt("id", 0)
                val posterPath = o.optString("poster_path").takeIf { it.startsWith("/") }
                if (title.isBlank() || id == 0) continue
                add(
                    OnlineItem(
                        name = title,
                        url = "https://www.themoviedb.org/${if (isTv) "tv" else "movie"}/$id",
                        api = "TMDB",
                        posterUrl = posterPath?.let { "https://image.tmdb.org/t/p/w500$it" },
                        type = if (isTv) "TV series" else "Movie",
                        score = o.optDouble("vote_average", 0.0).takeIf { it > 0.0 },
                    ),
                )
            }
        }
    }

    /** Keyless Cinemeta catalog fallback so Genre & Format Home filters work immediately with zero setup. */
    private fun fetchFromCinemeta(filter: HomeFilter): List<OnlineItem> = runCatching {
        val type = if (filter.mediaType == "series") "series" else "movie"
        val genreSuffix = filter.traktGenre?.let { g ->
            val mapped = when (g) {
                "science-fiction" -> "Sci-Fi"
                "anime" -> "Animation"
                else -> g.replaceFirstChar { it.uppercase() }
            }
            "/genre=${URLEncoder.encode(mapped, "UTF-8")}"
        }.orEmpty()
        val url = "https://v3-cinemeta.strem.io/catalog/$type/top$genreSuffix.json"
        val req = Request.Builder().url(url).build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching emptyList()
            val metas = JSONObject(resp.body?.string().orEmpty()).optJSONArray("metas") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until metas.length().coerceAtMost(18)) {
                    val m = metas.optJSONObject(i) ?: continue
                    val name = m.optString("name").trim()
                    val id = m.optString("id").trim()
                    val poster = m.optString("poster").takeIf { it.startsWith("http") }
                        ?: id.takeIf { it.startsWith("tt") }?.let { "https://images.metahub.space/poster/medium/$it/img" }
                    if (name.isBlank() || id.isBlank()) continue
                    add(
                        OnlineItem(
                            name = name,
                            url = "https://www.imdb.com/title/$id/",
                            api = "Cinemeta",
                            posterUrl = poster,
                            type = if (type == "series") "TV series" else "Movie",
                            score = m.optString("imdbRating").toDoubleOrNull(),
                        ),
                    )
                }
            }
        }
    }.getOrDefault(emptyList())


    /** Keyless AniList GraphQL trending anime shelf with high-res cover artwork. */
    private fun fetchFromAniList(): List<OnlineItem> = runCatching {
        val gql = JSONObject().put(
            "query",
            "query { Page(page:1, perPage:18) { media(type:ANIME, sort:TRENDING_DESC) { id title { english romaji } coverImage { large } averageScore } } }",
        ).toString()
        val body = gql.toRequestBody("application/json; charset=utf-8".toMediaType())
        val req = Request.Builder()
            .url("https://graphql.anilist.co")
            .post(body)
            .build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching emptyList()
            val arr = JSONObject(resp.body?.string().orEmpty())
                .optJSONObject("data")?.optJSONObject("Page")?.optJSONArray("media")
                ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val m = arr.optJSONObject(i) ?: continue
                    val t = m.optJSONObject("title")
                    val name = t?.optString("english")?.takeIf { it.isNotBlank() && it != "null" }
                        ?: t?.optString("romaji")?.takeIf { it.isNotBlank() }
                        ?: continue
                    val id = m.optInt("id", 0)
                    val poster = m.optJSONObject("coverImage")?.optString("large")?.takeIf { it.startsWith("http") }
                    val score = m.optInt("averageScore", 0).takeIf { it > 0 }?.let { it / 10.0 }
                    add(
                        OnlineItem(
                            name = name,
                            url = "https://anilist.co/anime/$id",
                            api = "AniList",
                            posterUrl = poster,
                            type = "Anime",
                            score = score,
                        ),
                    )
                }
            }
        }
    }.getOrDefault(emptyList())
}
