/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 * Do not remove or alter this notice.
 */
package dev.asfakul.yumeiro.ui.screens.stream

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RemoveModerator
import androidx.compose.material.icons.filled.Shield
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.asfakul.yumeiro.stream.DrmScheme
import dev.asfakul.yumeiro.stream.MediaKind
import dev.asfakul.yumeiro.stream.PlatformRules
import dev.asfakul.yumeiro.stream.StreamFormat
import dev.asfakul.yumeiro.stream.StreamRequest
import dev.asfakul.yumeiro.stream.Sniff
import dev.asfakul.yumeiro.stream.StreamSniffer
import dev.asfakul.yumeiro.ui.theme.DarkSurface
import dev.asfakul.yumeiro.ui.theme.SpotifyGreen
import dev.asfakul.yumeiro.ui.theme.TextPrimary
import dev.asfakul.yumeiro.ui.theme.TextSecondary
import dev.asfakul.yumeiro.ui.theme.TextTertiary
import java.net.URI
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal const val DESKTOP_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36"

/**
 * Covers the working page in auto mode: what is happening, and a way to see the page. The page
 * keeps running underneath (players only start while laid out).
 */
@Composable
private fun AutoFindCard(host: String, step: String, onShowPage: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.background(DarkSurface).testTag("page_finder_auto"), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(32.dp)) {
            androidx.compose.material3.CircularProgressIndicator(color = SpotifyGreen, strokeWidth = 3.dp, modifier = Modifier.size(42.dp))
            Text("Finding the video on $host", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            androidx.compose.animation.AnimatedContent(step, label = "autoStep") { Text("$it…", color = TextSecondary, fontSize = 13.sp) }
            androidx.compose.material3.TextButton(onClick = onShowPage, modifier = Modifier.testTag("page_finder_show_page")) {
                Text("Show the page", color = SpotifyGreen)
            }
        }
    }
}

/** DW-BOT-1: asked once before a Telegram bot's mini app opens with the user's account. */
@Composable
private fun MiniAppConsentCard(bot: String, onAllow: () -> Unit, onCancel: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.background(DarkSurface).testTag("page_finder_miniapp_consent"), contentAlignment = Alignment.Center) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(28.dp)) {
            Text("Open @$bot with your Telegram account?", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            Text("Open this link in an external browser if needed.", color = TextSecondary, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.TextButton(onClick = onCancel, modifier = Modifier.testTag("page_finder_miniapp_cancel")) { Text("Not now", color = TextSecondary) }
                androidx.compose.material3.Button(onClick = onAllow, modifier = Modifier.testTag("page_finder_miniapp_allow")) { Text("Open") }
            }
        }
    }
}

/** A media request seen while the page was loading / playing. */
data class CapturedStream(
    val url: String,
    val kind: MediaKind,
    val label: String,
    val headers: Map<String, String>,
    /** OL-3: title of the video this stream belongs to (the page's video title, og:title or page title). */
    val title: String = "",
)

/** Captures streams a page's own player requests. Pure logic (no WebView) so it can be unit tested. */
class PageStreamCapture(private val clock: () -> Long = { System.nanoTime() / 1_000_000L }) {
    private val seen = LinkedHashMap<String, CapturedStream>()
    /** OL-3: when each capture was first seen, so a video switch keeps only what the new video asked for. */
    private val seenAt = HashMap<String, Long>()
    /** OL-3: title of the video playing now; new captures take it. */
    var mediaTitle: String = ""; private set
    var licenseUrl: String? = null; private set
    var drmSystem: String? = null

    /** @return the new capture, or null when the request isn't a stream (or was already seen). */
    fun onRequest(url: String, method: String, headers: Map<String, String>): CapturedStream? = onRequest(url, method, headers, null)

