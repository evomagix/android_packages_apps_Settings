/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.custom

import android.animation.ValueAnimator
import android.app.settings.SettingsEnums
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.om.IOverlayManager
import android.content.om.OverlayInfo
import android.hardware.SensorPrivacyManager
import android.hardware.display.ColorDisplayManager
import android.os.BatteryManager
import android.os.Bundle
import java.io.File
import android.os.ServiceManager
import android.os.UserHandle
import android.provider.Settings
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets
import lineageos.providers.LineageSettings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.settings.R
import com.android.settings.gestures.quicklaunch.QuickLaunchHelper
import com.android.settings.SettingsPreferenceFragment
import com.android.settings.core.SubSettingLauncher
import com.android.settingslib.spa.framework.theme.SettingsTheme
import com.mist.freeflow.ElixirPastelPalette
import com.mist.freeflow.FreeFlowStyle
import com.mist.freeflow.VividSettingsIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class CustomEnhancements : SettingsPreferenceFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SettingsTheme {
                    CustomEnhancementsScreen(
                        onLaunchSubSetting = { dest, titleRes ->
                            SubSettingLauncher(requireContext())
                                .setDestination(dest)
                                .setTitleRes(titleRes)
                                .setSourceMetricsCategory(metricsCategory)
                                .launch()
                        },
                        onLaunchLineagePart = { partKey ->
                            launchLineagePart(requireContext(), partKey)
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        requireActivity().setTitle(R.string.custom_enhancements_title)
    }

    override fun getMetricsCategory(): Int = SettingsEnums.PAGE_UNKNOWN

    private fun launchLineagePart(context: Context, key: String) {
        val intent = Intent("org.lineageos.lineageparts.parts.$key").apply {
            component = ComponentName(
                "org.lineageos.lineageparts",
                "org.lineageos.lineageparts.PartsActivity"
            )
            putExtra(":settings:fragment_args_key", key)
        }
        runCatching { context.startActivity(intent) }
    }
}

private enum class SectionTone {
    PRIMARY,
    SECONDARY,
    TERTIARY
}

private val LocalSectionTone = compositionLocalOf { SectionTone.SECONDARY }

private enum class EnhancementCategory(
    val labelEn: String,
    val labelEs: String,
    val descEn: String,
    val descEs: String,
    val icon: ImageVector,
    val tone: SectionTone
) {
    QS(
        "Quick Settings", "Panel Rápido",
        "Style, blur, tiles & Dynamic Bar", "Clásico, blur, tiles y Barra Dinámica",
        Icons.Rounded.DashboardCustomize, SectionTone.PRIMARY
    ),
    STATUS_BAR(
        "Status Bar", "Barra de Estado",
        "Clock chip, logo, icons & Wi-Fi", "Reloj, chip, emblema, batería y Wi-Fi",
        Icons.Rounded.SignalCellularAlt, SectionTone.SECONDARY
    ),
    LOCK(
        "Lockscreen", "Bloqueo",
        "Edge Light, Pulse FFT, UDFPS & PIN", "Edge, Pulse FFT, arte, huella y PIN",
        Icons.Rounded.PhoneAndroid, SectionTone.TERTIARY
    ),
    LOOK(
        "Theme & Audio", "Tema y Volumen",
        "Axion volume, adaptive, Monet & fonts", "Panel volumen, adaptativa, Monet y fuentes",
        Icons.Rounded.Palette, SectionTone.PRIMARY
    ),
    NOTIFICATIONS(
        "Notifications", "Notificaciones",
        "Smart heads-up, glass alpha & anti-spam", "Heads-Up, opacidad glass y anti-spam",
        Icons.Rounded.Notifications, SectionTone.SECONDARY
    ),
    GESTURES(
        "Gestures & Keys", "Gestos y Botones",
        "3-finger, torch, pill & rotation", "3 dedos, linterna, píldora y botones",
        Icons.Rounded.Gesture, SectionTone.TERTIARY
    ),
    PRIVACY(
        "Privacy", "Privacidad",
        "App Lock, USB guard, sensors & clip", "App Lock, firewall, USB y portapapeles",
        Icons.Rounded.Shield, SectionTone.PRIMARY
    ),
    SYSTEM(
        "System & Power", "Sistema y Batería",
        "Game Mode, thermal, 60Hz, Doze & calls", "Juegos, térmicos, 60 Hz, Doze y flash",
        Icons.Rounded.Speed, SectionTone.SECONDARY
    )
}

private enum class ActiveDialog {
    NONE,
    SIGNAL_ICON,
    WIFI_ICON,
    BATTERY_STYLE,
    BATTERY_PERCENT,
    VOLUME_STYLE,
    FP_ICON,
    DYNAMIC_BAR_EVENTS,
    QS_TILE_ANIM,
    QS_BRIGHTNESS_SHOW,
    QS_BRIGHTNESS_POS,
    QS_COLUMNS,
    QS_TILE_SHAPE,
    QS_HEADER_PACK,
    SCREEN_OFF_ANIM,
    STATUS_BAR_ICONS
}

@Composable
private fun CustomEnhancementsScreen(
    onLaunchSubSetting: (String, Int) -> Unit,
    onLaunchLineagePart: (String) -> Unit
) {
    val context = LocalContext.current
    val isEs = remember { Locale.getDefault().language.equals("es", ignoreCase = true) }

    var activeDialog by remember { mutableStateOf(ActiveDialog.NONE) }
    var overlayRefreshTick by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf<EnhancementCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var freeFlowSearchExpanded by remember { mutableStateOf(false) }
    var settingsHomeStyle by remember {
        mutableIntStateOf(
            getSystemInt(context, FreeFlowStyle.SETTING_KEY, FreeFlowStyle.STYLE_FREEFLOW).coerceIn(0, 3)
        )
    }
    var elixirPastelWarm by remember {
        mutableStateOf(getSystemBool(context, ElixirPastelPalette.SETTING_PASTEL_WARM, true))
    }
    var settingsIconStyle by remember {
        mutableIntStateOf(
            getSystemInt(context, VividSettingsIcons.SETTING_KEY, VividSettingsIcons.STYLE_STOCK).coerceIn(0, 3)
        )
    }
    var customEnhancementsStyle by remember {
        mutableIntStateOf(
            getSystemInt(context, "custom_enhancements_style", 1).coerceIn(0, 1)
        )
    }
    var aboutPhoneStyle by remember {
        mutableIntStateOf(
            getSystemInt(context, "custom_about_phone_style", 1).coerceIn(0, 1)
        )
    }
    var switchThumbIconEnabled by remember {
        mutableStateOf(getSecureBool(context, "mist_switch_thumb_icon_enabled", false))
    }
    var switchThumbIconPath by remember {
        mutableStateOf(
            Settings.Secure.getStringForUser(
                context.contentResolver, "mist_switch_thumb_icon_path", UserHandle.USER_CURRENT
            ) ?: ""
        )
    }
    val switchThumbPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val savedPath = saveCustomSwitchThumbUri(context, uri)
            if (savedPath != null) {
                switchThumbIconPath = savedPath
                switchThumbIconEnabled = true
                Settings.Secure.putStringForUser(
                    context.contentResolver, "mist_switch_thumb_icon_path", savedPath, UserHandle.USER_CURRENT
                )
                putSecureBool(context, "mist_switch_thumb_icon_enabled", true)
                Toast.makeText(
                    context,
                    if (isEs) "Icono de interruptor aplicado" else "Switch thumb icon applied",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
    val normalizedQuery = searchQuery.trim().lowercase(Locale.getDefault())
    val isDashboardHome = selectedCategory == null && normalizedQuery.isEmpty()
    val isFreeFlowHub = customEnhancementsStyle == 1

    BackHandler(enabled = selectedCategory != null || searchQuery.isNotEmpty() || freeFlowSearchExpanded) {
        if (searchQuery.isNotEmpty()) {
            searchQuery = ""
        } else if (freeFlowSearchExpanded) {
            freeFlowSearchExpanded = false
        } else {
            selectedCategory = null
        }
    }

    fun shouldShowSection(cat: EnhancementCategory, vararg keywords: String): Boolean {
        if (normalizedQuery.isNotEmpty()) {
            return keywords.any { it.lowercase(Locale.getDefault()).contains(normalizedQuery) } ||
                cat.labelEn.lowercase(Locale.getDefault()).contains(normalizedQuery) ||
                cat.labelEs.lowercase(Locale.getDefault()).contains(normalizedQuery)
        }
        return selectedCategory == cat
    }

    var qsClassic by remember { mutableStateOf(getSecureBool(context, "custom_qs_classic", true)) }
    var qsPanelStyle by remember { mutableIntStateOf(getSecureInt(context, "custom_qs_panel_style", 0).coerceIn(0, 3)) }
    var qsShowBlurSlider by remember { mutableStateOf(getSystemBool(context, "custom_qs_show_blur_slider", true)) }
    var qsBlurIntensity by remember { mutableIntStateOf(getSystemInt(context, "custom_qs_blur_intensity", 100).coerceIn(0, 200)) }
    var clockAutoHide by remember { mutableStateOf(getLineageSystemBool(context, LineageSettings.System.STATUS_BAR_CLOCK_AUTO_HIDE, false)) }
    var clockAmPm by remember { mutableIntStateOf(getLineageSystemInt(context, LineageSettings.System.STATUS_BAR_AM_PM, 2).coerceIn(0, 2)) }
    var volumePanelLeft by remember { mutableStateOf(getLineageSecureBool(context, LineageSettings.Secure.VOLUME_PANEL_ON_LEFT, false)) }
    var swapVolumeRotation by remember { mutableStateOf(getLineageSystemBool(context, LineageSettings.System.SWAP_VOLUME_KEYS_ON_ROTATION, false)) }
    var volumeWakeScreen by remember { mutableStateOf(getLineageSystemBool(context, LineageSettings.System.VOLUME_WAKE_SCREEN, false)) }
    var volumeAnswerCall by remember { mutableStateOf(getLineageSystemBool(context, LineageSettings.System.VOLUME_ANSWER_CALL, false)) }
    var volumeCursorControl by remember { mutableIntStateOf(getSystemInt(context, Settings.System.VOLUME_KEY_CURSOR_CONTROL, 0).coerceIn(0, 2)) }
    var hideGesturePill by remember { mutableStateOf(!getLineageSystemBool(context, LineageSettings.System.NAVIGATION_BAR_HINT, true)) }
    var powerTorchTimeout by remember { mutableIntStateOf(getLineageSystemInt(context, LineageSettings.System.TORCH_LONG_PRESS_POWER_TIMEOUT, 0)) }
    var powerEndCall by remember {
        mutableStateOf(
            getSecureInt(context, Settings.Secure.INCALL_POWER_BUTTON_BEHAVIOR, Settings.Secure.INCALL_POWER_BUTTON_BEHAVIOR_DEFAULT) ==
                Settings.Secure.INCALL_POWER_BUTTON_BEHAVIOR_HANGUP
        )
    }
    var proximityOnWake by remember { mutableStateOf(getLineageSystemBool(context, LineageSettings.System.PROXIMITY_ON_WAKE, false)) }
    var sbClockChip by remember { mutableIntStateOf(getSecureInt(context, "custom_sb_clock_chip", 0).coerceIn(0, 3)) }
    var sbColoredIcons by remember { mutableStateOf(getSecureBool(context, "custom_sb_colored_icons", false)) }
    var wifiStandardIcon by remember { mutableStateOf(getSecureBool(context, "custom_wifi_standard_icon", false)) }
    var privacyCam by remember { mutableStateOf(getSecureBool(context, "enable_camera_privacy_indicator", true)) }
    var privacyLoc by remember { mutableStateOf(getSecureBool(context, "enable_location_privacy_indicator", true)) }
    var privacyProj by remember { mutableStateOf(getSecureBool(context, "enable_projection_privacy_indicator", true)) }
    var mediaTurbulence by remember { mutableStateOf(getSecureBool(context, "custom_media_turbulence", true)) }
    var mediaFrostedGlass by remember { mutableStateOf(getSystemBool(context, "custom_media_frosted_glass", true)) }
    var volumeTimeoutMs by remember { mutableIntStateOf(getSecureInt(context, Settings.Secure.VOLUME_DIALOG_DISMISS_TIMEOUT, 3000)) }
    var adaptivePlayback by remember { mutableStateOf(getSecureBool(context, "custom_adaptive_playback_enabled", false)) }
    var adaptivePlaybackTimeout by remember { mutableIntStateOf(getSecureInt(context, "custom_adaptive_playback_timeout_sec", 30)) }
    var dt2sLockscreen by remember { mutableStateOf(getSecureBool(context, "custom_dt2s_lockscreen", false)) }
    var unlockRipple by remember { mutableStateOf(getSecureBool(context, "custom_unlock_ripple_effect", true)) }
    var unlockAnimStyle by remember { mutableIntStateOf(getSystemInt(context, "lockscreen_unlock_animation", 0).coerceIn(0, 4)) }
    var unlockWaterFullscreen by remember { mutableStateOf(getSystemBool(context, "lockscreen_water_ripple_fullscreen", false)) }
    var unlockEffectHfr by remember { mutableStateOf(getSystemBool(context, "lockscreen_unlock_effect_hfr", false)) }
    var lsClockStyle by remember { mutableIntStateOf(getSystemInt(context, "custom_ls_clock_style", 0).coerceIn(0, 2)) }
    var lsClockGlass by remember { mutableStateOf(getSystemBool(context, "custom_ls_clock_glass", false)) }
    var lsClockShadow by remember { mutableStateOf(getSystemBool(context, "custom_ls_clock_shadow", false)) }
    var lsClockTilt by remember { mutableIntStateOf(getSystemInt(context, "custom_ls_clock_tilt", 0).coerceIn(-12, 12)) }
    val lockPatternUtils = remember { com.android.internal.widget.LockPatternUtils(context) }
    val canAutoPinConfirm = remember { runCatching { lockPatternUtils.getPinLength(UserHandle.myUserId()) >= 4 }.getOrDefault(false) }
    var autoPinConfirm by remember { mutableStateOf(runCatching { lockPatternUtils.isAutoPinConfirmEnabled(UserHandle.myUserId()) }.getOrDefault(false)) }
    var pulseEnabled by remember { mutableStateOf(getSecureBool(context, "custom_pulse_enabled", false)) }
    var pulseColorMode by remember { mutableIntStateOf(getSecureInt(context, "custom_pulse_color_mode", 0).coerceIn(0, 3)) }
    var pulseBars by remember { mutableIntStateOf(getSecureInt(context, "custom_pulse_bars", 28).coerceIn(16, 48)) }
    var pulseRounded by remember { mutableStateOf(getSecureBool(context, "custom_pulse_rounded", true)) }
    var notifAlphaShade by remember { mutableIntStateOf(getSecureInt(context, "custom_notif_row_alpha", 100).coerceIn(30, 100)) }
    var notifAlphaLock by remember { mutableIntStateOf(getSecureInt(context, "custom_notif_row_alpha_lockscreen", 100).coerceIn(30, 100)) }
    var notifKillApp by remember { mutableStateOf(getSecureBool(context, "custom_notif_guts_kill_app", false)) }
    var compactHeadsUp by remember { mutableStateOf(getSecureBool(context, "custom_compact_heads_up", false)) }
    var liquidDropHun by remember { mutableStateOf(getSecureBool(context, "mist_heads_up_drop_enabled", false)) }
    var liquidDropStyle by remember { mutableIntStateOf(getSecureInt(context, "mist_heads_up_drop_style", 0).coerceIn(0, 2)) }
    var liquidDropOrigin by remember { mutableIntStateOf(getSecureInt(context, "mist_heads_up_drop_origin", 0).coerceIn(0, 5)) }
    var liquidDropSpeed by remember { mutableIntStateOf(getSecureInt(context, "mist_heads_up_drop_speed", 75).coerceIn(25, 200)) }
    var liquidDropExit by remember { mutableStateOf(getSecureBool(context, "mist_heads_up_drop_exit", true)) }
    var lessBoringHeadsUp by remember { mutableStateOf(getSecureBool(context, "custom_less_boring_heads_up", false)) }
    var notifSoundVibScreenOn by remember { mutableStateOf(getSecureBool(context, "custom_notif_sound_vib_screen_on", true)) }
    var showClipboardOverlay by remember { mutableStateOf(getSecureBool(context, "custom_show_clipboard_overlay", true)) }
    var rotationButton by remember { mutableStateOf(getSecureBool(context, "custom_rotation_button", true)) }
    var flashCallMode by remember { mutableIntStateOf(getSecureInt(context, "custom_flash_on_call_mode", 0).coerceIn(0, 3)) }
    var flashCallIgnoreDnd by remember { mutableStateOf(getSecureBool(context, "custom_flash_on_call_ignore_dnd", false)) }
    var flashCallRate by remember { mutableIntStateOf(getSecureInt(context, "custom_flash_on_call_rate", 2).coerceIn(1, 5)) }
    var qsBrightnessPill by remember { mutableStateOf(getSystemBool(context, "qs_brightness_pill", true)) }
    var qsExtendedBrightness by remember { mutableStateOf(getSecureBool(context, "custom_qs_extended_brightness", true)) }
    var edgeLighting by remember { mutableStateOf(getSecureBool(context, "custom_edge_lighting", true)) }
    var edgeStyle by remember { mutableIntStateOf(getSecureInt(context, "custom_edge_lighting_style", 0).coerceIn(0, 3)) }
    var edgeWidth by remember { mutableIntStateOf(getSecureInt(context, "custom_edge_lighting_width", 6).coerceIn(3, 10)) }
    var sbLogo by remember { mutableIntStateOf(getSecureInt(context, "custom_sb_logo", 0).coerceIn(0, 3)) }
    var sbLogoAccent by remember { mutableStateOf(getSecureBool(context, "custom_sb_logo_accent", false)) }
    var screenOffUdfps by remember { mutableStateOf(getSecureBool(context, Settings.Secure.SCREEN_OFF_UNLOCK_UDFPS_ENABLED, false)) }
    var wakeOnPlug by remember {
        mutableStateOf(
            LineageSettings.Global.getInt(context.contentResolver, LineageSettings.Global.WAKE_WHEN_PLUGGED_OR_UNPLUGGED, 1) == 1
        )
    }
    var batterySaver60Hz by remember { mutableStateOf(getSystemBool(context, "low_power_refresh_rate", true)) }
    var advancedReboot by remember { mutableStateOf(getLineageSecureBool(context, LineageSettings.Secure.ADVANCED_REBOOT, false)) }
    var flipToDnd by remember { mutableStateOf(getSecureBool(context, "custom_flip_to_dnd", false)) }
    var notifCooldownSec by remember { mutableIntStateOf(getSecureInt(context, "custom_notif_sound_cooldown_sec", 0)) }
    var noMediaDucking by remember {
        mutableStateOf(
            LineageSettings.Global.getInt(context.contentResolver, LineageSettings.Global.ZEN_DISABLE_DUCKING_DURING_MEDIA_PLAYBACK, 0) == 1
        )
    }
    var screenOffAnim by remember { mutableIntStateOf(getSystemInt(context, "screen_off_animation", 0).coerceIn(0, 16)) }
    var volumePanelVPos by remember { mutableIntStateOf(getSecureInt(context, Settings.Secure.VOLUME_PANEL_VERTICAL_POSITION, 50).coerceIn(0, 100)) }
    var volStepsMusic by remember { mutableIntStateOf(getSystemInt(context, Settings.System.MAX_MUSIC_VOLUME, getSystemInt(context, Settings.System.DEFAULT_MAX_MUSIC_VOLUME, 25)).coerceIn(5, 60)) }
    var volStepsRing by remember { mutableIntStateOf(getSystemInt(context, Settings.System.MAX_RING_VOLUME, getSystemInt(context, Settings.System.DEFAULT_MAX_RING_VOLUME, 7)).coerceIn(5, 30)) }
    var volStepsNotif by remember { mutableIntStateOf(getSystemInt(context, Settings.System.MAX_NOTIFICATION_VOLUME, getSystemInt(context, Settings.System.DEFAULT_MAX_NOTIFICATION_VOLUME, 7)).coerceIn(5, 30)) }
    var volStepsCall by remember { mutableIntStateOf(getSystemInt(context, Settings.System.MAX_CALL_VOLUME, getSystemInt(context, Settings.System.DEFAULT_MAX_CALL_VOLUME, 7)).coerceIn(5, 30)) }
    var volStepsAlarm by remember { mutableIntStateOf(getSystemInt(context, Settings.System.MAX_ALARM_VOLUME, getSystemInt(context, Settings.System.DEFAULT_MAX_ALARM_VOLUME, 7)).coerceIn(5, 30)) }
    var showVolSteps by remember { mutableStateOf(false) }
    var lockscreenTimeoutMs by remember { mutableIntStateOf(getSystemInt(context, Settings.System.LOCKSCREEN_DISPLAY_TIMEOUT, -1)) }
    var aodFpOnly by remember { mutableStateOf(getSecureBool(context, Settings.Secure.DOZE_FP_ONLY, false)) }
    var dozeOnCharge by remember { mutableStateOf(getSecureBool(context, "doze_on_charge", false)) }
    var pickupFpOnly by remember { mutableStateOf(getSecureBool(context, Settings.Secure.DOZE_PICK_UP_GESTURE_AMBIENT_FP_ONLY, false)) }
    var qsTileHaptic by remember { mutableStateOf(getSecureBool(context, "custom_qs_tile_haptic", true)) }
    var qsTileAnimStyle by remember { mutableStateOf(getSecureInt(context, "custom_qs_tile_anim_style", 0).toString()) }
    var qsMediaSquiggly by remember { mutableStateOf(getSecureBool(context, "custom_qs_media_squiggly", true)) }
    var qsShowBrightness by remember { mutableStateOf(getLineageSecureInt(context, LineageSettings.Secure.QS_SHOW_BRIGHTNESS_SLIDER, 1).toString()) }
    var qsBrightnessPos by remember { mutableStateOf(getLineageSecureInt(context, LineageSettings.Secure.QS_BRIGHTNESS_SLIDER_POSITION, 0).toString()) }
    var qsAutoBrightness by remember { mutableStateOf(getLineageSecureBool(context, LineageSettings.Secure.QS_SHOW_AUTO_BRIGHTNESS, true)) }
    var qsColumns by remember { mutableStateOf(getSecureInt(context, "custom_qs_columns", 0).toString()) }
    var qsTileShape by remember { mutableStateOf(getSecureInt(context, "custom_qs_tile_shape", 0).toString()) }
    var qsPanelOpacity by remember { mutableIntStateOf(getSecureInt(context, "custom_qs_panel_opacity", 100).coerceIn(0, 100)) }
    var qsHeaderCarrier by remember { mutableStateOf(getSecureBool(context, "custom_qs_header_carrier", true)) }
    var qsHeaderBattery by remember { mutableStateOf(getSecureBool(context, "custom_qs_header_battery", true)) }
    var qsHeaderDate by remember { mutableStateOf(getSecureBool(context, "custom_qs_header_date", true)) }
    var qsDataUsage by remember { mutableStateOf(getSecureBool(context, "custom_qs_data_usage", true)) }
    var qsDualShade by remember { mutableStateOf(getSystemBool(context, "qs_dual_shade", false)) }
    var qsDualShadeArea by remember { mutableIntStateOf(getSystemInt(context, "qs_dual_shade_swipe_area", 25).coerceIn(10, 50)) }
    var qsVolumeSliderMode by remember { mutableIntStateOf(getSystemInt(context, "qs_show_volume_slider", 0).coerceIn(0, 3)) }
    var qsShowRingerMode by remember { mutableStateOf(getSystemBool(context, "qs_show_ringer_mode", false)) }
    var faceUnlockRequireSwipe by remember { mutableStateOf(getSecureBool(context, "face_unlock_always_require_swipe", false)) }
    var notifRowTranslucency by remember { mutableStateOf(getSecureBool(context, "notification_row_transparency", true)) }
    var backGestureArrow by remember { mutableStateOf(getSecureBool(context, "back_gesture_arrow", true)) }
    var qsCustomHeader by remember { mutableStateOf(getSystemBool(context, "status_bar_custom_header", false)) }
    var qsCustomHeaderProvider by remember {
        mutableStateOf(
            getSystemString(context, "status_bar_custom_header_provider", "static")
                .takeIf { it == "static" || it == "daylight" || it == "file" } ?: "static"
        )
    }
    var qsCustomHeaderImage by remember {
        mutableStateOf(getSystemString(context, "status_bar_custom_header_image", ""))
    }
    var qsDaylightHeaderPack by remember {
        mutableStateOf(getSystemString(context, "status_bar_daylight_header_pack", ""))
    }
    var qsFileHeaderImage by remember {
        mutableStateOf(getSystemString(context, "status_bar_file_header_image", ""))
    }
    var qsCustomHeaderHeight by remember {
        mutableIntStateOf(getSystemInt(context, "status_bar_custom_header_height", 142).coerceIn(100, 240))
    }
    var qsCustomHeaderShadow by remember {
        mutableIntStateOf(getSystemInt(context, "status_bar_custom_header_shadow", 0).coerceIn(0, 255))
    }
    val qsHeaderPacks = remember { queryOmniStyleHeaderPacks(context) }
    val omniStyleBrowseLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        qsCustomHeaderImage = getSystemString(context, "status_bar_custom_header_image", "")
        val latestProvider = getSystemString(context, "status_bar_custom_header_provider", qsCustomHeaderProvider)
        if (latestProvider == "static" || latestProvider == "daylight" || latestProvider == "file") {
            qsCustomHeaderProvider = latestProvider
        }
    }
    val qsHeaderGalleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val outUri = copyHeaderImageToMediaStore(context, uri) ?: uri
            runCatching {
                context.grantUriPermission(
                    "com.android.systemui",
                    outUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val uriStr = outUri.toString()
            qsFileHeaderImage = uriStr
            qsCustomHeaderProvider = "file"
            putSystemString(context, "status_bar_custom_header_provider", "file")
            putSystemString(context, "status_bar_file_header_image", uriStr)
            Toast.makeText(
                context,
                context.getString(R.string.custom_qs_header_file_selected),
                Toast.LENGTH_SHORT
            ).show()
        }
    }
    var quickPulldown by remember { mutableIntStateOf(getLineageSystemInt(context, LineageSettings.System.STATUS_BAR_QUICK_QS_PULLDOWN, 0).coerceIn(0, 2)) }
    var axionVolume by remember { mutableStateOf(getSecureBool(context, "custom_axion_volume", true)) }
    var volumeTop by remember { mutableStateOf(getSystemBool(context, "custom_volume_panel_top", false)) }
    var volumeStyle by remember { mutableStateOf(getSystemString(context, "custom_volume_styles", "5")) }

    var dynamicBarEnabled by remember { mutableStateOf(getSecureBool(context, "ax_dynamic_bar_enabled", true)) }
    var dynamicBarKeyguard by remember { mutableStateOf(getSecureBool(context, "ax_dynamic_bar_keyguard_enabled", false)) }
    var dynamicBarHaptics by remember { mutableStateOf(getSecureBool(context, "ax_dynamic_bar_haptics", true)) }
    var dynamicBarMorph by remember { mutableStateOf(getSecureBool(context, "ax_dynamic_bar_chip_morph", true)) }

    var batteryPercent by remember { mutableStateOf(getSystemInt(context, "status_bar_show_battery_percent", 0).toString()) }
    var fpIcon by remember { mutableStateOf(getSystemString(context, "custom_fp_icon", "0")) }

    var lockGlance by remember { mutableStateOf(getSecureBool(context, "custom_lockscreen_glance", true)) }
    var depthWallpaperEnabled by remember { mutableStateOf(getSystemBool(context, "depth_wallpaper_enabled", false)) }
    var depthAutoSubject by remember { mutableStateOf(getSystemBool(context, "depth_wallpaper_auto_subject", false)) }
    var depthSpatialEffect by remember { mutableStateOf(getSystemBool(context, "depth_wallpaper_spatial_effect", false)) }
    var depthSpatialSensitivity by remember { mutableIntStateOf(getSystemInt(context, "depth_wallpaper_spatial_sensitivity", 100).coerceIn(0, 100)) }
    var depthOpacity by remember { mutableIntStateOf(getSystemInt(context, "depth_wallpaper_opacity", 100).coerceIn(1, 100)) }
    var depthBottomFade by remember { mutableIntStateOf(getSystemInt(context, "depth_wallpaper_bottom_fade", 100).coerceIn(0, 600)) }
    var depthFadeCurve by remember { mutableIntStateOf(getSystemInt(context, "depth_wallpaper_fade_curve", 50).coerceIn(0, 100)) }
    var depthBottomInset by remember { mutableIntStateOf(getSystemInt(context, "depth_wallpaper_bottom_inset", 180).coerceIn(0, 400)) }
    val depthSubjectPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val savedPath = saveDepthSubjectUri(context, uri)
            if (savedPath != null) {
                putSystemString(context, "depth_wallpaper_subject_image_uri", savedPath)
                Toast.makeText(
                    context,
                    if (isEs) "Sujeto de profundidad aplicado" else "Depth subject image applied",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
    var iosCapsules by remember { mutableStateOf(getSecureBool(context, "ios_keyguard_capsules_enabled", false)) }
    var lockStackedNotifs by remember { mutableStateOf(getSecureBool(context, "lock_screen_stacked_notifications", false)) }
    var lockNotifsBottom by remember { mutableStateOf(getSecureBool(context, "lock_screen_notifications_bottom_anchored", false)) }
    var lockMotoCompact by remember { mutableStateOf(getSecureBool(context, "lock_screen_moto_compact_notifications", false)) }
    var lockIconsCentered by remember { mutableStateOf(getSystemBool(context, "notification_icons_center_aligned", false)) }
    var lockBlockQs by remember { mutableStateOf(getSecureBool(context, "custom_lockscreen_block_qs", false)) }
    var lockChargingInfo by remember { mutableStateOf(getSecureBool(context, "custom_lockscreen_charging_info", true)) }
    var lockMediaArt by remember { mutableStateOf(getSecureBool(context, "custom_lockscreen_media_art", true)) }
    var lockMediaArtBlur by remember { mutableIntStateOf(getSecureInt(context, "custom_lockscreen_media_art_blur", 1).coerceIn(0, 2)) }
    var chargingPulse by remember { mutableStateOf(getSecureBool(context, "custom_charging_pulse", true)) }
    var chargingPlugAnim by remember { mutableIntStateOf(getSystemInt(context, "charging_plug_animation", 0).coerceIn(0, 4)) }
    var glassDockEnabled by remember { mutableStateOf(getSystemBool(context, "launcher_glass_dock_enabled", true)) }
    var scramblePin by remember { mutableStateOf(getSecureBool(context, "lockscreen_scramble_pin_layout", false)) }
    var fpSuccessVib by remember { mutableStateOf(getSecureBool(context, "custom_fp_success_vib", true)) }
    var fpErrorVib by remember { mutableStateOf(getSecureBool(context, "custom_fp_error_vib", true)) }
    var toastAppIcon by remember { mutableStateOf(getSecureBool(context, "custom_toast_app_icon", true)) }
    var incallVibConnect by remember { mutableStateOf(getSecureBool(context, "custom_incall_vibrate_connect", true)) }
    var incallVibDisconnect by remember { mutableStateOf(getSecureBool(context, "custom_incall_vibrate_disconnect", true)) }
    var pocketMode by remember { mutableStateOf(getSecureBool(context, "custom_pocket_mode", false)) }
    var threeFingerScreenshot by remember { mutableStateOf(getSystemBool(context, Settings.System.THREE_FINGER_GESTURE, false)) }
    var doubleTapSleep by remember { mutableStateOf(getLineageSystemBool(context, LineageSettings.System.DOUBLE_TAP_SLEEP_GESTURE, false)) }
    var powerTorch by remember { mutableStateOf(getLineageSystemBool(context, LineageSettings.System.TORCH_LONG_PRESS_POWER_GESTURE, false)) }
    var screenshotSound by remember { mutableStateOf(getSecureBool(context, "custom_screenshot_sound", true)) }
    var clipboardAutoClearSec by remember { mutableIntStateOf(getSecureInt(context, "custom_clipboard_auto_clear_sec", 0)) }
    var headsUpCooldownSec by remember { mutableIntStateOf(getSecureInt(context, "custom_headsup_cooldown_sec", 0)) }
    var headsUpBlockLandscape by remember { mutableStateOf(getSecureBool(context, "custom_headsup_block_landscape", false)) }
    var lockSmartspace by remember { mutableStateOf(getSecureBool(context, "lockscreen_smartspace_enabled", true)) }
    var lockWeather by remember { mutableStateOf(getSystemBool(context, "lockscreen_weather_enabled", false)) }
    var lockWeatherLoc by remember { mutableStateOf(getSystemBool(context, "lockscreen_weather_location", false)) }
    var lockWeatherText by remember { mutableStateOf(getSystemBool(context, "lockscreen_weather_text", true)) }
    var lockWeatherWind by remember { mutableStateOf(getSystemBool(context, "lockscreen_weather_wind_info", false)) }
    var lockWeatherHumidity by remember { mutableStateOf(getSystemBool(context, "lockscreen_weather_humidity_info", false)) }

    val sensorPrivacy = remember { context.getSystemService(SensorPrivacyManager::class.java) }
    val colorDisplay = remember { context.getSystemService(ColorDisplayManager::class.java) }
    var allSensorsOff by remember { mutableStateOf(sensorPrivacy?.isAllSensorPrivacyEnabled ?: false) }
    var extraDimOn by remember { mutableStateOf(colorDisplay?.isReduceBrightColorsActivated ?: false) }
    var clipNotify by remember { mutableStateOf(getSecureBool(context, "clipboard_show_access_notifications", true)) }
    var usbBlockLocked by remember { mutableStateOf(getSecureBool(context, "custom_usb_block_locked", false)) }
    var lockBlockPower by remember { mutableStateOf(getSecureBool(context, "custom_lockscreen_block_power", false)) }
    var aggressiveDoze by remember { mutableStateOf(getSecureBool(context, "custom_aggressive_doze", false)) }
    var btTimeout by remember { mutableIntStateOf(getSecureInt(context, "custom_bt_off_timeout_min", 0)) }
    var hotspotTimeout by remember { mutableIntStateOf(getSecureInt(context, "custom_hotspot_off_timeout_min", 0)) }
    var volMusicSkip by remember { mutableStateOf(getLineageSystemBool(context, LineageSettings.System.VOLBTN_MUSIC_CONTROLS, true)) }
    var sbBrightness by remember { mutableStateOf(getLineageSecureBool(context, "status_bar_brightness_control", false)) }
    var monetChroma by remember {
        mutableIntStateOf(
            getSecureInt(context, "custom_monet_chroma_factor", 100).coerceIn(50, 200)
        )
    }
    var forceThemedIcons by remember { mutableStateOf(getSecureBool(context, "custom_force_themed_icons", false)) }
    var batteryBar by remember { mutableStateOf(getSystemBool(context, "custom_battery_bar", false)) }
    var batteryBarThickness by remember { mutableIntStateOf(getSystemInt(context, "custom_battery_bar_thickness", 2).coerceIn(1, 5)) }
    var netTrafficMode by remember { mutableIntStateOf(getLineageSecureInt(context, LineageSettings.Secure.NETWORK_TRAFFIC_MODE, 0).coerceIn(0, 3)) }
    var netTrafficPosition by remember {
        mutableIntStateOf(
            when (getLineageSecureInt(context, LineageSettings.Secure.NETWORK_TRAFFIC_POSITION, 2)) {
                0 -> 0 // Start (left)
                else -> 1 // End (right, next to signal icons)
            }
        )
    }
    var netTrafficAutoHide by remember { mutableStateOf(getLineageSecureBool(context, LineageSettings.Secure.NETWORK_TRAFFIC_AUTOHIDE, true)) }
    var clockPosition by remember { mutableIntStateOf(getLineageSystemInt(context, LineageSettings.System.STATUS_BAR_CLOCK, 2).coerceIn(0, 2)) }
    var clockSeconds by remember { mutableStateOf(getSecureBool(context, "clock_seconds", false)) }
    var clockWeekday by remember { mutableStateOf(getSecureBool(context, "custom_clock_weekday", false)) }
    var udfpsRing by remember { mutableIntStateOf(getSecureInt(context, "custom_udfps_ring", 0).coerceIn(0, 2)) }
    var animScale by remember {
        mutableStateOf(
            Settings.Global.getFloat(context.contentResolver, Settings.Global.WINDOW_ANIMATION_SCALE, 1.0f)
        )
    }
    val batteryStats = remember {
        val bm = context.getSystemService(BatteryManager::class.java)
        val tempC = runCatching { File("/sys/class/power_supply/battery/temp").readText().trim().toFloat() / 10f }.getOrNull()
        val currentMa = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)?.div(1000)
        val cap = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        context.getString(R.string.custom_battery_telemetry_fmt, cap?.toString() ?: "--", tempC?.let { String.format(Locale.US, "%.1f°C", it) } ?: "--", currentMa?.toString() ?: "--")
    }
    var backScaleLeft by remember { mutableStateOf(Settings.Secure.getFloatForUser(context.contentResolver, "back_gesture_inset_scale_left", 1.0f, UserHandle.USER_CURRENT)) }
    var backScaleRight by remember { mutableStateOf(Settings.Secure.getFloatForUser(context.contentResolver, "back_gesture_inset_scale_right", 1.0f, UserHandle.USER_CURRENT)) }
    var navBarHint by remember { mutableStateOf(getSystemBool(context, "navigation_bar_hint", true)) }
    var hapticLevel by remember { mutableIntStateOf(getSystemInt(context, "haptic_feedback_intensity", 2).coerceIn(0, 3)) }
    var disableSecureWin by remember { mutableStateOf(getSecureBool(context, "disable_secure_windows", false)) }

    val signalLabel = remember(overlayRefreshTick) {
        getSelectedOverlayLabel(context, "android.theme.customization.signal_icon", R.string.custom_iconpack_default)
    }
    val wifiLabel = remember(overlayRefreshTick) {
        getSelectedOverlayLabel(context, "android.theme.customization.wifi_icon", R.string.custom_iconpack_default)
    }
    val batteryStyleLabel = remember(overlayRefreshTick) {
        getSelectedOverlayLabel(context, "android.theme.customization.battery_style", R.string.custom_battery_style_default)
    }

    val batteryPercentEntries = stringArrayResource(R.array.custom_battery_percent_entries)
    val batteryPercentValues = stringArrayResource(R.array.custom_battery_percent_values)
    val batteryPercentSummary = batteryPercentEntries.getOrNull(batteryPercentValues.indexOf(batteryPercent).coerceAtLeast(0)) ?: ""

    val volumeEntries = stringArrayResource(R.array.custom_volume_style_entries)
    val volumeValues = stringArrayResource(R.array.custom_volume_style_values)
    val volumeSummary = volumeEntries.getOrNull(volumeValues.indexOf(volumeStyle).coerceAtLeast(0)) ?: ""

    val fpEntries = stringArrayResource(R.array.custom_fp_icon_entries)
    val fpValues = stringArrayResource(R.array.custom_fp_icon_values)
    val fpSummary = fpEntries.getOrNull(fpValues.indexOf(fpIcon).coerceAtLeast(0)) ?: ""

    val qsTileAnimEntries = stringArrayResource(R.array.custom_qs_tile_anim_entries)
    val qsTileAnimValues = stringArrayResource(R.array.custom_qs_tile_anim_values)
    val qsTileAnimSummary = qsTileAnimEntries.getOrNull(qsTileAnimValues.indexOf(qsTileAnimStyle).coerceAtLeast(0)) ?: ""

    val qsBrightnessShowEntries = stringArrayResource(R.array.custom_qs_show_brightness_entries)
    val qsBrightnessShowValues = stringArrayResource(R.array.custom_qs_show_brightness_values)
    val qsBrightnessShowSummary = qsBrightnessShowEntries.getOrNull(qsBrightnessShowValues.indexOf(qsShowBrightness).coerceAtLeast(0)) ?: ""

    val qsBrightnessPosEntries = stringArrayResource(R.array.custom_qs_brightness_position_entries)
    val qsBrightnessPosValues = stringArrayResource(R.array.custom_qs_brightness_position_values)
    val qsBrightnessPosSummary = qsBrightnessPosEntries.getOrNull(qsBrightnessPosValues.indexOf(qsBrightnessPos).coerceAtLeast(0)) ?: ""

    val qsColumnsEntries = stringArrayResource(R.array.custom_qs_columns_entries)
    val qsColumnsValues = stringArrayResource(R.array.custom_qs_columns_values)
    val qsColumnsSummary = qsColumnsEntries.getOrNull(qsColumnsValues.indexOf(qsColumns).coerceAtLeast(0)) ?: ""

    val qsTileShapeEntries = stringArrayResource(R.array.custom_qs_tile_shape_entries)
    val qsTileShapeValues = stringArrayResource(R.array.custom_qs_tile_shape_values)
    val qsTileShapeSummary = qsTileShapeEntries.getOrNull(qsTileShapeValues.indexOf(qsTileShape).coerceAtLeast(0)) ?: ""

    val screenOffAnimEntries = remember(isEs) {
        if (isEs) arrayOf(
            "Predeterminada", "CRT", "Escala", "Agujero negro", "Cortina cine", "Portal OLED",
            "Iris", "Desaturar", "Fuego (Burn)", "Partículas", "Cristales (Shatter)",
            "Neón", "Semitono", "Flash", "Térmico", "Página (Peel)", "Onda (Ripple)"
        )
        else arrayOf(
            "Default", "CRT", "Scale", "Blackhole", "Cinema shutter", "OLED portal",
            "Iris", "Desaturate", "Burn", "Particle", "Shatter",
            "Neon", "Halftone", "Flash", "Thermal", "Peel", "Ripple"
        )
    }
    val screenOffAnimValues = remember {
        arrayOf("0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11", "12", "13", "14", "15", "16")
    }
    val screenOffAnimSummary = screenOffAnimEntries.getOrElse(screenOffAnim) { screenOffAnimEntries[0] }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (isDashboardHome && !isFreeFlowHub) {
            item {
                val heroBrush = Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f)
                    )
                )
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(heroBrush)
                            .padding(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CustomOS",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = if (isEs) "Centro de personalización"
                                    else "Customization hub",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                )
                            }
                            FilledTonalButton(
                                onClick = {
                                    Toast.makeText(context, R.string.custom_restart_systemui_toast, Toast.LENGTH_SHORT).show()
                                    context.sendBroadcastAsUser(
                                        Intent("org.custom.action.RESTART_SYSTEMUI").setPackage("com.android.systemui"),
                                        UserHandle.SYSTEM
                                    )
                                },
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f),
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "SystemUI",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            QuickShortcutChip(
                                icon = Icons.Rounded.Palette,
                                label = "Monet",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onLaunchSubSetting("com.android.settings.custom.MonetSettings", R.string.monet_engine_title)
                                }
                            )
                            QuickShortcutChip(
                                icon = Icons.Rounded.Lock,
                                label = if (isEs) "App Lock" else "App Lock",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onLaunchSubSetting("com.android.settings.custom.applock.AppLockSettings", R.string.custom_app_lock_title)
                                }
                            )
                            QuickShortcutChip(
                                icon = Icons.Rounded.SportsEsports,
                                label = if (isEs) "Juegos" else "Games",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onLaunchSubSetting("com.android.settings.custom.gamemode.GameModeSettings", R.string.custom_gamemode_title)
                                }
                            )
                        }
                    }
                }
            }
        }

        if (isDashboardHome && isFreeFlowHub) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilledTonalButton(
                            onClick = {
                                Toast.makeText(context, R.string.custom_restart_systemui_toast, Toast.LENGTH_SHORT).show()
                                context.sendBroadcastAsUser(
                                    Intent("org.custom.action.RESTART_SYSTEMUI").setPackage("com.android.systemui"),
                                    UserHandle.SYSTEM
                                )
                            },
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "SystemUI",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable {
                                    freeFlowSearchExpanded = !freeFlowSearchExpanded
                                    if (!freeFlowSearchExpanded) {
                                        searchQuery = ""
                                    }
                                }
                        ) {
                            Icon(
                                imageVector = if (freeFlowSearchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = stringResource(R.string.ff_search_settings),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = freeFlowSearchExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    text = if (isEs) "Buscar en CustomOS (reloj, Pulse, gestos, blur…)"
                                    else "Search CustomOS (clock, Pulse, gestures, blur…)",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                FreeFlowHeroCard()
            }
        }

        if (!isDashboardHome || !isFreeFlowHub) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (selectedCategory != null && normalizedQuery.isEmpty()) {
                        val activeCat = selectedCategory!!
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .clickable { selectedCategory = null }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowBack,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isEs) activeCat.labelEs else activeCat.labelEn,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isEs) activeCat.descEs else activeCat.descEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = if (isEs) "Buscar en CustomOS (reloj, Pulse, gestos, blur…)"
                                else "Search CustomOS (clock, Pulse, gestures, blur…)",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (selectedCategory != null && normalizedQuery.isEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(EnhancementCategory.entries) { cat ->
                                val selected = selectedCategory == cat
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedCategory = cat },
                                    label = {
                                        Text(
                                            text = if (isEs) cat.labelEs else cat.labelEn,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = cat.icon,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isDashboardHome && !isFreeFlowHub) {
            val rows = EnhancementCategory.entries.chunked(2)
            rows.forEach { pair ->
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        pair.forEach { cat ->
                            BentoCategoryCard(
                                category = cat,
                                isEs = isEs,
                                modifier = Modifier.weight(1f),
                                onClick = { selectedCategory = cat }
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        if (isDashboardHome && isFreeFlowHub) {
            item {
                val monetTitle = stringResource(R.string.monet_engine_title)
                val monetSummary = stringResource(R.string.monet_engine_summary)
                val openCat: (EnhancementCategory) -> Unit = { cat ->
                    freeFlowSearchExpanded = false
                    selectedCategory = cat
                }
                val groups = listOf(
                    listOf(
                        FreeFlowListItem(
                            title = monetTitle,
                            subtitle = monetSummary,
                            icon = Icons.Rounded.ColorLens,
                            circleColor = Color(0xFF1A73E8),
                            onClick = {
                                onLaunchSubSetting(
                                    "com.android.settings.custom.MonetSettings",
                                    R.string.monet_engine_title
                                )
                            }
                        ),
                        FreeFlowListItem(
                            title = if (isEs) EnhancementCategory.LOOK.labelEs else EnhancementCategory.LOOK.labelEn,
                            subtitle = if (isEs) EnhancementCategory.LOOK.descEs else EnhancementCategory.LOOK.descEn,
                            icon = EnhancementCategory.LOOK.icon,
                            circleColor = Color(0xFF1A73E8),
                            onClick = { openCat(EnhancementCategory.LOOK) }
                        )
                    ),
                    listOf(
                        FreeFlowListItem(
                            title = if (isEs) EnhancementCategory.LOCK.labelEs else EnhancementCategory.LOCK.labelEn,
                            subtitle = if (isEs) EnhancementCategory.LOCK.descEs else EnhancementCategory.LOCK.descEn,
                            icon = EnhancementCategory.LOCK.icon,
                            circleColor = Color(0xFFF57C00),
                            onClick = { openCat(EnhancementCategory.LOCK) }
                        ),
                        FreeFlowListItem(
                            title = if (isEs) EnhancementCategory.STATUS_BAR.labelEs else EnhancementCategory.STATUS_BAR.labelEn,
                            subtitle = if (isEs) EnhancementCategory.STATUS_BAR.descEs else EnhancementCategory.STATUS_BAR.descEn,
                            icon = EnhancementCategory.STATUS_BAR.icon,
                            circleColor = Color(0xFFE91E63),
                            onClick = { openCat(EnhancementCategory.STATUS_BAR) }
                        ),
                        FreeFlowListItem(
                            title = if (isEs) EnhancementCategory.QS.labelEs else EnhancementCategory.QS.labelEn,
                            subtitle = if (isEs) EnhancementCategory.QS.descEs else EnhancementCategory.QS.descEn,
                            icon = EnhancementCategory.QS.icon,
                            circleColor = Color(0xFFD81B60),
                            onClick = { openCat(EnhancementCategory.QS) }
                        ),
                        FreeFlowListItem(
                            title = if (isEs) EnhancementCategory.NOTIFICATIONS.labelEs else EnhancementCategory.NOTIFICATIONS.labelEn,
                            subtitle = if (isEs) EnhancementCategory.NOTIFICATIONS.descEs else EnhancementCategory.NOTIFICATIONS.descEn,
                            icon = EnhancementCategory.NOTIFICATIONS.icon,
                            circleColor = Color(0xFFD99A00),
                            onClick = { openCat(EnhancementCategory.NOTIFICATIONS) }
                        )
                    ),
                    listOf(
                        FreeFlowListItem(
                            title = if (isEs) EnhancementCategory.GESTURES.labelEs else EnhancementCategory.GESTURES.labelEn,
                            subtitle = if (isEs) EnhancementCategory.GESTURES.descEs else EnhancementCategory.GESTURES.descEn,
                            icon = EnhancementCategory.GESTURES.icon,
                            circleColor = Color(0xFF7E57C2),
                            onClick = { openCat(EnhancementCategory.GESTURES) }
                        ),
                        FreeFlowListItem(
                            title = if (isEs) EnhancementCategory.PRIVACY.labelEs else EnhancementCategory.PRIVACY.labelEn,
                            subtitle = if (isEs) EnhancementCategory.PRIVACY.descEs else EnhancementCategory.PRIVACY.descEn,
                            icon = EnhancementCategory.PRIVACY.icon,
                            circleColor = Color(0xFF2E8B57),
                            onClick = { openCat(EnhancementCategory.PRIVACY) }
                        ),
                        FreeFlowListItem(
                            title = if (isEs) EnhancementCategory.SYSTEM.labelEs else EnhancementCategory.SYSTEM.labelEn,
                            subtitle = if (isEs) EnhancementCategory.SYSTEM.descEs else EnhancementCategory.SYSTEM.descEn,
                            icon = EnhancementCategory.SYSTEM.icon,
                            circleColor = Color(0xFFE53935),
                            onClick = { openCat(EnhancementCategory.SYSTEM) }
                        )
                    )
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    groups.forEach { group ->
                        FreeFlowGroupedSection(items = group)
                    }
                }
            }
        }

        if (shouldShowSection(
                EnhancementCategory.QS,
                "qs", "quick", "panel", "blur", "brillo", "brightness", "pill", "pildora",
                "haptic", "tile", "media", "squiggly", "column", "shape", "forma", "opacity",
                "opacidad", "header", "carrier", "battery", "date", "fecha", "data", "datos", "usage",
                "pulldown", "despliegue", "lateral", "omnistyle", "cabecera", "imagen", "image", "banner", "daylight"
            )
        ) {
        item {
            SectionCard(
                title = stringResource(R.string.custom_qs_category),
                icon = Icons.Rounded.DashboardCustomize,
                tone = SectionTone.PRIMARY
            ) {
                SegmentedRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = if (isEs) "Estilo de Panel Rápido" else "Quick Settings panel style",
                    options = listOf("Classic", "HyperOS", "Liquid Glass", "Pastel"),
                    selectedIndex = qsPanelStyle,
                    onSelect = { idx ->
                        qsPanelStyle = idx
                        putSecureInt(context, "custom_qs_panel_style", idx)
                        putSecureBool(context, "liquid_glass", idx == 2)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.DashboardCustomize,
                    title = stringResource(R.string.custom_qs_classic_title),
                    summary = stringResource(R.string.custom_qs_classic_summary),
                    checked = qsClassic,
                    onCheckedChange = {
                        qsClassic = it
                        putSecureBool(context, "custom_qs_classic", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.BlurOn,
                    title = stringResource(R.string.custom_qs_show_blur_slider_title),
                    summary = stringResource(R.string.custom_qs_show_blur_slider_summary),
                    checked = qsShowBlurSlider,
                    onCheckedChange = {
                        qsShowBlurSlider = it
                        putSystemBool(context, "custom_qs_show_blur_slider", it)
                    }
                )
                SectionDivider()
                SliderRow(
                    icon = Icons.Rounded.BlurOn,
                    title = stringResource(R.string.custom_qs_blur_intensity_title),
                    value = qsBlurIntensity.toFloat(),
                    valueRange = 0f..200f,
                    step = 10,
                    valueLabel = "${qsBlurIntensity}%",
                    onValueChange = {
                        val v = ((it / 10f).toInt() * 10).coerceIn(0, 200)
                        qsBlurIntensity = v
                        putSystemInt(context, "custom_qs_blur_intensity", v)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.WbSunny,
                    title = if (isEs) "Slider de brillo en píldora" else "Pill brightness slider",
                    summary = if (isEs) "Cápsula redondeada y háptica en extremos" else "Capsule track with edge haptics",
                    checked = qsBrightnessPill,
                    onCheckedChange = {
                        qsBrightnessPill = it
                        putSystemBool(context, "qs_brightness_pill", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.BlurOn,
                    title = if (isEs) "Panel de brillo extendido (Frosted Glass)" else "Extended brightness panel (Frosted Glass)",
                    summary = if (isEs) "Mantén pulsado el botón de brillo automático para abrir el panel de cristal esmerilado"
                    else "Long-press the auto-brightness button to open the frosted glass brightness panel",
                    checked = qsExtendedBrightness,
                    onCheckedChange = {
                        qsExtendedBrightness = it
                        putSecureBool(context, "custom_qs_extended_brightness", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Vibration,
                    title = stringResource(R.string.custom_qs_tile_haptic_title),
                    summary = stringResource(R.string.custom_qs_tile_haptic_summary),
                    checked = qsTileHaptic,
                    onCheckedChange = {
                        qsTileHaptic = it
                        putSecureBool(context, "custom_qs_tile_haptic", it)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = stringResource(R.string.custom_qs_tile_anim_style_title),
                    summary = qsTileAnimSummary,
                    onClick = { activeDialog = ActiveDialog.QS_TILE_ANIM }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.MusicNote,
                    title = stringResource(R.string.custom_qs_media_squiggly_title),
                    summary = stringResource(R.string.custom_qs_media_squiggly_summary),
                    checked = qsMediaSquiggly,
                    onCheckedChange = {
                        qsMediaSquiggly = it
                        putSecureBool(context, "custom_qs_media_squiggly", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = stringResource(R.string.custom_media_turbulence_title),
                    summary = stringResource(R.string.custom_media_turbulence_summary),
                    checked = mediaTurbulence,
                    onCheckedChange = {
                        mediaTurbulence = it
                        putSecureBool(context, "custom_media_turbulence", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.BlurOn,
                    title = stringResource(R.string.custom_media_frosted_glass_title),
                    summary = stringResource(R.string.custom_media_frosted_glass_summary),
                    checked = mediaFrostedGlass,
                    onCheckedChange = {
                        mediaFrostedGlass = it
                        putSystemBool(context, "custom_media_frosted_glass", it)
                    }
                )
                SectionDivider()
                if (qsBrightnessShowEntries.size in 2..3) {
                    SegmentedRow(
                        icon = Icons.Rounded.WbSunny,
                        title = stringResource(R.string.custom_qs_show_brightness_title),
                        options = qsBrightnessShowEntries.toList(),
                        selectedIndex = qsBrightnessShowValues.indexOf(qsShowBrightness).coerceAtLeast(0),
                        onSelect = { idx ->
                            val value = qsBrightnessShowValues.getOrNull(idx) ?: "1"
                            qsShowBrightness = value
                            putLineageSecureInt(context, LineageSettings.Secure.QS_SHOW_BRIGHTNESS_SLIDER, value.toIntOrNull() ?: 1)
                        }
                    )
                } else {
                    NavigationRow(
                        icon = Icons.Rounded.WbSunny,
                        title = stringResource(R.string.custom_qs_show_brightness_title),
                        summary = qsBrightnessShowSummary,
                        onClick = { activeDialog = ActiveDialog.QS_BRIGHTNESS_SHOW }
                    )
                }
                AnimatedVisibility(
                    visible = qsShowBrightness != "0",
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        if (qsBrightnessPosEntries.size in 2..3) {
                            SegmentedRow(
                                icon = Icons.Rounded.Tune,
                                title = stringResource(R.string.custom_qs_brightness_position_title),
                                options = qsBrightnessPosEntries.toList(),
                                selectedIndex = qsBrightnessPosValues.indexOf(qsBrightnessPos).coerceAtLeast(0),
                                onSelect = { idx ->
                                    val value = qsBrightnessPosValues.getOrNull(idx) ?: "0"
                                    qsBrightnessPos = value
                                    putLineageSecureInt(context, LineageSettings.Secure.QS_BRIGHTNESS_SLIDER_POSITION, value.toIntOrNull() ?: 0)
                                }
                            )
                        } else {
                            NavigationRow(
                                icon = Icons.Rounded.Tune,
                                title = stringResource(R.string.custom_qs_brightness_position_title),
                                summary = qsBrightnessPosSummary,
                                onClick = { activeDialog = ActiveDialog.QS_BRIGHTNESS_POS }
                            )
                        }
                        SectionDivider()
                        SwitchRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = stringResource(R.string.custom_qs_auto_brightness_title),
                            summary = stringResource(R.string.custom_qs_auto_brightness_summary),
                            checked = qsAutoBrightness,
                            onCheckedChange = {
                                qsAutoBrightness = it
                                putLineageSecureBool(context, LineageSettings.Secure.QS_SHOW_AUTO_BRIGHTNESS, it)
                            }
                        )
                    }
                }
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.DashboardCustomize,
                    title = stringResource(R.string.custom_qs_columns_title),
                    summary = qsColumnsSummary,
                    onClick = { activeDialog = ActiveDialog.QS_COLUMNS }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Palette,
                    title = stringResource(R.string.custom_qs_tile_shape_title),
                    summary = qsTileShapeSummary,
                    onClick = { activeDialog = ActiveDialog.QS_TILE_SHAPE }
                )
                SectionDivider()
                SliderRow(
                    icon = Icons.Rounded.BlurOn,
                    title = stringResource(R.string.custom_qs_panel_opacity_title),
                    value = qsPanelOpacity.toFloat(),
                    valueRange = 0f..100f,
                    step = 5,
                    valueLabel = "$qsPanelOpacity%",
                    onValueChange = {
                        val v = it.toInt().coerceIn(0, 100)
                        qsPanelOpacity = v
                        putSecureInt(context, "custom_qs_panel_opacity", v)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.DashboardCustomize,
                    title = stringResource(R.string.custom_qs_dual_shade_title),
                    summary = stringResource(R.string.custom_qs_dual_shade_summary),
                    checked = qsDualShade,
                    onCheckedChange = {
                        qsDualShade = it
                        putSystemBool(context, "qs_dual_shade", it)
                    }
                )
                AnimatedVisibility(
                    visible = qsDualShade,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        SliderRow(
                            icon = Icons.Rounded.Gesture,
                            title = stringResource(R.string.custom_qs_dual_shade_area_title),
                            value = qsDualShadeArea.toFloat(),
                            valueRange = 10f..50f,
                            step = 5,
                            valueLabel = "${qsDualShadeArea}%",
                            onValueChange = {
                                val v = ((it / 5f).toInt() * 5).coerceIn(10, 50)
                                qsDualShadeArea = v
                                putSystemInt(context, "qs_dual_shade_swipe_area", v)
                            }
                        )
                    }
                }
                SectionDivider()
                SegmentedRow(
                    icon = Icons.Rounded.VolumeUp,
                    title = stringResource(R.string.custom_qs_volume_slider_title),
                    options = listOf(
                        stringResource(R.string.custom_qs_volume_off),
                        stringResource(R.string.custom_qs_volume_beside),
                        stringResource(R.string.custom_qs_volume_only),
                        stringResource(R.string.custom_qs_volume_below),
                    ),
                    selectedIndex = qsVolumeSliderMode,
                    onSelect = { idx ->
                        qsVolumeSliderMode = idx
                        putSystemInt(context, "qs_show_volume_slider", idx)
                    }
                )
                AnimatedVisibility(
                    visible = qsVolumeSliderMode != 0,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        SwitchRow(
                            icon = Icons.Rounded.Notifications,
                            title = stringResource(R.string.custom_qs_ringer_mode_title),
                            summary = stringResource(R.string.custom_qs_ringer_mode_summary),
                            checked = qsShowRingerMode,
                            onCheckedChange = {
                                qsShowRingerMode = it
                                putSystemBool(context, "qs_show_ringer_mode", it)
                            }
                        )
                    }
                }
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.PhotoLibrary,
                    title = stringResource(R.string.custom_qs_header_image_title),
                    summary = stringResource(R.string.custom_qs_header_image_summary),
                    checked = qsCustomHeader,
                    onCheckedChange = { enabled ->
                        qsCustomHeader = enabled
                        if (enabled && getSystemString(context, "status_bar_custom_header_provider", "").isEmpty()) {
                            putSystemString(context, "status_bar_custom_header_provider", qsCustomHeaderProvider)
                        }
                        putSystemBool(context, "status_bar_custom_header", enabled)
                    }
                )
                AnimatedVisibility(
                    visible = qsCustomHeader,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        val providerValues = listOf("static", "daylight", "file")
                        val providerIdx = providerValues.indexOf(qsCustomHeaderProvider).coerceAtLeast(0)
                        SegmentedRow(
                            icon = Icons.Rounded.Tune,
                            title = stringResource(R.string.custom_qs_header_provider_title),
                            options = listOf(
                                stringResource(R.string.custom_qs_header_provider_static),
                                stringResource(R.string.custom_qs_header_provider_daylight),
                                stringResource(R.string.custom_qs_header_provider_file),
                            ),
                            selectedIndex = providerIdx,
                            onSelect = { idx ->
                                val selected = providerValues.getOrElse(idx) { "static" }
                                qsCustomHeaderProvider = selected
                                putSystemString(context, "status_bar_custom_header_provider", selected)
                            }
                        )
                        SectionDivider()
                        when (qsCustomHeaderProvider) {
                            "static" -> {
                                val browseSummary = qsCustomHeaderImage
                                    .substringAfter('/', "")
                                    .takeIf { it.isNotBlank() }
                                    ?: stringResource(R.string.custom_qs_header_browse_default)
                                NavigationRow(
                                    icon = Icons.Rounded.PhotoLibrary,
                                    title = stringResource(R.string.custom_qs_header_browse_title),
                                    summary = browseSummary,
                                    onClick = {
                                        val intent = Intent().setComponent(
                                            ComponentName(
                                                "org.omnirom.omnistyle",
                                                "org.omnirom.omnistyle.BrowseHeaderActivity"
                                            )
                                        )
                                        runCatching {
                                            omniStyleBrowseLauncher.launch(intent)
                                        }.onFailure {
                                            Toast.makeText(
                                                context,
                                                if (isEs) "OmniStyle no está disponible" else "OmniStyle is not available",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                )
                            }
                            "daylight" -> {
                                val packIdx = qsHeaderPacks.second.indexOf(qsDaylightHeaderPack)
                                val packSummary = if (packIdx >= 0) {
                                    qsHeaderPacks.first[packIdx]
                                } else {
                                    stringResource(R.string.custom_qs_header_pack_default)
                                }
                                NavigationRow(
                                    icon = Icons.Rounded.AutoAwesome,
                                    title = stringResource(R.string.custom_qs_header_pack_title),
                                    summary = packSummary,
                                    onClick = {
                                        if (qsHeaderPacks.first.isEmpty()) {
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.custom_qs_header_pack_empty),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        } else {
                                            activeDialog = ActiveDialog.QS_HEADER_PACK
                                        }
                                    }
                                )
                            }
                            else -> {
                                NavigationRow(
                                    icon = Icons.Rounded.PhotoLibrary,
                                    title = stringResource(R.string.custom_qs_header_file_title),
                                    summary = if (qsFileHeaderImage.isNotBlank()) {
                                        stringResource(R.string.custom_qs_header_file_selected)
                                    } else {
                                        stringResource(R.string.custom_qs_header_file_default)
                                    },
                                    onClick = {
                                        qsHeaderGalleryPicker.launch(arrayOf("image/*"))
                                    }
                                )
                            }
                        }
                        SectionDivider()
                        SliderRow(
                            icon = Icons.Rounded.Tune,
                            title = stringResource(R.string.custom_qs_header_height_title),
                            value = qsCustomHeaderHeight.toFloat(),
                            valueRange = 100f..240f,
                            step = 4,
                            valueLabel = "${qsCustomHeaderHeight} dp",
                            onValueChange = {
                                val v = ((it / 4f).toInt() * 4).coerceIn(100, 240)
                                qsCustomHeaderHeight = v
                                putSystemInt(context, "status_bar_custom_header_height", v)
                            }
                        )
                        SectionDivider()
                        val shadowPct = ((qsCustomHeaderShadow * 100f) / 255f).toInt().coerceIn(0, 100)
                        SliderRow(
                            icon = Icons.Rounded.BlurOn,
                            title = stringResource(R.string.custom_qs_header_shadow_title),
                            value = shadowPct.toFloat(),
                            valueRange = 0f..100f,
                            step = 5,
                            valueLabel = "$shadowPct%",
                            onValueChange = {
                                val pct = ((it / 5f).toInt() * 5).coerceIn(0, 100)
                                val raw = ((pct * 255) / 100).coerceIn(0, 255)
                                qsCustomHeaderShadow = raw
                                putSystemInt(context, "status_bar_custom_header_shadow", raw)
                            }
                        )
                    }
                }
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.SignalCellularAlt,
                    title = stringResource(R.string.custom_qs_header_carrier_title),
                    summary = stringResource(R.string.custom_qs_header_carrier_summary),
                    checked = qsHeaderCarrier,
                    onCheckedChange = {
                        qsHeaderCarrier = it
                        putSecureBool(context, "custom_qs_header_carrier", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = stringResource(R.string.custom_qs_header_battery_title),
                    summary = stringResource(R.string.custom_qs_header_battery_summary),
                    checked = qsHeaderBattery,
                    onCheckedChange = {
                        qsHeaderBattery = it
                        putSecureBool(context, "custom_qs_header_battery", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.PhoneAndroid,
                    title = stringResource(R.string.custom_qs_header_date_title),
                    summary = stringResource(R.string.custom_qs_header_date_summary),
                    checked = qsHeaderDate,
                    onCheckedChange = {
                        qsHeaderDate = it
                        putSecureBool(context, "custom_qs_header_date", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.SignalCellularAlt,
                    title = stringResource(R.string.custom_qs_data_usage_title),
                    summary = stringResource(R.string.custom_qs_data_usage_summary),
                    checked = qsDataUsage,
                    onCheckedChange = {
                        qsDataUsage = it
                        putSecureBool(context, "custom_qs_data_usage", it)
                    }
                )
                SectionDivider()
                SegmentedRow(
                    icon = Icons.Rounded.Gesture,
                    title = stringResource(R.string.custom_quick_pulldown_title),
                    options = listOf(
                        stringResource(R.string.custom_udfps_ring_off),
                        stringResource(R.string.custom_clock_right),
                        stringResource(R.string.custom_clock_left),
                    ),
                    selectedIndex = quickPulldown,
                    onSelect = { idx ->
                        quickPulldown = idx
                        LineageSettings.System.putIntForUser(
                            context.contentResolver,
                            LineageSettings.System.STATUS_BAR_QUICK_QS_PULLDOWN,
                            idx,
                            UserHandle.USER_CURRENT
                        )
                    }
                )
            }
        }
        }

        if (shouldShowSection(
                EnhancementCategory.STATUS_BAR,
                "status", "barra", "battery", "bateria", "signal", "wifi", "icon",
                "clock", "reloj", "seconds", "segundos", "weekday", "dia", "chip", "color",
                "traffic", "trafico", "red", "velocidad", "network", "bar", "privacidad", "privacy",
                "logo", "emblema", "tuner", "ocultar", "bluetooth", "vpn", "nfc", "am", "pm"
            )
        ) {
        item {
            SectionCard(
                title = stringResource(R.string.custom_status_bar_settings_category),
                icon = Icons.Rounded.SignalCellularAlt,
                tone = SectionTone.SECONDARY
            ) {
                NavigationRow(
                    icon = Icons.Rounded.Tune,
                    title = stringResource(R.string.custom_status_bar_title),
                    summary = stringResource(R.string.custom_status_bar_summary),
                    onClick = { onLaunchLineagePart("status_bar_settings") }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.DashboardCustomize,
                    title = stringResource(R.string.custom_sb_icon_tuner_title),
                    summary = stringResource(R.string.custom_sb_icon_tuner_summary),
                    onClick = { activeDialog = ActiveDialog.STATUS_BAR_ICONS }
                )
                SectionDivider()
                SegmentedRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = stringResource(R.string.custom_sb_logo_title),
                    options = listOf(
                        stringResource(R.string.custom_udfps_ring_off),
                        stringResource(R.string.custom_sb_logo_customos),
                        stringResource(R.string.custom_sb_logo_bolt),
                        stringResource(R.string.custom_sb_logo_android),
                    ),
                    selectedIndex = sbLogo,
                    onSelect = { idx ->
                        sbLogo = idx
                        putSecureInt(context, "custom_sb_logo", idx)
                    }
                )
                AnimatedVisibility(
                    visible = sbLogo != 0,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        SwitchRow(
                            icon = Icons.Rounded.Palette,
                            title = stringResource(R.string.custom_sb_logo_accent_title),
                            summary = stringResource(R.string.custom_sb_logo_accent_summary),
                            checked = sbLogoAccent,
                            onCheckedChange = {
                                sbLogoAccent = it
                                putSecureBool(context, "custom_sb_logo_accent", it)
                            }
                        )
                    }
                }
                SectionDivider()
                val clockPosValues = listOf(2, 1, 0)
                val clockPosIndex = clockPosValues.indexOf(clockPosition).let { if (it >= 0) it else 0 }
                SegmentedRow(
                    icon = Icons.Rounded.Tune,
                    title = stringResource(R.string.custom_clock_position_title),
                    options = listOf(
                        stringResource(R.string.custom_clock_left),
                        stringResource(R.string.custom_clock_center),
                        stringResource(R.string.custom_clock_right),
                    ),
                    selectedIndex = clockPosIndex,
                    onSelect = { idx ->
                        val v = clockPosValues[idx]
                        clockPosition = v
                        LineageSettings.System.putIntForUser(
                            context.contentResolver,
                            LineageSettings.System.STATUS_BAR_CLOCK,
                            v,
                            UserHandle.USER_CURRENT
                        )
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Speed,
                    title = stringResource(R.string.custom_clock_seconds_title),
                    summary = stringResource(R.string.custom_clock_seconds_summary),
                    checked = clockSeconds,
                    onCheckedChange = {
                        clockSeconds = it
                        putSecureBool(context, "clock_seconds", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = stringResource(R.string.custom_clock_weekday_title),
                    summary = stringResource(R.string.custom_clock_weekday_summary),
                    checked = clockWeekday,
                    onCheckedChange = {
                        clockWeekday = it
                        putSecureBool(context, "custom_clock_weekday", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Tune,
                    title = stringResource(R.string.custom_clock_autohide_title),
                    summary = stringResource(R.string.custom_clock_autohide_summary),
                    checked = clockAutoHide,
                    onCheckedChange = {
                        clockAutoHide = it
                        putLineageSystemBool(context, LineageSettings.System.STATUS_BAR_CLOCK_AUTO_HIDE, it)
                    }
                )
                SectionDivider()
                val amPmValues = listOf(2, 1, 0)
                val amPmIndex = amPmValues.indexOf(clockAmPm).let { if (it >= 0) it else 0 }
                SegmentedRow(
                    icon = Icons.Rounded.Speed,
                    title = stringResource(R.string.custom_clock_ampm_title),
                    options = listOf(
                        stringResource(R.string.custom_clock_ampm_hidden),
                        stringResource(R.string.custom_clock_ampm_small),
                        stringResource(R.string.custom_clock_ampm_normal),
                    ),
                    selectedIndex = amPmIndex,
                    onSelect = { idx ->
                        val v = amPmValues[idx]
                        clockAmPm = v
                        putLineageSystemInt(context, LineageSettings.System.STATUS_BAR_AM_PM, v)
                    }
                )
                SectionDivider()
                SegmentedRow(
                    icon = Icons.Rounded.Palette,
                    title = stringResource(R.string.custom_sb_clock_chip_title),
                    options = listOf(
                        stringResource(R.string.custom_udfps_ring_off),
                        stringResource(R.string.custom_sb_clock_chip_solid),
                        stringResource(R.string.custom_sb_clock_chip_outline),
                        stringResource(R.string.custom_sb_clock_chip_gradient),
                    ),
                    selectedIndex = sbClockChip,
                    onSelect = { idx ->
                        sbClockChip = idx
                        putSecureInt(context, "custom_sb_clock_chip", idx)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.ColorLens,
                    title = stringResource(R.string.custom_sb_colored_icons_title),
                    summary = stringResource(R.string.custom_sb_colored_icons_summary),
                    checked = sbColoredIcons,
                    onCheckedChange = {
                        sbColoredIcons = it
                        putSecureBool(context, "custom_sb_colored_icons", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Wifi,
                    title = stringResource(R.string.custom_wifi_standard_icon_title),
                    summary = stringResource(R.string.custom_wifi_standard_icon_summary),
                    checked = wifiStandardIcon,
                    onCheckedChange = {
                        wifiStandardIcon = it
                        putSecureBool(context, "custom_wifi_standard_icon", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Shield,
                    title = stringResource(R.string.custom_privacy_cam_title),
                    summary = stringResource(R.string.custom_privacy_cam_summary),
                    checked = privacyCam,
                    onCheckedChange = {
                        privacyCam = it
                        putSecureBool(context, "enable_camera_privacy_indicator", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Shield,
                    title = stringResource(R.string.custom_privacy_loc_title),
                    summary = stringResource(R.string.custom_privacy_loc_summary),
                    checked = privacyLoc,
                    onCheckedChange = {
                        privacyLoc = it
                        putSecureBool(context, "enable_location_privacy_indicator", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Shield,
                    title = stringResource(R.string.custom_privacy_proj_title),
                    summary = stringResource(R.string.custom_privacy_proj_summary),
                    checked = privacyProj,
                    onCheckedChange = {
                        privacyProj = it
                        putSecureBool(context, "enable_projection_privacy_indicator", it)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = stringResource(R.string.custom_battery_percent_title),
                    summary = batteryPercentSummary,
                    onClick = { activeDialog = ActiveDialog.BATTERY_PERCENT }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Bolt,
                    title = stringResource(R.string.custom_battery_style_title),
                    summary = batteryStyleLabel,
                    onClick = { activeDialog = ActiveDialog.BATTERY_STYLE }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.SignalCellularAlt,
                    title = stringResource(R.string.custom_signal_icons_title),
                    summary = signalLabel,
                    onClick = { activeDialog = ActiveDialog.SIGNAL_ICON }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Wifi,
                    title = stringResource(R.string.custom_wifi_icons_title),
                    summary = wifiLabel,
                    onClick = { activeDialog = ActiveDialog.WIFI_ICON }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Bolt,
                    title = stringResource(R.string.custom_battery_bar_title),
                    summary = stringResource(R.string.custom_battery_bar_summary),
                    checked = batteryBar,
                    onCheckedChange = {
                        batteryBar = it
                        putSystemBool(context, "custom_battery_bar", it)
                    }
                )
                AnimatedVisibility(
                    visible = batteryBar,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        SliderRow(
                            icon = Icons.Rounded.Tune,
                            title = stringResource(R.string.custom_battery_bar_thickness_title),
                            value = batteryBarThickness.toFloat(),
                            valueRange = 1f..5f,
                            step = 1,
                            valueLabel = "${batteryBarThickness} dp",
                            onValueChange = {
                                val v = it.toInt().coerceIn(1, 5)
                                batteryBarThickness = v
                                putSystemInt(context, "custom_battery_bar_thickness", v)
                            }
                        )
                    }
                }
                SectionDivider()
                SegmentedRow(
                    icon = Icons.Rounded.Speed,
                    title = stringResource(R.string.custom_net_traffic_title),
                    options = listOf(
                        stringResource(R.string.custom_udfps_ring_off),
                        stringResource(R.string.custom_net_traffic_up),
                        stringResource(R.string.custom_net_traffic_down),
                        stringResource(R.string.custom_net_traffic_both),
                    ),
                    selectedIndex = netTrafficMode,
                    onSelect = { idx ->
                        netTrafficMode = idx
                        putLineageSecureInt(context, LineageSettings.Secure.NETWORK_TRAFFIC_MODE, idx)
                        if (idx != 0 && getLineageSecureInt(context, LineageSettings.Secure.NETWORK_TRAFFIC_POSITION, 2) == 1) {
                            netTrafficPosition = 1
                            putLineageSecureInt(context, LineageSettings.Secure.NETWORK_TRAFFIC_POSITION, 2)
                        }
                    }
                )
                AnimatedVisibility(
                    visible = netTrafficMode != 0,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        SegmentedRow(
                            icon = Icons.Rounded.SignalCellularAlt,
                            title = stringResource(R.string.custom_net_traffic_position_title),
                            options = listOf(
                                stringResource(R.string.custom_net_traffic_pos_left),
                                stringResource(R.string.custom_net_traffic_pos_right),
                            ),
                            selectedIndex = netTrafficPosition,
                            onSelect = { idx ->
                                netTrafficPosition = idx
                                putLineageSecureInt(
                                    context,
                                    LineageSettings.Secure.NETWORK_TRAFFIC_POSITION,
                                    if (idx == 0) 0 else 2,
                                )
                            }
                        )
                        SectionDivider()
                        SwitchRow(
                            icon = Icons.Rounded.Tune,
                            title = stringResource(R.string.custom_net_traffic_autohide_title),
                            summary = stringResource(R.string.custom_net_traffic_autohide_summary),
                            checked = netTrafficAutoHide,
                            onCheckedChange = {
                                netTrafficAutoHide = it
                                putLineageSecureBool(context, LineageSettings.Secure.NETWORK_TRAFFIC_AUTOHIDE, it)
                            }
                        )
                    }
                }
            }
        }
        }

        if (shouldShowSection(
                EnhancementCategory.LOOK,
                "volume", "volumen", "axion", "panel", "sound", "sonido", "audio", "dsp", "eq", "ecualizador", "customsound", "autoeq"
            )
        ) {
        item {
            SectionCard(
                title = stringResource(R.string.custom_volume_category),
                icon = Icons.Rounded.VolumeUp,
                tone = SectionTone.TERTIARY
            ) {
                NavigationRow(
                    icon = Icons.Rounded.MusicNote,
                    title = stringResource(R.string.custom_sound_dsp_title),
                    summary = stringResource(R.string.custom_sound_dsp_summary),
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_MAIN).apply {
                                    component = ComponentName(
                                        "org.customos.sound",
                                        "org.customos.sound.ui.DolbyActivity"
                                    )
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        }
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.VolumeUp,
                    title = stringResource(R.string.custom_axion_volume_title),
                    summary = stringResource(R.string.custom_axion_volume_summary),
                    checked = axionVolume,
                    onCheckedChange = {
                        axionVolume = it
                        putSecureBool(context, "custom_axion_volume", it)
                    }
                )
                AnimatedVisibility(
                    visible = !axionVolume,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        NavigationRow(
                            icon = Icons.Rounded.ColorLens,
                            title = stringResource(R.string.custom_volume_style_title),
                            summary = volumeSummary,
                            onClick = { activeDialog = ActiveDialog.VOLUME_STYLE }
                        )
                        SectionDivider()
                        SwitchRow(
                            icon = Icons.Rounded.Tune,
                            title = stringResource(R.string.custom_volume_top_title),
                            summary = stringResource(R.string.custom_volume_top_summary),
                            checked = volumeTop,
                            onCheckedChange = {
                                volumeTop = it
                                putSystemBool(context, "custom_volume_panel_top", it)
                            }
                        )
                    }
                }
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Tune,
                    title = stringResource(R.string.custom_volume_panel_left_title),
                    summary = stringResource(R.string.custom_volume_panel_left_summary),
                    checked = volumePanelLeft,
                    onCheckedChange = {
                        volumePanelLeft = it
                        putLineageSecureBool(context, LineageSettings.Secure.VOLUME_PANEL_ON_LEFT, it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.VolumeUp,
                    title = stringResource(R.string.custom_swap_volume_rotation_title),
                    summary = stringResource(R.string.custom_swap_volume_rotation_summary),
                    checked = swapVolumeRotation,
                    onCheckedChange = {
                        swapVolumeRotation = it
                        putLineageSystemBool(context, LineageSettings.System.SWAP_VOLUME_KEYS_ON_ROTATION, it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.PowerSettingsNew,
                    title = stringResource(R.string.custom_volume_wake_title),
                    summary = stringResource(R.string.custom_volume_wake_summary),
                    checked = volumeWakeScreen,
                    onCheckedChange = {
                        volumeWakeScreen = it
                        putLineageSystemBool(context, LineageSettings.System.VOLUME_WAKE_SCREEN, it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.VolumeUp,
                    title = stringResource(R.string.custom_volume_answer_title),
                    summary = stringResource(R.string.custom_volume_answer_summary),
                    checked = volumeAnswerCall,
                    onCheckedChange = {
                        volumeAnswerCall = it
                        putLineageSystemBool(context, LineageSettings.System.VOLUME_ANSWER_CALL, it)
                    }
                )
                SectionDivider()
                SegmentedRow(
                    icon = Icons.Rounded.Tune,
                    title = stringResource(R.string.custom_volume_cursor_title),
                    options = listOf(
                        stringResource(R.string.custom_udfps_ring_off),
                        stringResource(R.string.custom_volume_cursor_left_right),
                        stringResource(R.string.custom_volume_cursor_right_left),
                    ),
                    selectedIndex = volumeCursorControl,
                    onSelect = { idx ->
                        volumeCursorControl = idx
                        putSystemInt(context, Settings.System.VOLUME_KEY_CURSOR_CONTROL, idx)
                    }
                )
                SectionDivider()
                val volTimeoutValues = listOf(1500, 3000, 5000, 7000)
                val volTimeoutIndex = volTimeoutValues.indexOf(volumeTimeoutMs).let { if (it >= 0) it else 1 }
                SegmentedRow(
                    icon = Icons.Rounded.Speed,
                    title = stringResource(R.string.custom_volume_timeout_title),
                    options = listOf("1.5 s", "3 s", "5 s", "7 s"),
                    selectedIndex = volTimeoutIndex,
                    onSelect = { idx ->
                        val ms = volTimeoutValues[idx]
                        volumeTimeoutMs = ms
                        putSecureInt(context, Settings.Secure.VOLUME_DIALOG_DISMISS_TIMEOUT, ms)
                    }
                )
                SectionDivider()
                SliderRow(
                    icon = Icons.Rounded.Tune,
                    title = if (isEs) "Posición vertical del panel de volumen" else "Volume panel vertical position",
                    value = volumePanelVPos.toFloat(),
                    valueRange = 0f..100f,
                    step = 5,
                    valueLabel = "$volumePanelVPos%",
                    onValueChange = {
                        val v = ((it / 5f).toInt() * 5).coerceIn(0, 100)
                        volumePanelVPos = v
                        putSecureInt(context, Settings.Secure.VOLUME_PANEL_VERTICAL_POSITION, v)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.VolumeUp,
                    title = if (isEs) "Pasos de volumen personalizados" else "Custom volume steps",
                    summary = if (isEs) "Ajusta la precisión de pasos para multimedia, timbre, notificaciones, llamadas y alarmas"
                    else "Customize step count for media, ring, notifications, call and alarm",
                    checked = showVolSteps,
                    onCheckedChange = { showVolSteps = it }
                )
                AnimatedVisibility(
                    visible = showVolSteps,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        SliderRow(
                            icon = Icons.Rounded.MusicNote,
                            title = if (isEs) "Pasos multimedia" else "Media steps",
                            value = volStepsMusic.toFloat(),
                            valueRange = 10f..60f,
                            step = 5,
                            valueLabel = "$volStepsMusic",
                            onValueChange = {
                                val v = ((it / 5f).toInt() * 5).coerceIn(10, 60)
                                volStepsMusic = v
                                putSystemInt(context, Settings.System.MAX_MUSIC_VOLUME, v)
                            }
                        )
                        SectionDivider()
                        SliderRow(
                            icon = Icons.Rounded.Notifications,
                            title = if (isEs) "Pasos timbre" else "Ring steps",
                            value = volStepsRing.toFloat(),
                            valueRange = 5f..30f,
                            step = 1,
                            valueLabel = "$volStepsRing",
                            onValueChange = {
                                val v = it.toInt().coerceIn(5, 30)
                                volStepsRing = v
                                putSystemInt(context, Settings.System.MAX_RING_VOLUME, v)
                            }
                        )
                        SectionDivider()
                        SliderRow(
                            icon = Icons.Rounded.Notifications,
                            title = if (isEs) "Pasos notificaciones" else "Notification steps",
                            value = volStepsNotif.toFloat(),
                            valueRange = 5f..30f,
                            step = 1,
                            valueLabel = "$volStepsNotif",
                            onValueChange = {
                                val v = it.toInt().coerceIn(5, 30)
                                volStepsNotif = v
                                putSystemInt(context, Settings.System.MAX_NOTIFICATION_VOLUME, v)
                            }
                        )
                        SectionDivider()
                        SliderRow(
                            icon = Icons.Rounded.PhoneAndroid,
                            title = if (isEs) "Pasos llamada" else "Call steps",
                            value = volStepsCall.toFloat(),
                            valueRange = 5f..30f,
                            step = 1,
                            valueLabel = "$volStepsCall",
                            onValueChange = {
                                val v = it.toInt().coerceIn(5, 30)
                                volStepsCall = v
                                putSystemInt(context, Settings.System.MAX_CALL_VOLUME, v)
                            }
                        )
                        SectionDivider()
                        SliderRow(
                            icon = Icons.Rounded.Notifications,
                            title = if (isEs) "Pasos alarma" else "Alarm steps",
                            value = volStepsAlarm.toFloat(),
                            valueRange = 5f..30f,
                            step = 1,
                            valueLabel = "$volStepsAlarm",
                            onValueChange = {
                                val v = it.toInt().coerceIn(5, 30)
                                volStepsAlarm = v
                                putSystemInt(context, Settings.System.MAX_ALARM_VOLUME, v)
                            }
                        )
                    }
                }
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.MusicNote,
                    title = stringResource(R.string.custom_adaptive_playback_title),
                    summary = stringResource(R.string.custom_adaptive_playback_summary),
                    checked = adaptivePlayback,
                    onCheckedChange = {
                        adaptivePlayback = it
                        putSecureBool(context, "custom_adaptive_playback_enabled", it)
                    }
                )
                AnimatedVisibility(
                    visible = adaptivePlayback,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        val apValues = listOf(30, 60, 120, 300)
                        val apIndex = apValues.indexOf(adaptivePlaybackTimeout).let { if (it >= 0) it else 0 }
                        SegmentedRow(
                            icon = Icons.Rounded.Speed,
                            title = stringResource(R.string.custom_adaptive_playback_timeout_title),
                            options = listOf("30 s", "1 m", "2 m", "5 m"),
                            selectedIndex = apIndex,
                            onSelect = { idx ->
                                val sec = apValues[idx]
                                adaptivePlaybackTimeout = sec
                                putSecureInt(context, "custom_adaptive_playback_timeout_sec", sec)
                            }
                        )
                    }
                }
            }
        }
        }

        if (shouldShowSection(
                EnhancementCategory.QS,
                "dynamic", "bar", "island", "barra", "eventos", "events", "keyguard"
            )
        ) {
        item {
            SectionCard(
                title = stringResource(R.string.custom_dynamic_bar_title),
                icon = Icons.Rounded.DynamicFeed,
                tone = SectionTone.PRIMARY
            ) {
                SwitchRow(
                    icon = Icons.Rounded.DynamicFeed,
                    title = stringResource(R.string.custom_dynamic_bar_title),
                    summary = stringResource(R.string.custom_dynamic_bar_summary),
                    checked = dynamicBarEnabled,
                    onCheckedChange = {
                        dynamicBarEnabled = it
                        putSecureBool(context, "ax_dynamic_bar_enabled", it)
                    }
                )
                AnimatedVisibility(
                    visible = dynamicBarEnabled,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        SwitchRow(
                            icon = Icons.Rounded.LockOpen,
                            title = stringResource(R.string.custom_dynamic_bar_keyguard_title),
                            summary = stringResource(R.string.custom_dynamic_bar_keyguard_summary),
                            checked = dynamicBarKeyguard,
                            onCheckedChange = {
                                dynamicBarKeyguard = it
                                putSecureBool(context, "ax_dynamic_bar_keyguard_enabled", it)
                            }
                        )
                        SectionDivider()
                        SwitchRow(
                            icon = Icons.Rounded.Vibration,
                            title = if (isEs) "Respuesta háptica de Isla Dinámica" else "Dynamic Bar haptics",
                            summary = if (isEs) "Vibración sutil al pulsar la píldora y los botones del panel expandido"
                            else "Subtle haptic tick when tapping the chip or expanded panel buttons",
                            checked = dynamicBarHaptics,
                            onCheckedChange = {
                                dynamicBarHaptics = it
                                putSecureBool(context, "ax_dynamic_bar_haptics", it)
                            }
                        )
                        SectionDivider()
                        SwitchRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = if (isEs) "Animación morph de Isla Dinámica" else "Dynamic Bar morph animation",
                            summary = if (isEs) "Transforma la píldora fluidamente en el panel expandido y apila las tarjetas"
                            else "Smoothly morph the chip into the expanded panel with stacked cards",
                            checked = dynamicBarMorph,
                            onCheckedChange = {
                                dynamicBarMorph = it
                                putSecureBool(context, "ax_dynamic_bar_chip_morph", it)
                            }
                        )
                        SectionDivider()
                        NavigationRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = stringResource(R.string.custom_dbe_configure_events_title),
                            summary = stringResource(R.string.custom_dbe_configure_events_summary),
                            onClick = { activeDialog = ActiveDialog.DYNAMIC_BAR_EVENTS }
                        )
                    }
                }
            }
        }
        }

        if (shouldShowSection(
                EnhancementCategory.LOOK,
                "monet", "font", "fuente", "fingerprint", "huella", "look", "aspecto", "tema", "theme", "color", "amoled",
                "inicio", "home", "estilo", "style", "freeflow", "bento", "clasico", "classic", "mistify", "ajustes", "settings",
                "about", "acerca", "telefono", "phone", "dispositivo"
            )
        ) {
        item {
            SectionCard(
                title = stringResource(R.string.custom_look_category),
                icon = Icons.Rounded.Palette,
                tone = SectionTone.TERTIARY
            ) {
                SegmentedRow(
                    icon = Icons.Rounded.DashboardCustomize,
                    title = stringResource(R.string.custom_settings_home_style_title),
                    options = listOf(
                        stringResource(R.string.custom_settings_home_style_classic),
                        stringResource(R.string.custom_settings_home_style_freeflow),
                        stringResource(R.string.custom_settings_home_style_elixir),
                        stringResource(R.string.custom_settings_home_style_customos)
                    ),
                    selectedIndex = settingsHomeStyle,
                    onSelect = { idx ->
                        settingsHomeStyle = idx
                        putSystemInt(context, FreeFlowStyle.SETTING_KEY, idx)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Palette,
                    title = stringResource(R.string.custom_elixir_pastel_warm_title),
                    summary = stringResource(R.string.custom_elixir_pastel_warm_summary),
                    checked = elixirPastelWarm,
                    onCheckedChange = {
                        elixirPastelWarm = it
                        putSystemBool(context, ElixirPastelPalette.SETTING_PASTEL_WARM, it)
                    }
                )
                SectionDivider()
                SegmentedRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = stringResource(R.string.custom_settings_vivid_icons_title),
                    options = listOf(
                        stringResource(R.string.custom_settings_icon_style_stock),
                        stringResource(R.string.custom_settings_icon_style_circle),
                        stringResource(R.string.custom_settings_icon_style_square),
                        stringResource(R.string.custom_settings_icon_style_pastel)
                    ),
                    selectedIndex = settingsIconStyle,
                    onSelect = { idx ->
                        settingsIconStyle = idx
                        putSystemInt(context, VividSettingsIcons.SETTING_KEY, idx)
                    }
                )
                SectionDivider()
                SegmentedRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = stringResource(R.string.custom_enhancements_style_title),
                    options = listOf(
                        stringResource(R.string.custom_enhancements_style_bento),
                        stringResource(R.string.custom_enhancements_style_freeflow)
                    ),
                    selectedIndex = customEnhancementsStyle,
                    onSelect = { idx ->
                        customEnhancementsStyle = idx
                        putSystemInt(context, "custom_enhancements_style", idx)
                    }
                )
                SectionDivider()
                SegmentedRow(
                    icon = Icons.Rounded.PhoneAndroid,
                    title = stringResource(R.string.custom_about_phone_style_title),
                    options = listOf(
                        stringResource(R.string.custom_about_phone_style_classic),
                        stringResource(R.string.custom_about_phone_style_freeflow)
                    ),
                    selectedIndex = aboutPhoneStyle,
                    onSelect = { idx ->
                        aboutPhoneStyle = idx
                        putSystemInt(context, "custom_about_phone_style", idx)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.BlurOn,
                    title = if (isEs) "Dock de cristal estilo iOS" else "iOS Glass Dock",
                    summary = if (isEs) "Píldora translúcida con brillo cristalino detrás de los iconos del dock en Launcher3"
                    else "Frosted glass pill drawn behind Launcher3 dock icons",
                    checked = glassDockEnabled,
                    onCheckedChange = {
                        glassDockEnabled = it
                        putSystemBool(context, "launcher_glass_dock_enabled", it)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Palette,
                    title = if (isEs) "Tienda de temas (ThemeStore)" else "Theme Store",
                    summary = if (isEs) "Descarga y aplica packs de iconos, fuentes, overlays y animaciones"
                    else "Browse and apply icon packs, fonts, overlays, and animations",
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_MAIN).apply {
                                    component = ComponentName(
                                        "com.android.axion.axthemestore",
                                        "com.android.axion.axthemestore.MainActivity"
                                    )
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        }
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = if (isEs) "Icono personalizado en interruptores" else "Custom switch thumb icon",
                    summary = if (isEs) "Muestra un icono personalizado dentro del pulgar activo de los interruptores"
                    else "Show a custom icon inside active Material 3 Expressive switch thumbs",
                    checked = switchThumbIconEnabled,
                    onCheckedChange = { enabled ->
                        switchThumbIconEnabled = enabled
                        if (enabled && switchThumbIconPath.isBlank()) {
                            val defaultPreset = savePresetSwitchThumb(context, "customos")
                            if (defaultPreset != null) {
                                switchThumbIconPath = defaultPreset
                                Settings.Secure.putStringForUser(
                                    context.contentResolver,
                                    "mist_switch_thumb_icon_path",
                                    defaultPreset,
                                    UserHandle.USER_CURRENT
                                )
                            }
                        }
                        putSecureBool(context, "mist_switch_thumb_icon_enabled", enabled)
                    }
                )
                AnimatedVisibility(
                    visible = switchThumbIconEnabled,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        val presetIds = listOf("customos", "star", "bolt", "heart")
                        val presetLabels = if (isEs) {
                            listOf("CustomOS", "Estrella", "Rayo", "Corazón")
                        } else {
                            listOf("CustomOS", "Star", "Bolt", "Heart")
                        }
                        val activePresetIdx = presetIds.indexOfFirst {
                            switchThumbIconPath.endsWith("preset_$it.png")
                        }.coerceAtLeast(0)
                        SegmentedRow(
                            icon = Icons.Rounded.Palette,
                            title = if (isEs) "Estilo de icono" else "Thumb icon preset",
                            options = presetLabels,
                            selectedIndex = activePresetIdx,
                            onSelect = { idx ->
                                val saved = savePresetSwitchThumb(context, presetIds[idx])
                                if (saved != null) {
                                    switchThumbIconPath = saved
                                    Settings.Secure.putStringForUser(
                                        context.contentResolver,
                                        "mist_switch_thumb_icon_path",
                                        saved,
                                        UserHandle.USER_CURRENT
                                    )
                                }
                            }
                        )
                        SectionDivider()
                        NavigationRow(
                            icon = Icons.Rounded.PhotoLibrary,
                            title = if (isEs) "Elegir imagen personalizada" else "Pick custom image",
                            summary = if (isEs) "Importar un PNG o icono propio desde la galería"
                            else "Import your own PNG or icon from storage",
                            onClick = { switchThumbPicker.launch(arrayOf("image/*")) }
                        )
                    }
                }
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Palette,
                    title = stringResource(R.string.monet_engine_title),
                    summary = stringResource(R.string.monet_engine_summary),
                    onClick = {
                        onLaunchSubSetting("com.android.settings.custom.MonetSettings", R.string.monet_engine_title)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.FontDownload,
                    title = stringResource(R.string.font_category_title),
                    summary = stringResource(R.string.font_category_summary),
                    onClick = { onLaunchLineagePart("font_settings") }
                )
            }
        }
        }

        if (shouldShowSection(
                EnhancementCategory.LOCK,
                "lock", "bloqueo", "glance", "capsule", "capsul", "wifi", "datos", "mobile",
                "edge", "bordes", "aod", "smartspace", "weather", "clima", "omnijaws",
                "fingerprint", "huella", "udfps", "anillo", "ring", "qs", "carga", "charging", "watts",
                "album", "caratula", "media", "blur", "pulso", "pulse", "pin", "scramble", "aleatorio", "bolsillo", "pocket",
                "depth", "profundidad", "espacial", "spatial", "3d", "parallax", "wallpaper", "fondo"
            )
        ) {
        item {
            SectionCard(
                title = stringResource(R.string.custom_lockscreen_category),
                icon = Icons.Rounded.PhoneAndroid,
                tone = SectionTone.PRIMARY
            ) {
                SwitchRow(
                    icon = Icons.Rounded.PhotoLibrary,
                    title = if (isEs) "Fondo con profundidad (Depth Wallpaper)" else "Depth wallpaper",
                    summary = if (isEs) "Superpone el sujeto del fondo delante del reloj en la pantalla de bloqueo"
                    else "Layer the wallpaper foreground subject over the lock screen clock",
                    checked = depthWallpaperEnabled,
                    onCheckedChange = { enabled ->
                        depthWallpaperEnabled = enabled
                        putSystemBool(context, "depth_wallpaper_enabled", enabled)
                        val svc = Intent(context, com.android.settings.custom.depth.WallpaperSubjectExtractorService::class.java)
                        if (enabled && depthAutoSubject) {
                            runCatching { context.startService(svc) }
                        } else if (!enabled) {
                            runCatching { context.stopService(svc) }
                        }
                    }
                )
                AnimatedVisibility(
                    visible = depthWallpaperEnabled,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        SwitchRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = if (isEs) "Recorte automático con IA" else "Automatic AI subject extraction",
                            summary = if (isEs) "Extrae automáticamente el sujeto con TensorFlow Lite al cambiar el fondo"
                            else "Automatically extract the foreground subject with TensorFlow Lite on wallpaper change",
                            checked = depthAutoSubject,
                            onCheckedChange = { enabled ->
                                depthAutoSubject = enabled
                                putSystemBool(context, "depth_wallpaper_auto_subject", enabled)
                                val svc = Intent(context, com.android.settings.custom.depth.WallpaperSubjectExtractorService::class.java)
                                if (enabled) {
                                    svc.action = com.android.settings.custom.depth.WallpaperSubjectExtractorService.ACTION_EXTRACT_NOW
                                    runCatching { context.startService(svc) }
                                } else {
                                    runCatching { context.stopService(svc) }
                                }
                            }
                        )
                        SectionDivider()
                        NavigationRow(
                            icon = Icons.Rounded.Refresh,
                            title = if (isEs) "Extraer sujeto ahora" else "Extract subject now",
                            summary = if (isEs) "Ejecutar el modelo IA sobre el fondo actual de bloqueo"
                            else "Run the AI segmentation model on the current lock screen wallpaper",
                            onClick = {
                                val svc = Intent(context, com.android.settings.custom.depth.WallpaperSubjectExtractorService::class.java).apply {
                                    action = com.android.settings.custom.depth.WallpaperSubjectExtractorService.ACTION_EXTRACT_NOW
                                }
                                runCatching { context.startService(svc) }
                                Toast.makeText(
                                    context,
                                    if (isEs) "Extrayendo sujeto con IA…" else "Extracting subject with AI…",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        )
                        SectionDivider()
                        NavigationRow(
                            icon = Icons.Rounded.PhotoLibrary,
                            title = if (isEs) "Elegir recorte manual (PNG)" else "Select manual subject PNG",
                            summary = if (isEs) "Importar una imagen transparente de primer plano desde la galería"
                            else "Import a transparent foreground cutout image from storage",
                            onClick = { depthSubjectPicker.launch(arrayOf("image/*")) }
                        )
                        SectionDivider()
                        NavigationRow(
                            icon = Icons.Rounded.Close,
                            title = if (isEs) "Limpiar sujeto actual" else "Clear current subject",
                            summary = if (isEs) "Quitar el recorte guardado del fondo de profundidad"
                            else "Remove the saved depth wallpaper subject cutout",
                            onClick = {
                                putSystemString(context, "depth_wallpaper_subject_image_uri", "")
                                Toast.makeText(
                                    context,
                                    if (isEs) "Sujeto eliminado" else "Subject cleared",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        )
                        SectionDivider()
                        SwitchRow(
                            icon = Icons.Rounded.Gesture,
                            title = if (isEs) "Efecto espacial 3D (Giroscopio)" else "3D spatial parallax effect",
                            summary = if (isEs) "Desplaza suavemente el fondo y el sujeto al inclinar el teléfono"
                            else "Subtly shift foreground and background layers as you tilt the phone",
                            checked = depthSpatialEffect,
                            onCheckedChange = {
                                depthSpatialEffect = it
                                putSystemBool(context, "depth_wallpaper_spatial_effect", it)
                            }
                        )
                        if (depthSpatialEffect) {
                            SectionDivider()
                            SliderRow(
                                icon = Icons.Rounded.Tune,
                                title = if (isEs) "Sensibilidad espacial 3D" else "Spatial 3D sensitivity",
                                value = depthSpatialSensitivity.toFloat(),
                                valueRange = 0f..100f,
                                step = 5,
                                valueLabel = "$depthSpatialSensitivity%",
                                onValueChange = {
                                    val v = ((it / 5f).toInt() * 5).coerceIn(0, 100)
                                    depthSpatialSensitivity = v
                                    putSystemInt(context, "depth_wallpaper_spatial_sensitivity", v)
                                }
                            )
                        }
                        SectionDivider()
                        SliderRow(
                            icon = Icons.Rounded.BlurOn,
                            title = if (isEs) "Opacidad de profundidad" else "Depth layer opacity",
                            value = depthOpacity.toFloat(),
                            valueRange = 1f..100f,
                            step = 5,
                            valueLabel = "$depthOpacity%",
                            onValueChange = {
                                val v = it.toInt().coerceIn(1, 100)
                                depthOpacity = v
                                putSystemInt(context, "depth_wallpaper_opacity", v)
                            }
                        )
                        SectionDivider()
                        SliderRow(
                            icon = Icons.Rounded.Tune,
                            title = if (isEs) "Degradado inferior" else "Bottom fade height",
                            value = depthBottomFade.toFloat(),
                            valueRange = 0f..600f,
                            step = 20,
                            valueLabel = "$depthBottomFade dp",
                            onValueChange = {
                                val v = ((it / 20f).toInt() * 20).coerceIn(0, 600)
                                depthBottomFade = v
                                putSystemInt(context, "depth_wallpaper_bottom_fade", v)
                            }
                        )
                        SectionDivider()
                        SliderRow(
                            icon = Icons.Rounded.Tune,
                            title = if (isEs) "Curva del degradado" else "Bottom fade curve",
                            value = depthFadeCurve.toFloat(),
                            valueRange = 0f..100f,
                            step = 5,
                            valueLabel = "$depthFadeCurve%",
                            onValueChange = {
                                val v = ((it / 5f).toInt() * 5).coerceIn(0, 100)
                                depthFadeCurve = v
                                putSystemInt(context, "depth_wallpaper_fade_curve", v)
                            }
                        )
                        SectionDivider()
                        SliderRow(
                            icon = Icons.Rounded.Tune,
                            title = if (isEs) "Margen inferior" else "Bottom inset",
                            value = depthBottomInset.toFloat(),
                            valueRange = 0f..400f,
                            step = 10,
                            valueLabel = "$depthBottomInset dp",
                            onValueChange = {
                                val v = ((it / 10f).toInt() * 10).coerceIn(0, 400)
                                depthBottomInset = v
                                putSystemInt(context, "depth_wallpaper_bottom_inset", v)
                            }
                        )
                    }
                }
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.PhoneAndroid,
                    title = stringResource(R.string.custom_glance_title),
                    summary = stringResource(R.string.custom_glance_summary),
                    checked = lockGlance,
                    onCheckedChange = {
                        lockGlance = it
                        putSecureBool(context, "custom_lockscreen_glance", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.DashboardCustomize,
                    title = stringResource(R.string.custom_ios_capsules_title),
                    summary = stringResource(R.string.custom_ios_capsules_summary),
                    checked = iosCapsules,
                    onCheckedChange = {
                        iosCapsules = it
                        putSecureBool(context, "ios_keyguard_capsules_enabled", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.DynamicFeed,
                    title = if (isEs) "Notificaciones apiladas (estilo iOS)" else "Stacked notifications (iOS style)",
                    summary = if (isEs) "Agrupa las notificaciones en la pantalla de bloqueo en una pila expandible"
                    else "Stack lock screen notifications into an expandable card deck",
                    checked = lockStackedNotifs,
                    onCheckedChange = {
                        lockStackedNotifs = it
                        putSecureBool(context, "lock_screen_stacked_notifications", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Tune,
                    title = if (isEs) "Anclar notificaciones abajo" else "Bottom-anchored lockscreen notifications",
                    summary = if (isEs) "Alinea las notificaciones hacia la parte inferior de la pantalla de bloqueo"
                    else "Anchor lock screen notifications towards the bottom of the screen",
                    checked = lockNotifsBottom,
                    onCheckedChange = {
                        lockNotifsBottom = it
                        putSecureBool(context, "lock_screen_notifications_bottom_anchored", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Notifications,
                    title = if (isEs) "Notificaciones compactas estilo Moto" else "Moto compact notifications",
                    summary = if (isEs) "Muestra iconos circulares translúcidos con vista previa al tocar (con vista compacta)"
                    else "Show frosted circular app icons with tap-to-preview (requires compact mode)",
                    checked = lockMotoCompact,
                    onCheckedChange = {
                        lockMotoCompact = it
                        putSecureBool(context, "lock_screen_moto_compact_notifications", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = if (isEs) "Centrar iconos de notificación en bloqueo" else "Center lockscreen notification icons",
                    summary = if (isEs) "Centra horizontalmente la fila de iconos compactos bajo el reloj"
                    else "Horizontally center compact notification icons under the lock screen clock",
                    checked = lockIconsCentered,
                    onCheckedChange = {
                        lockIconsCentered = it
                        putSystemBool(context, "notification_icons_center_aligned", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = stringResource(R.string.custom_edge_lighting_title),
                    summary = stringResource(R.string.custom_edge_lighting_summary),
                    checked = edgeLighting,
                    onCheckedChange = {
                        edgeLighting = it
                        putSecureBool(context, "custom_edge_lighting", it)
                    }
                )
                AnimatedVisibility(
                    visible = edgeLighting,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        SegmentedRow(
                            icon = Icons.Rounded.ColorLens,
                            title = stringResource(R.string.custom_edge_style_title),
                            options = listOf(
                                stringResource(R.string.custom_edge_style_monet),
                                stringResource(R.string.custom_edge_style_rainbow),
                                stringResource(R.string.custom_edge_style_neon),
                                stringResource(R.string.custom_edge_style_white),
                            ),
                            selectedIndex = edgeStyle,
                            onSelect = { idx ->
                                edgeStyle = idx
                                putSecureInt(context, "custom_edge_lighting_style", idx)
                            }
                        )
                        SectionDivider()
                        SliderRow(
                            icon = Icons.Rounded.Tune,
                            title = stringResource(R.string.custom_edge_width_title),
                            value = edgeWidth.toFloat(),
                            valueRange = 3f..10f,
                            step = 1,
                            valueLabel = "$edgeWidth dp",
                            onValueChange = {
                                val v = it.toInt().coerceIn(3, 10)
                                edgeWidth = v
                                putSecureInt(context, "custom_edge_lighting_width", v)
                            }
                        )
                        SectionDivider()
                        NavigationRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = stringResource(R.string.custom_edge_preview_title),
                            summary = stringResource(R.string.custom_edge_preview_summary),
                            onClick = {
                                context.sendBroadcastAsUser(
                                    Intent("org.custom.action.EDGE_LIGHTING_PULSE")
                                        .setPackage("com.android.systemui")
                                        .putExtra("preview", true),
                                    UserHandle.CURRENT
                                )
                            }
                        )
                    }
                }
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Lock,
                    title = stringResource(R.string.custom_lockscreen_block_qs_title),
                    summary = stringResource(R.string.custom_lockscreen_block_qs_summary),
                    checked = lockBlockQs,
                    onCheckedChange = {
                        lockBlockQs = it
                        putSecureBool(context, "custom_lockscreen_block_qs", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.LockOpen,
                    title = stringResource(R.string.custom_face_swipe_title),
                    summary = stringResource(R.string.custom_face_swipe_summary),
                    checked = faceUnlockRequireSwipe,
                    onCheckedChange = {
                        faceUnlockRequireSwipe = it
                        putSecureBool(context, "face_unlock_always_require_swipe", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = stringResource(R.string.doze_on_charge_title),
                    summary = stringResource(R.string.doze_on_charge_summary),
                    checked = dozeOnCharge,
                    onCheckedChange = {
                        dozeOnCharge = it
                        putSecureBool(context, "doze_on_charge", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = stringResource(R.string.custom_lockscreen_charging_info_title),
                    summary = stringResource(R.string.custom_lockscreen_charging_info_summary),
                    checked = lockChargingInfo,
                    onCheckedChange = {
                        lockChargingInfo = it
                        putSecureBool(context, "custom_lockscreen_charging_info", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Bolt,
                    title = stringResource(R.string.custom_charging_pulse_title),
                    summary = stringResource(R.string.custom_charging_pulse_summary),
                    checked = chargingPulse,
                    onCheckedChange = {
                        chargingPulse = it
                        putSecureBool(context, "custom_charging_pulse", it)
                    }
                )
                SectionDivider()
                SegmentedRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = if (isEs) "Animación al conectar el cargador" else "Plug-in charging animation",
                    options = if (isEs) listOf("Stock", "One UI", "HyperOS", "OriginOS", "SuperCharge")
                    else listOf("Default", "One UI", "HyperOS", "OriginOS", "SuperCharge"),
                    selectedIndex = chargingPlugAnim,
                    onSelect = { idx ->
                        chargingPlugAnim = idx
                        putSystemInt(context, "charging_plug_animation", idx)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.MusicNote,
                    title = stringResource(R.string.custom_lock_media_art_title),
                    summary = stringResource(R.string.custom_lock_media_art_summary),
                    checked = lockMediaArt,
                    onCheckedChange = {
                        lockMediaArt = it
                        putSecureBool(context, "custom_lockscreen_media_art", it)
                    }
                )
                AnimatedVisibility(
                    visible = lockMediaArt,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        SegmentedRow(
                            icon = Icons.Rounded.BlurOn,
                            title = stringResource(R.string.custom_lock_media_art_blur_title),
                            options = listOf(
                                stringResource(R.string.custom_blur_soft),
                                stringResource(R.string.custom_blur_medium),
                                stringResource(R.string.custom_blur_strong),
                            ),
                            selectedIndex = lockMediaArtBlur,
                            onSelect = {
                                lockMediaArtBlur = it
                                putSecureInt(context, "custom_lockscreen_media_art_blur", it)
                            }
                        )
                    }
                }
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Security,
                    title = stringResource(R.string.custom_scramble_pin_title),
                    summary = stringResource(R.string.custom_scramble_pin_summary),
                    checked = scramblePin,
                    onCheckedChange = {
                        scramblePin = it
                        putSecureBool(context, "lockscreen_scramble_pin_layout", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.LockOpen,
                    title = stringResource(R.string.custom_auto_pin_confirm_title),
                    summary = if (canAutoPinConfirm) {
                        stringResource(R.string.custom_auto_pin_confirm_summary)
                    } else {
                        stringResource(R.string.custom_auto_pin_confirm_unavailable)
                    },
                    checked = autoPinConfirm && canAutoPinConfirm,
                    onCheckedChange = {
                        if (canAutoPinConfirm) {
                            autoPinConfirm = it
                            runCatching { lockPatternUtils.setAutoPinConfirm(it, UserHandle.myUserId()) }
                        }
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.PowerSettingsNew,
                    title = stringResource(R.string.custom_dt2s_lockscreen_title),
                    summary = stringResource(R.string.custom_dt2s_lockscreen_summary),
                    checked = dt2sLockscreen,
                    onCheckedChange = {
                        dt2sLockscreen = it
                        putSecureBool(context, "custom_dt2s_lockscreen", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = stringResource(R.string.custom_unlock_ripple_title),
                    summary = stringResource(R.string.custom_unlock_ripple_summary),
                    checked = unlockRipple,
                    onCheckedChange = {
                        unlockRipple = it
                        putSecureBool(context, "custom_unlock_ripple_effect", it)
                        putSystemBool(context, "enable_ripple_effect", it)
                    }
                )
                AnimatedVisibility(
                    visible = unlockRipple,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        SegmentedRow(
                            icon = Icons.Rounded.Fingerprint,
                            title = if (isEs) "Estilo de animación al desbloquear" else "Unlock animation style",
                            options = if (isEs) listOf("Ripple", "Agua", "Acuarela", "Glow", "Arcoíris")
                            else listOf("Ripple", "Water", "Watercolor", "Glow", "Rainbow"),
                            selectedIndex = unlockAnimStyle,
                            onSelect = { idx ->
                                unlockAnimStyle = idx
                                putSystemInt(context, "lockscreen_unlock_animation", idx)
                            }
                        )
                        if (unlockAnimStyle == 1) {
                            SectionDivider()
                            SwitchRow(
                                icon = Icons.Rounded.AutoAwesome,
                                title = if (isEs) "Onda de agua a pantalla completa" else "Fullscreen water waves",
                                summary = if (isEs) "Las ondas cruzan toda la pantalla hasta los bordes"
                                else "Expand water waves across the full screen edges",
                                checked = unlockWaterFullscreen,
                                onCheckedChange = {
                                    unlockWaterFullscreen = it
                                    putSystemBool(context, "lockscreen_water_ripple_fullscreen", it)
                                }
                            )
                        }
                        if (unlockAnimStyle != 0) {
                            SectionDivider()
                            SwitchRow(
                                icon = Icons.Rounded.Speed,
                                title = if (isEs) "Animación a alta tasa de refresco" else "High frame rate unlock effect",
                                summary = if (isEs) "Renderiza el efecto personalizado a la frecuencia máxima de la pantalla"
                                else "Render custom unlock animation at display max refresh rate",
                                checked = unlockEffectHfr,
                                onCheckedChange = {
                                    unlockEffectHfr = it
                                    putSystemBool(context, "lockscreen_unlock_effect_hfr", it)
                                }
                            )
                        }
                        SectionDivider()
                        SegmentedRow(
                            icon = Icons.Rounded.Schedule,
                            title = if (isEs) "Estilo de reloj de bloqueo" else "Lockscreen clock style",
                            options = listOf("Stock", "HyperOS", "Graffiti"),
                            selectedIndex = lsClockStyle,
                            onSelect = { idx ->
                                lsClockStyle = idx
                                putSystemInt(context, "custom_ls_clock_style", idx)
                            }
                        )
                        SectionDivider()
                        SwitchRow(
                            icon = Icons.Rounded.BlurOn,
                            title = if (isEs) "Texto cristal (Glass) en reloj" else "Clock glass text effect",
                            summary = if (isEs) "Degradado translúcido luminoso sobre los dígitos del reloj"
                            else "Apply luminous translucent glass shader to lockscreen clock digits",
                            checked = lsClockGlass,
                            onCheckedChange = {
                                lsClockGlass = it
                                putSystemBool(context, "custom_ls_clock_glass", it)
                            }
                        )
                        SectionDivider()
                        SwitchRow(
                            icon = Icons.Rounded.Contrast,
                            title = if (isEs) "Sombra en reloj de bloqueo" else "Lockscreen clock shadow",
                            summary = if (isEs) "Añade sombra proyectada suave para mejorar la legibilidad"
                            else "Add crisp soft drop shadow to lockscreen clock text",
                            checked = lsClockShadow,
                            onCheckedChange = {
                                lsClockShadow = it
                                putSystemBool(context, "custom_ls_clock_shadow", it)
                            }
                        )
                        SectionDivider()
                        SliderRow(
                            icon = Icons.Rounded.Tune,
                            title = if (isEs) "Inclinación del reloj" else "Clock tilt angle",
                            value = lsClockTilt.toFloat(),
                            valueRange = -12f..12f,
                            step = 1,
                            valueLabel = "${lsClockTilt}°",
                            onValueChange = {
                                val v = it.toInt().coerceIn(-12, 12)
                                lsClockTilt = v
                                putSystemInt(context, "custom_ls_clock_tilt", v)
                            }
                        )
                    }
                }
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.MusicNote,
                    title = stringResource(R.string.custom_pulse_title),
                    summary = stringResource(R.string.custom_pulse_summary),
                    checked = pulseEnabled,
                    onCheckedChange = {
                        pulseEnabled = it
                        putSecureBool(context, "custom_pulse_enabled", it)
                    }
                )
                AnimatedVisibility(
                    visible = pulseEnabled,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        SegmentedRow(
                            icon = Icons.Rounded.ColorLens,
                            title = stringResource(R.string.custom_pulse_color_title),
                            options = listOf(
                                stringResource(R.string.custom_edge_style_monet),
                                stringResource(R.string.custom_edge_style_rainbow),
                                stringResource(R.string.custom_edge_style_neon),
                                stringResource(R.string.custom_edge_style_white),
                            ),
                            selectedIndex = pulseColorMode,
                            onSelect = { idx ->
                                pulseColorMode = idx
                                putSecureInt(context, "custom_pulse_color_mode", idx)
                            }
                        )
                        SectionDivider()
                        SliderRow(
                            icon = Icons.Rounded.Tune,
                            title = stringResource(R.string.custom_pulse_bars_title),
                            value = pulseBars.toFloat(),
                            valueRange = 16f..48f,
                            step = 4,
                            valueLabel = "$pulseBars",
                            onValueChange = {
                                val v = ((it / 4f).toInt() * 4).coerceIn(16, 48)
                                pulseBars = v
                                putSecureInt(context, "custom_pulse_bars", v)
                            }
                        )
                        SectionDivider()
                        SwitchRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = stringResource(R.string.custom_pulse_rounded_title),
                            summary = stringResource(R.string.custom_pulse_rounded_summary),
                            checked = pulseRounded,
                            onCheckedChange = {
                                pulseRounded = it
                                putSecureBool(context, "custom_pulse_rounded", it)
                            }
                        )
                    }
                }
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.PhoneAndroid,
                    title = stringResource(R.string.custom_pocket_mode_title),
                    summary = stringResource(R.string.custom_pocket_mode_summary),
                    checked = pocketMode,
                    onCheckedChange = {
                        pocketMode = it
                        putSecureBool(context, "custom_pocket_mode", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Fingerprint,
                    title = if (isEs) "AOD solo huella" else "Fingerprint-only AOD",
                    summary = if (isEs) "Muestra únicamente el icono de huella en Always-On Display"
                    else "Show only the fingerprint icon on Always-On Display",
                    checked = aodFpOnly,
                    onCheckedChange = {
                        aodFpOnly = it
                        putSecureBool(context, Settings.Secure.DOZE_FP_ONLY, it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Fingerprint,
                    title = if (isEs) "Solo huella al levantar" else "Fingerprint-only on lift",
                    summary = if (isEs) "Al levantar el teléfono muestra únicamente el sensor de huella"
                    else "Show only the fingerprint icon when lifting to wake ambient display",
                    checked = pickupFpOnly,
                    onCheckedChange = {
                        pickupFpOnly = it
                        putSecureBool(context, Settings.Secure.DOZE_PICK_UP_GESTURE_AMBIENT_FP_ONLY, it)
                    }
                )
                SectionDivider()
                val lsTimeoutValues = listOf(-1, 5000, 10000, 15000, 30000)
                val lsTimeoutIdx = lsTimeoutValues.indexOf(lockscreenTimeoutMs).let { if (it >= 0) it else 0 }
                SegmentedRow(
                    icon = Icons.Rounded.Lock,
                    title = if (isEs) "Tiempo de espera en pantalla de bloqueo" else "Lock screen display timeout",
                    options = listOf(if (isEs) "Auto" else "Default", "5 s", "10 s", "15 s", "30 s"),
                    selectedIndex = lsTimeoutIdx,
                    onSelect = { idx ->
                        val ms = lsTimeoutValues[idx]
                        lockscreenTimeoutMs = ms
                        putSystemInt(context, Settings.System.LOCKSCREEN_DISPLAY_TIMEOUT, ms)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Fingerprint,
                    title = stringResource(R.string.custom_fp_icon_title),
                    summary = fpSummary,
                    onClick = { activeDialog = ActiveDialog.FP_ICON }
                )
                SectionDivider()
                SegmentedRow(
                    icon = Icons.Rounded.Fingerprint,
                    title = stringResource(R.string.custom_udfps_ring_title),
                    options = listOf(
                        stringResource(R.string.custom_udfps_ring_off),
                        stringResource(R.string.custom_udfps_ring_white),
                        stringResource(R.string.custom_udfps_ring_monet),
                    ),
                    selectedIndex = udfpsRing,
                    onSelect = {
                        udfpsRing = it
                        putSecureInt(context, "custom_udfps_ring", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Vibration,
                    title = stringResource(R.string.custom_fp_success_vib_title),
                    summary = stringResource(R.string.custom_fp_success_vib_summary),
                    checked = fpSuccessVib,
                    onCheckedChange = {
                        fpSuccessVib = it
                        putSecureBool(context, "custom_fp_success_vib", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Vibration,
                    title = stringResource(R.string.custom_fp_error_vib_title),
                    summary = stringResource(R.string.custom_fp_error_vib_summary),
                    checked = fpErrorVib,
                    onCheckedChange = {
                        fpErrorVib = it
                        putSecureBool(context, "custom_fp_error_vib", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Fingerprint,
                    title = stringResource(R.string.custom_screen_off_udfps_title),
                    summary = stringResource(R.string.custom_screen_off_udfps_summary),
                    checked = screenOffUdfps,
                    onCheckedChange = {
                        screenOffUdfps = it
                        putSecureBool(context, Settings.Secure.SCREEN_OFF_UNLOCK_UDFPS_ENABLED, it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.DashboardCustomize,
                    title = stringResource(R.string.custom_smartspace_title),
                    summary = stringResource(R.string.custom_smartspace_summary),
                    checked = lockSmartspace,
                    onCheckedChange = {
                        lockSmartspace = it
                        putSecureBool(context, "lockscreen_smartspace_enabled", it)
                    }
                )
                AnimatedVisibility(
                    visible = !lockSmartspace,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        SwitchRow(
                            icon = Icons.Rounded.WbSunny,
                            title = stringResource(R.string.custom_lockscreen_weather_title),
                            summary = stringResource(R.string.custom_lockscreen_weather_summary),
                            checked = lockWeather,
                            onCheckedChange = {
                                lockWeather = it
                                putSystemBool(context, "lockscreen_weather_enabled", it)
                            }
                        )
                        AnimatedVisibility(
                            visible = lockWeather,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column {
                                SectionDivider()
                                SwitchRow(
                                    icon = Icons.Rounded.Tune,
                                    title = stringResource(R.string.custom_lockscreen_weather_location_title),
                                    summary = stringResource(R.string.custom_lockscreen_weather_location_summary),
                                    checked = lockWeatherLoc,
                                    onCheckedChange = {
                                        lockWeatherLoc = it
                                        putSystemBool(context, "lockscreen_weather_location", it)
                                    }
                                )
                                SectionDivider()
                                SwitchRow(
                                    icon = Icons.Rounded.Tune,
                                    title = stringResource(R.string.custom_lockscreen_weather_text_title),
                                    summary = stringResource(R.string.custom_lockscreen_weather_text_summary),
                                    checked = lockWeatherText,
                                    onCheckedChange = {
                                        lockWeatherText = it
                                        putSystemBool(context, "lockscreen_weather_text", it)
                                    }
                                )
                                SectionDivider()
                                SwitchRow(
                                    icon = Icons.Rounded.Tune,
                                    title = stringResource(R.string.custom_lockscreen_weather_wind_title),
                                    summary = stringResource(R.string.custom_lockscreen_weather_wind_summary),
                                    checked = lockWeatherWind,
                                    onCheckedChange = {
                                        lockWeatherWind = it
                                        putSystemBool(context, "lockscreen_weather_wind_info", it)
                                    }
                                )
                                SectionDivider()
                                SwitchRow(
                                    icon = Icons.Rounded.Tune,
                                    title = stringResource(R.string.custom_lockscreen_weather_humidity_title),
                                    summary = stringResource(R.string.custom_lockscreen_weather_humidity_summary),
                                    checked = lockWeatherHumidity,
                                    onCheckedChange = {
                                        lockWeatherHumidity = it
                                        putSystemBool(context, "lockscreen_weather_humidity_info", it)
                                    }
                                )
                                SectionDivider()
                                NavigationRow(
                                    icon = Icons.Rounded.WbSunny,
                                    title = stringResource(R.string.custom_omnijaws_settings_title),
                                    summary = stringResource(R.string.custom_omnijaws_settings_summary),
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_MAIN).apply {
                                            component = ComponentName(
                                                "org.omnirom.omnijaws",
                                                "org.omnirom.omnijaws.SettingsActivity"
                                            )
                                        }
                                        runCatching { context.startActivity(intent) }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
        }

        if (shouldShowSection(
                EnhancementCategory.PRIVACY,
                "privacy", "privacidad", "obscura",
                "applock", "bloqueo", "firewall", "seguridad", "security"
            )
        ) {
        item {
            SectionCard(
                title = stringResource(R.string.obscura_title),
                icon = Icons.Rounded.Shield,
                tone = SectionTone.SECONDARY
            ) {
                NavigationRow(
                    icon = Icons.Rounded.Shield,
                    title = stringResource(R.string.obscura_title),
                    summary = stringResource(R.string.obscura_summary),
                    onClick = {
                        onLaunchSubSetting("com.android.settings.custom.obscura.ObscuraAppSettings", R.string.obscura_title)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Lock,
                    title = stringResource(R.string.custom_app_lock_title),
                    summary = stringResource(R.string.custom_app_lock_summary),
                    onClick = {
                        onLaunchSubSetting("com.android.settings.custom.applock.AppLockSettings", R.string.custom_app_lock_title)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Security,
                    title = stringResource(R.string.custom_firewall_row_title),
                    summary = stringResource(R.string.custom_firewall_row_summary),
                    onClick = {
                        onLaunchSubSetting("com.android.settings.custom.firewall.NetworkFirewallSettings", R.string.custom_firewall_row_title)
                    }
                )
            }
        }
        }

        if (shouldShowSection(
                EnhancementCategory.GESTURES,
                "button", "botones", "power", "gestos", "gesture", "touch", "columbus", "quick tap", "toque rapido", "trasero"
            )
        ) {
        item {
            SectionCard(
                title = stringResource(R.string.custom_buttons_category),
                icon = Icons.Rounded.Gesture,
                tone = SectionTone.TERTIARY
            ) {
                NavigationRow(
                    icon = Icons.Rounded.TouchApp,
                    title = stringResource(R.string.custom_quick_tap_title),
                    summary = stringResource(R.string.custom_quick_tap_summary),
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_MAIN).apply {
                                    component = ComponentName(
                                        "org.protonaosp.columbus",
                                        "org.protonaosp.columbus.settings.SettingsActivity"
                                    )
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        }
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Tune,
                    title = stringResource(R.string.custom_buttons_title),
                    summary = stringResource(R.string.custom_buttons_summary),
                    onClick = { onLaunchLineagePart("button_settings") }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.PowerSettingsNew,
                    title = stringResource(R.string.custom_power_menu_title),
                    summary = stringResource(R.string.custom_power_menu_summary),
                    onClick = { onLaunchLineagePart("power_menu") }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Gesture,
                    title = stringResource(R.string.custom_touchscreen_gestures_title),
                    summary = stringResource(R.string.custom_touchscreen_gestures_summary),
                    onClick = { onLaunchLineagePart("touchscreen_gesture_settings") }
                )
            }
        }
        }

        if (shouldShowSection(
                EnhancementCategory.PRIVACY,
                "privacy", "privacidad", "sensor", "usb", "clipboard", "portapapeles", "power", "bloqueo", "secure", "captura"
            )
        ) {
        item {
            SectionCard(
                title = if (isEs) "Privacidad y protección" else "Privacy & protection",
                icon = Icons.Rounded.Shield,
                tone = SectionTone.PRIMARY
            ) {
                SwitchRow(
                    icon = Icons.Rounded.Security,
                    title = stringResource(R.string.custom_disable_secure_windows_title),
                    summary = stringResource(R.string.custom_disable_secure_windows_summary),
                    checked = disableSecureWin,
                    onCheckedChange = {
                        disableSecureWin = it
                        putSecureBool(context, "disable_secure_windows", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Security,
                    title = stringResource(R.string.custom_sensor_off_title),
                    summary = stringResource(R.string.custom_sensor_off_summary),
                    checked = allSensorsOff,
                    onCheckedChange = {
                        allSensorsOff = it
                        sensorPrivacy?.setAllSensorPrivacy(it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Shield,
                    title = stringResource(R.string.custom_usb_lock_title),
                    summary = stringResource(R.string.custom_usb_lock_summary),
                    checked = usbBlockLocked,
                    onCheckedChange = {
                        usbBlockLocked = it
                        putSecureBool(context, "custom_usb_block_locked", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Lock,
                    title = stringResource(R.string.custom_power_lock_title),
                    summary = stringResource(R.string.custom_power_lock_summary),
                    checked = lockBlockPower,
                    onCheckedChange = {
                        lockBlockPower = it
                        putSecureBool(context, "custom_lockscreen_block_power", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Security,
                    title = stringResource(R.string.custom_clip_notify_title),
                    summary = stringResource(R.string.custom_clip_notify_summary),
                    checked = clipNotify,
                    onCheckedChange = {
                        clipNotify = it
                        putSecureBool(context, "clipboard_show_access_notifications", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Tune,
                    title = stringResource(R.string.custom_show_clipboard_overlay_title),
                    summary = stringResource(R.string.custom_show_clipboard_overlay_summary),
                    checked = showClipboardOverlay,
                    onCheckedChange = {
                        showClipboardOverlay = it
                        putSecureBool(context, "custom_show_clipboard_overlay", it)
                    }
                )
                SectionDivider()
                val clipClearOptions = listOf(0, 30, 60, 120)
                val clipClearIndex = clipClearOptions.indexOf(clipboardAutoClearSec).let { if (it >= 0) it else 0 }
                SegmentedRow(
                    icon = Icons.Rounded.Shield,
                    title = stringResource(R.string.custom_clipboard_auto_clear_title),
                    options = listOf(
                        stringResource(R.string.custom_udfps_ring_off),
                        "30 s",
                        "60 s",
                        "2 min",
                    ),
                    selectedIndex = clipClearIndex,
                    onSelect = { idx ->
                        val sec = clipClearOptions[idx]
                        clipboardAutoClearSec = sec
                        putSecureInt(context, "custom_clipboard_auto_clear_sec", sec)
                    }
                )
            }
        }
        }

        if (shouldShowSection(
                EnhancementCategory.GESTURES,
                "gestos", "gesture", "linterna", "torch", "3 dedos", "screenshot", "captura", "doble toque",
                "pildora", "navbar", "back", "atras", "rotacion", "rotation", "haptic", "vibracion", "brillo", "dim", "proximidad", "colgar",
                "huella", "fingerprint", "quick launch", "inicio rapido", "atajos"
            )
        ) {
        item {
            val udfpsQuickLaunchSupported = remember(context) {
                QuickLaunchHelper.getInstance(context).isUdfpsSupported()
            }
            SectionCard(
                title = if (isEs) "Gestos, pantalla y accesos" else "Gestures, screen & shortcuts",
                icon = Icons.Rounded.Gesture,
                tone = SectionTone.PRIMARY
            ) {
                if (udfpsQuickLaunchSupported) {
                    NavigationRow(
                        icon = Icons.Rounded.Fingerprint,
                        title = stringResource(R.string.quick_launch_title),
                        summary = stringResource(R.string.quick_launch_summary),
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent("android.settings.QUICK_LAUNCH_SETTINGS")
                                        .setPackage(context.packageName)
                                )
                            }
                        }
                    )
                    SectionDivider()
                }
                SwitchRow(
                    icon = Icons.Rounded.Gesture,
                    title = stringResource(R.string.three_finger_gesture),
                    summary = stringResource(R.string.three_finger_gesture_summary),
                    checked = threeFingerScreenshot,
                    onCheckedChange = {
                        threeFingerScreenshot = it
                        putSystemBool(context, Settings.System.THREE_FINGER_GESTURE, it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.PowerSettingsNew,
                    title = stringResource(R.string.custom_dt2s_title),
                    summary = stringResource(R.string.custom_dt2s_summary),
                    checked = doubleTapSleep,
                    onCheckedChange = {
                        doubleTapSleep = it
                        LineageSettings.System.putIntForUser(context.contentResolver, LineageSettings.System.DOUBLE_TAP_SLEEP_GESTURE, if (it) 1 else 0, UserHandle.USER_CURRENT)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.WbSunny,
                    title = stringResource(R.string.custom_power_torch_title),
                    summary = stringResource(R.string.custom_power_torch_summary),
                    checked = powerTorch,
                    onCheckedChange = {
                        powerTorch = it
                        LineageSettings.System.putIntForUser(context.contentResolver, LineageSettings.System.TORCH_LONG_PRESS_POWER_GESTURE, if (it) 1 else 0, UserHandle.USER_CURRENT)
                    }
                )
                AnimatedVisibility(
                    visible = powerTorch,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        val torchTimeoutValues = listOf(0, 60, 300, 600)
                        val torchTimeoutIndex = torchTimeoutValues.indexOf(powerTorchTimeout).let { if (it >= 0) it else 0 }
                        SegmentedRow(
                            icon = Icons.Rounded.Speed,
                            title = stringResource(R.string.custom_power_torch_timeout_title),
                            options = listOf(
                                stringResource(R.string.custom_power_torch_timeout_never),
                                "1 m",
                                "5 m",
                                "10 m",
                            ),
                            selectedIndex = torchTimeoutIndex,
                            onSelect = { idx ->
                                val sec = torchTimeoutValues[idx]
                                powerTorchTimeout = sec
                                putLineageSystemInt(context, LineageSettings.System.TORCH_LONG_PRESS_POWER_TIMEOUT, sec)
                            }
                        )
                    }
                }
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Gesture,
                    title = stringResource(R.string.custom_hide_gesture_pill_title),
                    summary = stringResource(R.string.custom_hide_gesture_pill_summary),
                    checked = hideGesturePill,
                    onCheckedChange = {
                        hideGesturePill = it
                        navBarHint = !it
                        putLineageSystemBool(context, LineageSettings.System.NAVIGATION_BAR_HINT, !it)
                        putSystemBool(context, "navigation_bar_hint", !it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.ArrowBack,
                    title = stringResource(R.string.custom_back_gesture_arrow_title),
                    summary = stringResource(R.string.custom_back_gesture_arrow_summary),
                    checked = backGestureArrow,
                    onCheckedChange = {
                        backGestureArrow = it
                        putSecureBool(context, "back_gesture_arrow", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.PhoneAndroid,
                    title = stringResource(R.string.custom_rotation_button_title),
                    summary = stringResource(R.string.custom_rotation_button_summary),
                    checked = rotationButton,
                    onCheckedChange = {
                        rotationButton = it
                        putSecureBool(context, "custom_rotation_button", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.WbSunny,
                    title = stringResource(R.string.custom_sb_bright_title),
                    summary = stringResource(R.string.custom_sb_bright_summary),
                    checked = sbBrightness,
                    onCheckedChange = {
                        sbBrightness = it
                        LineageSettings.Secure.putIntForUser(context.contentResolver, "status_bar_brightness_control", if (it) 1 else 0, UserHandle.USER_CURRENT)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.VolumeUp,
                    title = stringResource(R.string.custom_vol_skip_title),
                    summary = stringResource(R.string.custom_vol_skip_summary),
                    checked = volMusicSkip,
                    onCheckedChange = {
                        volMusicSkip = it
                        LineageSettings.System.putIntForUser(context.contentResolver, LineageSettings.System.VOLBTN_MUSIC_CONTROLS, if (it) 1 else 0, UserHandle.USER_CURRENT)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.PowerSettingsNew,
                    title = stringResource(R.string.custom_power_end_call_title),
                    summary = stringResource(R.string.custom_power_end_call_summary),
                    checked = powerEndCall,
                    onCheckedChange = {
                        powerEndCall = it
                        putSecureInt(
                            context,
                            Settings.Secure.INCALL_POWER_BUTTON_BEHAVIOR,
                            if (it) Settings.Secure.INCALL_POWER_BUTTON_BEHAVIOR_HANGUP
                            else Settings.Secure.INCALL_POWER_BUTTON_BEHAVIOR_SCREEN_OFF
                        )
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Shield,
                    title = stringResource(R.string.custom_proximity_wake_title),
                    summary = stringResource(R.string.custom_proximity_wake_summary),
                    checked = proximityOnWake,
                    onCheckedChange = {
                        proximityOnWake = it
                        putLineageSystemBool(context, LineageSettings.System.PROXIMITY_ON_WAKE, it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.WbSunny,
                    title = stringResource(R.string.custom_extradim_title),
                    summary = stringResource(R.string.custom_extradim_summary),
                    checked = extraDimOn,
                    onCheckedChange = {
                        extraDimOn = it
                        colorDisplay?.setReduceBrightColorsActivated(it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.VolumeUp,
                    title = stringResource(R.string.custom_screenshot_sound_title),
                    summary = stringResource(R.string.custom_screenshot_sound_summary),
                    checked = screenshotSound,
                    onCheckedChange = {
                        screenshotSound = it
                        putSecureBool(context, "custom_screenshot_sound", it)
                    }
                )
                SectionDivider()
                SliderRow(
                    icon = Icons.Rounded.Gesture,
                    title = stringResource(R.string.custom_back_left_title),
                    value = backScaleLeft,
                    valueRange = 0.5f..2.0f,
                    step = 0,
                    valueLabel = String.format(Locale.US, "%.1fx", backScaleLeft),
                    onValueChange = {
                        backScaleLeft = it
                        Settings.Secure.putFloatForUser(context.contentResolver, "back_gesture_inset_scale_left", it, UserHandle.USER_CURRENT)
                    }
                )
                SectionDivider()
                SliderRow(
                    icon = Icons.Rounded.Gesture,
                    title = stringResource(R.string.custom_back_right_title),
                    value = backScaleRight,
                    valueRange = 0.5f..2.0f,
                    step = 0,
                    valueLabel = String.format(Locale.US, "%.1fx", backScaleRight),
                    onValueChange = {
                        backScaleRight = it
                        Settings.Secure.putFloatForUser(context.contentResolver, "back_gesture_inset_scale_right", it, UserHandle.USER_CURRENT)
                    }
                )
                SectionDivider()
                SliderRow(
                    icon = Icons.Rounded.Vibration,
                    title = stringResource(R.string.custom_haptic_title),
                    value = hapticLevel.toFloat(),
                    valueRange = 0f..3f,
                    step = 1,
                    valueLabel = listOf(stringResource(R.string.custom_off), stringResource(R.string.custom_haptic_light), stringResource(R.string.custom_haptic_medium), stringResource(R.string.custom_haptic_strong))[hapticLevel],
                    onValueChange = {
                        hapticLevel = it.toInt()
                        putSystemInt(context, "haptic_feedback_intensity", hapticLevel)
                        putSystemInt(context, "hardware_haptic_feedback_intensity", hapticLevel)
                    }
                )
            }
        }
        }

        if (shouldShowSection(
                EnhancementCategory.NOTIFICATIONS,
                "notif", "notificaciones", "headsup", "flotante", "compact", "boring", "opacidad", "alpha",
                "transparencia", "kill", "cerrar", "spam", "cooldown", "musica", "duck", "flip", "dnd", "molestar", "toast",
                "gota", "liquid", "drop", "animacion", "splash", "glossy"
            )
        ) {
        item {
            SectionCard(
                title = if (isEs) "Notificaciones y alertas" else "Notifications & alerts",
                icon = Icons.Rounded.Notifications,
                tone = SectionTone.SECONDARY
            ) {
                SwitchRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = if (isEs) "Animación gota líquida (Heads-Up)" else "Liquid drop Heads-Up animation",
                    summary = if (isEs) "Despliega las notificaciones flotantes como una gota líquida desde la parte superior"
                    else "Reveal heads-up notifications with a fluid liquid drop animation",
                    checked = liquidDropHun,
                    onCheckedChange = {
                        liquidDropHun = it
                        putSecureBool(context, "mist_heads_up_drop_enabled", it)
                    }
                )
                AnimatedVisibility(
                    visible = liquidDropHun,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        SegmentedRow(
                            icon = Icons.Rounded.Palette,
                            title = if (isEs) "Estilo de gota" else "Drop style",
                            options = if (isEs) listOf("Clásico", "Brillo", "Blur") else listOf("Classic", "Glossy", "Blur"),
                            selectedIndex = liquidDropStyle,
                            onSelect = { idx ->
                                liquidDropStyle = idx
                                putSecureInt(context, "mist_heads_up_drop_style", idx)
                            }
                        )
                        SectionDivider()
                        val originMap = listOf(0, 1, 4, 3, 5)
                        val originIdx = originMap.indexOf(liquidDropOrigin).coerceAtLeast(0)
                        SegmentedRow(
                            icon = Icons.Rounded.Tune,
                            title = if (isEs) "Origen de la gota" else "Drop origin",
                            options = if (isEs) listOf("Auto", "Cámara", "Centro", "Izq.", "Der.")
                            else listOf("Auto", "Cutout", "Center", "Left", "Right"),
                            selectedIndex = originIdx,
                            onSelect = { idx ->
                                val v = originMap[idx]
                                liquidDropOrigin = v
                                putSecureInt(context, "mist_heads_up_drop_origin", v)
                            }
                        )
                        SectionDivider()
                        SliderRow(
                            icon = Icons.Rounded.Speed,
                            title = if (isEs) "Velocidad de gota" else "Drop speed",
                            value = liquidDropSpeed.toFloat(),
                            valueRange = 25f..200f,
                            step = 5,
                            valueLabel = "$liquidDropSpeed%",
                            onValueChange = {
                                val v = ((it / 5f).toInt() * 5).coerceIn(25, 200)
                                liquidDropSpeed = v
                                putSecureInt(context, "mist_heads_up_drop_speed", v)
                            }
                        )
                        SectionDivider()
                        SwitchRow(
                            icon = Icons.Rounded.DynamicFeed,
                            title = if (isEs) "Animación de salida en gota" else "Liquid drop exit animation",
                            summary = if (isEs) "Recoge la notificación flotante de vuelta hacia el origen al desaparecer"
                            else "Retract heads-up notifications back into the origin on dismiss",
                            checked = liquidDropExit,
                            onCheckedChange = {
                                liquidDropExit = it
                                putSecureBool(context, "mist_heads_up_drop_exit", it)
                            }
                        )
                    }
                }
                SectionDivider()
                val headsUpCooldownOptions = listOf(0, 10, 30, 60)
                val headsUpCooldownIndex = headsUpCooldownOptions.indexOf(headsUpCooldownSec).let { if (it >= 0) it else 0 }
                SegmentedRow(
                    icon = Icons.Rounded.DynamicFeed,
                    title = stringResource(R.string.custom_headsup_cooldown_title),
                    options = listOf(
                        stringResource(R.string.custom_udfps_ring_off),
                        "10 s",
                        "30 s",
                        "60 s",
                    ),
                    selectedIndex = headsUpCooldownIndex,
                    onSelect = { idx ->
                        val sec = headsUpCooldownOptions[idx]
                        headsUpCooldownSec = sec
                        putSecureInt(context, "custom_headsup_cooldown_sec", sec)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Shield,
                    title = stringResource(R.string.custom_headsup_landscape_title),
                    summary = stringResource(R.string.custom_headsup_landscape_summary),
                    checked = headsUpBlockLandscape,
                    onCheckedChange = {
                        headsUpBlockLandscape = it
                        putSecureBool(context, "custom_headsup_block_landscape", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.BlurOn,
                    title = stringResource(R.string.custom_notif_translucency_title),
                    summary = stringResource(R.string.custom_notif_translucency_summary),
                    checked = notifRowTranslucency,
                    onCheckedChange = {
                        notifRowTranslucency = it
                        putSecureBool(context, "notification_row_transparency", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.DynamicFeed,
                    title = stringResource(R.string.custom_less_boring_headsup_title),
                    summary = stringResource(R.string.custom_less_boring_headsup_summary),
                    checked = lessBoringHeadsUp,
                    onCheckedChange = {
                        lessBoringHeadsUp = it
                        putSecureBool(context, "custom_less_boring_heads_up", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Tune,
                    title = stringResource(R.string.custom_compact_headsup_title),
                    summary = stringResource(R.string.custom_compact_headsup_summary),
                    checked = compactHeadsUp,
                    onCheckedChange = {
                        compactHeadsUp = it
                        putSecureBool(context, "custom_compact_heads_up", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.VolumeUp,
                    title = stringResource(R.string.custom_notif_screen_on_title),
                    summary = stringResource(R.string.custom_notif_screen_on_summary),
                    checked = notifSoundVibScreenOn,
                    onCheckedChange = {
                        notifSoundVibScreenOn = it
                        putSecureBool(context, "custom_notif_sound_vib_screen_on", it)
                    }
                )
                SectionDivider()
                val notifCooldownOptions = listOf(0, 10, 30, 60)
                val notifCooldownIdx = notifCooldownOptions.indexOf(notifCooldownSec).let { if (it >= 0) it else 0 }
                SegmentedRow(
                    icon = Icons.Rounded.VolumeUp,
                    title = stringResource(R.string.custom_notif_cooldown_title),
                    options = listOf(
                        stringResource(R.string.custom_udfps_ring_off),
                        "10 s",
                        "30 s",
                        "60 s",
                    ),
                    selectedIndex = notifCooldownIdx,
                    onSelect = { idx ->
                        val sec = notifCooldownOptions[idx]
                        notifCooldownSec = sec
                        putSecureInt(context, "custom_notif_sound_cooldown_sec", sec)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.PowerSettingsNew,
                    title = stringResource(R.string.custom_notif_kill_app_title),
                    summary = stringResource(R.string.custom_notif_kill_app_summary),
                    checked = notifKillApp,
                    onCheckedChange = {
                        notifKillApp = it
                        putSecureBool(context, "custom_notif_guts_kill_app", it)
                    }
                )
                SectionDivider()
                SliderRow(
                    icon = Icons.Rounded.BlurOn,
                    title = stringResource(R.string.custom_notif_alpha_shade_title),
                    value = notifAlphaShade.toFloat(),
                    valueRange = 30f..100f,
                    step = 5,
                    valueLabel = "${notifAlphaShade}%",
                    onValueChange = {
                        val v = ((it / 5f).toInt() * 5).coerceIn(30, 100)
                        notifAlphaShade = v
                        putSecureInt(context, "custom_notif_row_alpha", v)
                    }
                )
                SectionDivider()
                SliderRow(
                    icon = Icons.Rounded.BlurOn,
                    title = stringResource(R.string.custom_notif_alpha_lock_title),
                    value = notifAlphaLock.toFloat(),
                    valueRange = 30f..100f,
                    step = 5,
                    valueLabel = "${notifAlphaLock}%",
                    onValueChange = {
                        val v = ((it / 5f).toInt() * 5).coerceIn(30, 100)
                        notifAlphaLock = v
                        putSecureInt(context, "custom_notif_row_alpha_lockscreen", v)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.MusicNote,
                    title = stringResource(R.string.custom_no_media_ducking_title),
                    summary = stringResource(R.string.custom_no_media_ducking_summary),
                    checked = noMediaDucking,
                    onCheckedChange = {
                        noMediaDucking = it
                        LineageSettings.Global.putInt(
                            context.contentResolver,
                            LineageSettings.Global.ZEN_DISABLE_DUCKING_DURING_MEDIA_PLAYBACK,
                            if (it) 1 else 0
                        )
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.PhoneAndroid,
                    title = stringResource(R.string.custom_flip_to_dnd_title),
                    summary = stringResource(R.string.custom_flip_to_dnd_summary),
                    checked = flipToDnd,
                    onCheckedChange = {
                        flipToDnd = it
                        putSecureBool(context, "custom_flip_to_dnd", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = stringResource(R.string.custom_toast_app_icon_title),
                    summary = stringResource(R.string.custom_toast_app_icon_summary),
                    checked = toastAppIcon,
                    onCheckedChange = {
                        toastAppIcon = it
                        putSecureBool(context, "custom_toast_app_icon", it)
                    }
                )
            }
        }
        }

        if (shouldShowSection(
                EnhancementCategory.SYSTEM,
                "system", "sistema", "thermal", "carga", "charging",
                "autostart", "gamemode", "audio", "doze", "bluetooth", "hotspot", "monet", "chroma",
                "crt", "scale", "apagado", "screen", "themed", "iconos", "anim", "velocidad",
                "llamada", "call", "vibrar", "flash", "reboot", "reinicio", "recovery", "60hz", "bateria",
                "optimiz", "dexopt", "zram", "cache", "engine", "motor", "mantenimiento"
            )
        ) {
        item {
            SectionCard(
                title = stringResource(R.string.custom_system_tweaks_category),
                icon = Icons.Rounded.Speed,
                tone = SectionTone.PRIMARY
            ) {
                NavigationRow(
                    icon = Icons.Rounded.SportsEsports,
                    title = stringResource(R.string.custom_gamemode_title),
                    summary = stringResource(R.string.custom_gamemode_row_summary),
                    onClick = {
                        onLaunchSubSetting("com.android.settings.custom.gamemode.GameModeSettings", R.string.custom_gamemode_title)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.SportsEsports,
                    title = "GameSpace",
                    summary = if (isEs) "Panel flotante de juegos, Danmaku y bloqueo de tasa de refresco (Hz)"
                    else "Floating game dashboard, Danmaku notifications & refresh rate lock",
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_MAIN).apply {
                                    component = ComponentName(
                                        "io.chaldeaprjkt.gamespace",
                                        "io.chaldeaprjkt.gamespace.settings.SettingsActivity"
                                    )
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        }
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.TouchApp,
                    title = if (isEs) "Toque rápido (Quick Tap)" else "Quick Tap (Columbus)",
                    summary = if (isEs) "Asigna acciones al doble toque en la parte trasera del teléfono"
                    else "Double-tap the back of your phone for quick actions",
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_MAIN).apply {
                                    component = ComponentName(
                                        "org.protonaosp.columbus",
                                        "org.protonaosp.columbus.settings.SettingsActivity"
                                    )
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        }
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Tune,
                    title = stringResource(R.string.custom_thermal_row_title),
                    summary = stringResource(R.string.custom_thermal_row_summary),
                    onClick = {
                        onLaunchSubSetting("com.android.settings.custom.thermal.ThermalProfilesSettings", R.string.custom_thermal_row_title)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = stringResource(R.string.custom_charging_control_title),
                    summary = stringResource(R.string.custom_charging_control_summary),
                    onClick = { onLaunchLineagePart("charging_control") }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Bolt,
                    title = stringResource(R.string.power_insight_title),
                    summary = stringResource(R.string.power_insight_summary),
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent().setClassName(
                                    context.packageName,
                                    "com.android.settings.fuelgauge.powerinsight.PowerInsightActivity"
                                )
                            )
                        }
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Speed,
                    title = stringResource(R.string.custom_optimization_engine_title),
                    summary = stringResource(R.string.custom_optimization_engine_summary),
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_MAIN).apply {
                                    component = ComponentName(
                                        "com.lunaris.optimizer",
                                        "com.lunaris.optimizer.MainActivity"
                                    )
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        }
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Refresh,
                    title = stringResource(R.string.custom_app_auto_row_title),
                    summary = stringResource(R.string.custom_app_auto_row_summary),
                    onClick = {
                        onLaunchSubSetting("com.android.settings.custom.automation.AppAutomationSettings", R.string.custom_app_auto_title)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.PowerSettingsNew,
                    title = stringResource(R.string.custom_autostart_row_title),
                    summary = stringResource(R.string.custom_autostart_row_summary),
                    onClick = {
                        onLaunchSubSetting("com.android.settings.custom.autostart.AutostartSettings", R.string.custom_autostart_title)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.VolumeUp,
                    title = stringResource(R.string.custom_appvol_row_title),
                    summary = stringResource(R.string.custom_appvol_row_summary),
                    onClick = {
                        onLaunchSubSetting("com.android.settings.custom.audio.AppVolumeSettings", R.string.custom_appvol_title)
                    }
                )
                SectionDivider()
                SegmentedRow(
                    icon = Icons.Rounded.Bolt,
                    title = stringResource(R.string.custom_flash_call_title),
                    options = listOf(
                        stringResource(R.string.custom_udfps_ring_off),
                        stringResource(R.string.custom_flash_call_ringer),
                        stringResource(R.string.custom_flash_call_silent),
                        stringResource(R.string.custom_flash_call_always),
                    ),
                    selectedIndex = flashCallMode,
                    onSelect = { idx ->
                        flashCallMode = idx
                        putSecureInt(context, "custom_flash_on_call_mode", idx)
                    }
                )
                AnimatedVisibility(
                    visible = flashCallMode != 0,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        SwitchRow(
                            icon = Icons.Rounded.Shield,
                            title = stringResource(R.string.custom_flash_call_ignore_dnd_title),
                            summary = stringResource(R.string.custom_flash_call_ignore_dnd_summary),
                            checked = flashCallIgnoreDnd,
                            onCheckedChange = {
                                flashCallIgnoreDnd = it
                                putSecureBool(context, "custom_flash_on_call_ignore_dnd", it)
                            }
                        )
                        SectionDivider()
                        SliderRow(
                            icon = Icons.Rounded.Speed,
                            title = stringResource(R.string.custom_flash_call_rate_title),
                            value = flashCallRate.toFloat(),
                            valueRange = 1f..5f,
                            step = 1,
                            valueLabel = "$flashCallRate Hz",
                            onValueChange = {
                                val v = it.toInt().coerceIn(1, 5)
                                flashCallRate = v
                                putSecureInt(context, "custom_flash_on_call_rate", v)
                            }
                        )
                    }
                }
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = stringResource(R.string.custom_wake_on_plug_title),
                    summary = stringResource(R.string.custom_wake_on_plug_summary),
                    checked = wakeOnPlug,
                    onCheckedChange = {
                        wakeOnPlug = it
                        LineageSettings.Global.putInt(
                            context.contentResolver,
                            LineageSettings.Global.WAKE_WHEN_PLUGGED_OR_UNPLUGGED,
                            if (it) 1 else 0
                        )
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.PowerSettingsNew,
                    title = stringResource(R.string.custom_advanced_reboot_title),
                    summary = stringResource(R.string.custom_advanced_reboot_summary),
                    checked = advancedReboot,
                    onCheckedChange = {
                        advancedReboot = it
                        putLineageSecureBool(context, LineageSettings.Secure.ADVANCED_REBOOT, it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Bolt,
                    title = stringResource(R.string.custom_doze_title),
                    summary = stringResource(R.string.custom_doze_summary),
                    checked = aggressiveDoze,
                    onCheckedChange = {
                        aggressiveDoze = it
                        putSecureBool(context, "custom_aggressive_doze", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Speed,
                    title = stringResource(R.string.battery_saver_refresh_rate_title),
                    summary = stringResource(R.string.battery_saver_refresh_rate_summary),
                    checked = batterySaver60Hz,
                    onCheckedChange = {
                        batterySaver60Hz = it
                        putSystemBool(context, "low_power_refresh_rate", it)
                    }
                )
                SectionDivider()
                SliderRow(
                    icon = Icons.Rounded.Tune,
                    title = stringResource(R.string.custom_bt_timeout_title),
                    value = btTimeout.toFloat(),
                    valueRange = 0f..30f,
                    step = 5,
                    valueLabel = if (btTimeout == 0) stringResource(R.string.custom_never) else "$btTimeout min",
                    onValueChange = {
                        btTimeout = it.toInt()
                        putSecureInt(context, "custom_bt_off_timeout_min", btTimeout)
                    }
                )
                SectionDivider()
                SliderRow(
                    icon = Icons.Rounded.Wifi,
                    title = stringResource(R.string.custom_hotspot_timeout_title),
                    value = hotspotTimeout.toFloat(),
                    valueRange = 0f..30f,
                    step = 5,
                    valueLabel = if (hotspotTimeout == 0) stringResource(R.string.custom_never) else "$hotspotTimeout min",
                    onValueChange = {
                        hotspotTimeout = it.toInt()
                        putSecureInt(context, "custom_hotspot_off_timeout_min", hotspotTimeout)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = stringResource(R.string.custom_battery_telemetry_title),
                    summary = batteryStats,
                    onClick = { onLaunchLineagePart("charging_control") }
                )
                SectionDivider()
                SliderRow(
                    icon = Icons.Rounded.Palette,
                    title = stringResource(R.string.custom_monet_chroma_title),
                    value = monetChroma.toFloat(),
                    valueRange = 50f..200f,
                    step = 5,
                    valueLabel = "$monetChroma%",
                    onValueChange = {
                        val v = it.toInt().coerceIn(50, 200)
                        monetChroma = v
                        putSecureInt(context, "custom_monet_chroma_factor", v)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.PowerSettingsNew,
                    title = if (isEs) "Animación de apagado de pantalla" else "Screen-off animation",
                    summary = screenOffAnimSummary,
                    onClick = { activeDialog = ActiveDialog.SCREEN_OFF_ANIM }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Palette,
                    title = stringResource(R.string.custom_force_themed_icons_title),
                    summary = stringResource(R.string.custom_force_themed_icons_summary),
                    checked = forceThemedIcons,
                    onCheckedChange = {
                        forceThemedIcons = it
                        putSecureBool(context, "custom_force_themed_icons", it)
                    }
                )
                SectionDivider()
                val animScales = listOf(0f, 0.5f, 0.75f, 1.0f)
                val animScaleIdx = animScales.indices.minByOrNull { kotlin.math.abs(animScales[it] - animScale) } ?: 3
                SegmentedRow(
                    icon = Icons.Rounded.Speed,
                    title = stringResource(R.string.custom_anim_scale_title),
                    options = listOf(
                        stringResource(R.string.custom_udfps_ring_off),
                        "0.5x",
                        "0.75x",
                        "1.0x",
                    ),
                    selectedIndex = animScaleIdx,
                    onSelect = { idx ->
                        val v = animScales[idx]
                        animScale = v
                        Settings.Global.putFloat(context.contentResolver, Settings.Global.WINDOW_ANIMATION_SCALE, v)
                        Settings.Global.putFloat(context.contentResolver, Settings.Global.TRANSITION_ANIMATION_SCALE, v)
                        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, v)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Vibration,
                    title = stringResource(R.string.custom_incall_vibrate_connect_title),
                    summary = stringResource(R.string.custom_incall_vibrate_connect_summary),
                    checked = incallVibConnect,
                    onCheckedChange = {
                        incallVibConnect = it
                        putSecureBool(context, "custom_incall_vibrate_connect", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Vibration,
                    title = stringResource(R.string.custom_incall_vibrate_disconnect_title),
                    summary = stringResource(R.string.custom_incall_vibrate_disconnect_summary),
                    checked = incallVibDisconnect,
                    onCheckedChange = {
                        incallVibDisconnect = it
                        putSecureBool(context, "custom_incall_vibrate_disconnect", it)
                    }
                )
            }
        }
        }

        if (isDashboardHome) {
        item {
            SectionCard(
                title = stringResource(R.string.custom_about_category),
                icon = Icons.Rounded.AutoAwesome,
                tone = SectionTone.SECONDARY
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.custom_credits_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.custom_credits_summary),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        }
    }

    when (activeDialog) {
        ActiveDialog.BATTERY_PERCENT -> {
            SingleChoiceListDialog(
                title = stringResource(R.string.custom_battery_percent_title),
                entries = batteryPercentEntries,
                values = batteryPercentValues,
                selectedValue = batteryPercent,
                onSelect = {
                    batteryPercent = it
                    putSystemInt(context, "status_bar_show_battery_percent", it.toIntOrNull() ?: 0)
                    activeDialog = ActiveDialog.NONE
                },
                onDismiss = { activeDialog = ActiveDialog.NONE }
            )
        }
        ActiveDialog.VOLUME_STYLE -> {
            SingleChoiceListDialog(
                title = stringResource(R.string.custom_volume_style_title),
                entries = volumeEntries,
                values = volumeValues,
                selectedValue = volumeStyle,
                onSelect = {
                    volumeStyle = it
                    putSystemString(context, "custom_volume_styles", it)
                    activeDialog = ActiveDialog.NONE
                },
                onDismiss = { activeDialog = ActiveDialog.NONE }
            )
        }
        ActiveDialog.FP_ICON -> {
            SingleChoiceListDialog(
                title = stringResource(R.string.custom_fp_icon_title),
                entries = fpEntries,
                values = fpValues,
                selectedValue = fpIcon,
                onSelect = {
                    fpIcon = it
                    putSystemString(context, "custom_fp_icon", it)
                    activeDialog = ActiveDialog.NONE
                },
                onDismiss = { activeDialog = ActiveDialog.NONE }
            )
        }
        ActiveDialog.SIGNAL_ICON -> {
            OverlayChoiceDialog(
                context = context,
                category = "android.theme.customization.signal_icon",
                title = stringResource(R.string.custom_signal_icons_title),
                defaultLabelRes = R.string.custom_iconpack_default,
                onDismiss = { activeDialog = ActiveDialog.NONE },
                onApplied = {
                    overlayRefreshTick++
                    activeDialog = ActiveDialog.NONE
                }
            )
        }
        ActiveDialog.WIFI_ICON -> {
            OverlayChoiceDialog(
                context = context,
                category = "android.theme.customization.wifi_icon",
                title = stringResource(R.string.custom_wifi_icons_title),
                defaultLabelRes = R.string.custom_iconpack_default,
                onDismiss = { activeDialog = ActiveDialog.NONE },
                onApplied = {
                    overlayRefreshTick++
                    activeDialog = ActiveDialog.NONE
                }
            )
        }
        ActiveDialog.BATTERY_STYLE -> {
            OverlayChoiceDialog(
                context = context,
                category = "android.theme.customization.battery_style",
                title = stringResource(R.string.custom_battery_style_title),
                defaultLabelRes = R.string.custom_battery_style_default,
                onDismiss = { activeDialog = ActiveDialog.NONE },
                onApplied = {
                    overlayRefreshTick++
                    activeDialog = ActiveDialog.NONE
                }
            )
        }
        ActiveDialog.DYNAMIC_BAR_EVENTS -> {
            DynamicBarEventsDialog(
                context = context,
                onDismiss = { activeDialog = ActiveDialog.NONE }
            )
        }
        ActiveDialog.STATUS_BAR_ICONS -> {
            StatusBarIconTunerDialog(
                context = context,
                isEs = isEs,
                onDismiss = { activeDialog = ActiveDialog.NONE }
            )
        }
        ActiveDialog.QS_TILE_ANIM -> {
            SingleChoiceListDialog(
                title = stringResource(R.string.custom_qs_tile_anim_style_title),
                entries = qsTileAnimEntries,
                values = qsTileAnimValues,
                selectedValue = qsTileAnimStyle,
                onSelect = {
                    qsTileAnimStyle = it
                    putSecureInt(context, "custom_qs_tile_anim_style", it.toIntOrNull() ?: 0)
                    activeDialog = ActiveDialog.NONE
                },
                onDismiss = { activeDialog = ActiveDialog.NONE }
            )
        }
        ActiveDialog.QS_BRIGHTNESS_SHOW -> {
            SingleChoiceListDialog(
                title = stringResource(R.string.custom_qs_show_brightness_title),
                entries = qsBrightnessShowEntries,
                values = qsBrightnessShowValues,
                selectedValue = qsShowBrightness,
                onSelect = {
                    qsShowBrightness = it
                    putLineageSecureInt(context, LineageSettings.Secure.QS_SHOW_BRIGHTNESS_SLIDER, it.toIntOrNull() ?: 1)
                    activeDialog = ActiveDialog.NONE
                },
                onDismiss = { activeDialog = ActiveDialog.NONE }
            )
        }
        ActiveDialog.QS_BRIGHTNESS_POS -> {
            SingleChoiceListDialog(
                title = stringResource(R.string.custom_qs_brightness_position_title),
                entries = qsBrightnessPosEntries,
                values = qsBrightnessPosValues,
                selectedValue = qsBrightnessPos,
                onSelect = {
                    qsBrightnessPos = it
                    putLineageSecureInt(context, LineageSettings.Secure.QS_BRIGHTNESS_SLIDER_POSITION, it.toIntOrNull() ?: 0)
                    activeDialog = ActiveDialog.NONE
                },
                onDismiss = { activeDialog = ActiveDialog.NONE }
            )
        }
        ActiveDialog.QS_COLUMNS -> {
            SingleChoiceListDialog(
                title = stringResource(R.string.custom_qs_columns_title),
                entries = qsColumnsEntries,
                values = qsColumnsValues,
                selectedValue = qsColumns,
                onSelect = {
                    qsColumns = it
                    putSecureInt(context, "custom_qs_columns", it.toIntOrNull() ?: 0)
                    activeDialog = ActiveDialog.NONE
                },
                onDismiss = { activeDialog = ActiveDialog.NONE }
            )
        }
        ActiveDialog.QS_TILE_SHAPE -> {
            SingleChoiceListDialog(
                title = stringResource(R.string.custom_qs_tile_shape_title),
                entries = qsTileShapeEntries,
                values = qsTileShapeValues,
                selectedValue = qsTileShape,
                onSelect = {
                    qsTileShape = it
                    putSecureInt(context, "custom_qs_tile_shape", it.toIntOrNull() ?: 0)
                    activeDialog = ActiveDialog.NONE
                },
                onDismiss = { activeDialog = ActiveDialog.NONE }
            )
        }
        ActiveDialog.QS_HEADER_PACK -> {
            SingleChoiceListDialog(
                title = stringResource(R.string.custom_qs_header_pack_title),
                entries = qsHeaderPacks.first,
                values = qsHeaderPacks.second,
                selectedValue = qsDaylightHeaderPack,
                onSelect = { selectedPack ->
                    qsDaylightHeaderPack = selectedPack
                    qsCustomHeaderProvider = "daylight"
                    putSystemString(context, "status_bar_daylight_header_pack", selectedPack)
                    putSystemString(context, "status_bar_custom_header_provider", "daylight")
                    activeDialog = ActiveDialog.NONE
                },
                onDismiss = { activeDialog = ActiveDialog.NONE }
            )
        }
        ActiveDialog.SCREEN_OFF_ANIM -> {
            SingleChoiceListDialog(
                title = if (isEs) "Animación de apagado de pantalla" else "Screen-off animation",
                entries = screenOffAnimEntries,
                values = screenOffAnimValues,
                selectedValue = screenOffAnim.toString(),
                onSelect = {
                    val v = (it.toIntOrNull() ?: 0).coerceIn(0, 16)
                    screenOffAnim = v
                    putSystemInt(context, "screen_off_animation", v)
                    activeDialog = ActiveDialog.NONE
                },
                onDismiss = { activeDialog = ActiveDialog.NONE }
            )
        }
        ActiveDialog.NONE -> Unit
    }
}

private data class FreeFlowListItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val circleColor: Color,
    val onClick: () -> Unit
)

@Composable
private fun FreeFlowHeroCard() {
    val animate = remember { ValueAnimator.areAnimatorsEnabled() }
    val badgeScale = remember { Animatable(if (animate) 0.4f else 1f) }
    val badgeRotation = remember { Animatable(if (animate) -90f else 0f) }
    val badgeAlpha = remember { Animatable(if (animate) 0f else 1f) }

    LaunchedEffect(Unit) {
        if (!animate) return@LaunchedEffect
        val spec = spring<Float>(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        )
        launch { badgeScale.animateTo(1f, spec) }
        launch { badgeRotation.animateTo(0f, spec) }
        launch { badgeAlpha.animateTo(1f, spec) }
    }

    val badgeColor = MaterialTheme.colorScheme.primary
    val onBadgeColor = MaterialTheme.colorScheme.onPrimary

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(184.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(148.dp)
                .align(Alignment.CenterEnd)
                .offset(x = 22.dp)
                .graphicsLayer {
                    scaleX = badgeScale.value
                    scaleY = badgeScale.value
                    rotationZ = badgeRotation.value
                    alpha = badgeAlpha.value
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val points = 144
                val path = Path()
                val cx = size.width / 2f
                val cy = size.height / 2f
                val half = minOf(size.width, size.height) / 2f
                for (i in 0 until points) {
                    val a = 2.0 * PI * i / points
                    val r = half * (0.915 + 0.085 * cos(9.0 * a)).toFloat()
                    val x = cx + (r * cos(a)).toFloat()
                    val y = cy + (r * sin(a)).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                drawPath(path = path, color = badgeColor)
            }
            Icon(
                painter = painterResource(R.drawable.ic_settings_custom_expressive),
                contentDescription = null,
                tint = onBadgeColor,
                modifier = Modifier.size(46.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 24.dp, top = 22.dp, end = 140.dp, bottom = 22.dp)
        ) {
            Text(
                text = stringResource(R.string.ff_hero_customise),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = stringResource(R.string.ff_mistify),
                fontSize = 36.sp,
                lineHeight = 40.sp,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.ff_hero_mistify_desc),
                fontSize = 14.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

@Composable
private fun FreeFlowGroupedSection(items: List<FreeFlowListItem>) {
    val haptic = LocalHapticFeedback.current
    val rowBg = if (isSystemInDarkTheme()) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surfaceBright
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items.forEachIndexed { index, item ->
            val top = if (index == 0) 26.dp else 4.dp
            val bottom = if (index == items.lastIndex) 26.dp else 4.dp
            val shape = RoundedCornerShape(
                topStart = top,
                topEnd = top,
                bottomStart = bottom,
                bottomEnd = bottom
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 80.dp)
                    .clip(shape)
                    .background(rowBg)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        item.onClick()
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(item.circleColor)
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.subtitle.isNotEmpty()) {
                        Text(
                            text = item.subtitle,
                            fontSize = 14.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BentoCategoryCard(
    category: EnhancementCategory,
    isEs: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val (badgeBg, badgeFg) = when (category.tone) {
        SectionTone.PRIMARY -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        SectionTone.SECONDARY -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        SectionTone.TERTIARY -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    }
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f)),
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(badgeBg)
                ) {
                    Icon(
                        imageVector = category.icon,
                        contentDescription = null,
                        tint = badgeFg,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isEs) category.labelEs else category.labelEn,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isEs) category.descEs else category.descEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun QuickShortcutChip(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.10f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun sectionIconColors(): Pair<Color, Color> = when (LocalSectionTone.current) {
    SectionTone.PRIMARY -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    SectionTone.SECONDARY -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    SectionTone.TERTIARY -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
}

@Composable
private fun SectionCard(
    title: String,
    icon: ImageVector? = null,
    tone: SectionTone = SectionTone.SECONDARY,
    content: @Composable ColumnScope.() -> Unit
) {
    val headerTint = when (tone) {
        SectionTone.PRIMARY -> MaterialTheme.colorScheme.primary
        SectionTone.SECONDARY -> MaterialTheme.colorScheme.secondary
        SectionTone.TERTIARY -> MaterialTheme.colorScheme.tertiary
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = headerTint,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = headerTint
            )
        }
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            CompositionLocalProvider(LocalSectionTone provides tone) {
                Column(modifier = Modifier.fillMaxWidth(), content = content)
            }
        }
    }
}

@Composable
private fun SectionDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f)
    )
}

@Composable
private fun SwitchRow(
    icon: ImageVector,
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val (badgeBg, badgeFg) = sectionIconColors()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            }
            .padding(horizontal = 16.dp, vertical = 13.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(badgeBg)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = badgeFg,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(it)
            }
        )
    }
}

@Composable
private fun SegmentedRow(
    icon: ImageVector,
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val (badgeBg, badgeFg) = sectionIconColors()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeBg)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = badgeFg,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth()
        ) {
            options.forEachIndexed { index, label ->
                SegmentedButton(
                    selected = index == selectedIndex,
                    onClick = {
                        if (index != selectedIndex) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(index)
                        }
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                    label = {
                        Text(
                            text = label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun SliderRow(
    icon: ImageVector,
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    step: Int,
    valueLabel: String,
    onValueChange: (Float) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val (badgeBg, badgeFg) = sectionIconColors()
    val steps = if (step > 0) {
        (((valueRange.endInclusive - valueRange.start) / step).toInt() - 1).coerceAtLeast(0)
    } else {
        0
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeBg)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = badgeFg,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(badgeBg.copy(alpha = 0.78f))
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    text = valueLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = badgeFg
                )
            }
        }
        Slider(
            value = value,
            onValueChange = { next ->
                if (step > 0 && next.toInt() != value.toInt()) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onValueChange(next)
            },
            valueRange = valueRange,
            steps = steps,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
        )
    }
}

@Composable
private fun NavigationRow(
    icon: ImageVector,
    title: String,
    summary: String,
    onClick: () -> Unit
) {
    val (badgeBg, badgeFg) = sectionIconColors()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(badgeBg)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = badgeFg,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            if (summary.isNotEmpty()) {
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SingleChoiceListDialog(
    title: String,
    entries: Array<String>,
    values: Array<String>,
    selectedValue: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                entries.forEachIndexed { index, label ->
                    val value = values.getOrNull(index) ?: return@forEachIndexed
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(value) }
                            .padding(vertical = 8.dp)
                    ) {
                        RadioButton(
                            selected = value == selectedValue,
                            onClick = { onSelect(value) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(android.R.string.cancel))
            }
        }
    )
}

@Composable
private fun OverlayChoiceDialog(
    context: Context,
    category: String,
    title: String,
    defaultLabelRes: Int,
    onDismiss: () -> Unit,
    onApplied: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val items = remember(category) { getOverlayItems(context, category, defaultLabelRes) }
    val currentSelected = remember(category) { getSelectedOverlayPkg(context, category) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                items.forEach { (label, pkg) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) {
                                        applyOverlayPkg(category, pkg)
                                    }
                                    if (!ok) {
                                        Toast.makeText(
                                            context,
                                            R.string.overlay_toast_failed_to_apply,
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                    onApplied()
                                }
                            }
                            .padding(vertical = 8.dp)
                    ) {
                        RadioButton(
                            selected = pkg == currentSelected,
                            onClick = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(android.R.string.cancel))
            }
        }
    )
}

@Composable
private fun DynamicBarEventsDialog(
    context: Context,
    onDismiss: () -> Unit
) {
    val events = listOf(
        Triple("ax_dynamic_bar_event_media", R.string.custom_dbe_media_title, true),
        Triple("ax_dynamic_bar_event_call", R.string.custom_dbe_call_title, true),
        Triple("ax_dynamic_bar_event_promoted_ongoing", R.string.custom_dbe_promoted_ongoing_title, true),
        Triple("ax_dynamic_bar_event_timer", R.string.custom_dbe_timer_title, true),
        Triple("ax_dynamic_bar_event_stopwatch", R.string.custom_dbe_stopwatch_title, true),
        Triple("ax_dynamic_bar_event_audio_recording", R.string.custom_dbe_audio_recording_title, true),
        Triple("ax_dynamic_bar_event_aosp_chip", R.string.custom_dbe_aosp_chip_title, true),
        Triple("ax_dynamic_bar_event_notification", R.string.custom_dbe_notification_title, false),
        Triple("ax_dynamic_bar_event_charging", R.string.custom_dbe_charging_title, false),
        Triple("ax_dynamic_bar_event_bluetooth", R.string.custom_dbe_bluetooth_title, false),
        Triple("ax_dynamic_bar_event_alarm", R.string.custom_dbe_alarm_title, false),
        Triple("ax_dynamic_bar_event_ringer", R.string.custom_dbe_ringer_title, false),
        Triple("ax_dynamic_bar_event_torch", R.string.custom_dbe_torch_title, false),
        Triple("ax_dynamic_bar_event_vpn", R.string.custom_dbe_vpn_title, false),
        Triple("ax_dynamic_bar_event_hotspot", R.string.custom_dbe_hotspot_title, false),
        Triple("ax_dynamic_bar_event_clipboard", R.string.custom_dbe_clipboard_title, false),
        Triple("ax_dynamic_bar_event_app_switch", R.string.custom_dbe_app_switch_title, false),
        Triple("ax_dynamic_bar_event_biometric_unlock", R.string.custom_dbe_biometric_unlock_title, false),
        Triple("ax_dynamic_bar_event_sports", R.string.custom_dbe_sports_title, false)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.custom_dynamic_bar_events_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                events.forEach { (key, titleRes, defVal) ->
                    var checked by remember { mutableStateOf(getSecureBool(context, key, defVal)) }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                checked = !checked
                                putSecureBool(context, key, checked)
                            }
                            .padding(vertical = 6.dp)
                    ) {
                        Text(
                            text = stringResource(titleRes),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = checked,
                            onCheckedChange = {
                                checked = it
                                putSecureBool(context, key, it)
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(android.R.string.ok))
            }
        }
    )
}

@Composable
private fun StatusBarIconTunerDialog(
    context: Context,
    isEs: Boolean,
    onDismiss: () -> Unit
) {
    val slots = remember(isEs) {
        listOf(
            "bluetooth" to "Bluetooth",
            "alarm_clock" to if (isEs) "Alarma" else "Alarm",
            "vpn" to "VPN",
            "nfc" to "NFC",
            "zen" to if (isEs) "No molestar" else "Do Not Disturb",
            "volume" to if (isEs) "Silencio / Vibración" else "Silent / Vibrate",
            "headset" to if (isEs) "Auriculares" else "Headset",
            "rotate" to if (isEs) "Giro automático" else "Auto-rotate",
            "data_saver" to if (isEs) "Ahorro de datos" else "Data saver",
            "hotspot" to if (isEs) "Zona Wi-Fi" else "Hotspot",
            "cast" to if (isEs) "Enviar pantalla (Cast)" else "Cast",
        )
    }
    var hiddenSet by remember {
        val raw = Settings.Secure.getStringForUser(
            context.contentResolver, "icon_blacklist", UserHandle.USER_CURRENT
        ).orEmpty()
        mutableStateOf(raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet())
    }

    fun toggleSlot(slot: String, visible: Boolean) {
        val next = if (visible) hiddenSet - slot else hiddenSet + slot
        hiddenSet = next
        Settings.Secure.putStringForUser(
            context.contentResolver,
            "icon_blacklist",
            next.joinToString(","),
            UserHandle.USER_CURRENT
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.custom_sb_icon_tuner_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                slots.forEach { (slot, label) ->
                    val visible = slot !in hiddenSet
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { toggleSlot(slot, !visible) }
                            .padding(vertical = 6.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = visible,
                            onCheckedChange = { toggleSlot(slot, it) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(android.R.string.ok))
            }
        }
    )
}

private fun queryOmniStyleHeaderPacks(context: Context): Pair<Array<String>, Array<String>> {
    val pm = context.packageManager
    val byLabel = LinkedHashMap<String, String>()
    runCatching {
        pm.queryIntentActivities(Intent("org.omnirom.DaylightHeaderPack"), 0).forEach { r ->
            val label = r.activityInfo.loadLabel(pm)?.toString() ?: r.activityInfo.packageName
            byLabel[label] = r.activityInfo.packageName
        }
        pm.queryIntentActivities(Intent("org.omnirom.DaylightHeaderPack1"), 0).forEach { r ->
            if (r.activityInfo.name.endsWith(".theme")) return@forEach
            val label = r.activityInfo.loadLabel(pm)?.toString() ?: r.activityInfo.packageName
            byLabel[label] = "${r.activityInfo.packageName}/${r.activityInfo.name}"
        }
    }
    val sorted = byLabel.entries.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.key })
    return Pair(
        sorted.map { it.key }.toTypedArray(),
        sorted.map { it.value }.toTypedArray()
    )
}

private fun copyHeaderImageToMediaStore(context: Context, inUri: Uri): Uri? {
    return runCatching {
        val cr = context.contentResolver
        val mime = cr.getType(inUri)?.takeIf { it.startsWith("image/") } ?: "image/jpeg"
        val values = android.content.ContentValues().apply {
            put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, "qs_header_${System.currentTimeMillis()}")
            put(android.provider.MediaStore.MediaColumns.MIME_TYPE, mime)
            put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/QSHeader")
            put(android.provider.MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val outUri = cr.insert(
            android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            values
        ) ?: return null
        try {
            cr.openInputStream(inUri)?.use { input ->
                cr.openOutputStream(outUri)?.use { output ->
                    input.copyTo(output)
                }
            } ?: run {
                cr.delete(outUri, null, null)
                return null
            }
            values.clear()
            values.put(android.provider.MediaStore.MediaColumns.IS_PENDING, 0)
            cr.update(outUri, values, null, null)
            outUri
        } catch (e: Exception) {
            cr.delete(outUri, null, null)
            null
        }
    }.getOrNull()
}

private fun saveDepthSubjectUri(context: Context, uri: Uri): String? {
    return runCatching {
        val dir = File(android.os.Environment.getExternalStorageDirectory(), "CustomOS/DepthWallpaper")
        if (!dir.exists()) dir.mkdirs()
        val out = File(dir, "manual_subject_${System.currentTimeMillis()}.png")
        context.contentResolver.openInputStream(uri)?.use { input ->
            java.io.FileOutputStream(out).use { fos ->
                input.copyTo(fos)
            }
        } ?: return null
        out.absolutePath
    }.getOrNull()
}

private fun savePresetSwitchThumb(context: Context, presetId: String): String? {
    return runCatching {
        val dir = File(android.os.Environment.getExternalStorageDirectory(), "CustomOS/SwitchThumbIcon")
        if (!dir.exists()) dir.mkdirs()
        val out = File(dir, "preset_$presetId.png")
        val size = 128
        val bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        when (presetId) {
            "customos" -> {
                val d = context.getDrawable(R.drawable.ic_settings_custom_expressive)?.mutate()
                d?.setTint(android.graphics.Color.WHITE)
                d?.setBounds(16, 16, size - 16, size - 16)
                d?.draw(canvas)
            }
            "star" -> {
                val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.WHITE
                    style = android.graphics.Paint.Style.FILL
                }
                val path = android.graphics.Path()
                val cx = size / 2f
                val cy = size / 2f
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) 48f else 22f
                    val a = Math.toRadians(i * 36.0 - 90.0)
                    val x = cx + (r * kotlin.math.cos(a)).toFloat()
                    val y = cy + (r * kotlin.math.sin(a)).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                canvas.drawPath(path, p)
            }
            "bolt" -> {
                val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.WHITE
                    style = android.graphics.Paint.Style.FILL
                }
                val path = android.graphics.Path().apply {
                    moveTo(74f, 14f)
                    lineTo(30f, 70f)
                    lineTo(60f, 70f)
                    lineTo(52f, 114f)
                    lineTo(98f, 56f)
                    lineTo(68f, 56f)
                    close()
                }
                canvas.drawPath(path, p)
            }
            else -> {
                val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.WHITE
                    style = android.graphics.Paint.Style.FILL
                }
                val path = android.graphics.Path().apply {
                    moveTo(64f, 106f)
                    cubicTo(20f, 74f, 14f, 44f, 34f, 28f)
                    cubicTo(48f, 18f, 60f, 28f, 64f, 38f)
                    cubicTo(68f, 28f, 80f, 18f, 94f, 28f)
                    cubicTo(114f, 44f, 108f, 74f, 64f, 106f)
                    close()
                }
                canvas.drawPath(path, p)
            }
        }
        java.io.FileOutputStream(out).use { fos ->
            bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, fos)
        }
        bmp.recycle()
        out.absolutePath
    }.getOrNull()
}

private fun saveCustomSwitchThumbUri(context: Context, uri: Uri): String? {
    return runCatching {
        val dir = File(android.os.Environment.getExternalStorageDirectory(), "CustomOS/SwitchThumbIcon")
        if (!dir.exists()) dir.mkdirs()
        val out = File(dir, "custom_${System.currentTimeMillis()}.png")
        val raw = context.contentResolver.openInputStream(uri)?.use {
            android.graphics.BitmapFactory.decodeStream(it)
        } ?: return null
        val scaled = android.graphics.Bitmap.createScaledBitmap(raw, 128, 128, true)
        java.io.FileOutputStream(out).use { fos ->
            scaled.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, fos)
        }
        if (scaled !== raw) scaled.recycle()
        raw.recycle()
        out.absolutePath
    }.getOrNull()
}

private fun getSecureBool(context: Context, key: String, default: Boolean): Boolean =
    Settings.Secure.getIntForUser(context.contentResolver, key, if (default) 1 else 0, UserHandle.USER_CURRENT) == 1

private fun putSecureBool(context: Context, key: String, value: Boolean) {
    Settings.Secure.putIntForUser(context.contentResolver, key, if (value) 1 else 0, UserHandle.USER_CURRENT)
}

private fun getSecureInt(context: Context, key: String, default: Int): Int =
    Settings.Secure.getIntForUser(context.contentResolver, key, default, UserHandle.USER_CURRENT)

private fun putSecureInt(context: Context, key: String, value: Int) {
    Settings.Secure.putIntForUser(context.contentResolver, key, value, UserHandle.USER_CURRENT)
}

private fun getLineageSecureBool(context: Context, key: String, default: Boolean): Boolean =
    LineageSettings.Secure.getIntForUser(context.contentResolver, key, if (default) 1 else 0, UserHandle.USER_CURRENT) == 1

private fun putLineageSecureBool(context: Context, key: String, value: Boolean) {
    LineageSettings.Secure.putIntForUser(context.contentResolver, key, if (value) 1 else 0, UserHandle.USER_CURRENT)
}

private fun getLineageSecureInt(context: Context, key: String, default: Int): Int =
    LineageSettings.Secure.getIntForUser(context.contentResolver, key, default, UserHandle.USER_CURRENT)

private fun putLineageSecureInt(context: Context, key: String, value: Int) {
    LineageSettings.Secure.putIntForUser(context.contentResolver, key, value, UserHandle.USER_CURRENT)
}

private fun getLineageSystemBool(context: Context, key: String, default: Boolean): Boolean =
    LineageSettings.System.getIntForUser(context.contentResolver, key, if (default) 1 else 0, UserHandle.USER_CURRENT) == 1

private fun putLineageSystemBool(context: Context, key: String, value: Boolean) {
    LineageSettings.System.putIntForUser(context.contentResolver, key, if (value) 1 else 0, UserHandle.USER_CURRENT)
}

private fun getLineageSystemInt(context: Context, key: String, default: Int): Int =
    LineageSettings.System.getIntForUser(context.contentResolver, key, default, UserHandle.USER_CURRENT)

private fun putLineageSystemInt(context: Context, key: String, value: Int) {
    LineageSettings.System.putIntForUser(context.contentResolver, key, value, UserHandle.USER_CURRENT)
}

private fun getSystemBool(context: Context, key: String, default: Boolean): Boolean =
    Settings.System.getIntForUser(context.contentResolver, key, if (default) 1 else 0, UserHandle.USER_CURRENT) == 1

private fun putSystemBool(context: Context, key: String, value: Boolean) {
    Settings.System.putIntForUser(context.contentResolver, key, if (value) 1 else 0, UserHandle.USER_CURRENT)
}

private fun getSystemInt(context: Context, key: String, default: Int): Int =
    Settings.System.getIntForUser(context.contentResolver, key, default, UserHandle.USER_CURRENT)

private fun putSystemInt(context: Context, key: String, value: Int) {
    Settings.System.putIntForUser(context.contentResolver, key, value, UserHandle.USER_CURRENT)
}

private fun getSystemString(context: Context, key: String, default: String): String =
    Settings.System.getStringForUser(context.contentResolver, key, UserHandle.USER_CURRENT) ?: default

private fun putSystemString(context: Context, key: String, value: String) {
    Settings.System.putStringForUser(context.contentResolver, key, value, UserHandle.USER_CURRENT)
}

private fun getOverlayManager(): IOverlayManager? =
    IOverlayManager.Stub.asInterface(ServiceManager.getService(Context.OVERLAY_SERVICE))

private fun listCategoryOverlays(om: IOverlayManager?, category: String, target: String): List<OverlayInfo> {
    if (om == null) return emptyList()
    return runCatching {
        om.getOverlayInfosForTarget(target, UserHandle.USER_SYSTEM)
            .filter { category == it.category }
    }.getOrDefault(emptyList())
}

private fun getOverlayItems(context: Context, category: String, defaultLabelRes: Int): List<Pair<String, String>> {
    val om = getOverlayManager()
    val pm = context.packageManager
    var list = listCategoryOverlays(om, category, "android")
    if (list.isEmpty()) list = listCategoryOverlays(om, category, "com.android.systemui")

    val mapped = list.map { info ->
        val label = runCatching {
            pm.getApplicationInfo(info.packageName, 0).loadLabel(pm).toString()
        }.getOrDefault(info.packageName)
        label to info.packageName
    }.sortedBy { it.first.lowercase() }

    return listOf(context.getString(defaultLabelRes) to "default") + mapped
}

private fun getSelectedOverlayPkg(context: Context, category: String): String {
    val om = getOverlayManager()
    var list = listCategoryOverlays(om, category, "android")
    if (list.isEmpty()) list = listCategoryOverlays(om, category, "com.android.systemui")
    return list.firstOrNull { it.isEnabled }?.packageName ?: "default"
}

private fun getSelectedOverlayLabel(context: Context, category: String, defaultLabelRes: Int): String {
    val selected = getSelectedOverlayPkg(context, category)
    return getOverlayItems(context, category, defaultLabelRes)
        .firstOrNull { it.second == selected }?.first ?: context.getString(defaultLabelRes)
}

private fun applyOverlayPkg(category: String, pkg: String): Boolean {
    val om = getOverlayManager() ?: return false
    return runCatching {
        if (pkg == "default") {
            for (target in listOf("android", "com.android.systemui")) {
                for (info in listCategoryOverlays(om, category, target)) {
                    if (info.isEnabled) {
                        om.setEnabled(info.packageName, false, UserHandle.USER_SYSTEM)
                    }
                }
            }
            true
        } else {
            val ok = om.setEnabledExclusiveInCategory(pkg, UserHandle.USER_SYSTEM)
            if (om.getOverlayInfo("$pkg.systemui", UserHandle.USER_SYSTEM) != null) {
                om.setEnabledExclusiveInCategory("$pkg.systemui", UserHandle.USER_SYSTEM)
            }
            ok
        }
    }.getOrDefault(false)
}
