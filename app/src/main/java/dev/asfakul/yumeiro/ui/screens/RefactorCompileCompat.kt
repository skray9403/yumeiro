/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 * Do not remove or alter this notice.
 */
package dev.asfakul.yumeiro.ui.screens

import androidx.compose.runtime.Composable
import dev.asfakul.yumeiro.ui.tv.LocalTvMode

/** Legacy shell references retained while the video-first shell removes music-only overlays. */
@Composable
internal val tvLayout: Boolean get() = LocalTvMode.current

internal object Icons {
    val Default = androidx.compose.material.icons.Icons.Default
    val Outlined = androidx.compose.material.icons.Icons.Outlined
}

internal val actionTrack: Any? get() = null
internal val showAddToPlaylistDialog: Boolean get() = false
internal val trackForDetailsDialog: Any? get() = null
