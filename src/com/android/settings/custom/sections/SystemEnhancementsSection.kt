/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.custom

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import lineageos.providers.LineageSettings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.android.settings.R
import java.util.Locale
import androidx.compose.foundation.lazy.LazyListScope

private val SYSTEM_KEYWORDS_0 = arrayOf(
    "system", "sistema", "thermal",
                "autostart", "gamemode", "audio", "doze", "bluetooth", "hotspot", "monet", "chroma",
                "crt", "scale", "apagado", "screen", "themed", "iconos", "anim", "velocidad",
                "llamada", "call", "vibrar", "flash", "reboot", "reinicio", "recovery", "60hz", "bateria",
                "optimiz", "dexopt", "zram", "cache", "engine", "motor", "mantenimiento",
                "backup", "copia", "json", "export", "import", "restaurar", "restore", "blueos",
                "nirvana", "focus", "concentracion", "appdatabackup", "swift", "voltage",
                "sleep", "sueño", "sueno", "nocturno", "sensorblock", "sensores"
)

internal fun LazyListScope.systemEnhancementsSection(
    shouldShowSection: (EnhancementCategory, Array<out String>) -> Boolean,
    onLaunchSubSetting: (String, Int) -> Unit,
) {
    val showCard0 = shouldShowSection(EnhancementCategory.SYSTEM, SYSTEM_KEYWORDS_0)
    if (!showCard0) return
    item(key = "section_system") {
        SystemEnhancementsSectionContent(
            showCard0 = showCard0,
            onLaunchSubSetting = onLaunchSubSetting,
        )
    }
}

