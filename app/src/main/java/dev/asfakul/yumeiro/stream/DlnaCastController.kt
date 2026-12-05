/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
package dev.asfakul.yumeiro.stream

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.URL
import java.util.concurrent.TimeUnit

/**
 * Native UPnP / DLNA MediaRenderer (AVTransport:1) Cast Controller + Local Header-Injecting Proxy.
 *
 * Discovers TVs and DLNA receivers on Wi-Fi without Google Play Services, spins up a tiny LAN
 * HTTP proxy so mirrors requiring Referer / User-Agent / Cookie headers play on any Smart TV,
 * and supports live quality/mirror switching with timestamp resume.
 */
object DlnaCastController {
    private const val TAG = "DlnaCast"
    private const val SSDP_ADDR = "239.255.255.250"
    private const val SSDP_PORT = 1900

    data class Renderer(
        val id: String,
        val friendlyName: String,
        val avTransportUrl: String,
        val location: String,
    )

    data class State(
        val scanning: Boolean = false,
        val devices: List<Renderer> = emptyList(),
        val connected: Renderer? = null,
        val isPlaying: Boolean = false,
        val currentTitle: String = "",
        val currentQuality: String = "",
        val error: String? = null,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    // Local LAN proxy state
    @Volatile private var proxyServer: ServerSocket? = null
    @Volatile private var proxyJob: Job? = null
    @Volatile private var proxyUpstreamUrl: String = ""
    @Volatile private var proxyUpstreamHeaders: Map<String, String> = emptyMap()
    @Volatile private var proxyPort: Int = 0

    fun scan() {
        if (_state.value.scanning) return
        _state.value = _state.value.copy(scanning = true, error = null)
        scope.launch {
            val found = linkedMapOf<String, Renderer>()
            runCatching {
                val query = buildString {
                    append("M-SEARCH * HTTP/1.1\r\n")
                    append("HOST: $SSDP_ADDR:$SSDP_PORT\r\n")
                    append("MAN: \"ssdp:discover\"\r\n")
                    append("MX: 2\r\n")
                    append("ST: urn:schemas-upnp-org:device:MediaRenderer:1\r\n\r\n")
                }.toByteArray()

                DatagramSocket().use { sock ->
                    sock.soTimeout = 700
                    val group = InetAddress.getByName(SSDP_ADDR)
                    sock.send(DatagramPacket(query, query.size, group, SSDP_PORT))
                    // Second broadcast improves discovery on flaky Wi-Fi routers
                    sock.send(DatagramPacket(query, query.size, group, SSDP_PORT))

                    val locations = linkedSetOf<String>()
                    val deadline = System.currentTimeMillis() + 2600L
                    val buf = ByteArray(4096)
                    while (System.currentTimeMillis() < deadline) {
                        try {
                            val pkt = DatagramPacket(buf, buf.size)
                            sock.receive(pkt)
                            val msg = String(pkt.data, 0, pkt.length)
                            val loc = Regex("(?im)^LOCATION:\\s*(\\S+)").find(msg)?.groupValues?.get(1)?.trim()
                            if (!loc.isNullOrBlank()) locations.add(loc)
                        } catch (_: SocketTimeoutException) {
                            break
                        }
                    }

                    locations.forEach { loc ->
                        fetchRendererInfo(loc)?.let { r -> found[r.avTransportUrl] = r }
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "SSDP scan failed: ${err.message}")
            }

            _state.value = _state.value.copy(
                scanning = false,
                devices = found.values.toList(),
                error = if (found.isEmpty()) "No UPnP / DLNA TVs found on Wi-Fi" else null,
            )
        }
    }

    private fun fetchRendererInfo(location: String): Renderer? = runCatching {
        val req = Request.Builder().url(location).build()
        val xml = httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            resp.body.string()
        }
        val name = Regex("<friendlyName>([^<]+)</friendlyName>", RegexOption.IGNORE_CASE)
            .find(xml)?.groupValues?.get(1)?.trim().orEmpty().ifBlank { "DLNA TV" }

        // Locate AVTransport service block and its controlURL
        val avBlock = Regex(
            "<service>.*?AVTransport:1.*?</service>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
        ).find(xml)?.value ?: return null

        val controlPath = Regex("<controlURL>([^<]+)</controlURL>", RegexOption.IGNORE_CASE)
            .find(avBlock)?.groupValues?.get(1)?.trim() ?: return null

        val base = URL(location)
        val controlUrl = URL(base, controlPath).toString()
        Renderer(
            id = controlUrl,
            friendlyName = name,
            avTransportUrl = controlUrl,
            location = location,
        )
    }.getOrNull()

    suspend fun cast(
        renderer: Renderer,
        streamUrl: String,
        headers: Map<String, String>,
        title: String,
        qualityLabel: String = "",
        startPositionMs: Long = 0L,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val lanIp = localLanIpv4() ?: error("Connect to Wi-Fi to cast over UPnP/DLNA")
            ensureProxyRunning(streamUrl, headers)
            val proxiedUrl = "http://$lanIp:$proxyPort/yumeiro_cast.mp4"

            val escapedUri = xmlEscape(proxiedUrl)
            val escapedTitle = xmlEscape(title.ifBlank { "Yumeiro Stream" })
            val didl = xmlEscape(
                """<DIDL-Lite xmlns="urn:schemas-upnp-org:metadata-1-0/DIDL-Lite/" xmlns:dc="http://purl.org/dc/elements/1.1/" xmlns:upnp="urn:schemas-upnp-org:metadata-1-0/upnp/"><item id="0" parentID="-1" restricted="1"><dc:title>$escapedTitle</dc:title><upnp:class>object.item.videoItem</upnp:class><res protocolInfo="http-get:*:video/mp4:*">$escapedUri</res></item></DIDL-Lite>"""
            )

            sendSoap(
                renderer.avTransportUrl,
                "SetAVTransportURI",
                "<InstanceID>0</InstanceID><CurrentURI>$escapedUri</CurrentURI><CurrentURIMetaData>$didl</CurrentURIMetaData>",
            )
            sendSoap(
                renderer.avTransportUrl,
                "Play",
                "<InstanceID>0</InstanceID><Speed>1</Speed>",
            )
            if (startPositionMs > 3_000L) {
                runCatching {
                    sendSoap(
                        renderer.avTransportUrl,
                        "Seek",
                        "<InstanceID>0</InstanceID><Unit>REL_TIME</Unit><Target>${formatRelTime(startPositionMs)}</Target>",
                    )
                }
            }

            _state.value = _state.value.copy(
                connected = renderer,
                isPlaying = true,
                currentTitle = title,
                currentQuality = qualityLabel,
                error = null,
            )
        }.onFailure { err ->
            _state.value = _state.value.copy(error = err.message ?: "Cast failed")
        }
    }

