/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
package dev.asfakul.yumeiro.online

import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Lightweight on-disk search catalogue that automatically indexes OnlineItem metadata
 * (never expiring stream URLs) whenever Home feeds or Search results load, so repeat
 * searches and Letterboxd watchlist lookups return instant (<10ms) hits before live
 * extension queries finish.
 */
object LocalCatalog {
    private const val TAG = "LocalCatalog"
    private const val MAX_ITEMS = 2500

    private val _count = MutableStateFlow(0)
    val count: StateFlow<Int> = _count.asStateFlow()

    @Volatile private var loaded = false
    private var file: File? = null
    private val items = LinkedHashMap<String, OnlineItem>()

    @Synchronized
    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        val f = File(context.applicationContext.filesDir, "local_catalog.json").also { file = it }
        if (!f.exists()) return
        runCatching {
            val arr = JSONObject(f.readText()).optJSONArray("items") ?: return
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val api = o.optString("api").ifBlank { continue }
                val url = o.optString("url").ifBlank { continue }
                val name = o.optString("name").ifBlank { continue }
                val item = OnlineItem(
                    name = name,
                    url = url,
                    api = api,
                    posterUrl = o.optString("poster").ifBlank { null },
                    type = o.optString("type").ifBlank { null },
                    quality = o.optString("quality").ifBlank { null },
                    score = o.optDouble("score").takeIf { !it.isNaN() && it > 0.0 },
                )
                items[item.key] = item
            }
            _count.value = items.size
        }.onFailure { Log.w(TAG, "load", it) }
    }

    @Synchronized
    fun indexAll(context: Context, incoming: List<OnlineItem>) {
        if (incoming.isEmpty()) return
        ensureLoaded(context)
        var changed = false
        for (item in incoming) {
            if (item.api == LetterboxdSync.API_NAME || item.name.isBlank() || item.url.isBlank()) continue
            val prev = items[item.key]
            if (prev != item) {
                items.remove(item.key)
                items[item.key] = item
                changed = true
            }
        }
        if (!changed) return
        while (items.size > MAX_ITEMS) {
            val oldestKey = items.keys.firstOrNull() ?: break
            items.remove(oldestKey)
        }
        _count.value = items.size
        persist()
    }

    @Synchronized
    fun search(context: Context, query: String, limit: Int = 60): List<OnlineItem> {
        ensureLoaded(context)
        val q = query.trim().lowercase()
        if (q.isBlank()) return emptyList()
        val tokens = q.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return emptyList()
        return items.values
            .asSequence()
            .filter { item ->
                val hay = "${item.name} ${item.api} ${item.type.orEmpty()}".lowercase()
                tokens.all { hay.contains(it) }
            }
            .sortedByDescending { item ->
                val lower = item.name.lowercase()
                when {
                    lower == q -> 3
                    lower.startsWith(q) -> 2
                    else -> 1
                }
            }
            .take(limit)
            .toList()
    }

    private fun persist() {
        val f = file ?: return
        val arr = JSONArray()
        items.values.forEach { item ->
            arr.put(
                JSONObject()
                    .put("api", item.api)
                    .put("url", item.url)
                    .put("name", item.name)
                    .put("poster", item.posterUrl)
                    .put("type", item.type)
                    .put("quality", item.quality)
                    .apply { item.score?.let { put("score", it) } }
            )
        }
        runCatching {
            val tmp = File(f.parentFile, "${f.name}.tmp")
            tmp.writeText(JSONObject().put("version", 1).put("items", arr).toString())
            tmp.renameTo(f)
        }.onFailure { Log.w(TAG, "persist", it) }
    }
}
