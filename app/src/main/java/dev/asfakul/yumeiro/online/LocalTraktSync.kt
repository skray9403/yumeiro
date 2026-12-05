/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 * Do not remove or alter this notice.
 */
package dev.asfakul.yumeiro.online

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

/**
 * Local-first Trakt-style watch tracker with optional Private GitHub Gist sync.
 *
 * Keys titles canonically by `tmdb:<id>` when known, falling back to `norm:<title>|<year>`,
 * so watched checkmarks and resume timestamps survive switching streaming extensions.
 * Merges across devices by [Entry.updatedAt] (union of [Entry.watchedEpisodes]).
 */
object LocalTraktSync {
    private const val TAG = "LocalTraktSync"
    private const val PREFS = "yumeiro_github_watch_sync_v1"
    private const val KEY_TOKEN = "github_pat"
    private const val KEY_GIST_ID = "gist_id"
    private const val KEY_AUTO_SYNC = "auto_sync"
    private const val KEY_LAST_SYNC = "last_sync_ms"
    private const val FILE_NAME = "watch_state_v1.json"
    private const val GIST_FILENAME = "yumeiro_watch_state.json"

    enum class Status { WATCHING, COMPLETED, PLAN_TO_WATCH, DROPPED }

    @Immutable
    data class Entry(
        val canonicalKey: String,
        val title: String,
        val tmdbId: Int? = null,
        val isTv: Boolean = false,
        val posterUrl: String? = null,
        val status: Status = Status.WATCHING,
        val watchedEpisodes: Set<String> = emptySet(),
        val lastEpisodeCode: String? = null,
        val positionMs: Long = 0L,
        val durationMs: Long = 0L,
        val updatedAt: Long = System.currentTimeMillis(),
    )

    @Immutable
    data class Config(
        val githubToken: String = "",
        val gistId: String = "",
        val autoSync: Boolean = true,
        val lastSyncMs: Long = 0L,
        val lastSyncNote: String = "",
    ) {
        val configured: Boolean get() = githubToken.isNotBlank()
    }

    @Immutable
    data class Snapshot(
        val entries: Map<String, Entry> = emptyMap(),
        val config: Config = Config(),
        val syncing: Boolean = false,
    )

    private val mutex = Mutex()
    private val _state = MutableStateFlow(Snapshot())
    val state: StateFlow<Snapshot> = _state.asStateFlow()

    @Volatile private var loaded = false

    fun canonicalKey(title: String, tmdbId: Int? = null, isTv: Boolean = false): String {
        if (tmdbId != null && tmdbId > 0) return if (isTv) "tmdb:tv:$tmdbId" else "tmdb:m:$tmdbId"
        val norm = title.lowercase(Locale.US)
            .replace(Regex("\\([^)]*\\)"), " ")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
        return "norm:${if (isTv) "tv" else "m"}:$norm"
    }

    fun episodeCode(season: Int?, episode: Int?): String {
        val s = (season ?: 1).coerceAtLeast(1)
        val e = (episode ?: 1).coerceAtLeast(1)
        return "S%02dE%02d".format(Locale.US, s, e)
    }

    fun init(context: Context) {
        if (loaded) return
        loaded = true
        val app = context.applicationContext
        val p = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cfg = Config(
            githubToken = p.getString(KEY_TOKEN, "").orEmpty(),
            gistId = p.getString(KEY_GIST_ID, "").orEmpty(),
            autoSync = p.getBoolean(KEY_AUTO_SYNC, true),
            lastSyncMs = p.getLong(KEY_LAST_SYNC, 0L),
        )
        val entries = runCatching { readLocalFile(app) }.getOrDefault(emptyMap())
        _state.value = Snapshot(entries = entries, config = cfg)
    }

