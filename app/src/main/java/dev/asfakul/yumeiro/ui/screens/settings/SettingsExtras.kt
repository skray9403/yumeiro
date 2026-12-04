/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 * Do not remove or alter this notice.
 */
package dev.asfakul.yumeiro.ui.screens.settings

import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import dev.asfakul.yumeiro.ui.theme.GlassFill
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.asfakul.yumeiro.BuildConfig
import dev.asfakul.yumeiro.R
import dev.asfakul.yumeiro.player.PlayerSettings
import dev.asfakul.yumeiro.ui.theme.BrandCyan
import dev.asfakul.yumeiro.ui.theme.BrandViolet
import dev.asfakul.yumeiro.ui.theme.DarkOutline
import dev.asfakul.yumeiro.ui.theme.DarkSurfaceContainerHigh
import dev.asfakul.yumeiro.ui.theme.OnAccent
import dev.asfakul.yumeiro.ui.theme.SpotifyGreen
import dev.asfakul.yumeiro.ui.theme.TextPrimary
import dev.asfakul.yumeiro.ui.theme.TextSecondary
import dev.asfakul.yumeiro.ui.theme.TextTertiary
import dev.asfakul.yumeiro.ui.theme.ThemeMode
import dev.asfakul.yumeiro.ui.theme.ThemeSettings

object DeveloperInfo {
    const val NAME = "Asfakul Siam"
    const val HANDLE = "siamform"
    const val WEBSITE = dev.asfakul.yumeiro.notify.Reminders.WEBSITE_URL
    const val GITHUB = "https://github.com/siamform"
    const val SOURCE = "https://github.com/siamform/yumeiro"
}

@Composable
internal fun SettingsCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            content()
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun AppearanceSettingsCard() {
    val context = LocalContext.current
    remember(context) { ThemeSettings.init(context); 0 }
    val mode by ThemeSettings.mode.collectAsState()
    val dynamicColor by ThemeSettings.dynamicColor.collectAsState()
    val modes = ThemeMode.entries

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GroupLabel("Theme")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            modes.forEachIndexed { index, m ->
                val selected = mode == m
                val shape = when (index) {
                    0 -> RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp, topEnd = 6.dp, bottomEnd = 6.dp)
                    modes.lastIndex -> RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 24.dp, bottomEnd = 24.dp)
                    else -> RoundedCornerShape(6.dp)
                }
                Surface(
                    shape = shape,
                    color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(shape)
                        .clickable { ThemeSettings.setMode(context, m) }
                        .testTag("theme_mode_${m.name.lowercase()}"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = m.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        SettingsCard {
            val supportsDynamic = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S
            SettingsToggleRow(
                title = "Material You",
                subtitle = if (supportsDynamic) "Match app colors to your device wallpaper" else "Requires Android 12 or newer",
                checked = dynamicColor && supportsDynamic,
                enabled = supportsDynamic,
                onCheckedChange = { ThemeSettings.setDynamicColor(context, it) },
                testTag = "theme_dynamic_color",
            )
        }
    }
}