@Composable
private fun SystemEnhancementsSectionContent(
    showCard0: Boolean,
    onLaunchSubSetting: (String, Int) -> Unit,
) {
    val context = LocalContext.current
    val isEs = remember { Locale.getDefault().language.equals("es", ignoreCase = true) }

    var activeDialog by remember { mutableStateOf(ActiveDialog.NONE) }
    var flashCallMode by remember { mutableIntStateOf(getSecureInt(context, "custom_flash_on_call_mode", 0).coerceIn(0, 3)) }
    var flashCallIgnoreDnd by remember { mutableStateOf(getSecureBool(context, "custom_flash_on_call_ignore_dnd", false)) }
    var flashCallRate by remember { mutableIntStateOf(getSecureInt(context, "custom_flash_on_call_rate", 2).coerceIn(1, 5)) }
    var wakeOnPlug by remember {
        mutableStateOf(
            LineageSettings.Global.getInt(context.contentResolver, LineageSettings.Global.WAKE_WHEN_PLUGGED_OR_UNPLUGGED, 1) == 1
        )
    }
    var batterySaver60Hz by remember { mutableStateOf(getSystemBool(context, "low_power_refresh_rate", true)) }
    var advancedReboot by remember { mutableStateOf(getLineageSecureBool(context, LineageSettings.Secure.ADVANCED_REBOOT, false)) }
    var screenOffAnim by remember { mutableIntStateOf(getSystemInt(context, "screen_off_animation", 0).coerceIn(0, 16)) }
    var incallVibConnect by remember { mutableStateOf(getSecureBool(context, "custom_incall_vibrate_connect", true)) }
    var incallVibDisconnect by remember { mutableStateOf(getSecureBool(context, "custom_incall_vibrate_disconnect", true)) }
    var aggressiveDoze by remember { mutableStateOf(getSecureBool(context, "custom_aggressive_doze", false)) }
    var btTimeout by remember { mutableIntStateOf(getSecureInt(context, "custom_bt_off_timeout_min", 0)) }
    var hotspotTimeout by remember { mutableIntStateOf(getSecureInt(context, "custom_hotspot_off_timeout_min", 0)) }
    var monetChroma by remember {
        mutableIntStateOf(
            getSecureInt(context, "custom_monet_chroma_factor", 100).coerceIn(50, 200)
        )
    }
    var forceThemedIcons by remember { mutableStateOf(getSecureBool(context, "custom_force_themed_icons", false)) }
    var animScale by remember {
        mutableStateOf(
            Settings.Global.getFloat(context.contentResolver, Settings.Global.WINDOW_ANIMATION_SCALE, 1.0f)
        )
    }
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
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            val res = runCatching { CustomSettingsBackup.exportToUri(context, uri) }
            val msg = res.fold(
                onSuccess = { n ->
                    if (isEs) "Copia exportada ($n ajustes)" else "Backup exported ($n settings)"
                },
                onFailure = {
                    if (isEs) "Error al exportar copia" else "Failed to export backup"
                }
            )
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }
    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val res = runCatching { CustomSettingsBackup.importFromUri(context, uri) }
            val msg = res.fold(
                onSuccess = { n ->
                    if (isEs) "Copia restaurada ($n ajustes)" else "Backup restored ($n settings)"
                },
                onFailure = {
                    if (isEs) "Error al restaurar copia" else "Failed to restore backup"
                }
            )
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        if (showCard0) {
            SectionCard(
                title = if (isEs) "Juegos y rendimiento" else "Gaming & performance",
                icon = Icons.Rounded.SportsEsports,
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
                    icon = Icons.Rounded.Tune,
                    title = stringResource(R.string.custom_thermal_row_title),
                    summary = stringResource(R.string.custom_thermal_row_summary),
                    onClick = {
                        onLaunchSubSetting("com.android.settings.custom.thermal.ThermalProfilesSettings", R.string.custom_thermal_row_title)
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
            }

            SectionCard(
                title = if (isEs) "Batería y energía" else "Battery & power",
                icon = Icons.Rounded.BatteryChargingFull,
                tone = SectionTone.PRIMARY
            ) {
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
            }

            SectionCard(
                title = if (isEs) "Apps y automatización" else "Apps & automation",
                icon = Icons.Rounded.Refresh,
                tone = SectionTone.PRIMARY
            ) {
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
                NavigationRow(
                    icon = Icons.Rounded.Shield,
                    title = stringResource(R.string.nirvana_mode_title),
                    summary = stringResource(R.string.nirvana_mode_summary),
                    onClick = {
                        onLaunchSubSetting("com.android.settings.custom.nirvana.NirvanaModeSettings", R.string.nirvana_mode_title)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Bolt,
                    title = stringResource(R.string.custom_sleep_mode_title),
                    summary = stringResource(R.string.custom_sleep_mode_summary),
                    onClick = {
                        onLaunchSubSetting("com.android.settings.custom.automation.SleepModeSettings", R.string.custom_sleep_mode_title)
                    }
                )
            }

            SectionCard(
                title = if (isEs) "Animaciones y sistema" else "Animations & system",
                icon = Icons.Rounded.Speed,
                tone = SectionTone.PRIMARY
            ) {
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
                NavigationRow(
                    icon = Icons.Rounded.PowerSettingsNew,
                    title = if (isEs) "Animación de apagado de pantalla" else "Screen-off animation",
                    summary = screenOffAnimSummary,
                    onClick = { activeDialog = ActiveDialog.SCREEN_OFF_ANIM }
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
            }

            SectionCard(
                title = if (isEs) "Llamadas y conectividad" else "Calls & connectivity",
                icon = Icons.Rounded.Wifi,
                tone = SectionTone.PRIMARY
            ) {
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
            }

            SectionCard(
                title = if (isEs) "Copia de seguridad (Apps y JSON)" else "Backup & restore (Apps & JSON)",
                icon = Icons.Rounded.Refresh,
                tone = SectionTone.PRIMARY
            ) {
                NavigationRow(
                    icon = Icons.Rounded.Refresh,
                    title = if (isEs) "Copia de apps y datos (AppDataBackup)" else "App & Data Backup (Swift Backup)",
                    summary = if (isEs) "Respalda y restaura apps, datos privados, llamadas, SMS y Wi-Fi sin root"
                    else "Back up and restore apps, private data, call logs, SMS & Wi-Fi without root",
                    onClick = {
                        runCatching {
                            val launch = context.packageManager.getLaunchIntentForPackage("com.android.appdatabackup")
                                ?: Intent(Intent.ACTION_MAIN).apply {
                                    component = ComponentName(
                                        "com.android.appdatabackup",
                                        "com.android.appdatabackup.AppDataBackupActivity"
                                    )
                                }
                            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(launch)
                        }.onFailure {
                            Toast.makeText(
                                context,
                                if (isEs) "AppDataBackup no disponible" else "AppDataBackup unavailable",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Refresh,
                    title = if (isEs) "Exportar ajustes de CustomOS" else "Export CustomOS settings",
                    summary = if (isEs) "Guarda tus ajustes personalizados en un archivo JSON portátil"
                    else "Save your custom preferences to a portable JSON file",
                    onClick = { exportBackupLauncher.launch("customos_settings.json") }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Tune,
                    title = if (isEs) "Importar ajustes de CustomOS" else "Import CustomOS settings",
                    summary = if (isEs) "Restaura ajustes guardados previamente desde un archivo JSON"
                    else "Restore previously saved preferences from a JSON file",
                    onClick = { importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
                )
            }
        }
    }
    when (activeDialog) {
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
        else -> Unit
    }
}
