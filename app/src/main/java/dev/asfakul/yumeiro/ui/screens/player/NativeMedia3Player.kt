/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 * Do not remove or alter this notice.
 */
package dev.asfakul.yumeiro.ui.screens.player

import android.app.Activity
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import dev.asfakul.yumeiro.player.PipController

/**
 * Android-native Media3 [PlayerView] wrapper with automatic Picture-in-Picture controller
 * visibility and PiP parameter updates.
 */
@OptIn(UnstableApi::class)
@Composable
fun NativeMedia3Player(
    player: Player?,
    modifier: Modifier = Modifier,
    resizeMode: Int = AspectRatioFrameLayout.RESIZE_MODE_FIT,
    autoEnterPip: Boolean = true,
    onFullscreenClick: ((Boolean) -> Unit)? = null
) {
    val context = LocalContext.current
    val isInPip by PipController.rememberIsInPipMode()

    DisposableEffect(player, autoEnterPip) {
        val activity = context as? Activity
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (activity != null) {
                    val size = player?.videoSize
                    PipController.updateParams(
                        activity = activity,
                        width = size?.width ?: 16,
                        height = size?.height ?: 9,
                        playing = isPlaying,
                        autoEnter = autoEnterPip && isPlaying
                    )
                }
            }
        }
        player?.addListener(listener)
        onDispose {
            player?.removeListener(listener)
        }
    }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { ctx ->
            PlayerView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                useController = !isInPip
                setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                if (onFullscreenClick != null) {
                    setFullscreenButtonClickListener { isFullScreen ->
                        onFullscreenClick(isFullScreen)
                    }
                }
            }
        },
        update = { view ->
            if (view.player !== player) {
                view.player = player
            }
            view.resizeMode = resizeMode
            view.useController = !isInPip
        }
    )
}
