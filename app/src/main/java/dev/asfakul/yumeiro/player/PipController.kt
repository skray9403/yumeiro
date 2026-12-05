/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 * Do not remove or alter this notice.
 */
package dev.asfakul.yumeiro.player

import android.app.Activity
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Rect
import android.graphics.drawable.Icon
import android.os.Build
import android.util.Rational
import androidx.annotation.RequiresApi

/** Picture-in-picture helpers: aspect ratio, play/pause action and auto-enter on Home. */
object PipController {
    const val ACTION_PIP_CONTROL = "dev.asfakul.yumeiro.action.PIP_CONTROL"
    const val EXTRA_CONTROL = "control"
    const val CONTROL_PLAY_PAUSE = 1
    const val CONTROL_REWIND = 2
    const val CONTROL_FORWARD = 3
    const val CONTROL_NEXT = 4

    /**
     * True while the activity is in system picture-in-picture. The in-app floating player reads it
     * to fill the PiP window, and app overlays (messages, popups) hide themselves meanwhile.
     */
    val inPip = kotlinx.coroutines.flow.MutableStateFlow(false)

    /** Set by the video screen; MainActivity calls it from onUserLeaveHint (Android 9–11). */
    @Volatile var onUserLeaveHint: (() -> Unit)? = null

    /** PiP needs Android 8 (the params/actions API) and a device that offers it (many TVs don't). */
    fun isSupported(context: Context): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        runCatching { context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE) }.getOrDefault(false)

    @RequiresApi(Build.VERSION_CODES.O)
    fun params(context: Context, width: Int, height: Int, playing: Boolean, autoEnter: Boolean, sourceHint: Rect? = null, hasNext: Boolean = false): PictureInPictureParams {
        val b = PictureInPictureParams.Builder()
        if (width > 0 && height > 0) {
            // Android limits PiP to ratios between 1:2.39 and 2.39:1.
            val r = (width.toFloat() / height).coerceIn(0.42f, 2.38f)
            b.setAspectRatio(Rational((r * 1000).toInt(), 1000))
        } else b.setAspectRatio(Rational(16, 9))
        sourceHint?.let { b.setSourceRectHint(it) }
        b.setActions(actions(context, playing, hasNext))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            b.setAutoEnterEnabled(autoEnter)
            b.setSeamlessResizeEnabled(true)
        }
        return b.build()
    }

    fun enter(activity: Activity, width: Int, height: Int, playing: Boolean): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && runCatching {
        activity.enterPictureInPictureMode(params(activity, width, height, playing, autoEnter = false))
    }.getOrDefault(false)

    /**
     * Updates active PiP parameters (aspect ratio, play/pause actions, and Android 12+ auto-enter)
     * without forcing an immediate transition into PiP.
     */
    fun updateParams(
        activity: Activity,
        width: Int,
        height: Int,
        playing: Boolean,
        autoEnter: Boolean,
        sourceHint: Rect? = null
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                activity.setPictureInPictureParams(
                    params(activity, width, height, playing, autoEnter, sourceHint)
                )
            }
        }
    }

    /**
     * Compose state helper observing whether the host activity is currently in Picture-in-Picture
     * mode, aligned with AndroidX PiP lifecycle callbacks.
     */
    @androidx.compose.runtime.Composable
    fun rememberIsInPipMode(): androidx.compose.runtime.State<Boolean> {
        val context = androidx.compose.ui.platform.LocalContext.current
        val pipState = androidx.compose.runtime.remember {
            androidx.compose.runtime.mutableStateOf(inPip.value)
        }
        androidx.compose.runtime.DisposableEffect(context) {
            val activity = context as? androidx.activity.ComponentActivity
            if (activity != null) {
                pipState.value = activity.isInPictureInPictureMode
                val listener = androidx.core.util.Consumer<androidx.core.app.PictureInPictureModeChangedInfo> { info ->
                    inPip.value = info.isInPictureInPictureMode
                    pipState.value = info.isInPictureInPictureMode
                }
                activity.addOnPictureInPictureModeChangedListener(listener)
                onDispose {
                    activity.removeOnPictureInPictureModeChangedListener(listener)
                }
            } else {
                onDispose {}
            }
        }
        return pipState
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun actions(context: Context, playing: Boolean, hasNext: Boolean = false): List<RemoteAction> = listOf(
        action(context, CONTROL_REWIND, android.R.drawable.ic_media_rew, "Rewind 10s"),
        if (playing) action(context, CONTROL_PLAY_PAUSE, android.R.drawable.ic_media_pause, "Pause")
        else action(context, CONTROL_PLAY_PAUSE, android.R.drawable.ic_media_play, "Play"),
        if (hasNext) action(context, CONTROL_NEXT, android.R.drawable.ic_media_next, "Next")
        else action(context, CONTROL_FORWARD, android.R.drawable.ic_media_ff, "Forward 10s"),
    )

    @RequiresApi(Build.VERSION_CODES.O)
    private fun action(context: Context, control: Int, icon: Int, title: String): RemoteAction {
        val intent = Intent(ACTION_PIP_CONTROL).setPackage(context.packageName).putExtra(EXTRA_CONTROL, control)
        val pi = PendingIntent.getBroadcast(context, control, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        return RemoteAction(Icon.createWithResource(context, icon), title, title, pi)
    }
}
