/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 * Do not remove or alter this notice.
 */
package dev.asfakul.yumeiro

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import dev.asfakul.yumeiro.ui.image.VideoThumbnailFetcher

class MTApplication : Application(), ImageLoaderFactory {
    /**
     * ST-20: extensions keep the application context (`context.applicationContext`) for their
     * settings, so the guard sits here, where every lookup ends (the Activity hands its own lookups
     * here too, X2-3). Device run 43825449454 (api33-lowram): `DonationManager.recordShown` still
     * committed on main with the guard only on the Activity. Yumeiro's own files come back unwrapped.
     */
    override fun getSharedPreferences(name: String?, mode: Int): android.content.SharedPreferences =
        dev.asfakul.yumeiro.online.ExtensionPrefs.wrapIfExtension(name, super.getSharedPreferences(name, mode), MTApplication::class.java.classLoader!!)

    override fun onCreate() {
        super.onCreate()
        // The helper process that restarts the app after a restore does nothing else.
        if (dev.asfakul.yumeiro.backup.Restart.isRestartProcess(this)) return
        // Round 12: a staged restore / reset is applied before anything reads a setting or file.
        dev.asfakul.yumeiro.backup.PendingRestore.applyIfAny(this)
        // FF-LOAD: flags read without a context load the saved file (not the defaults); no disk read here.
        FeatureFlags.attach(this)
        // G12 X11-2: the first network request loads the user's DNS settings (not the defaults).
        dev.asfakul.yumeiro.network.NetworkSettings.attach(this)
        // NBUG-13 (ADR-045): proxy settings load with the first request; WebView set-up only when it is on, at idle.
        dev.asfakul.yumeiro.network.AppProxy.attach(this)
        runCatching { dev.asfakul.yumeiro.network.AppProxy.applyWhenIdle(this) }
        // R15: load the settings files the first screen reads, off the main thread.
        dev.asfakul.yumeiro.startup.PrefsWarmup.start(this)
        runCatching { dev.asfakul.yumeiro.online.ExtensionGuard.install() }
        // Round 2: crash reports are written to the phone (Settings → Crash reports) before anything else can fail.
        dev.asfakul.yumeiro.cache.DataCache.init(this)
        DeviceClass.init(this)
        // FINAL-17 (ADR-049): a full disk inside WorkManager's own threads no longer takes the app down.
        dev.asfakul.yumeiro.diagnostics.DiskFullGuard.install()
        dev.asfakul.yumeiro.security.Privacy.load(this)
        // Foreground/background tracking for seamless (Messenger-style) background updates.
        // Round 2: thermal status + battery saver slow polling and extension work down.
        runCatching { dev.asfakul.yumeiro.player.HeatGuard.install(this) }
        runCatching { dev.asfakul.yumeiro.online.AccessLadder.attach(this) }
        runCatching { dev.asfakul.yumeiro.stream.CloudRecapture.install(this) }
        // B-29: TeraBox's API reuses the sign-in the user made in the web view (read lazily, off the main thread).
        dev.asfakul.yumeiro.stream.TeraBoxApi.canPlayAv1 = {
            runCatching {
                android.media.MediaCodecList(android.media.MediaCodecList.ALL_CODECS).codecInfos
                    .any { !it.isEncoder && it.supportedTypes.any { t -> t.equals("video/av01", true) } }
            }.getOrDefault(false)
        }
        dev.asfakul.yumeiro.stream.TeraBoxApi.cookieSource = { url -> runCatching { android.webkit.CookieManager.getInstance().getCookie(url) }.getOrNull() }
        runCatching { dev.asfakul.yumeiro.notify.AppNotifier.ensureChannels(this) }
        runCatching { dev.asfakul.yumeiro.network.Connectivity.start(this) }
        runCatching { dev.asfakul.yumeiro.player.VideoPrefs.init(this) }
        runCatching { dev.asfakul.yumeiro.stream.TorrentSettings.init(this) }
        // R15: memory / thread breadcrumbs for crash reports, StrictMode in debug builds.
        // R15: everything below touches disk, Firebase or WorkManager and used to run on the main
        // thread before the first frame. None of it is needed to draw the first screen.
        Thread({
            val app = this
            runCatching { dev.asfakul.yumeiro.network.NetworkClient.get(app) }
            runCatching { dev.asfakul.yumeiro.online.OnlineSettings.init(app) }
            runCatching { dev.asfakul.yumeiro.online.ExtensionSpeed.init(app) }
            runCatching { dev.asfakul.yumeiro.online.OnlineRuntime.init(app) }
            runCatching { dev.asfakul.yumeiro.sources.Bridges.start(app) }
            runCatching { dev.asfakul.yumeiro.text.RegexWarmup.run() }
            // Pre-warm DNS for installed extension hosts off the main thread.
            runCatching<Unit> {
                val hosts = dev.asfakul.yumeiro.online.ExtensionManager.providers()
                    .mapNotNull { api -> runCatching { java.net.URI(api.mainUrl).host }.getOrNull()?.takeIf { it.isNotBlank() } }
                    .distinct()
                hosts.forEach { host -> runCatching { dev.asfakul.yumeiro.network.SmartDns.lookup(host) } }
            }
            // Feed (new playlists / news) and occasional suggestions (each switchable in Settings).
            // Instant notices (FCM): set up Firebase from BuildConfig and sync registration/topics in the background.
            runCatching { dev.asfakul.yumeiro.backup.AutoBackupWorker.schedule(app) }
            runCatching { dev.asfakul.yumeiro.online.LocalTraktSync.init(app) }
            runCatching { dev.asfakul.yumeiro.online.TmdbTracker.scheduleDailyEpisodeCheck(app) }
            // Time limits for saved pages and website cookies.
            runCatching { dev.asfakul.yumeiro.cache.DataCache.runJanitor(app) }
        }, "yu-startup").apply { priority = Thread.NORM_PRIORITY - 1 }.start()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // A closed player kept for its short reopen grace goes at once when memory is tight.
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            runCatching { dev.asfakul.yumeiro.player.PlaybackSession.releaseIfDetached() }
            runCatching { dev.asfakul.yumeiro.online.ArtworkEnricher.clearCaches() }
            runCatching { dev.asfakul.yumeiro.online.CinemaRatings.clearCaches() }
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
    }

    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        // R15: posters share the app's HTTP client (same DNS, pool and request cap) instead of Coil
        // building its own; at most a few bitmaps decode at once (each decode is a memory spike).
        // NBUG-14 (NB14-2): the same client with a named User-Agent (Wikimedia refuses okhttp's).
        .okHttpClient { dev.asfakul.yumeiro.ui.image.ImageHttp.client(this) }
        .fetcherDispatcher(kotlinx.coroutines.Dispatchers.IO.limitedParallelism(if (DeviceClass.lowEnd) 4 else 8))
        .decoderDispatcher(kotlinx.coroutines.Dispatchers.IO.limitedParallelism(if (DeviceClass.lowEnd) 2 else 3))
        .components {
            dev.asfakul.yumeiro.ui.image.ImageDecoders.factories().forEach { add(it) }
            add(VideoThumbnailFetcher.Keyer())
            add(VideoThumbnailFetcher.Factory(this@MTApplication))
        }
        .memoryCache { MemoryCache.Builder(this).maxSizePercent(if (DeviceClass.lowEnd && !Edition.isTv) 0.06 else Edition.imageMemoryShare).build() }
        .diskCache { DiskCache.Builder().directory(cacheDir.resolve("image_cache")).maxSizeBytes(dev.asfakul.yumeiro.cache.ImageCacheSize.bytes(this)).build() }
        // TV: no crossfade (cheap TV GPUs drop frames while a rail scrolls) and 16-bit posters.
        // Round 13: the same on low-end phones (smooth scrolling over pretty fades).
        .crossfade(0)
        .allowRgb565(true)
        .respectCacheHeaders(false)
        .build()
}
