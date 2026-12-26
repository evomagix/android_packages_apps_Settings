/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.custom

import android.os.UserHandle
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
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
import java.util.Locale
import androidx.compose.foundation.lazy.LazyListScope

private val STATUS_BAR_KEYWORDS_0 = arrayOf(
    "status", "barra", "battery", "bateria", "signal", "wifi", "icon",
                "clock", "reloj", "seconds", "segundos", "weekday", "dia", "chip", "color",
                "traffic", "trafico", "red", "velocidad", "network", "bar", "privacidad", "privacy",
                "logo", "emblema", "tuner", "ocultar", "bluetooth", "vpn", "nfc", "am", "pm"
)

internal fun LazyListScope.statusBarEnhancementsSection(
    shouldShowSection: (EnhancementCategory, Array<out String>) -> Boolean,
    onLaunchLineagePart: (String) -> Unit,
) {
    val showCard0 = shouldShowSection(EnhancementCategory.STATUS_BAR, STATUS_BAR_KEYWORDS_0)
    if (!showCard0) return
    item(key = "section_status_bar") {
        StatusBarEnhancementsSectionContent(
            showCard0 = showCard0,
            onLaunchLineagePart = onLaunchLineagePart,
        )
    }
}

@Composable
private fun StatusBarEnhancementsSectionContent(
    showCard0: Boolean,
    onLaunchLineagePart: (String) -> Unit,
) {
    val context = LocalContext.current
    val isEs = remember { Locale.getDefault().language.equals("es", ignoreCase = true) }

    var activeDialog by remember { mutableStateOf(ActiveDialog.NONE) }
    var overlayRefreshTick by remember { mutableIntStateOf(0) }
    var clockAutoHide by remember { mutableStateOf(getLineageSystemBool(context, LineageSettings.System.STATUS_BAR_CLOCK_AUTO_HIDE, false)) }
    var clockAmPm by remember { mutableIntStateOf(getLineageSystemInt(context, LineageSettings.System.STATUS_BAR_AM_PM, 2).coerceIn(0, 2)) }
    var sbClockChip by remember { mutableIntStateOf(getSecureInt(context, "custom_sb_clock_chip", 0).coerceIn(0, 3)) }
    var sbColoredIcons by remember { mutableStateOf(getSecureBool(context, "custom_sb_colored_icons", false)) }
    var wifiStandardIcon by remember { mutableStateOf(getSecureBool(context, "custom_wifi_standard_icon", false)) }
    var smallNetworkType by remember { mutableStateOf(getSecureBool(context, "status_bar_small_network_type", false)) }
    var sbVolteIcon by remember { mutableStateOf(getSecureBool(context, "custom_sb_volte_icon", true)) }
    var sbVonrIcon by remember { mutableStateOf(getSecureBool(context, "custom_sb_vonr_icon", true)) }
    var sbVowifiIcon by remember { mutableStateOf(getSecureBool(context, "custom_sb_vowifi_icon", true)) }
    var privacyCam by remember { mutableStateOf(getSecureBool(context, "enable_camera_privacy_indicator", true)) }
    var privacyLoc by remember { mutableStateOf(getSecureBool(context, "enable_location_privacy_indicator", true)) }
    var privacyProj by remember { mutableStateOf(getSecureBool(context, "enable_projection_privacy_indicator", true)) }
    var sbLogo by remember { mutableIntStateOf(getSecureInt(context, "custom_sb_logo", 0).coerceIn(0, 3)) }
    var sbLogoAccent by remember { mutableStateOf(getSecureBool(context, "custom_sb_logo_accent", false)) }
    var batteryPercent by remember { mutableStateOf(getSystemInt(context, "status_bar_show_battery_percent", 0).toString()) }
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

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        if (showCard0) {
            SectionCard(
                title = if (isEs) "Reloj" else "Clock",
                icon = Icons.Rounded.Schedule,
                tone = SectionTone.PRIMARY
            ) {
                val clockPosValues = listOf(2, 1, 0)
                val clockPosIndex = clockPosValues.indexOf(clockPosition).let { if (it >= 0) it else 0 }
                SegmentedRow(
                    icon = Icons.Rounded.Schedule,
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
                    icon = Icons.Rounded.Schedule,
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
            }

            SectionCard(
                title = if (isEs) "Iconos y emblema" else "Icons & logo",
                icon = Icons.Rounded.DashboardCustomize,
                tone = SectionTone.PRIMARY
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
                    icon = Icons.Rounded.SignalCellularAlt,
                    title = stringResource(R.string.custom_sb_small_network_type_title),
                    summary = stringResource(R.string.custom_sb_small_network_type_summary),
                    checked = smallNetworkType,
                    onCheckedChange = {
                        smallNetworkType = it
                        putSecureBool(context, "status_bar_small_network_type", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.SignalCellularAlt,
                    title = if (isEs) "Icono VoLTE (ColorOS)" else "VoLTE icon (ColorOS)",
                    summary = if (isEs) "Mostrar indicador VoLTE en la barra de estado" else "Show VoLTE indicator in status bar",
                    checked = sbVolteIcon,
                    onCheckedChange = {
                        sbVolteIcon = it
                        putSecureBool(context, "custom_sb_volte_icon", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.SignalCellularAlt,
                    title = if (isEs) "Icono VoNR / Vo5G (ColorOS)" else "VoNR / Vo5G icon (ColorOS)",
                    summary = if (isEs) "Mostrar indicador de voz 5G en la barra de estado" else "Show 5G voice indicator in status bar",
                    checked = sbVonrIcon,
                    onCheckedChange = {
                        sbVonrIcon = it
                        putSecureBool(context, "custom_sb_vonr_icon", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Wifi,
                    title = if (isEs) "Icono VoWiFi (ColorOS)" else "VoWiFi icon (ColorOS)",
                    summary = if (isEs) "Mostrar indicador de llamadas Wi-Fi en la barra de estado" else "Show Wi-Fi calling indicator in status bar",
                    checked = sbVowifiIcon,
                    onCheckedChange = {
                        sbVowifiIcon = it
                        putSecureBool(context, "custom_sb_vowifi_icon", it)
                    }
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
            }

            SectionCard(
                title = if (isEs) "Batería" else "Battery",
                icon = Icons.Rounded.BatteryChargingFull,
                tone = SectionTone.PRIMARY
            ) {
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
            }

            SectionCard(
                title = if (isEs) "Tráfico de red" else "Network traffic",
                icon = Icons.Rounded.Speed,
                tone = SectionTone.PRIMARY
            ) {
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

            SectionCard(
                title = if (isEs) "Indicadores de privacidad" else "Privacy indicators",
                icon = Icons.Rounded.Shield,
                tone = SectionTone.PRIMARY
            ) {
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
            }
        }
    }
    when (activeDialog) {
        ActiveDialog.STATUS_BAR_ICONS -> {
            StatusBarIconTunerDialog(
                context = context,
                isEs = isEs,
                onDismiss = { activeDialog = ActiveDialog.NONE }
            )
        }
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
        else -> Unit
    }
}