    suspend fun togglePlayPause(): Result<Unit> = withContext(Dispatchers.IO) {
        val r = _state.value.connected ?: return@withContext Result.failure(IllegalStateException("Not casting"))
        runCatching {
            if (_state.value.isPlaying) {
                sendSoap(r.avTransportUrl, "Pause", "<InstanceID>0</InstanceID>")
                _state.value = _state.value.copy(isPlaying = false)
            } else {
                sendSoap(r.avTransportUrl, "Play", "<InstanceID>0</InstanceID><Speed>1</Speed>")
                _state.value = _state.value.copy(isPlaying = true)
            }
        }
    }

    suspend fun stopCast() = withContext(Dispatchers.IO) {
        val r = _state.value.connected
        if (r != null) {
            runCatching { sendSoap(r.avTransportUrl, "Stop", "<InstanceID>0</InstanceID>") }
        }
        stopProxy()
        _state.value = _state.value.copy(
            connected = null,
            isPlaying = false,
            currentQuality = "",
        )
    }

    private fun sendSoap(controlUrl: String, action: String, innerBody: String) {
        val envelope = """<?xml version="1.0" encoding="utf-8"?>
<s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">
  <s:Body>
    <u:$action xmlns:u="urn:schemas-upnp-org:service:AVTransport:1">$innerBody</u:$action>
  </s:Body>
</s:Envelope>"""
        val req = Request.Builder()
            .url(controlUrl)
            .header("SOAPACTION", "\"urn:schemas-upnp-org:service:AVTransport:1#$action\"")
            .post(envelope.toRequestBody("text/xml; charset=\"utf-8\"".toMediaType()))
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("TV returned HTTP ${resp.code} for $action")
        }
    }

    private fun ensureProxyRunning(upstreamUrl: String, headers: Map<String, String>) {
        proxyUpstreamUrl = upstreamUrl
        proxyUpstreamHeaders = headers
        if (proxyServer != null && proxyServer?.isClosed == false && proxyPort > 0) return

        val server = ServerSocket(0)
        proxyServer = server
        proxyPort = server.localPort
        proxyJob = scope.launch {
            while (isActive && !server.isClosed) {
                val client = runCatching { server.accept() }.getOrNull() ?: break
                launch { handleProxyClient(client) }
            }
        }
    }

    private fun handleProxyClient(sock: Socket) {
        sock.use { client ->
            runCatching {
                client.soTimeout = 15_000
                val reader = BufferedReader(InputStreamReader(client.getInputStream()))
                val requestLine = reader.readLine() ?: return
                val isHead = requestLine.startsWith("HEAD ", ignoreCase = true)
                var rangeHeader: String? = null
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isBlank()) break
                    if (line.startsWith("Range:", ignoreCase = true)) {
                        rangeHeader = line.substringAfter(":").trim()
                    }
                }

                val target = proxyUpstreamUrl
                if (target.isBlank()) return
                val reqBuilder = Request.Builder().url(target)
                proxyUpstreamHeaders.forEach { (k, v) ->
                    if (k.isNotBlank() && v.isNotBlank() && !k.equals("Range", true)) {
                        reqBuilder.header(k, v)
                    }
                }
                if (rangeHeader != null) reqBuilder.header("Range", rangeHeader)
                if (isHead) reqBuilder.head()

                httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    val out = BufferedOutputStream(client.getOutputStream())
                    val statusText = if (resp.code == 206) "Partial Content" else "OK"
                    val sb = StringBuilder()
                    sb.append("HTTP/1.1 ${resp.code} $statusText\r\n")
                    sb.append("Content-Type: ${resp.header("Content-Type") ?: "video/mp4"}\r\n")
                    resp.header("Content-Length")?.let { sb.append("Content-Length: $it\r\n") }
                    resp.header("Content-Range")?.let { sb.append("Content-Range: $it\r\n") }
                    sb.append("Accept-Ranges: bytes\r\n")
                    sb.append("Connection: close\r\n\r\n")
                    out.write(sb.toString().toByteArray())
                    out.flush()

                    if (!isHead) {
                        val input = BufferedInputStream(resp.body.byteStream())
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            out.write(buf, 0, n)
                        }
                        out.flush()
                    }
                }
            }
        }
    }

    private fun stopProxy() {
        proxyJob?.cancel()
        proxyJob = null
        runCatching { proxyServer?.close() }
        proxyServer = null
        proxyPort = 0
    }

    private fun localLanIpv4(): String? = runCatching {
        val ifaces = NetworkInterface.getNetworkInterfaces() ?: return null
        while (ifaces.hasMoreElements()) {
            val nif = ifaces.nextElement()
            if (!nif.isUp || nif.isLoopback) continue
            val addrs = nif.inetAddresses
            while (addrs.hasMoreElements()) {
                val addr = addrs.nextElement()
                if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                    return addr.hostAddress
                }
            }
        }
        null
    }.getOrNull()

    private fun formatRelTime(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return "%02d:%02d:%02d".format(h, m, s)
    }

    private fun xmlEscape(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