    /**
     * SD-1: what the page itself proved is media. [kind] comes from [MEDIA_TAP_JS] ("hls-master", "hls",
     * "dash": the response body starts like a playlist) or from a `<video>` element's own source
     * ("element"). Hosts hide playlists behind addresses without an extension and even a fake
     * image/jpeg type, so the address alone can't tell.
     */
    fun onPageMedia(url: String, kind: String): CapturedStream? {
        val hint = when (kind) {
            "hls-master" -> Sniff(MediaKind.HLS, "master", "page")
            "hls" -> {
                // A master's variant playlists are the same video: offer the master only.
                if (seen.values.any { it.kind == MediaKind.HLS && it.label.endsWith("master") }) return null
                Sniff(MediaKind.HLS, null, "page")
            }
            "dash" -> Sniff(MediaKind.DASH, null, "page")
            // A <video> element's source is media whatever its address looks like; a known extension still wins.
            "element" -> StreamSniffer.fromUrl(url) ?: Sniff(MediaKind.VIDEO, null, "element")
            "audio" -> StreamSniffer.fromUrl(url) ?: Sniff(MediaKind.AUDIO, null, "element")
            else -> return null
        }
        return onRequest(url, "GET", emptyMap(), hint)
    }

    private fun onRequest(url: String, method: String, headers: Map<String, String>, hint: Sniff?): CapturedStream? {
        if (!url.startsWith("http", ignoreCase = true)) return null
        // A hostile page can call the JS bridge in a loop with endless unique URLs: cap memory.
        if (url.length > MAX_URL || seen.size >= MAX_CAPTURES) return null
        // Ad clips (VAST / pre-roll / ad CDNs) are never offered as the stream.
        val lower = url.lowercase()
        if (method.equals("POST", true) && LICENSE_HINTS.any { it in lower }) {
            if (licenseUrl == null) licenseUrl = url
            return null
        }
        val sniff = hint ?: StreamSniffer.fromUrl(url) ?: return null
        if (!sniff.isPlayableMedia) return null
        // Segments are noise; manifests and whole files are what the player needs.
        if (SEGMENT_EXT.any { lower.substringBefore('?').endsWith(it) } && sniff.kind != MediaKind.AUDIO) {
            if (seen.values.any { it.kind == MediaKind.HLS || it.kind == MediaKind.DASH }) return null
        }
        val key = lower.substringBefore('#')
        if (key in seen) return null
        val c = CapturedStream(url, sniff.kind, sniff.label, headers, mediaTitle)
        seen[key] = c
        seenAt[key] = clock()
        return c
    }

    fun all(): List<CapturedStream> = seen.values.sortedBy { rank(it.kind) }

    /** OL-2 Rescan: forgets every capture so the page's streams are offered again from scratch. DRM info stays. */
    fun reset() { seen.clear(); seenAt.clear() }

    /**
     * OL-3: the page switched to another video (a new `<video>` source, a new page or an in-page
     * navigation). Captures older than [NEW_MEDIA_GRACE_MS] belong to the old video and are dropped; the
     * newest ones stay because the new video's manifest is often requested just before the switch is seen.
     * @return true when the list changed.
     */
    fun newMedia(title: String?): Boolean {
        val now = clock()
        val old = seenAt.filterValues { now - it > NEW_MEDIA_GRACE_MS }.keys
        old.forEach { seen.remove(it); seenAt.remove(it) }
        val titled = title?.trim()?.takeIf { it.isNotEmpty() }?.let { retitle(it) } ?: false
        return old.isNotEmpty() || titled
    }

    /** OL-3: the video playing now is called [title]; every capture of it shows that title. @return true when anything changed. */
    fun retitle(title: String): Boolean {
        val t = title.trim().take(MAX_TITLE)
        if (t.isEmpty() || (t == mediaTitle && seen.values.all { it.title == t })) return false
        mediaTitle = t
        for (k in seen.keys.toList()) seen[k] = seen.getValue(k).copy(title = t)
        return true
    }

    private fun rank(k: MediaKind) = when (k) {
        MediaKind.HLS, MediaKind.DASH, MediaKind.SMOOTH -> 0
        MediaKind.VIDEO -> 1
        else -> 2
    }