    fun saveConfig(context: Context, githubToken: String, gistId: String, autoSync: Boolean) {
        init(context)
        val app = context.applicationContext
        val cleanToken = githubToken.trim()
        val cleanGist = gistId.trim()
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_TOKEN, cleanToken)
            .putString(KEY_GIST_ID, cleanGist)
            .putBoolean(KEY_AUTO_SYNC, autoSync)
            .apply()
        val cur = _state.value
        _state.value = cur.copy(
            config = cur.config.copy(
                githubToken = cleanToken,
                gistId = cleanGist,
                autoSync = autoSync,
            )
        )
    }

    fun isWatched(title: String, tmdbId: Int? = null, isTv: Boolean = false, epCode: String? = null): Boolean {
        val map = _state.value.entries
        val byId = if (tmdbId != null && tmdbId > 0) map[canonicalKey(title, tmdbId, isTv)] else null
        val entry = byId ?: map[canonicalKey(title, null, isTv)] ?: return false
        return if (epCode.isNullOrBlank()) {
            entry.status == Status.COMPLETED
        } else {
            epCode in entry.watchedEpisodes
        }
    }

    fun markWatched(
        context: Context,
        title: String,
        tmdbId: Int? = null,
        isTv: Boolean = false,
        posterUrl: String? = null,
        epCode: String? = null,
        watched: Boolean = true,
    ) {
        init(context)
        val key = canonicalKey(title, tmdbId, isTv)
        val now = System.currentTimeMillis()
        val curMap = _state.value.entries.toMutableMap()
        val prev = curMap[key] ?: Entry(
            canonicalKey = key,
            title = title,
            tmdbId = tmdbId,
            isTv = isTv,
            posterUrl = posterUrl,
        )
        val updated = if (epCode.isNullOrBlank()) {
            prev.copy(
                title = title.ifBlank { prev.title },
                tmdbId = tmdbId ?: prev.tmdbId,
                posterUrl = posterUrl ?: prev.posterUrl,
                status = if (watched) Status.COMPLETED else Status.WATCHING,
                updatedAt = now,
            )
        } else {
            val eps = prev.watchedEpisodes.toMutableSet()
            if (watched) eps.add(epCode) else eps.remove(epCode)
            prev.copy(
                title = title.ifBlank { prev.title },
                tmdbId = tmdbId ?: prev.tmdbId,
                isTv = true,
                posterUrl = posterUrl ?: prev.posterUrl,
                status = Status.WATCHING,
                watchedEpisodes = eps,
                lastEpisodeCode = if (watched) epCode else prev.lastEpisodeCode,
                updatedAt = now,
            )
        }
        curMap[key] = updated
        _state.value = _state.value.copy(entries = curMap)
        writeLocalFile(context.applicationContext, curMap)
    }

    fun recordProgress(
        context: Context,
        title: String,
        tmdbId: Int? = null,
        isTv: Boolean = false,
        posterUrl: String? = null,
        epCode: String? = null,
        positionMs: Long,
        durationMs: Long,
    ) {
        init(context)
        val key = canonicalKey(title, tmdbId, isTv)
        val now = System.currentTimeMillis()
        val curMap = _state.value.entries.toMutableMap()
        val prev = curMap[key] ?: Entry(
            canonicalKey = key,
            title = title,
            tmdbId = tmdbId,
            isTv = isTv,
            posterUrl = posterUrl,
        )
        val finished = durationMs > 0L && positionMs >= (durationMs * 0.92).toLong()
        val eps = prev.watchedEpisodes.toMutableSet()
        if (finished && !epCode.isNullOrBlank()) eps.add(epCode)
        curMap[key] = prev.copy(
            title = title.ifBlank { prev.title },
            tmdbId = tmdbId ?: prev.tmdbId,
            isTv = isTv || prev.isTv,
            posterUrl = posterUrl ?: prev.posterUrl,
            status = if (finished && !isTv) Status.COMPLETED else Status.WATCHING,
            watchedEpisodes = eps,
            lastEpisodeCode = epCode ?: prev.lastEpisodeCode,
            positionMs = positionMs.coerceAtLeast(0L),
            durationMs = durationMs.coerceAtLeast(0L),
            updatedAt = now,
        )
        _state.value = _state.value.copy(entries = curMap)
        writeLocalFile(context.applicationContext, curMap)
    }

    /**
     * Two-way timestamp merge with a private GitHub Gist (`yumeiro_watch_state.json`).
     * Auto-creates a private Gist if [Config.gistId] is blank.
     */
    suspend fun syncWithGitHub(context: Context): Result<String> = withContext(Dispatchers.IO) {
        init(context)
        mutex.withLock {
            val app = context.applicationContext
            val cfg = _state.value.config
            if (!cfg.configured) return@withLock Result.failure(IllegalStateException("Add a GitHub token with gist scope first"))
            _state.value = _state.value.copy(syncing = true)
            try {
                val client = YumeiroHttp.shared
                var gistId = cfg.gistId
                var remoteEntries: Map<String, Entry> = emptyMap()

                // 1. Pull remote Gist if we have an ID
                if (gistId.isNotBlank()) {
                    val getReq = Request.Builder()
                        .url("https://api.github.com/gists/$gistId")
                        .header("Authorization", "Bearer ${cfg.githubToken}")
                        .header("Accept", "application/vnd.github+json")
                        .build()
                    client.newCall(getReq).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val body = resp.body?.string().orEmpty()
                            val files = JSONObject(body).optJSONObject("files")
                            val content = files?.optJSONObject(GIST_FILENAME)?.optString("content").orEmpty()
                            if (content.isNotBlank()) remoteEntries = parseJson(content)
                        } else if (resp.code == 404) {
                            gistId = "" // recreate cleanly
                        } else {
                            return@withLock Result.failure(IllegalStateException("GitHub pull failed (HTTP ${resp.code})"))
                        }
                    }
                }

                // 2. Merge local + remote by updatedAt (union watchedEpisodes)
                val merged = mergeEntries(_state.value.entries, remoteEntries)
                val payloadJson = serializeJson(merged)

                // 3. Push merged snapshot to private Gist
                val filesObj = JSONObject().put(GIST_FILENAME, JSONObject().put("content", payloadJson))
                val gistPayload = JSONObject().put("files", filesObj)
                val pushReq = if (gistId.isBlank()) {
                    gistPayload.put("description", "Yumeiro Private Watch Status Sync").put("public", false)
                    Request.Builder()
                        .url("https://api.github.com/gists")
                        .header("Authorization", "Bearer ${cfg.githubToken}")
                        .header("Accept", "application/vnd.github+json")
                        .post(gistPayload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                        .build()
                } else {
                    Request.Builder()
                        .url("https://api.github.com/gists/$gistId")
                        .header("Authorization", "Bearer ${cfg.githubToken}")
                        .header("Accept", "application/vnd.github+json")
                        .patch(gistPayload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                        .build()
                }

                client.newCall(pushReq).execute().use { resp ->
                    val respText = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        return@withLock Result.failure(IllegalStateException("GitHub push failed (HTTP ${resp.code})"))
                    }
                    if (gistId.isBlank()) {
                        gistId = JSONObject(respText).optString("id", "")
                    }
                }

                val now = System.currentTimeMillis()
                writeLocalFile(app, merged)
                app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putString(KEY_GIST_ID, gistId)
                    .putLong(KEY_LAST_SYNC, now)
                    .apply()
                val note = "Synced ${merged.size} titles to private Gist"
                _state.value = _state.value.copy(
                    entries = merged,
                    config = _state.value.config.copy(gistId = gistId, lastSyncMs = now, lastSyncNote = note),
                    syncing = false,
                )
                Result.success(note)
            } catch (t: Throwable) {
                Log.w(TAG, "GitHub sync error", t)
                _state.value = _state.value.copy(
                    config = _state.value.config.copy(lastSyncNote = t.message ?: "Sync failed"),
                    syncing = false,
                )
                Result.failure(t)
            }
        }
    }

    private fun mergeEntries(local: Map<String, Entry>, remote: Map<String, Entry>): Map<String, Entry> {
        val out = LinkedHashMap<String, Entry>(local.size + remote.size)
        val keys = (local.keys + remote.keys)
        for (k in keys) {
            val l = local[k]
            val r = remote[k]
            out[k] = when {
                l == null -> r!!
                r == null -> l
                else -> {
                    val newer = if (l.updatedAt >= r.updatedAt) l else r
                    val older = if (l.updatedAt >= r.updatedAt) r else l
                    newer.copy(
                        tmdbId = newer.tmdbId ?: older.tmdbId,
                        posterUrl = newer.posterUrl ?: older.posterUrl,
                        watchedEpisodes = newer.watchedEpisodes + older.watchedEpisodes,
                    )
                }
            }
        }
        return out
    }

    private fun readLocalFile(context: Context): Map<String, Entry> {
        val f = File(context.filesDir, FILE_NAME)
        if (!f.exists()) return emptyMap()
        return parseJson(f.readText())
    }

    private fun writeLocalFile(context: Context, map: Map<String, Entry>) {
        runCatching {
            val f = File(context.filesDir, FILE_NAME)
            val tmp = File(context.filesDir, "$FILE_NAME.tmp")
            tmp.writeText(serializeJson(map))
            tmp.renameTo(f)
        }.onFailure { Log.w(TAG, "writeLocalFile", it) }
    }

    private fun serializeJson(map: Map<String, Entry>): String {
        val arr = JSONArray()
        map.values.sortedByDescending { it.updatedAt }.take(500).forEach { e ->
            val eps = JSONArray()
            e.watchedEpisodes.sorted().forEach { eps.put(it) }
            arr.put(
                JSONObject()
                    .put("k", e.canonicalKey)
                    .put("t", e.title)
                    .put("id", e.tmdbId ?: 0)
                    .put("tv", e.isTv)
                    .put("p", e.posterUrl ?: "")
                    .put("st", e.status.name)
                    .put("ep", eps)
                    .put("le", e.lastEpisodeCode ?: "")
                    .put("pos", e.positionMs)
                    .put("dur", e.durationMs)
                    .put("u", e.updatedAt)
            )
        }
        return JSONObject().put("v", 1).put("items", arr).toString()
    }

    private fun parseJson(raw: String): Map<String, Entry> {
        val root = JSONObject(raw)
        val arr = root.optJSONArray("items") ?: return emptyMap()
        val out = LinkedHashMap<String, Entry>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val k = o.optString("k").ifBlank { continue }
            val epArr = o.optJSONArray("ep")
            val eps = LinkedHashSet<String>()
            if (epArr != null) {
                for (j in 0 until epArr.length()) {
                    epArr.optString(j).takeIf { it.isNotBlank() }?.let { eps.add(it) }
                }
            }
            val st = runCatching { Status.valueOf(o.optString("st", "WATCHING")) }.getOrDefault(Status.WATCHING)
            val idVal = o.optInt("id", 0).takeIf { it > 0 }
            out[k] = Entry(
                canonicalKey = k,
                title = o.optString("t", ""),
                tmdbId = idVal,
                isTv = o.optBoolean("tv", false),
                posterUrl = o.optString("p").takeIf { it.isNotBlank() },
                status = st,
                watchedEpisodes = eps,
                lastEpisodeCode = o.optString("le").takeIf { it.isNotBlank() },
                positionMs = o.optLong("pos", 0L),
                durationMs = o.optLong("dur", 0L),
                updatedAt = o.optLong("u", 0L),
            )
        }
        return out
    }
}