@Composable
fun SubtitleDisplayCard() {
    val context = LocalContext.current
    remember(context) { PlayerSettings.init(context); PlayerSettings }
    val cc by PlayerSettings.captionsDefault.collectAsState()
    SettingsCard {
        SettingsToggleRow("Captions on by default", "Show embedded or loaded subtitles automatically (CC)", cc,
            { PlayerSettings.setCaptionsDefault(context, it) }, "toggle_cc_default")
        SettingsDivider()
        var subStyleOpen by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                .clickable { subStyleOpen = true }
                .padding(vertical = 8.dp)
                .testTag("settings_subtitle_style"),
        ) {
            Text("Subtitle style", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
            Text("Size, colour, outline or box, and height above the bottom. Also in the player's subtitle menu", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        }
        if (subStyleOpen) dev.asfakul.yumeiro.ui.screens.video.SubtitleStyleDialog(onDismiss = { subStyleOpen = false })
    }
}

@Composable
fun VideoPlayerSettingsCard() {
    val context = LocalContext.current
    remember(context) { PlayerSettings.init(context); PlayerSettings }
    val bg by PlayerSettings.backgroundPlay.collectAsState()
    val pip by PlayerSettings.autoPip.collectAsState()
    SettingsCard {
        SettingsToggleRow("Background play", "Keep videos playing with the screen off or in other apps, with controls in the notification. Off: the video pauses when you leave the app", bg,
            { PlayerSettings.setBackgroundPlay(context, it) }, "toggle_bg_play")
        SettingsDivider()
        SettingsToggleRow("Picture-in-picture", "Show the PiP button and shrink the video into a floating window when you leave the app. Off: PiP is disabled", pip,
            { PlayerSettings.setAutoPip(context, it) }, "toggle_auto_pip")
        SettingsDivider()
        if (!dev.asfakul.yumeiro.Edition.isTv) {
            val boostOn by PlayerSettings.volumeBoost.collectAsState()
            SettingsToggleRow("Volume boost up to 200 %", "Swipe up past full volume to make quiet videos louder. It resets for every video. Loud sound can damage your hearing and small speakers", boostOn,
                { PlayerSettings.setVolumeBoost(context, it) }, "toggle_volume_boost")
            SettingsDivider()
        }
        val back by PlayerSettings.backAction.collectAsState()
        Text("Back button while a video plays", color = TextPrimary, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp))
        Text("You can also swipe down on the video to shrink it", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        PlayerSettings.BackAction.entries.forEach { a ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                    .clickable { PlayerSettings.setBackAction(context, a) }
                    .padding(vertical = 2.dp)
                    .testTag("back_action_${a.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = back == a, onClick = { PlayerSettings.setBackAction(context, a) },
                    colors = RadioButtonDefaults.colors(selectedColor = SpotifyGreen))
                Column(Modifier.weight(1f)) {
                    Text(a.label, color = TextPrimary, style = MaterialTheme.typography.bodyLarge)
                    Text(a.detail, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun DeveloperCard() {
    val context = LocalContext.current
    fun open(url: String) = runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
    SettingsCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.ic_app_logo),
                contentDescription = null,
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Yumeiro", color = TextPrimary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text("Version ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                val integrity = remember { dev.asfakul.yumeiro.security.IntegrityGuard.status(context) }
                if (integrity == dev.asfakul.yumeiro.security.IntegrityGuard.Status.UNOFFICIAL) {
                    Text(
                        "Unofficial build — not signed by the Yumeiro developer. Download the real app from github.com/siamform/yumeiro",
                        color = dev.asfakul.yumeiro.ui.theme.DangerTone, style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.testTag("unofficial_build_notice"),
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(BrandViolet.copy(alpha = 0.16f), BrandCyan.copy(alpha = 0.06f))))
                .padding(12.dp),
        ) {
            Column {
                Text("Developer", color = TextTertiary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Text(DeveloperInfo.NAME, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text("Designer & full-stack developer", color = TextSecondary, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        // Developer links only. Support and the Telegram community each have one card below,
        // so nothing on the About page is shown twice.
        val more = remember(context) { dev.asfakul.yumeiro.FeatureFlags.on(context, dev.asfakul.yumeiro.FeatureFlags.Flag.SOCIAL_LINKS) }
        // Wraps on narrow phones (5 links with OL-13).
        androidx.compose.foundation.layout.FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DevLink(Icons.Default.Language, null, "Website", "dev_website") { open(DeveloperInfo.WEBSITE) }
            DevLink(null, R.drawable.ic_brand_github, "GitHub", "dev_github") { open(DeveloperInfo.GITHUB) }
            // OL-13: the developer's own Facebook, Instagram and Telegram.
            if (more) dev.asfakul.yumeiro.notify.SocialLinks.developer.forEach { l -> DevLink(null, l.icon, l.label + " " + l.handle, "dev_" + l.id) { open(l.url) } }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "Engine: AndroidX Media3 (ExoPlayer) · Jetpack Compose\nPrivacy: no ads, no tracking, no analytics",
            color = TextTertiary, fontSize = 11.sp, lineHeight = 16.sp,
        )
        Spacer(Modifier.height(10.dp))
        MadeInBangladesh()
    }
}


/** "Made with love in Bangladesh" tagline with a small drawn flag (green field, red disc). */
@Composable
fun MadeInBangladesh(modifier: Modifier = Modifier) {
    Row(modifier.testTag("made_in_bangladesh"), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(width = 20.dp, height = 12.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF006A4E)),
        ) {
            Box(
                Modifier.align(Alignment.CenterStart).padding(start = 5.dp).size(7.dp).clip(CircleShape).background(Color(0xFFF42A41)),
            )
        }
        Spacer(Modifier.width(8.dp))
        Text("Made with love in Bangladesh", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Round icon link in the developer card (portfolio, GitHub, social profiles). */
@Composable
private fun DevLink(vector: androidx.compose.ui.graphics.vector.ImageVector?, drawable: Int?, label: String, tag: String, onClick: () -> Unit) {
    Box(
        Modifier.minimumInteractiveComponentSize().size(44.dp).clip(androidx.compose.foundation.shape.CircleShape).background(GlassFill)
            .clickable(onClickLabel = label, onClick = onClick).testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        if (vector != null) Icon(vector, label, tint = TextPrimary, modifier = Modifier.size(20.dp))
        else if (drawable != null) Icon(painterResource(drawable), label, tint = TextPrimary, modifier = Modifier.size(20.dp))
    }
}