    /** Builds the request the player needs: the page's User-Agent, Referer/Origin, cookies and auth headers. */
    fun toRequest(c: CapturedStream, pageUrl: String, title: String, userAgent: String?, cookie: String?, base: StreamRequest?): StreamRequest {
        val h = c.headers.entries.associate { it.key.lowercase() to it.value }
        val pageOrigin = runCatching { URI(pageUrl).let { "${it.scheme}://${it.authority}" } }.getOrNull()
        val extra = c.headers.filterKeys { k ->
            val l = k.lowercase()
            l == "authorization" || (l.startsWith("x-") && l != "x-requested-with")
        }
        val widevine = drmSystem?.contains("widevine", true) == true && licenseUrl != null
        return StreamRequest(
            url = c.url,
            title = title,
            format = when (c.kind) {
                MediaKind.HLS -> StreamFormat.HLS
                MediaKind.DASH -> StreamFormat.DASH
                MediaKind.SMOOTH -> StreamFormat.SMOOTH
                else -> StreamFormat.PROGRESSIVE
            },
            userAgent = base?.userAgent ?: h["user-agent"] ?: userAgent,
            referer = base?.referer ?: h["referer"] ?: pageUrl,
            origin = base?.origin ?: h["origin"] ?: pageOrigin,
            cookie = listOfNotNull(base?.cookie, cookie?.takeIf { it.isNotBlank() }).joinToString("; ").ifBlank { null },
            headers = (base?.headers ?: emptyMap()) + extra,
            drmScheme = if (widevine) DrmScheme.WIDEVINE else base?.drmScheme ?: DrmScheme.NONE,
            drmLicenseUrl = if (widevine) licenseUrl else base?.drmLicenseUrl,
            clearKeys = base?.clearKeys,
            pageUrl = pageUrl,
        )
    }

