/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
package dev.asfakul.yumeiro.stream

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import java.io.File

/**
 * 250 MB rolling disk cache for ExoPlayer media segments so seeking, orientation switches,
 * and quick resumes play back faster. Manifests (.m3u8/.mpd) bypass the disk cache so
 * short-lived mirror tokens stay fresh and never stall playback.
 */
@OptIn(UnstableApi::class)
object StreamCache {
    private const val MAX_BYTES = 256L * 1024L * 1024L

    @Volatile
    private var cache: SimpleCache? = null

    fun get(context: Context): SimpleCache? {
        cache?.let { return it }
        return synchronized(this) {
            cache ?: runCatching {
                val dir = File(context.applicationContext.cacheDir, "media_cache")
                if (!dir.exists()) dir.mkdirs()
                SimpleCache(
                    dir,
                    LeastRecentlyUsedCacheEvictor(MAX_BYTES),
                    StandaloneDatabaseProvider(context.applicationContext),
                ).also { cache = it }
            }.getOrNull()
        }
    }

    fun wrap(context: Context, upstream: DataSource.Factory, isLive: () -> Boolean = { false }): DataSource.Factory {
        val simple = get(context) ?: return upstream
        val cachedFactory = CacheDataSource.Factory()
            .setCache(simple)
            .setUpstreamDataSourceFactory(upstream)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        return DataSource.Factory {
            ManifestBypassDataSource(
                direct = upstream.createDataSource(),
                cached = cachedFactory.createDataSource(),
                isLive = isLive,
            )
        }
    }

    private class ManifestBypassDataSource(
        private val direct: DataSource,
        private val cached: DataSource,
        private val isLive: () -> Boolean,
    ) : DataSource {
        private var active: DataSource = direct

        override fun addTransferListener(transferListener: TransferListener) {
            direct.addTransferListener(transferListener)
            cached.addTransferListener(transferListener)
        }

        override fun open(dataSpec: DataSpec): Long {
            val path = dataSpec.uri.toString().lowercase()
            val isManifest = path.contains(".m3u8") || path.contains(".mpd") || path.contains("master.txt") || path.contains("playlist")
            active = if (isManifest || isLive()) direct else cached
            return active.open(dataSpec)
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int = active.read(buffer, offset, length)
        override fun getUri() = active.uri
        override fun getResponseHeaders() = active.responseHeaders
        override fun close() = active.close()
    }
}
