/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
package dev.asfakul.yumeiro.online.download

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object DownloaderPrefs {
    private const val PREFS = "yumeiro_downloader_prefs"
    private const val KEY_APP = "external_downloader_pkg"
    private const val KEY_FAST_START = "fast_start_buffer"

    private val _selectedPkg = MutableStateFlow(ExternalDownloader.CHOOSER)
    val selectedPkg: StateFlow<String> = _selectedPkg.asStateFlow()

    private val _fastStart = MutableStateFlow(true)
    val fastStart: StateFlow<Boolean> = _fastStart.asStateFlow()

    @Volatile private var loaded = false

    fun init(context: Context) {
        if (loaded) return
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val saved = p.getString(KEY_APP, null)
        _selectedPkg.value = saved ?: ExternalDownloader.installed(context).firstOrNull()?.pkg ?: ExternalDownloader.CHOOSER
        _fastStart.value = p.getBoolean(KEY_FAST_START, true)
        loaded = true
    }

    fun setDownloader(context: Context, pkg: String) {
        _selectedPkg.value = pkg
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_APP, pkg).apply()
    }

    fun setFastStart(context: Context, enabled: Boolean) {
        _fastStart.value = enabled
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_FAST_START, enabled).apply()
    }
}