    companion object {
        /** More than any real page offers (qualities × audio tracks × mirrors). */
        const val MAX_CAPTURES = 64
        const val MAX_URL = 8_192
        const val MAX_TITLE = 200
        /** OL-3: on a video switch, captures newer than this stay (the new video's own manifest). */
        const val NEW_MEDIA_GRACE_MS = 1_500L
        private val LICENSE_HINTS = listOf("license", "licence", "widevine", "drm", "/wv", "getkey")
        private val SEGMENT_EXT = listOf(".ts", ".m4s", ".aac", ".mp4", ".m4a", ".m4v", ".cmfv", ".cmfa")

        /** Injected into pages: reports `<video>` sources and which DRM system the page asks for. */
        const val HOOK_JS = """
(function(){
  if (window.__mtFinder) return; window.__mtFinder = true;
  try {
    var o = navigator.requestMediaKeySystemAccess;
    if (o) navigator.requestMediaKeySystemAccess = function(k){ try { MTFinder.onDrm(String(k)); } catch(e){} return o.apply(navigator, arguments); };
  } catch(e) {}
  function scan(){
    try {
      document.querySelectorAll('video,audio,video source,audio source').forEach(function(v){
        var s = v.currentSrc || v.src;
        if (s && s.indexOf('blob:') !== 0 && s.indexOf('data:') !== 0) {
          var a = (v.tagName === 'AUDIO' || (v.parentNode && v.parentNode.tagName === 'AUDIO'));
          if (a && MTFinder.onManifest) MTFinder.onManifest(s, 'audio'); else MTFinder.onMedia(s);
        }
      });
    } catch(e) {}
  }
  scan(); setInterval(scan, 1500);
  // OL-3: which video plays now. A new source on a video element means the page switched video.
  function title(v){
    try {
      var t = v && (v.getAttribute('title') || v.getAttribute('aria-label'));
      if (t) return String(t);
      var m = document.querySelector('meta[property="og:title"]');
      return String((m && m.content) || document.title || '');
    } catch(e) { return ''; }
  }
  document.addEventListener('loadstart', function(e){
    var v = e.target; if (!v || v.tagName !== 'VIDEO') return;
    var s = v.currentSrc || v.src || '';
    window.__mtLoadAt = performance.now();
    try {
      if (window.__mtSrc && s && s !== window.__mtSrc) MTFinder.onNewMedia(title(v)); else MTFinder.onTitle(title(v));
    } catch(x) {}
    if (s) window.__mtSrc = s;
  }, true);
  document.addEventListener('playing', function(e){
    var v = e.target; if (!v || v.tagName !== 'VIDEO') return;
    try { MTFinder.onTitle(title(v)); } catch(x) {}
  }, true);
  // The hook often lands after the first video already started loading: name it now.
  try {
    var v0 = document.querySelector('video');
    if (v0) { var s0 = v0.currentSrc || v0.src; if (s0) window.__mtSrc = s0; MTFinder.onTitle(title(v0)); }
  } catch(x) {}
})();
"""

        /**
         * OL-2 Rescan: reports what the page's players play now (their current source) and the media files
         * and manifests the page already fetched (Resource Timing), so a cleared list fills again without a reload.
         */
        const val RESCAN_JS = """
(function(){
  try {
    document.querySelectorAll('video,audio,video source,audio source').forEach(function(v){
      var s = v.currentSrc || v.src;
      if (s && s.indexOf('blob:') !== 0 && s.indexOf('data:') !== 0) {
        var a = (v.tagName === 'AUDIO' || (v.parentNode && v.parentNode.tagName === 'AUDIO'));
        if (a && MTFinder.onManifest) MTFinder.onManifest(s, 'audio'); else MTFinder.onMedia(s);
      }
    });
    var since = (window.__mtLoadAt || 0) - 2000; // OL-3: only what the video playing now fetched
    (performance.getEntriesByType('resource') || []).forEach(function(e){
      if (e.startTime < since) return;
      var n = String(e.name || ''); var l = n.toLowerCase().split('?')[0];
      if (/\.(m3u8|mpd|mp4|webm|mkv|m4v|mov)$/.test(l)) MTFinder.onMedia(n);
    });
  } catch(e) {}
})();
"""

        /**
         * Auto mode: starts the page's own player once (muted, so no surprise sound) — first any
         * `<video>` already on the page, else the visible play button of the common web players.
         * Nothing is clicked while a video is already playing, so it never toggles playback off.
         */
        const val AUTOPLAY_JS = """
(function(){
  try {
    var vs = Array.prototype.slice.call(document.querySelectorAll('video'));
    if (vs.some(function(v){ return !v.paused && !v.ended; })) return 'playing';
    var started = false;
    vs.forEach(function(v){ try { v.muted = true; var p = v.play(); if (p && p.catch) p.catch(function(){}); started = true; } catch(e){} });
    if (started) return 'video';
    var sel = ['.vjs-big-play-button','.plyr__control--overlaid','.jw-icon-display','.dplayer-mobile-play','.art-control-play',
      '.play-btn','.video-play-btn','.btn-play','.play-button','[class*="play-icon"]','[class*="playBtn"]','[class*="play-btn"]',
      '[aria-label="Play"]','button[title="Play"]'];
    for (var i = 0; i < sel.length; i++) {
      var b = document.querySelector(sel[i]);
      if (b && b.offsetParent !== null) { b.click(); return 'button'; }
    }
    return 'none';
  } catch(e) { return 'error'; }
})();
"""

        /**
         * SD-1: runs at document start in every frame (players often sit in an iframe). It reads only the
         * first bytes of what the page's own XHR / fetch calls get back and reports playlists
         * (`#EXTM3U`, `<MPD`) with `MTFinder.onManifest(url, kind)`. Nothing is changed or blocked: the
         * page gets its response untouched, and a fetch body is read from a clone that is cancelled after
         * its first chunk, so a large file is never downloaded twice.
         */
        const val MEDIA_TAP_JS = """
(function(){
  if (window.__yuTap) return; window.__yuTap = true;
  function kind(t){
    if (!t) return '';
    var s = String(t).slice(0, 4096).replace(/^\uFEFF/, '').replace(/^\s+/, '');
    if (s.indexOf('#EXTM3U') === 0) return s.indexOf('#EXT-X-STREAM-INF') >= 0 ? 'hls-master' : 'hls';
    if (/^(<\?xml[^>]*>\s*)?<MPD[\s>]/.test(s)) return 'dash';
    return '';
  }
  function tell(u, k){ try { if (k && window.MTFinder && MTFinder.onManifest) MTFinder.onManifest(String(u), k); } catch(e) {} }
  function bytes(a, n){ var s = ''; n = Math.min(a.length, n); for (var i = 0; i < n; i++) s += String.fromCharCode(a[i]); return s; }
  try {
    var X = XMLHttpRequest.prototype, op = X.open, sd = X.send;
    X.open = function(m, u){ try { this.__yuU = new URL(u, location.href).href; } catch(e) {} return op.apply(this, arguments); };
    X.send = function(){
      var x = this;
      try {
        x.addEventListener('load', function(){
          try {
            var rt = x.responseType, t = '';
            if (rt === '' || rt === 'text') t = x.responseText;
            else if (rt === 'arraybuffer' && x.response) t = bytes(new Uint8Array(x.response), 4096);
            tell(x.responseURL || x.__yuU, kind(t));
          } catch(e) {}
        });
      } catch(e) {}
      return sd.apply(this, arguments);
    };
  } catch(e) {}
  try {
    var f = window.fetch;
    if (f) window.fetch = function(){
      return f.apply(this, arguments).then(function(r){
        try {
          if (r && r.body && r.clone && !r.bodyUsed) {
            var rd = r.clone().body.getReader();
            rd.read().then(function(c){ try { rd.cancel(); } catch(e) {} if (c && c.value) tell(r.url, kind(bytes(c.value, 4096))); }).catch(function(){});
          }
        } catch(e) {}
        return r;
      });
    };
  } catch(e) {}
})();
"""

        /** SD-1: adds [MEDIA_TAP_JS] to every frame of [web] where the WebView supports document-start scripts. */
        @android.annotation.SuppressLint("RequiresFeature")
        fun addMediaTap(web: android.webkit.WebView): Boolean = runCatching {
            if (!androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.DOCUMENT_START_SCRIPT)) return@runCatching false
            androidx.webkit.WebViewCompat.addDocumentStartJavaScript(web, MEDIA_TAP_JS, setOf("*"))
            true
        }.getOrDefault(false)

