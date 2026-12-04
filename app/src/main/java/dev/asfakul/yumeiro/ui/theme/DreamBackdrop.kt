/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 * Do not remove or alter this notice.
 */
package dev.asfakul.yumeiro.ui.theme

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class DreamScene { TSUKI, WASHI, AFTERGLOW, MORNING, NOON, AFTERNOON, EVENING, MIDNIGHT, YOU }

enum class BackdropStyle(val label: String, val detail: String) {
    SOLID("Solid", "Pure Material 3 Expressive surface"),
    PHOTO("Solid", "Pure Material 3 Expressive surface"),
}

object BackdropSettings {
    const val ACCEPTED = "Solid Material 3 Expressive"
    private val _style = MutableStateFlow(BackdropStyle.SOLID)
    val style: StateFlow<BackdropStyle> = _style.asStateFlow()
    private val _intensity = MutableStateFlow(0f)
    val intensity: StateFlow<Float> = _intensity.asStateFlow()
    private val _photoVersion = MutableStateFlow(0L)
    val photoVersion: StateFlow<Long> = _photoVersion.asStateFlow()

    fun init(context: Context) {}
    fun setStyle(context: Context, style: BackdropStyle) { _style.value = BackdropStyle.SOLID }
    fun setIntensity(context: Context, value: Float) { _intensity.value = 0f }
    fun importPhoto(context: Context, uri: Uri): String? = null
    fun removePhoto(context: Context) {}
}

/**
 * Pure solid Material 3 Expressive canvas (no stars, halos, or decorative backdrop gradients).
 */
@Composable
fun DreamBackdrop(
    modifier: Modifier = Modifier,
    scene: DreamScene = DreamScene.YOU,
) {
    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
}
