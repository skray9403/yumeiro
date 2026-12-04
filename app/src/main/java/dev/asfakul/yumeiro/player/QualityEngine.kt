package dev.asfakul.yumeiro.player

import android.content.Context
import dev.asfakul.yumeiro.stream.StreamRequest

object QualityEngine {
    data class Alt(
        val label: String,
        val height: Int,
        val note: String? = null,
        val current: Boolean = false,
        val selfSwitch: Boolean = false,
        val engineHeight: Int? = null,
        val upscale: Boolean = false,
        val open: suspend (Context, Long) -> StreamRequest? = { _, _ -> null },
    )

    fun requestForList(registered: StreamRequest?, fallback: StreamRequest, isNetwork: Boolean): StreamRequest? =
        registered ?: fallback.takeIf { isNetwork }

    suspend fun alternatives(context: Context, req: StreamRequest?, currentHeight: Int = 0, engineHeight: Int? = null): List<Alt> = emptyList()

    fun extraHeights(existing: List<Int>, alts: List<Alt>): List<Alt> =
        alts.filter { a -> existing.none { it == a.height } }

    fun label(height: Int): String = when {
        height >= 2160 -> "4K (2160p)"
        height >= 1440 -> "1440p"
        height > 0 -> "${height}p"
        else -> "Auto"
    }

    fun snap(height: Int): Int = when {
        height >= 2000 -> 2160
        height >= 1350 -> 1440
        height >= 1000 -> 1080
        height >= 680 -> 720
        height >= 440 -> 480
        height >= 320 -> 360
        height >= 200 -> 240
        height > 0 -> 144
        else -> 0
    }
}