        /** How long auto mode waits for the page's stream before showing the page itself. */
        const val AUTO_TIMEOUT_MS = 25_000L
        /** After the first capture, a short wait so a manifest (HLS / DASH) wins over a plain file. */
        const val AUTO_SETTLE_MS = 1_200L

        /** Pages that need the user: sign-in, verification. Auto mode shows them right away. */
        fun needsUser(url: String): Boolean {
            val u = url.lowercase()
            return listOf("/login", "passport.", "/signin", "/sign-in", "/auth/", "captcha", "/verify").any { it in u }
        }

        /** Best capture for auto play: manifests first, then whole video files; never audio-only. */
        fun bestForAuto(list: List<CapturedStream>): CapturedStream? =
            list.firstOrNull { it.kind == MediaKind.HLS || it.kind == MediaKind.DASH } ?: list.firstOrNull { it.kind == MediaKind.VIDEO }
    }
}

/**
 * Full-screen page browser for links that point to a streaming site's web page (e.g. Toffee).
 * The page runs normally — the user signs in and starts playback themselves — and the stream
 * manifest the site's player requests is picked up with the same session headers. Nothing is
 * decrypted or bypassed: DRM, sign-in and region checks stay with the site.
 */
@SuppressLint("SetJavaScriptEnabled")

@Composable
fun PageStreamFinderDialog(
    pageUrl: String,
    reason: String,
    base: StreamRequest?,
    onPlay: (StreamRequest) -> Unit,
    onDismiss: () -> Unit,
    auto: Boolean = false,
    keep: PageKeep? = null,
    onMinimize: (() -> Unit)? = null,
    browser: Boolean = false,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(color = DarkSurface, modifier = Modifier.padding(24.dp)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Web stream finder disabled", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Text(reason.ifBlank { "Paste a direct stream URL or M3U playlist to play." }, color = TextSecondary, fontSize = 13.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextPrimary) }
                }
            }
        }
    }
}
