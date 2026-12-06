/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
package dev.asfakul.yumeiro.player

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.LoudnessEnhancer
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Smart Cinema & Pixel 8a Utility Controls:
 * - Smart Night Mode (Audio DRC via DynamicsProcessing on API 28+ / LoudnessEnhancer fallback)
 * - Battery & Thermal Auto-Guard (<15% battery or warm thermal state -> pause AOT & cap 1080p SDR)
 * - Customizable Double-Tap Seek (5 / 10 / 15 / 30s)
 * - YouTube Ambient Mode (vertical/docked player only)
 * - SDR-Clamped HDR Subtitles (#D8E0E0E0)
 * - NectarLink Continuity toggle
 */
object CinemaPrefs {
    private const val PREFS = "yumeiro_cinema_prefs_v35"

    data class State(
        val doubleTapSeekSec: Int = 10,
        val ambientModeVertical: Boolean = true,
        val nightModeDrc: Boolean = false,
        val hdrSdrSubtitles: Boolean = true,
        val batteryThermalGuard: Boolean = true,
        val nectarLinkEnabled: Boolean = false,
        val subtitleDelayMs: Long = 0L,
        val gestureSensitivity: Float = 1.0f,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    @Volatile private var loaded = false

    fun init(context: Context) {
        if (loaded) return
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        _state.value = State(
            doubleTapSeekSec = p.getInt("dt_seek_sec", 10).takeIf { it in listOf(5, 10, 15, 30) } ?: 10,
            ambientModeVertical = p.getBoolean("ambient_vertical", true),
            nightModeDrc = p.getBoolean("night_drc", false),
            hdrSdrSubtitles = p.getBoolean("hdr_sdr_subs", true),
            batteryThermalGuard = p.getBoolean("battery_thermal_guard", true),
            nectarLinkEnabled = p.getBoolean("nectar_link", false),
            subtitleDelayMs = 0L,
            gestureSensitivity = p.getFloat("gesture_sens", 1.0f),
        )
        loaded = true
    }

    fun update(context: Context, transform: (State) -> State) {
        init(context)
        val next = transform(_state.value)
        _state.value = next
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt("dt_seek_sec", next.doubleTapSeekSec)
            .putBoolean("ambient_vertical", next.ambientModeVertical)
            .putBoolean("night_drc", next.nightModeDrc)
            .putBoolean("hdr_sdr_subs", next.hdrSdrSubtitles)
            .putBoolean("battery_thermal_guard", next.batteryThermalGuard)
            .putBoolean("nectar_link", next.nectarLinkEnabled)
            .putFloat("gesture_sens", next.gestureSensitivity)
            .apply()
    }

    /** Returns true if battery < 15% (and not charging) or device thermal status is MODERATE+. */
    fun shouldThrottleForBatteryOrHeat(context: Context): Boolean {
        init(context)
        if (!_state.value.batteryThermalGuard) return false
        val lowBattery = runCatching {
            val intent = context.applicationContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
            val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
            !charging && pct < 15
        }.getOrDefault(false)
        if (lowBattery) return true

        val warm = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val pm = context.applicationContext.getSystemService(PowerManager::class.java)
                pm != null && pm.currentThermalStatus >= PowerManager.THERMAL_STATUS_MODERATE
            } else false
        }.getOrDefault(false)
        return warm
    }
}

/**
 * Smart Night Mode (Audio DRC): compresses loud peaks (explosions) while lifting quiet dialogue.
 */
class NightModeDrcController {
    private var dp: DynamicsProcessing? = null
    private var enhancer: LoudnessEnhancer? = null
    private var attachedSession: Int = 0

    fun apply(audioSessionId: Int, enabled: Boolean) {
        if (audioSessionId <= 0) return
        if (attachedSession != audioSessionId) {
            release()
            attachedSession = audioSessionId
        }
        if (!enabled) {
            runCatching { dp?.enabled = false }
            runCatching { enhancer?.enabled = false }
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                if (dp == null) {
                    val cfg = DynamicsProcessing.Config.Builder(
                        DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                        2,
                        false, 0,
                        false, 0,
                        false, 0,
                        true, // limiter on
                    ).build()
                    dp = DynamicsProcessing(0, audioSessionId, cfg).apply {
                        setInputGainAllChannelsTo(6.0f) // Lift quiet dialogue +6 dB
                        setLimiterAllChannelsTo(
                            DynamicsProcessing.Limiter(
                                true, true, 0, 5f, 120f, 8.0f, -6.0f, 3.0f,
                            ),
                        )
                    }
                }
                dp?.enabled = true
            }.onFailure {
                applyFallbackEnhancer(audioSessionId)
            }
        } else {
            applyFallbackEnhancer(audioSessionId)
        }
    }

    private fun applyFallbackEnhancer(audioSessionId: Int) {
        runCatching {
            if (enhancer == null) enhancer = LoudnessEnhancer(audioSessionId)
            enhancer?.setTargetGain(650)
            enhancer?.enabled = true
        }
    }

    fun release() {
        runCatching { dp?.release() }
        runCatching { enhancer?.release() }
        dp = null
        enhancer = null
        attachedSession = 0
    }
}
