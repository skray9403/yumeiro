/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 * Do not remove or alter this notice.
 */
package dev.asfakul.yumeiro.ui.theme

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Strictly Material 3 Expressive theme modes: System, Light, Dark. */
enum class ThemeMode(val label: String, val description: String) {
    SYSTEM("System", "Match device light or dark theme"),
    LIGHT("Light", "Always use light theme"),
    DARK("Dark", "Always use dark theme"),
}


/** User-selectable animation & transition style across Yumeiro. */
enum class MotionPreset(val label: String, val description: String) {
    M3E_SPRING("M3E Spring", "Bouncy expressive springs & elastic pill expansion"),
    FLUID_GLIDE("Fluid Glide", "Smooth Google TV shared-axis slide & fade-through"),
    PIXEL_SNAPPY("Pixel Snappy", "High-stiffness micro-spring & rapid cascade"),
}

/** Persisted appearance settings: ThemeMode + Material You dynamic color. */
object ThemeSettings {
    private const val PREFS = "mt_appearance"
    private const val KEY_MODE = "theme_mode"
    private const val KEY_DYNAMIC = "dynamic_color"
    private const val KEY_AMBIENT = "ambient_artwork"
    private const val KEY_KANA = "kana_accents"
    private const val KEY_ACCENT = "accent_tone"
    private const val KEY_MOTION = "motion_preset"

    private val _mode = MutableStateFlow(ThemeMode.SYSTEM)
    val mode: StateFlow<ThemeMode> = _mode.asStateFlow()
    private val _dynamicColor = MutableStateFlow(true)
    val dynamicColor: StateFlow<Boolean> = _dynamicColor.asStateFlow()
    private val _ambient = MutableStateFlow(false)
    val ambient: StateFlow<Boolean> = _ambient.asStateFlow()
    private val _kana = MutableStateFlow(false)
    val kana: StateFlow<Boolean> = _kana.asStateFlow()
    private val _accent = MutableStateFlow(AccentTone.GOLD)
    val accent: StateFlow<AccentTone> = _accent.asStateFlow()
    private val _motion = MutableStateFlow(MotionPreset.M3E_SPRING)
    val motion: StateFlow<MotionPreset> = _motion.asStateFlow()
    @Volatile private var loaded = false

    fun init(context: Context) {
        if (loaded) return
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        _mode.value = modeFrom(p.getString(KEY_MODE, null))
        _dynamicColor.value = p.getBoolean(KEY_DYNAMIC, true)
        _ambient.value = false
        _kana.value = false
        _accent.value = AccentTone.from(p.getString(KEY_ACCENT, null))
        _motion.value = motionFrom(p.getString(KEY_MOTION, null))
        loaded = true
    }

    fun modeFrom(saved: String?): ThemeMode = when (saved) {
        "LIGHT" -> ThemeMode.LIGHT
        "DARK" -> ThemeMode.DARK
        else -> ThemeMode.SYSTEM
    }

    fun setMode(context: Context, mode: ThemeMode) {
        _mode.value = mode
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_MODE, mode.name).apply()
    }

    fun setDynamicColor(context: Context, enabled: Boolean) {
        _dynamicColor.value = enabled
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_DYNAMIC, enabled).apply()
    }

    fun setAccent(context: Context, tone: AccentTone) {
        _accent.value = tone
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_ACCENT, tone.name).apply()
    }

    fun setKana(context: Context, enabled: Boolean) {
        _kana.value = false
    }

    fun setAmbient(context: Context, enabled: Boolean) {
        _ambient.value = false
    }

    fun motionFrom(saved: String?): MotionPreset = when (saved) {
        "FLUID_GLIDE" -> MotionPreset.FLUID_GLIDE
        "PIXEL_SNAPPY" -> MotionPreset.PIXEL_SNAPPY
        else -> MotionPreset.M3E_SPRING
    }

    fun setMotion(context: Context, preset: MotionPreset) {
        _motion.value = preset
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_MOTION, preset.name).apply()
    }
}
