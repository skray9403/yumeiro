/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 * Do not remove or alter this notice.
 */
package dev.asfakul.yumeiro

import androidx.compose.ui.graphics.toArgb
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.asfakul.yumeiro.player.PipController
import dev.asfakul.yumeiro.stream.IncomingMedia
import dev.asfakul.yumeiro.stream.StreamRepository
import dev.asfakul.yumeiro.ui.screens.MTPlayerApp
import dev.asfakul.yumeiro.ui.theme.MTPlayerTheme
import dev.asfakul.yumeiro.ui.theme.rememberMtPalette
import dev.asfakul.yumeiro.ui.viewmodel.MainViewModel

/**
 * Extends CloudStream's compatible MainActivity (an AppCompatActivity) so extensions can show their
 * own dialogs and settings screens from the current activity.
 */
class MainActivity : androidx.appcompat.app.AppCompatActivity() {
    /**
     * ADR-014: when extension code asks for the window manager (it is about to build a dialog or a
     * pop-up), the window it opens next is checked against the extension pop-up policy. The
     * manager itself is never wrapped (the framework casts it). The stack is only read while an
     * extension is loaded.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // F-07: one result launcher for hand-offs to VLC / MX / mpv / Just (watched position comes back here).
        dev.asfakul.yumeiro.player.ExternalPlayerHost.launcher = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) {
            dev.asfakul.yumeiro.player.ExternalPlayerHost.onResult(it.data)
        }
        enableEdgeToEdge()
        // SPLASH-2: the window is the saved theme's page colour from the first pixel (it was always black).
        dev.asfakul.yumeiro.ui.theme.LaunchLook.beforeFirstFrame(this)
        StreamRepository.init(this)

        // Background update check on app open (once per process; restores running downloads).
        // Re-signed / repackaged copies never auto-update (official APKs could not install over them).
        handleIntent(intent)

        // PR-1: decided before the first frame, so nothing of the app is drawn (or reachable with the
        // remote) behind "Who's watching?".
        dev.asfakul.yumeiro.ui.screens.profiles.ProfileSession.decide(this)
        setContent {
            val palette = rememberMtPalette()
            LaunchedEffect(palette.isDark, palette.background) {
                // SPLASH-2: a theme change also changes the window colour and the next cold start's splash.
                dev.asfakul.yumeiro.ui.theme.LaunchLook.apply(
                    this@MainActivity,
                    dev.asfakul.yumeiro.ui.theme.LaunchLook.lookFor(palette.isDark, palette.background == androidx.compose.ui.graphics.Color.Black),
                    palette.background.toArgb(),
                )
                val style = if (palette.isDark) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                }
            }
            MTPlayerTheme(palette = palette) {
                val viewModel: MainViewModel = viewModel()
                val profileChosen by dev.asfakul.yumeiro.ui.screens.profiles.ProfileSession.chosen.collectAsState()
                androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.fillMaxSize()) {
                    if (profileChosen) MTPlayerApp(viewModel = viewModel)
                    else dev.asfakul.yumeiro.ui.screens.profiles.ProfileGate(this@MainActivity) // PR-1
                    dev.asfakul.yumeiro.ui.screens.video.AotBackgroundProgressBanner(
                        modifier = androidx.compose.ui.Modifier
                            .align(androidx.compose.ui.Alignment.TopCenter)
                            .statusBarsPadding(),
                    )
                    dev.asfakul.yumeiro.ui.screens.extras.AppLockGate(this@MainActivity)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        dev.asfakul.yumeiro.security.Privacy.onStart(this)
    }

    override fun onStop() {
        super.onStop()
        dev.asfakul.yumeiro.security.Privacy.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    @Deprecated("Only for the Android 7–8 app-lock screen (no BiometricPrompt there).")
    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == dev.asfakul.yumeiro.security.Privacy.REQ_CONFIRM_CREDENTIAL) {
            dev.asfakul.yumeiro.security.Privacy.onCredentialResult(resultCode == RESULT_OK)
        }
    }

    /** Android 9–11: enter picture-in-picture when the user presses Home during video playback. */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        PipController.onUserLeaveHint?.invoke()
    }

    private fun handleIntent(intent: Intent?) {
        dev.asfakul.yumeiro.widget.ContinueWidget.itemFrom(intent)?.let { dev.asfakul.yumeiro.widget.TitleNav.open(it); return }
        IncomingMedia.handle(this, intent)
    }
}
