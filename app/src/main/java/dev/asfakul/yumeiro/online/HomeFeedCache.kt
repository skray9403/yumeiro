/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 * Do not remove or alter this notice.
 */
package dev.asfakul.yumeiro.online

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Persists the last Home catalog snapshot to `cacheDir` so cold launch renders real posters on
 * frame 1 while live Trakt/TMDB/extension rows refresh silently in the background.
 */
object HomeFeedCache {
    private const val TAG = "HomeFeedCache"
    private const val FILE_NAME = "home_feed_cache_v1.json"

    fun load(context: Context): List<OnlineRow> = runCatching {
        val f = File(context.applicationContext.cacheDir, FILE_NAME)
        if (!f.exists()) return emptyList()
        val arr = JSONObject(f.readText()).optJSONArray("rows") ?: return emptyList()
        val rows = ArrayList<OnlineRow>(arr.length())
        for (i in 0 until arr.length()) {
            val ro = arr.optJSONObject(i) ?: continue
            val title = ro.optString("t")
            val itemsArr = ro.optJSONArray("items") ?: continue
            val items = ArrayList<OnlineItem>(itemsArr.length())
            for (j in 0 until itemsArr.length()) {
                val io = itemsArr.optJSONObject(j) ?: continue
                items.add(
                    OnlineItem(
                        name = io.optString("n"),
                        url = io.optString("u"),
                        api = io.optString("a"),
                        posterUrl = io.optString("p").takeIf { it.isNotBlank() },
                        type = io.optString("ty").takeIf { it.isNotBlank() },
                    )
                )
            }
            if (items.isNotEmpty()) rows.add(OnlineRow(api = ro.optString("a", "Cache"), title = title, items = items))
        }
        rows
    }.getOrElse {
        Log.d(TAG, "load skipped: ${it.message}")
        emptyList()
    }

    fun save(context: Context, rows: List<OnlineRow>) {
        if (rows.isEmpty()) return
        runCatching {
            val arr = JSONArray()
            rows.take(10).forEach { r ->
                val itemsArr = JSONArray()
                r.items.take(18).forEach { it ->
                    itemsArr.put(
                        JSONObject()
                            .put("n", it.name)
                            .put("u", it.url)
                            .put("a", it.api)
                            .put("p", it.posterUrl ?: "")
                            .put("ty", it.type ?: "")
                    )
                }
                arr.put(JSONObject().put("a", r.api).put("t", r.title).put("items", itemsArr))
            }
            val dir = context.applicationContext.cacheDir
            val tmp = File(dir, "$FILE_NAME.tmp")
            val dst = File(dir, FILE_NAME)
            tmp.writeText(JSONObject().put("v", 1).put("rows", arr).toString())
            tmp.renameTo(dst)
        }.onFailure { Log.d(TAG, "save skipped: ${it.message}") }
    }
}
