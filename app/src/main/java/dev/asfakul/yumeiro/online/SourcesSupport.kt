/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 * Do not remove or alter this notice.
 */
package dev.asfakul.yumeiro.online

import android.content.Context
import android.net.Uri
import com.lagradost.cloudstream3.utils.ExtractorLink
import kotlinx.coroutines.flow.Flow

object ExtensionMarket {
    const val BASE = "https://raw.githubusercontent.com/siamform/yumeiro/extensions"
    const val INDEX_URL = "$BASE/index.json"
}

object OnlineErrors {
    fun friendly(t: Throwable, fallback: String = "Something went wrong"): String =
        t.message?.takeIf { it.isNotBlank() } ?: fallback
}

object OnlineRepository {
    fun clearCaches() {}
}

object ExtensionReview {
    class Declined : Exception("Declined by user")
}

fun normalizeRepoUrl(raw: String): String {
    val s = raw.trim()
    return when {
        s.startsWith("cloudstreamrepo://", ignoreCase = true) ->
            "https://" + s.removePrefix("cloudstreamrepo://").removePrefix("CLOUDSTREAMREPO://")
        s.startsWith("https://cs.repo/", ignoreCase = true) ->
            "https://raw.githubusercontent.com/" + s.substringAfter("cs.repo/")
        else -> s
    }
}

data class ExtensionRepo(val name: String, val url: String)

object ExtensionManager {
    data class Item(val name: String)

    fun bumpGeneration() {}

    suspend fun addRepository(context: Context, url: String): ExtensionRepo =
        throw IllegalStateException("CloudStream repositories are not enabled in this build.")

    suspend fun installFromUrl(context: Context, url: String): Item =
        throw IllegalStateException("CloudStream .cs3 plugins are not enabled in this build.")

    suspend fun installFromFile(context: Context, uri: Uri, displayName: String? = null): Item =
        throw IllegalStateException("CloudStream .cs3 plugins are not enabled in this build.")
}

data class OnlineLink(
    val name: String,
    val source: String,
    val url: String,
    val referer: String?,
    val quality: Int,
    val isHls: Boolean,
    val isDash: Boolean,
    val headers: Map<String, String>,
    val raw: ExtractorLink? = null,
    val audioTracks: List<Pair<String, Map<String, String>>> = emptyList(),
)

data class OnlineSubtitle(val language: String, val url: String, val headers: Map<String, String>)

sealed interface LinkEvent {
    data class Link(val link: OnlineLink) : LinkEvent
    data class Subtitle(val subtitle: OnlineSubtitle) : LinkEvent
    data class Skipped(val reason: String, val url: String? = null) : LinkEvent
    data class Done(val ok: Boolean, val error: String? = null) : LinkEvent
}

data class StreamRequest(
    val tmdbId: Int?,
    val imdbId: String?,
    val mediaType: String,
    val season: Int?,
    val episode: Int?,
    val title: String,
    val year: Int?,
)

interface StreamAddon {
    val id: String
    val label: String
    fun enabled(context: Context): Boolean
    fun streams(context: Context, request: StreamRequest): Flow<LinkEvent>
}
