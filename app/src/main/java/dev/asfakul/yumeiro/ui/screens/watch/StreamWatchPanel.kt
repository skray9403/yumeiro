package dev.asfakul.yumeiro.ui.screens.watch

import android.content.Context
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.asfakul.yumeiro.stream.IncomingMedia
import dev.asfakul.yumeiro.stream.StreamRequest
import dev.asfakul.yumeiro.ui.theme.TextPrimary
import dev.asfakul.yumeiro.ui.theme.TextSecondary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object StreamWatch {
    private val _queue = MutableStateFlow<List<StreamRequest>>(emptyList())
    val queue: StateFlow<List<StreamRequest>> = _queue.asStateFlow()

    fun nameKey(name: String): String = name.lowercase().replace(Regex("[^a-z0-9]"), "")

    fun setQueue(channels: List<StreamRequest>) { _queue.value = channels }

    fun upNext(playlist: List<StreamRequest>, queue: List<StreamRequest>, currentUrl: String): List<StreamRequest> =
        if (queue.isNotEmpty()) queue else playlist

    fun neighbour(channels: List<StreamRequest>, currentUrl: String, delta: Int): StreamRequest? {
        val i = channels.indexOfFirst { it.url == currentUrl }
        if (i < 0) return null
        return channels.getOrNull(i + delta)
    }

    fun play(context: Context, channel: StreamRequest) {
        runCatching { IncomingMedia.open(context, channel, recent = IncomingMedia.Recent.LIVE) }
    }

    fun failover(context: Context, currentUrl: String): Boolean = false
    fun autoSwitch(context: Context, currentUrl: String): Boolean = false
}

@Composable
fun BoxScope.StreamPlayerOverlay(controlsVisible: Boolean, currentUrl: String) {}

@Composable
fun StreamWatchPanel(currentUrl: String, title: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(16.dp)) {
        Text(title.ifBlank { "Live Stream" }, color = TextPrimary, fontSize = 16.sp)
        Text(currentUrl, color = TextSecondary, fontSize = 12.sp, maxLines = 2)
    }
}
