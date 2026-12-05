/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
package dev.asfakul.yumeiro.ui.screens.video

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.CastConnected
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.asfakul.yumeiro.online.OnlineLink
import dev.asfakul.yumeiro.stream.DlnaCastController
import kotlinx.coroutines.launch

/**
 * Clean, lightweight bottom sheet for UPnP / DLNA casting with live quality/mirror switching.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DlnaCastSheet(
    title: String,
    activeStreamUrl: String,
    activeHeaders: Map<String, String>,
    currentPositionMs: Long,
    mirrors: List<OnlineLink>,
    activeMirrorIndex: Int,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by DlnaCastController.state.collectAsState()
    val nectarState by dev.asfakul.yumeiro.stream.YumeiroNectarBridge.state.collectAsState()

    LaunchedEffect(Unit) {
        DlnaCastController.scan()
        dev.asfakul.yumeiro.stream.YumeiroNectarBridge.start(context.applicationContext)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            // NectarLink Continuity Handoff & LAN Watch-Together Sync
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "NectarLink & LAN Watch Together",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                if (nectarState.peers.isEmpty()) {
                    Text(
                        text = "Searching for nearby Yumeiro / NectarLink devices on Wi-Fi…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    val onlineNow = dev.asfakul.yumeiro.online.OnlineSession.state.value
                    nectarState.peers.forEach { peer ->
                        val synced = nectarState.watchTogetherPeer?.deviceId == peer.deviceId
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            tonalElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(peer.displayName, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        if (synced) "Watch Together active" else "${peer.host}:${peer.port}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (synced) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TextButton(onClick = {
                                        scope.launch {
                                            val ok = dev.asfakul.yumeiro.stream.YumeiroNectarBridge.sendHandoff(
                                                peer = peer,
                                                title = title,
                                                api = onlineNow?.api.orEmpty(),
                                                detailUrl = onlineNow?.detail?.url.orEmpty(),
                                                streamUrl = activeStreamUrl,
                                                posterUrl = onlineNow?.detail?.posterUrl,
                                                season = onlineNow?.episode?.season,
                                                episode = onlineNow?.episode?.episode,
                                                positionMs = currentPositionMs,
                                                isPlaying = true,
                                                watchTogether = false,
                                            )
                                            Toast.makeText(context, if (ok.isSuccess) "Sent handoff to ${peer.displayName}" else "Handoff failed", Toast.LENGTH_SHORT).show()
                                        }
                                    }) { Text("Handoff") }
                                    TextButton(onClick = {
                                        if (synced) {
                                            dev.asfakul.yumeiro.stream.YumeiroNectarBridge.setWatchTogetherPeer(null)
                                        } else {
                                            dev.asfakul.yumeiro.stream.YumeiroNectarBridge.setWatchTogetherPeer(peer)
                                            scope.launch {
                                                dev.asfakul.yumeiro.stream.YumeiroNectarBridge.sendHandoff(
                                                    peer = peer,
                                                    title = title,
                                                    api = onlineNow?.api.orEmpty(),
                                                    detailUrl = onlineNow?.detail?.url.orEmpty(),
                                                    streamUrl = activeStreamUrl,
                                                    posterUrl = onlineNow?.detail?.posterUrl,
                                                    season = onlineNow?.episode?.season,
                                                    episode = onlineNow?.episode?.episode,
                                                    positionMs = currentPositionMs,
                                                    isPlaying = true,
                                                    watchTogether = true,
                                                )
                                            }
                                        }
                                    }) { Text(if (synced) "Unlink" else "Sync") }
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        if (state.connected != null) Icons.Outlined.CastConnected else Icons.Outlined.Cast,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = state.connected?.let { "Casting to ${it.friendlyName}" } ?: "Cast to TV (UPnP / DLNA)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (state.scanning) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    IconButton(onClick = { DlnaCastController.scan() }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Rescan devices")
                    }
                }
            }

            if (state.connected != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                scope.launch { DlnaCastController.togglePlayPause() }
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                if (state.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(if (state.isPlaying) "Pause TV" else "Resume TV", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                scope.launch {
                                    DlnaCastController.stopCast()
                                    Toast.makeText(context, "Stopped casting", Toast.LENGTH_SHORT).show()
                                }
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Disconnect", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }
                }
            }

            state.error?.let { err ->
                Text(
                    text = err,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
            }

            if (state.devices.isNotEmpty()) {
                state.devices.forEach { device ->
                    val selected = state.connected?.id == device.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                scope.launch {
                                    val chosen = mirrors.getOrNull(activeMirrorIndex)
                                    val url = chosen?.url ?: activeStreamUrl
                                    val headers = chosen?.headers ?: activeHeaders
                                    val qLabel = chosen?.qualityLabel.orEmpty()
                                    val res = DlnaCastController.cast(
                                        renderer = device,
                                        streamUrl = url,
                                        headers = headers,
                                        title = title,
                                        qualityLabel = qLabel,
                                        startPositionMs = currentPositionMs,
                                    )
                                    res.onSuccess {
                                        Toast.makeText(context, "Casting to ${device.friendlyName}", Toast.LENGTH_SHORT).show()
                                    }.onFailure {
                                        Toast.makeText(context, it.message ?: "Cast failed", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Icon(
                            Icons.Outlined.Tv,
                            contentDescription = null,
                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = device.friendlyName,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (selected) "Connected · ${state.currentQuality.ifBlank { "Active" }}" else "Tap to cast via local header proxy",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (mirrors.size > 1 && state.connected != null) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text(
                    text = "Cast quality / mirror",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
                mirrors.take(8).forEach { link ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val target = state.connected ?: return@clickable
                                scope.launch {
                                    DlnaCastController.cast(
                                        renderer = target,
                                        streamUrl = link.url,
                                        headers = link.headers,
                                        title = title,
                                        qualityLabel = link.qualityLabel,
                                        startPositionMs = currentPositionMs,
                                    ).onSuccess {
                                        Toast.makeText(context, "Switched TV to ${link.qualityLabel}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Outlined.HighQuality, contentDescription = null, modifier = Modifier.size(20.dp))
                        Text(
                            text = link.name,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 14.sp,
                        )
                        Text(
                            text = link.qualityLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    }
}
