/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.custom

import android.content.ComponentName
import android.content.Intent
import android.os.UserHandle
import android.provider.Settings
import lineageos.providers.LineageSettings
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.android.settings.R
import com.mist.freeflow.ElixirPastelPalette
import com.mist.freeflow.FreeFlowStyle
import com.mist.freeflow.VividSettingsIcons
import kotlinx.coroutines.launch
import java.util.Locale
import androidx.compose.foundation.lazy.LazyListScope

private val LOOK_KEYWORDS_0 = arrayOf(
    "volume", "volumen", "axion", "panel", "sound", "sonido", "audio", "dsp", "eq", "ecualizador", "customsound", "autoeq"
)
private val LOOK_KEYWORDS_1 = arrayOf(
    "monet", "font", "fuente", "fingerprint", "huella", "look", "aspecto", "tema", "theme", "color", "amoled",
                "inicio", "home", "estilo", "style", "freeflow", "bento", "clasico", "classic", "mistify", "ajustes", "settings",
                "about", "acerca", "telefono", "phone", "dispositivo",
                "animacion", "animation", "ios", "one ui", "widget", "esquina", "corner", "clima", "weather", "lluvia", "nieve", "rain", "snow", "omnijaws", "blueos"
)

internal fun LazyListScope.lookEnhancementsSection(
    shouldShowSection: (EnhancementCategory, Array<out String>) -> Boolean,
    onLaunchSubSetting: (String, Int) -> Unit,
    onLaunchLineagePart: (String) -> Unit,
    customEnhancementsStyle: Int,
    onEnhancementsStyleChange: (Int) -> Unit,
) {
    val showCard0 = shouldShowSection(EnhancementCategory.LOOK, LOOK_KEYWORDS_0)
    val showCard1 = shouldShowSection(EnhancementCategory.LOOK, LOOK_KEYWORDS_1)
    if (!showCard0 && !showCard1) return
    item(key = "section_look") {
        LookEnhancementsSectionContent(
            showCard0 = showCard0,
            showCard1 = showCard1,
            onLaunchSubSetting = onLaunchSubSetting,
            onLaunchLineagePart = onLaunchLineagePart,
            customEnhancementsStyle = customEnhancementsStyle,
            onEnhancementsStyleChange = onEnhancementsStyleChange,
        )
    }
}

