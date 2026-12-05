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
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * One-way public Letterboxd Watchlist sync (Letterboxd -> Yumeiro Watchlist).
 * No API key or login required: pulls public https://letterboxd.com/<username>/watchlist/ pages
 * and saves each film into [OnlineBookmarks] under api = "Letterboxd".
 */
object LetterboxdSync {
    const val API_NAME = "Letterboxd"
    private const val PREFS = "yumeiro_letterboxd_sync"
    private const val KEY_USER = "username"
    private const val KEY_LAST_SYNC = "last_sync_ms"
    private const val KEY_LAST_COUNT = "last_count"
    private const val KEY_ACCOUNTS = "accounts_json"

    data class AccountEntry(
        val id: String,
        val label: String,
        val target: String,
        val isPrivateCsv: Boolean = false,
        val lastSyncMs: Long = 0L,
        val filmCount: Int = 0,
    )

    data class State(
        val username: String = "",
        val accounts: List<AccountEntry> = emptyList(),
        val syncing: Boolean = false,
        val lastSyncMs: Long = 0L,
        val lastCount: Int = 0,
        val error: String? = null,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    @Volatile private var initialized = false

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    // Matches both Letterboxd's 2026 React LazyPoster (<li class="griditem"> / <div class="react-component" data-component-class="LazyPoster">)
    // and legacy <li class="poster-container"> markup.
    private val FILM_CONTAINER_RX = Regex(
        """<li[^>]*class="[^"]*(?:griditem|poster-container)[^"]*"[^>]*>(.*?)</li>""",
        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
    )
    private val REACT_POSTER_RX = Regex(
        """<div[^>]*data-component-class="LazyPoster"[^>]*>""",
        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
    )
    private val DATA_ATTR_FILM_NAME = Regex("""data-film-name="([^"]+)"""")
    private val DATA_ATTR_ITEM_NAME = Regex("""data-item-name="([^"]+)"""")
    private val DATA_ATTR_ITEM_SLUG = Regex("""data-item-slug="([^"]+)"""")
    private val DATA_ATTR_ITEM_LINK = Regex("""data-item-link="/film/([^/"]+)/?"""")
    private val DATA_ATTR_SLUG = Regex("""data-film-slug="([^"]+)"""")
    private val DATA_ATTR_TARGET = Regex("""data-target-link="/film/([^/"]+)/?"""")
    private val IMG_ALT_RX = Regex("""<img[^>]*alt="([^"]+)"""")
    private val IMG_SRC_RX = Regex("""<img[^>]*\b(?:data-src|src)="(https://[^"]+\.(?:jpg|jpeg|png|webp)[^"]*)"""")

    private fun parseAccounts(raw: String?): List<AccountEntry> = runCatching {
        if (raw.isNullOrBlank()) return@runCatching emptyList()
        val arr = org.json.JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").ifBlank { continue }
                add(
                    AccountEntry(
                        id = id,
                        label = o.optString("label").ifBlank { id },
                        target = o.optString("target"),
                        isPrivateCsv = o.optBoolean("csv", false),
                        lastSyncMs = o.optLong("ts", 0L),
                        filmCount = o.optInt("count", 0),
                    ),
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun saveAccounts(context: Context, list: List<AccountEntry>, latestUser: String, now: Long, totalCount: Int) {
        val arr = org.json.JSONArray()
        list.forEach { a ->
            arr.put(
                org.json.JSONObject()
                    .put("id", a.id)
                    .put("label", a.label)
                    .put("target", a.target)
                    .put("csv", a.isPrivateCsv)
                    .put("ts", a.lastSyncMs)
                    .put("count", a.filmCount),
            )
        }
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_ACCOUNTS, arr.toString())
            .putString(KEY_USER, latestUser)
            .putLong(KEY_LAST_SYNC, now)
            .putInt(KEY_LAST_COUNT, totalCount)
            .apply()
    }

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val savedUser = p.getString(KEY_USER, "").orEmpty()
        val savedTs = p.getLong(KEY_LAST_SYNC, 0L)
        val savedCount = p.getInt(KEY_LAST_COUNT, 0)
        var accounts = parseAccounts(p.getString(KEY_ACCOUNTS, null))
        if (accounts.isEmpty() && savedUser.isNotBlank()) {
            accounts = listOf(
                AccountEntry(
                    id = savedUser.lowercase().trim(),
                    label = savedUser,
                    target = savedUser,
                    isPrivateCsv = false,
                    lastSyncMs = savedTs,
                    filmCount = savedCount,
                ),
            )
        }
        _state.value = State(
            username = savedUser,
            accounts = accounts,
            lastSyncMs = savedTs,
            lastCount = accounts.sumOf { it.filmCount }.takeIf { it > 0 } ?: savedCount,
        )
    }

    fun removeAccount(context: Context, id: String) {
        val appCtx = context.applicationContext
        init(appCtx)
        val next = _state.value.accounts.filterNot { it.id == id }
        val total = next.sumOf { it.filmCount }
        val latest = next.lastOrNull()?.label.orEmpty()
        saveAccounts(appCtx, next, latest, System.currentTimeMillis(), total)
        _state.value = _state.value.copy(
            username = latest,
            accounts = next,
            lastCount = total,
            error = null,
        )
    }

    suspend fun syncAll(context: Context): Result<Int> {
        val appCtx = context.applicationContext
        init(appCtx)
        val targets = _state.value.accounts.filter { !it.isPrivateCsv && it.target.isNotBlank() }
        if (targets.isEmpty()) return Result.failure(IllegalStateException("No Letterboxd accounts or list URLs saved yet"))
        var total = 0
        var lastErr: Throwable? = null
        for (acc in targets) {
            val r = sync(appCtx, acc.target, customLabel = acc.label)
            r.onSuccess { total += it }.onFailure { lastErr = it }
        }
        return if (total > 0 || lastErr == null) Result.success(total) else Result.failure(lastErr!!)
    }

    /** Headless WebView fetch so real Chromium TLS/JS passes Cloudflare on Letterboxd. */
    private suspend fun fetchViaWebView(context: Context, url: String): String? =
        kotlinx.coroutines.withTimeoutOrNull(14_000L) {
            kotlinx.coroutines.suspendCancellableCoroutine { cont ->
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    runCatching {
                        val wv = android.webkit.WebView(context.applicationContext)
                        wv.settings.javaScriptEnabled = true
                        wv.settings.domStorageEnabled = true
                        wv.webViewClient = object : android.webkit.WebViewClient() {
                            override fun onPageFinished(view: android.webkit.WebView, loadedUrl: String?) {
                                view.postDelayed({
                                    view.evaluateJavascript(
                                        "(function(){return document.documentElement ? document.documentElement.outerHTML : '';})();",
                                    ) { raw ->
                                        val html = raw?.trim()?.removePrefix("\"")?.removeSuffix("\"")
                                            ?.replace("\\u003C", "<")
                                            ?.replace("\\u003E", ">")
                                            ?.replace("\\\"", "\"")
                                            ?.replace("\\n", "\n")
                                            ?.replace("\\\\", "\\")
                                        runCatching { view.destroy() }
                                        if (cont.isActive) cont.resumeWith(Result.success(html))
                                    }
                                }, 1200L)
                            }
                        }
                        cont.invokeOnCancellation {
                            android.os.Handler(android.os.Looper.getMainLooper()).post {
                                runCatching { wv.destroy() }
                            }
                        }
                        wv.loadUrl(url)
                    }.onFailure {
                        if (cont.isActive) cont.resumeWith(Result.success(null))
                    }
                }
            }
        }

    /**
     * Imports a private Letterboxd Watchlist or Custom List CSV export (e.g. watchlist.csv from
     * letterboxd.com/settings/data/). Supports standard columns: Date,Name,Year,Letterboxd URI
     * or Position,Name,Year,URL.
     */
    suspend fun importCsv(context: Context, csvContent: String, listLabel: String = "Private List"): Result<Int> =
        withContext(Dispatchers.IO) {
            val appCtx = context.applicationContext
            init(appCtx)
            runCatching {
                val lines = csvContent.lineSequence().map { it.trim() }.filter { it.isNotBlank() }.toList()
                if (lines.size < 2) error("CSV appears empty — export watchlist.csv or a list CSV from Letterboxd")
                val headerCols = parseCsvRow(lines.first()).map { it.lowercase().trim() }
                val nameIdx = headerCols.indexOfFirst { it == "name" || it == "title" }.takeIf { it >= 0 } ?: 1
                val urlIdx = headerCols.indexOfFirst { it.contains("uri") || it.contains("url") }.takeIf { it >= 0 } ?: (headerCols.size - 1)
                OnlineBookmarks.ensureLoaded(appCtx)
                var count = 0
                lines.drop(1).forEach { line ->
                    val cols = parseCsvRow(line)
                    val title = cols.getOrNull(nameIdx)?.trim().orEmpty()
                    if (title.isBlank()) return@forEach
                    val uri = cols.getOrNull(urlIdx)?.trim()?.takeIf { it.startsWith("http") }
                        ?: "https://letterboxd.com/film/${title.lowercase().replace(Regex("[^a-z0-9]+"), "-")}/"
                    val item = OnlineItem(
                        name = title,
                        url = uri,
                        api = API_NAME,
                        posterUrl = null,
                        type = "Movie",
                    )
                    OnlineBookmarks.save(appCtx, item, OnlineBookmarks.Status.PLAN)
                    count++
                }
                if (count == 0) error("No films found in CSV")
                val now = System.currentTimeMillis()
                val label = listLabel.trim().ifBlank { "Private List" }
                val entryId = "csv:" + label.lowercase().replace(Regex("[^a-z0-9]+"), "_")
                val updated = _state.value.accounts.filterNot { it.id == entryId } + AccountEntry(
                    id = entryId,
                    label = label,
                    target = label,
                    isPrivateCsv = true,
                    lastSyncMs = now,
                    filmCount = count,
                )
                val total = updated.sumOf { it.filmCount }
                saveAccounts(appCtx, updated, _state.value.username.ifBlank { label }, now, total)
                _state.value = State(
                    username = _state.value.username.ifBlank { label },
                    accounts = updated,
                    syncing = false,
                    lastSyncMs = now,
                    lastCount = total,
                    error = null,
                )
                count
            }.onFailure { err ->
                _state.value = _state.value.copy(syncing = false, error = err.message ?: "CSV import failed")
            }
        }

    private fun parseCsvRow(line: String): List<String> {
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> { sb.append('"'); i++ }
                c == '"' -> inQuotes = !inQuotes
                c == ',' && !inQuotes -> { out.add(sb.toString()); sb.clear() }
                else -> sb.append(c)
            }
            i++
        }
        out.add(sb.toString())
        return out
    }

    fun clear(context: Context) {
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        p.edit().clear().apply()
        _state.value = State()
    }

    private fun unescapeHtml(raw: String): String = raw
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .trim()

    internal data class ParsedFilm(
        val title: String,
        val slug: String,
        val posterUrl: String?,
    )

    internal fun parseWatchlistHtml(html: String): List<ParsedFilm> {
        val out = LinkedHashMap<String, ParsedFilm>()
        fun extractBlock(block: String) {
            val slug = DATA_ATTR_ITEM_SLUG.find(block)?.groupValues?.get(1)
                ?: DATA_ATTR_ITEM_LINK.find(block)?.groupValues?.get(1)
                ?: DATA_ATTR_SLUG.find(block)?.groupValues?.get(1)
                ?: DATA_ATTR_TARGET.find(block)?.groupValues?.get(1)
                ?: return
            val rawName = DATA_ATTR_ITEM_NAME.find(block)?.groupValues?.get(1)
                ?: DATA_ATTR_FILM_NAME.find(block)?.groupValues?.get(1)
                ?: IMG_ALT_RX.find(block)?.groupValues?.get(1)
                ?: slug.replace('-', ' ').replaceFirstChar { it.uppercase() }
            // Strip trailing "(2024)" year suffix from data-item-name for cleaner search matching
            val title = unescapeHtml(rawName).replace(Regex("""\s*\(\d{4}\)$"""), "").trim()
            if (title.isBlank()) return
            val poster = IMG_SRC_RX.find(block)?.groupValues?.get(1)
                ?.takeIf { !it.contains("empty-poster", ignoreCase = true) }
            out.putIfAbsent(slug, ParsedFilm(title = title, slug = slug, posterUrl = poster))
        }
        for (match in FILM_CONTAINER_RX.findAll(html)) {
            extractBlock(match.groupValues[1])
        }
        if (out.isEmpty()) {
            for (match in REACT_POSTER_RX.findAll(html)) {
                extractBlock(match.value)
            }
        }
        return out.values.toList()
    }

    suspend fun sync(context: Context, usernameRaw: String, customLabel: String? = null): Result<Int> {
        val appCtx = context.applicationContext
        init(appCtx)
        val cleanedInput = usernameRaw.trim()
        val isCustomListUrl = cleanedInput.startsWith("http://") || cleanedInput.startsWith("https://")
        val username = if (isCustomListUrl) cleanedInput else cleanedInput.removePrefix("@").lowercase()
        if (username.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter a Letterboxd username or list URL"))
        }
        _state.value = _state.value.copy(username = username, syncing = true, error = null)
        return withContext(Dispatchers.IO) {
            runCatching {
                val films = LinkedHashMap<String, ParsedFilm>()
                val baseListUrl = if (isCustomListUrl) cleanedInput.trimEnd('/') + "/" else "https://letterboxd.com/$username/watchlist/"
                for (page in 1..3) {
                    val url = if (page == 1) baseListUrl else "${baseListUrl}page/$page/"
                    val req = Request.Builder()
                        .url(url)
                        .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36")
                        .header("Accept", "text/html,application/xhtml+xml")
                        .build()
                    client.newCall(req).execute().use { resp ->
                        if (resp.code == 404 && page == 1) {
                            error("User \"$username\" not found or watchlist is private")
                        }
                        val body = if (resp.isSuccessful) {
                            resp.body?.string().orEmpty()
                        } else if (resp.code == 403 || resp.code == 503) {
                            fetchViaWebView(appCtx, url).orEmpty().ifBlank {
                                if (page == 1) error("Letterboxd blocked request (HTTP ${resp.code})") else ""
                            }
                        } else {
                            if (page == 1) error("Letterboxd returned HTTP ${resp.code}")
                            ""
                        }
                        if (body.isBlank()) return@use
                        val parsed = parseWatchlistHtml(body)
                        if (parsed.isEmpty()) break
                        val before = films.size
                        parsed.forEach { films.putIfAbsent(it.slug, it) }
                        if (films.size == before) break
                    }
                }
                OnlineBookmarks.ensureLoaded(appCtx)
                films.values.forEach { film ->
                    val item = OnlineItem(
                        name = film.title,
                        url = "https://letterboxd.com/film/${film.slug}/",
                        api = API_NAME,
                        posterUrl = film.posterUrl,
                        type = "Movie",
                    )
                    OnlineBookmarks.save(appCtx, item, OnlineBookmarks.Status.PLAN)
                }
                val now = System.currentTimeMillis()
                val label = customLabel?.trim()?.takeIf { it.isNotBlank() }
                    ?: if (isCustomListUrl) cleanedInput.trimEnd('/').substringAfterLast('/').replace('-', ' ').replaceFirstChar { it.uppercase() } else "@$username"
                val entryId = username.lowercase().trim()
                val updated = _state.value.accounts.filterNot { it.id == entryId } + AccountEntry(
                    id = entryId,
                    label = label,
                    target = cleanedInput,
                    isPrivateCsv = false,
                    lastSyncMs = now,
                    filmCount = films.size,
                )
                val total = updated.sumOf { it.filmCount }
                saveAccounts(appCtx, updated, username, now, total)
                _state.value = State(
                    username = username,
                    accounts = updated,
                    syncing = false,
                    lastSyncMs = now,
                    lastCount = total,
                    error = null,
                )
                films.size
            }.onFailure { err ->
                _state.value = _state.value.copy(
                    syncing = false,
                    error = err.message ?: "Letterboxd sync failed",
                )
            }
        }
    }
}
