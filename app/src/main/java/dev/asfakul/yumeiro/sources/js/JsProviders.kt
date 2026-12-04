/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 * Do not remove or alter this notice.
 */
package dev.asfakul.yumeiro.sources.js

import com.lagradost.cloudstream3.DubStatus
import com.lagradost.cloudstream3.HomePageResponse
import com.lagradost.cloudstream3.LoadResponse
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.MainPageRequest
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.SearchResponseList
import com.lagradost.cloudstream3.ShowStatus
import com.lagradost.cloudstream3.SubtitleFile
import com.lagradost.cloudstream3.TvType
import com.lagradost.cloudstream3.addEpisodes
import com.lagradost.cloudstream3.mainPageOf
import com.lagradost.cloudstream3.newAnimeLoadResponse
import com.lagradost.cloudstream3.newAnimeSearchResponse
import com.lagradost.cloudstream3.newEpisode
import com.lagradost.cloudstream3.newHomePageResponse
import com.lagradost.cloudstream3.newSearchResponseList
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.lagradost.cloudstream3.utils.ExtractorLinkType
import com.lagradost.cloudstream3.utils.newExtractorLink
import dev.asfakul.yumeiro.network.NetworkClient
import dev.asfakul.yumeiro.sources.js.JsJson.arr
import dev.asfakul.yumeiro.sources.js.JsJson.s
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.Headers.Companion.toHeaders
import okhttp3.Request

// Precompiled once (never during composition, scrolling or per call): see docs/STABILITY-R15.md.
private val RX_JSPROVIDERS_1 = Regex("""(\d{3,4})p""")

private fun q(s: String) = JsonPrimitive(s).toString()

/** Shared parsing of Mangayomi result shapes. */
internal object JsShapes {
    data class Item(val name: String, val link: String, val image: String?)
    data class Detail(val name: String?, val image: String?, val description: String?, val author: String?, val status: Int?, val genres: List<String>, val chapters: List<JsonObject>)

    fun pages(e: JsonElement): Pair<List<Item>, Boolean> {
        val o = e as? JsonObject ?: return emptyList<Item>() to false
        val list = o.arr("list").mapNotNull { it as? JsonObject }.map { Item(it.s("name").orEmpty(), it.s("link").orEmpty(), it.s("imageUrl")) }
        return list to (o.s("hasNextPage") == "true")
    }

    fun detail(e: JsonElement): Detail {
        val o = e as? JsonObject ?: JsonObject(emptyMap())
        val genres = o.arr("genre").mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
        val chapters = (o.arr("chapters").ifEmpty { o.arr("episodes") }).mapNotNull { it as? JsonObject }
        return Detail(o.s("name"), o.s("imageUrl"), o.s("description"), o.s("author") ?: o.s("artist"), o.s("status")?.toIntOrNull(), genres, chapters)
    }

    fun status(s: Int?) = when (s) { 0 -> "Ongoing"; 1 -> "Completed"; 2 -> "On hiatus"; 3 -> "Cancelled"; 4 -> "Finished"; else -> null }
}

/** A Mangayomi anime / video JavaScript source as a [MainAPI]. */
class JsVideoProvider(private val entry: JsSources.Entry, displayName: String) : MainAPI() {
    override var name = displayName
    override var lang = entry.lang.ifBlank { "all" }
    override var mainUrl = entry.raw.s("baseUrl").orEmpty()
    override val hasMainPage = true
    override val supportedTypes = setOf(TvType.Anime, TvType.Movie, TvType.TvSeries)

    init { sourcePlugin = "yumeiro-bridge:js:" + entry.id }

    private val engine get() = JsSources.engine(entry)

    override val mainPage = mainPageOf("popular" to "Popular", "latest" to "Latest")

    override suspend fun getMainPage(page: Int, request: MainPageRequest): HomePageResponse {
        val res = engine.call(if (request.data == "latest") "getLatestUpdates($page)" else "getPopular($page)")
        val (items, next) = JsShapes.pages(res)
        return newHomePageResponse(request.name, items.map { it.toResult() }, next)
    }

    override suspend fun search(query: String, page: Int): SearchResponseList {
        val (items, next) = JsShapes.pages(engine.call("search(${q(query)}, $page, extention.getFilterList() || [])"))
        return newSearchResponseList(items.map { it.toResult() }, next)
    }

    override suspend fun search(query: String): List<SearchResponse> = search(query, 1).items

    override suspend fun load(url: String): LoadResponse {
        val d = JsShapes.detail(engine.call("getDetail(${q(url)})"))
        val eps = d.chapters.reversed().mapIndexed { i, c ->
            // N4-2: fix = false, the script gets back exactly the url it gave.
            newEpisode(c.s("url").orEmpty(), { name = c.s("name"); episode = i + 1; date = c.s("dateUpload")?.toLongOrNull() }, false)
        }
        val headers = engine.headers(mainUrl)
        return newAnimeLoadResponse(d.name ?: url, url, TvType.Anime) {
            posterUrl = d.image; posterHeaders = headers; plot = d.description; tags = d.genres
            showStatus = when (d.status) { 0 -> ShowStatus.Ongoing; 1, 4 -> ShowStatus.Completed; else -> null }
            addEpisodes(DubStatus.None, eps)
        }
    }

    override suspend fun loadLinks(data: String, isCasting: Boolean, subtitleCallback: (SubtitleFile) -> Unit, callback: (ExtractorLink) -> Unit): Boolean {
        val videos = (engine.call("getVideoList(${q(data)})") as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }
        for (v in videos) {
            val url = v.s("url") ?: continue
            val headers = (v["headers"] as? JsonObject)?.mapValues { (_, x) -> (x as? JsonPrimitive)?.contentOrNull.orEmpty() }.orEmpty()
            val label = v.s("quality").orEmpty()
            callback(newExtractorLink(name, label.ifBlank { name }, url, if (url.contains(".m3u8", true)) ExtractorLinkType.M3U8 else ExtractorLinkType.VIDEO) {
                this.headers = headers
                referer = headers["Referer"] ?: headers["referer"] ?: ""
                quality = RX_JSPROVIDERS_1.find(label)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            })
            v.arr("subtitles").mapNotNull { it as? JsonObject }.forEach { s -> s.s("file")?.let { subtitleCallback(SubtitleFile(s.s("label") ?: "Subtitle", it)) } }
        }
        return videos.isNotEmpty()
    }

    private fun JsShapes.Item.toResult() = newAnimeSearchResponse(name, link, TvType.Anime, fix = false) { posterUrl = image }
}