@Composable
private fun LookEnhancementsSectionContent(
    showCard0: Boolean,
    showCard1: Boolean,
    onLaunchSubSetting: (String, Int) -> Unit,
    onLaunchLineagePart: (String) -> Unit,
    customEnhancementsStyle: Int,
    onEnhancementsStyleChange: (Int) -> Unit,
) {
    val context = LocalContext.current
    val isEs = remember { Locale.getDefault().language.equals("es", ignoreCase = true) }

    var activeDialog by remember { mutableStateOf(ActiveDialog.NONE) }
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
    var volumePanelLeft by remember { mutableStateOf(getLineageSecureBool(context, LineageSettings.Secure.VOLUME_PANEL_ON_LEFT, false)) }
    var swapVolumeRotation by remember { mutableStateOf(getLineageSystemBool(context, LineageSettings.System.SWAP_VOLUME_KEYS_ON_ROTATION, false)) }
    var volumeWakeScreen by remember { mutableStateOf(getLineageSystemBool(context, LineageSettings.System.VOLUME_WAKE_SCREEN, false)) }
    var volumeAnswerCall by remember { mutableStateOf(getLineageSystemBool(context, LineageSettings.System.VOLUME_ANSWER_CALL, false)) }
    var volumeCursorControl by remember { mutableIntStateOf(getSystemInt(context, Settings.System.VOLUME_KEY_CURSOR_CONTROL, 0).coerceIn(0, 2)) }
    var volumeTimeoutMs by remember { mutableIntStateOf(getSecureInt(context, Settings.Secure.VOLUME_DIALOG_DISMISS_TIMEOUT, 3000)) }
    var adaptivePlayback by remember { mutableStateOf(getSecureBool(context, "custom_adaptive_playback_enabled", false)) }
    var adaptivePlaybackTimeout by remember { mutableIntStateOf(getSecureInt(context, "custom_adaptive_playback_timeout_sec", 30)) }
    var volumePanelVPos by remember { mutableIntStateOf(getSecureInt(context, Settings.Secure.VOLUME_PANEL_VERTICAL_POSITION, 50).coerceIn(0, 100)) }
    var volStepsMusic by remember { mutableIntStateOf(getSystemInt(context, Settings.System.MAX_MUSIC_VOLUME, getSystemInt(context, Settings.System.DEFAULT_MAX_MUSIC_VOLUME, 25)).coerceIn(5, 60)) }
    var volStepsRing by remember { mutableIntStateOf(getSystemInt(context, Settings.System.MAX_RING_VOLUME, getSystemInt(context, Settings.System.DEFAULT_MAX_RING_VOLUME, 7)).coerceIn(5, 30)) }
    var volStepsNotif by remember { mutableIntStateOf(getSystemInt(context, Settings.System.MAX_NOTIFICATION_VOLUME, getSystemInt(context, Settings.System.DEFAULT_MAX_NOTIFICATION_VOLUME, 7)).coerceIn(5, 30)) }
    var volStepsCall by remember { mutableIntStateOf(getSystemInt(context, Settings.System.MAX_CALL_VOLUME, getSystemInt(context, Settings.System.DEFAULT_MAX_CALL_VOLUME, 7)).coerceIn(5, 30)) }
    var volStepsAlarm by remember { mutableIntStateOf(getSystemInt(context, Settings.System.MAX_ALARM_VOLUME, getSystemInt(context, Settings.System.DEFAULT_MAX_ALARM_VOLUME, 7)).coerceIn(5, 30)) }
    var showVolSteps by remember { mutableStateOf(false) }
    var axionVolume by remember { mutableStateOf(getSecureBool(context, "custom_axion_volume", true)) }
    var thinVolumeBar by remember { mutableStateOf(getSecureBool(context, "volume_panel_thin_bar", false)) }
    var volumeTop by remember { mutableStateOf(getSystemBool(context, "custom_volume_panel_top", false)) }
    var volumeStyle by remember { mutableStateOf(getSystemString(context, "custom_volume_styles", "5")) }
    var glassDockEnabled by remember { mutableStateOf(getSystemBool(context, "launcher_glass_dock_enabled", true)) }
    // BlueOS app animations, widget corners & live wallpaper weather
    var appAnimStyle by remember { mutableIntStateOf(getSecureInt(context, "custom_app_transition_style", 0)) }
    var appAnimSpeed by remember { mutableIntStateOf(getSecureInt(context, "custom_app_transition_speed", 0).coerceIn(0, 2)) }
    var appAnimBlur by remember { mutableStateOf(getSecureBool(context, "custom_app_transition_blur", true)) }
    var widgetCornerRadius by remember { mutableIntStateOf(getSecureInt(context, "custom_widget_corner_radius", -1).coerceIn(-1, 44)) }
    var wallWeatherEnabled by remember { mutableStateOf(getSecureBool(context, "custom_wallpaper_weather_enabled", false)) }
    var wallWeatherMode by remember { mutableIntStateOf(getSecureInt(context, "custom_wallpaper_weather_mode", 0).coerceIn(0, 6)) }
    var wallWeatherStrength by remember { mutableIntStateOf(getSecureInt(context, "custom_wallpaper_weather_strength", 75).coerceIn(10, 100)) }
    var showWallWeatherModeDialog by remember { mutableStateOf(false) }
    val wallWeatherModeEntries = remember(isEs) {
        if (isEs) arrayOf("Automático (OmniJaws)", "Lluvia", "Tormenta", "Nieve", "Niebla", "Nubes", "Sol")
        else arrayOf("Auto (OmniJaws)", "Rain", "Storm", "Snow", "Fog", "Clouds", "Sun")
    }
    val wallWeatherModeValues = remember { arrayOf("0", "1", "2", "3", "4", "5", "6") }
    val volumeEntries = stringArrayResource(R.array.custom_volume_style_entries)
    val volumeValues = stringArrayResource(R.array.custom_volume_style_values)
    val volumeSummary = volumeEntries.getOrNull(volumeValues.indexOf(volumeStyle).coerceAtLeast(0)) ?: ""

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        if (showCard0) {
            SectionCard(
                title = if (isEs) "Panel de volumen" else "Volume panel",
                icon = Icons.Rounded.VolumeUp,
                tone = SectionTone.PRIMARY
            ) {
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
                        SwitchRow(
                            icon = Icons.Rounded.VolumeUp,
                            title = if (isEs) "Barra de volumen delgada" else "Thin volume bar",
                            summary = if (isEs) "Muestra una barra vertical minimalista que se expande al tocar o deslizar"
                            else "Show a sleek thin volume bar that expands on tap or drag",
                            checked = thinVolumeBar,
                            onCheckedChange = {
                                thinVolumeBar = it
                                putSecureBool(context, "volume_panel_thin_bar", it)
                            }
                        )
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
            }

            SectionCard(
                title = if (isEs) "Audio y botones de volumen" else "Audio & volume keys",
                icon = Icons.Rounded.MusicNote,
                tone = SectionTone.PRIMARY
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
            }
        }
        if (showCard1) {
            SectionCard(
                title = if (isEs) "Interfaz de Ajustes" else "Settings interface",
                icon = Icons.Rounded.DashboardCustomize,
                tone = SectionTone.PRIMARY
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
                        onEnhancementsStyleChange(idx)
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
            }

            SectionCard(
                title = if (isEs) "Temas, colores y fuentes" else "Themes, colors & fonts",
                icon = Icons.Rounded.Palette,
                tone = SectionTone.PRIMARY
            ) {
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
                    icon = Icons.Rounded.ColorLens,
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
                NavigationRow(
                    icon = Icons.Rounded.FontDownload,
                    title = stringResource(R.string.font_category_title),
                    summary = stringResource(R.string.font_category_summary),
                    onClick = { onLaunchLineagePart("font_settings") }
                )
            }

            SectionCard(
                title = if (isEs) "Animaciones de apps y launcher" else "App animations & launcher",
                icon = Icons.Rounded.Speed,
                tone = SectionTone.PRIMARY
            ) {
                val animStyleValues = listOf(0, 5, 6)
                val animStyleIdx = animStyleValues.indexOf(appAnimStyle).let { if (it >= 0) it else 0 }
                SegmentedRow(
                    icon = Icons.Rounded.Speed,
                    title = if (isEs) "Estilo de apertura y cierre de apps" else "App open & close style",
                    options = listOf(
                        if (isEs) "Sistema" else "System",
                        "One UI",
                        "iOS"
                    ),
                    selectedIndex = animStyleIdx,
                    onSelect = { idx ->
                        val v = animStyleValues[idx]
                        appAnimStyle = v
                        putSecureInt(context, "custom_app_transition_style", v)
                    }
                )
                AnimatedVisibility(
                    visible = appAnimStyle != 0,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        SegmentedRow(
                            icon = Icons.Rounded.Bolt,
                            title = if (isEs) "Velocidad de transición" else "Transition speed",
                            options = if (isEs) listOf("Normal", "Rápida", "Turbo") else listOf("Normal", "Fast", "Turbo"),
                            selectedIndex = appAnimSpeed,
                            onSelect = { idx ->
                                appAnimSpeed = idx
                                putSecureInt(context, "custom_app_transition_speed", idx)
                            }
                        )
                        SectionDivider()
                        SwitchRow(
                            icon = Icons.Rounded.BlurOn,
                            title = if (isEs) "Desenfoque al abrir y cerrar" else "Open & close blur",
                            summary = if (isEs) "Desenfoque gaussiano en el fondo de pantalla durante las transiciones"
                            else "Apply layered Gaussian wallpaper blur during app transitions",
                            checked = appAnimBlur,
                            onCheckedChange = {
                                appAnimBlur = it
                                putSecureBool(context, "custom_app_transition_blur", it)
                            }
                        )
                    }
                }
                SectionDivider()
                SliderRow(
                    icon = Icons.Rounded.DashboardCustomize,
                    title = if (isEs) "Radio de esquinas de widgets" else "Widget corner radius",
                    value = widgetCornerRadius.toFloat(),
                    valueRange = -1f..44f,
                    step = 1,
                    valueLabel = if (widgetCornerRadius < 0) (if (isEs) "Sistema" else "System") else "${widgetCornerRadius} dp",
                    onValueChange = {
                        val v = it.toInt().coerceIn(-1, 44)
                        widgetCornerRadius = v
                        putSecureInt(context, "custom_widget_corner_radius", v)
                    }
                )
            }

            SectionCard(
                title = if (isEs) "Clima en vivo sobre el fondo" else "Live wallpaper weather",
                icon = Icons.Rounded.WbSunny,
                tone = SectionTone.PRIMARY
            ) {
                SwitchRow(
                    icon = Icons.Rounded.WbSunny,
                    title = if (isEs) "Efectos climáticos en el fondo" else "Live weather wallpaper overlay",
                    summary = if (isEs) "Superpone lluvia, tormenta, nieve, niebla, nubes o rayos de sol usando OmniJaws"
                    else "Render live rain, storm, snow, fog, clouds, or sun shafts using OmniJaws",
                    checked = wallWeatherEnabled,
                    onCheckedChange = {
                        wallWeatherEnabled = it
                        putSecureBool(context, "custom_wallpaper_weather_enabled", it)
                    }
                )
                AnimatedVisibility(
                    visible = wallWeatherEnabled,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        NavigationRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = if (isEs) "Condición climática" else "Weather effect mode",
                            summary = wallWeatherModeEntries.getOrElse(wallWeatherMode) { wallWeatherModeEntries[0] },
                            onClick = { showWallWeatherModeDialog = true }
                        )
                        SectionDivider()
                        SliderRow(
                            icon = Icons.Rounded.Tune,
                            title = if (isEs) "Intensidad del efecto" else "Effect intensity",
                            value = wallWeatherStrength.toFloat(),
                            valueRange = 10f..100f,
                            step = 5,
                            valueLabel = "$wallWeatherStrength%",
                            onValueChange = {
                                val v = ((it / 5f).toInt() * 5).coerceIn(10, 100)
                                wallWeatherStrength = v
                                putSecureInt(context, "custom_wallpaper_weather_strength", v)
                            }
                        )
                    }
                }
            }

            SectionCard(
                title = if (isEs) "Detalles visuales" else "Visual touches",
                icon = Icons.Rounded.AutoAwesome,
                tone = SectionTone.PRIMARY
            ) {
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
            }
        }
    }
    if (showWallWeatherModeDialog) {
        SingleChoiceListDialog(
            title = if (isEs) "Condición climática" else "Weather effect mode",
            entries = wallWeatherModeEntries,
            values = wallWeatherModeValues,
            selectedValue = wallWeatherMode.toString(),
            onSelect = {
                val v = (it.toIntOrNull() ?: 0).coerceIn(0, 6)
                wallWeatherMode = v
                putSecureInt(context, "custom_wallpaper_weather_mode", v)
                showWallWeatherModeDialog = false
            },
            onDismiss = { showWallWeatherModeDialog = false }
        )
    }
    when (activeDialog) {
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
        else -> Unit
    }
}
