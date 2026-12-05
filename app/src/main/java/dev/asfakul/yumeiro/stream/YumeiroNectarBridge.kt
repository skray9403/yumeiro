/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
package dev.asfakul.yumeiro.stream

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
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
import org.json.JSONObject
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID

/**
 * Yumeiro NectarLink Continuity & LAN Watch-Together Bridge.
 *
 * Mirrors Syncotube's LanNectarTransportBridge wire protocol (_nectarcast._udp. mDNS with
 * app=yumeiro TXT tag + ephemeral LAN TCP ServerSocket + JSON handoff/command/state_sync/release).
 * Lets nearby Yumeiro / NectarLink devices open a movie/episode at the exact timestamp and sync
 * play/pause/seek state over local Wi-Fi.
 */
object YumeiroNectarBridge {
    private const val TAG = "YumeiroNectar"
    const val MDNS_SERVICE_TYPE = "_nectarcast._udp."

    data class Peer(
        val deviceId: String,
        val displayName: String,
        val host: String,
        val port: Int,
        val app: String = "yumeiro",
    )

    data class IncomingOffer(
        val senderName: String,
        val senderHost: String,
        val senderPort: Int,
        val title: String,
        val api: String,
        val detailUrl: String,
        val streamUrl: String,
        val posterUrl: String?,
        val season: Int?,
        val episode: Int?,
        val positionMs: Long,
        val isPlaying: Boolean,
        val watchTogether: Boolean,
    )

    data class SyncEvent(
        val action: String, // "play", "pause", "seek"
        val positionMs: Long,
        val isPlaying: Boolean,
        val receivedAtMs: Long = System.currentTimeMillis(),
    )

    data class State(
        val running: Boolean = false,
        val listenPort: Int = 0,
        val peers: List<Peer> = emptyList(),
        val watchTogetherPeer: Peer? = null,
        val incomingOffer: IncomingOffer? = null,
        val lastSyncEvent: SyncEvent? = null,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private val deviceId: String = UUID.randomUUID().toString().replace("-", "").take(12)
    private val deviceName: String = "${Build.MANUFACTURER} ${Build.MODEL}".trim()

    @Volatile private var serverSocket: ServerSocket? = null
    @Volatile private var acceptJob: Job? = null
    private var nsdManager: NsdManager? = null
    private var regListener: NsdManager.RegistrationListener? = null
    private var discListener: NsdManager.DiscoveryListener? = null

    fun start(context: Context) {
        if (_state.value.running) return
        val appCtx = context.applicationContext
        nsdManager = appCtx.getSystemService(NsdManager::class.java)
        acceptJob = scope.launch {
            val server = runCatching { ServerSocket(0) }.getOrNull() ?: return@launch
            serverSocket = server
            val port = server.localPort
            _state.value = _state.value.copy(running = true, listenPort = port)
            registerMdns(port)
            startDiscovery()

            while (isActive && !server.isClosed) {
                val client = runCatching { server.accept() }.getOrNull() ?: break
                launch { handleClient(client) }
            }
        }
    }

    fun stop() {
        regListener?.let { runCatching { nsdManager?.unregisterService(it) } }
        discListener?.let { runCatching { nsdManager?.stopServiceDiscovery(it) } }
        regListener = null
        discListener = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        acceptJob?.cancel()
        acceptJob = null
        _state.value = State()
    }

    fun dismissOffer() {
        _state.value = _state.value.copy(incomingOffer = null)
    }

    fun setWatchTogetherPeer(peer: Peer?) {
        _state.value = _state.value.copy(watchTogetherPeer = peer)
    }

    suspend fun sendHandoff(
        peer: Peer,
        title: String,
        api: String,
        detailUrl: String,
        streamUrl: String,
        posterUrl: String?,
        season: Int?,
        episode: Int?,
        positionMs: Long,
        isPlaying: Boolean,
        watchTogether: Boolean = false,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val json = JSONObject()
            .put("type", "handoff")
            .put("app", "yumeiro")
            .put("transferId", System.currentTimeMillis())
            .put("stateVersion", System.currentTimeMillis())
            .put("sentAtUnixMs", System.currentTimeMillis())
            .put("controllerDeviceId", deviceId)
            .put("controllerName", deviceName)
            .put("controllerPort", _state.value.listenPort)
            .put("activeVideoId", detailUrl.ifBlank { streamUrl })
            .put("title", title)
            .put("api", api)
            .put("detailUrl", detailUrl)
            .put("streamUrl", streamUrl)
            .put("posterUrl", posterUrl ?: JSONObject.NULL)
            .put("season", season ?: JSONObject.NULL)
            .put("episode", episode ?: JSONObject.NULL)
            .put("positionMs", positionMs)
            .put("isPlaying", isPlaying)
            .put("watchTogether", watchTogether)
        sendPacket(peer.host, peer.port, json).also { res ->
            if (res.isSuccess && watchTogether) {
                _state.value = _state.value.copy(watchTogetherPeer = peer)
            }
        }
    }

    fun broadcastWatchTogetherState(action: String, positionMs: Long, isPlaying: Boolean) {
        val peer = _state.value.watchTogetherPeer ?: return
        scope.launch {
            val json = JSONObject()
                .put("type", "command")
                .put("senderDeviceId", deviceId)
                .put("action", action)
                .put("positionMs", positionMs)
                .put("isPlaying", isPlaying)
            sendPacket(peer.host, peer.port, json)
        }
    }

    private fun sendPacket(host: String, port: Int, payload: JSONObject): Result<Unit> = runCatching {
        val bytes = payload.toString().toByteArray(Charsets.UTF_8)
        Socket().use { sock ->
            sock.connect(InetSocketAddress(host, port), 3000)
            sock.soTimeout = 3000
            val out = DataOutputStream(sock.getOutputStream())
            out.writeInt(bytes.size)
            out.write(bytes)
            out.flush()
            val input = DataInputStream(sock.getInputStream())
            val ackLen = input.readInt()
            if (ackLen in 1..65536) {
                val ackBytes = ByteArray(ackLen)
                input.readFully(ackBytes)
            }
        }
    }

    private fun handleClient(sock: Socket) {
        sock.use { client ->
            runCatching {
                client.soTimeout = 4000
                val input = DataInputStream(client.getInputStream())
                val len = input.readInt()
                if (len !in 1..512_000) return
                val buf = ByteArray(len)
                input.readFully(buf)
                val obj = JSONObject(String(buf, Charsets.UTF_8))
                val remoteIp = client.inetAddress?.hostAddress.orEmpty()

                when (obj.optString("type")) {
                    "handoff" -> {
                        val offer = IncomingOffer(
                            senderName = obj.optString("controllerName", "NectarLink Peer"),
                            senderHost = remoteIp,
                            senderPort = obj.optInt("controllerPort", 0),
                            title = obj.optString("title", "Shared Video"),
                            api = obj.optString("api", ""),
                            detailUrl = obj.optString("detailUrl", ""),
                            streamUrl = obj.optString("streamUrl", ""),
                            posterUrl = obj.optString("posterUrl").takeIf { it.startsWith("http") },
                            season = if (obj.isNull("season")) null else obj.optInt("season"),
                            episode = if (obj.isNull("episode")) null else obj.optInt("episode"),
                            positionMs = obj.optLong("positionMs", 0L),
                            isPlaying = obj.optBoolean("isPlaying", true),
                            watchTogether = obj.optBoolean("watchTogether", false),
                        )
                        _state.value = _state.value.copy(incomingOffer = offer)
                    }
                    "command", "state_sync" -> {
                        val ev = SyncEvent(
                            action = obj.optString("action", "sync"),
                            positionMs = obj.optLong("positionMs", 0L),
                            isPlaying = obj.optBoolean("isPlaying", true),
                        )
                        _state.value = _state.value.copy(lastSyncEvent = ev)
                    }
                }

                val ack = JSONObject().put("accepted", true).toString().toByteArray(Charsets.UTF_8)
                val out = DataOutputStream(client.getOutputStream())
                out.writeInt(ack.size)
                out.write(ack)
                out.flush()
            }
        }
    }

    private fun registerMdns(port: Int) {
        val info = NsdServiceInfo().apply {
            serviceName = "Yumeiro-${deviceId.take(6)}"
            serviceType = MDNS_SERVICE_TYPE
            this.port = port
            setAttribute("id", deviceId)
            setAttribute("name", deviceName)
            setAttribute("app", "yumeiro")
            setAttribute("t", "tcp")
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(serviceInfo: NsdServiceInfo) = Unit
            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                Log.w(TAG, "mDNS register failed: $errorCode")
            }
            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) = Unit
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
        }
        regListener = listener
        runCatching { nsdManager?.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener) }
    }

    private fun startDiscovery() {
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) = Unit
            override fun onServiceFound(service: NsdServiceInfo) {
                if (service.serviceName == "Yumeiro-${deviceId.take(6)}") return
                @Suppress("DEPRECATION")
                runCatching {
                    nsdManager?.resolveService(service, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
                        override fun onServiceResolved(resolved: NsdServiceInfo) {
                            val id = resolved.attributes["id"]?.decodeToString().orEmpty()
                            if (id == deviceId) return
                            val name = resolved.attributes["name"]?.decodeToString().orEmpty().ifBlank { resolved.serviceName }
                            val app = resolved.attributes["app"]?.decodeToString().orEmpty().ifBlank { "nectarlink" }
                            val host = resolved.host?.hostAddress ?: return
                            val peer = Peer(id.ifBlank { resolved.serviceName }, name, host, resolved.port, app)
                            val updated = (_state.value.peers.filterNot { it.deviceId == peer.deviceId } + peer)
                            _state.value = _state.value.copy(peers = updated)
                        }
                    })
                }
            }
            override fun onServiceLost(service: NsdServiceInfo) {
                val updated = _state.value.peers.filterNot { it.displayName == service.serviceName }
                _state.value = _state.value.copy(peers = updated)
            }
            override fun onDiscoveryStopped(serviceType: String) = Unit
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
        }
        discListener = listener
        runCatching { nsdManager?.discoverServices(MDNS_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener) }
    }
}
