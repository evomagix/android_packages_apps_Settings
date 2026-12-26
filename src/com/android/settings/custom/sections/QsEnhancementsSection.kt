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
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Slider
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
import kotlinx.coroutines.launch
import java.util.Locale
import androidx.compose.foundation.lazy.LazyListScope

private val QS_KEYWORDS_0 = arrayOf(
    "qs", "quick", "panel", "blur", "brillo", "brightness", "pill", "pildora",
                "haptic", "tile", "media", "squiggly", "column", "shape", "forma", "opacity",
                "opacidad", "header", "carrier", "battery", "date", "fecha", "data", "datos", "usage",
                "pulldown", "despliegue", "lateral", "omnistyle", "cabecera", "imagen", "image", "banner", "daylight"
)
private val QS_KEYWORDS_1 = arrayOf(
    "dynamic", "bar", "island", "barra", "eventos", "events", "keyguard"
)

internal fun LazyListScope.qsEnhancementsSection(
    shouldShowSection: (EnhancementCategory, Array<out String>) -> Boolean,
) {
    val showCard0 = shouldShowSection(EnhancementCategory.QS, QS_KEYWORDS_0)
    val showCard1 = shouldShowSection(EnhancementCategory.QS, QS_KEYWORDS_1)
    if (!showCard0 && !showCard1) return
    item(key = "section_qs") {
        QsEnhancementsSectionContent(
            showCard0 = showCard0,
            showCard1 = showCard1,
        )
    }
}

@Composable
private fun QsEnhancementsSectionContent(
    showCard0: Boolean,
    showCard1: Boolean,
) {
    val context = LocalContext.current
    val isEs = remember { Locale.getDefault().language.equals("es", ignoreCase = true) }

    var activeDialog by remember { mutableStateOf(ActiveDialog.NONE) }
    var qsClassic by remember { mutableStateOf(getSecureBool(context, "custom_qs_classic", true)) }
    var qsPanelStyle by remember { mutableIntStateOf(getSecureInt(context, "custom_qs_panel_style", 0).coerceIn(0, 3)) }
    var qsShowBlurSlider by remember { mutableStateOf(getSystemBool(context, "custom_qs_show_blur_slider", true)) }
    var qsBlurIntensity by remember { mutableIntStateOf(getSystemInt(context, "custom_qs_blur_intensity", 100).coerceIn(0, 200)) }
    var mediaTurbulence by remember { mutableStateOf(getSecureBool(context, "custom_media_turbulence", true)) }
    var mediaFrostedGlass by remember { mutableStateOf(getSystemBool(context, "custom_media_frosted_glass", true)) }
    var qsBrightnessPill by remember { mutableStateOf(getSystemBool(context, "qs_brightness_pill", true)) }
    var qsExtendedBrightness by remember { mutableStateOf(getSecureBool(context, "custom_qs_extended_brightness", true)) }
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
    var dynamicBarEnabled by remember { mutableStateOf(getSecureBool(context, "ax_dynamic_bar_enabled", true)) }
    var dynamicBarKeyguard by remember { mutableStateOf(getSecureBool(context, "ax_dynamic_bar_keyguard_enabled", false)) }
    var dynamicBarHaptics by remember { mutableStateOf(getSecureBool(context, "ax_dynamic_bar_haptics", true)) }
    var dynamicBarMorph by remember { mutableStateOf(getSecureBool(context, "ax_dynamic_bar_chip_morph", true)) }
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

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        if (showCard0) {
            SectionCard(
                title = if (isEs) "Estilo y desenfoque" else "Style & blur",
                icon = Icons.Rounded.AutoAwesome,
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
            }

            SectionCard(
                title = if (isEs) "Diseño, tiles y despliegue" else "Layout, tiles & pulldown",
                icon = Icons.Rounded.DashboardCustomize,
                tone = SectionTone.PRIMARY
            ) {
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
                NavigationRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = stringResource(R.string.custom_qs_tile_anim_style_title),
                    summary = qsTileAnimSummary,
                    onClick = { activeDialog = ActiveDialog.QS_TILE_ANIM }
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

            SectionCard(
                title = if (isEs) "Brillo y volumen" else "Brightness & volume",
                icon = Icons.Rounded.WbSunny,
                tone = SectionTone.PRIMARY
            ) {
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
            }

            SectionCard(
                title = if (isEs) "Reproductor multimedia" else "Media player",
                icon = Icons.Rounded.MusicNote,
                tone = SectionTone.PRIMARY
            ) {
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
            }

            SectionCard(
                title = if (isEs) "Cabecera del panel" else "Panel header",
                icon = Icons.Rounded.PhotoLibrary,
                tone = SectionTone.PRIMARY
            ) {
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
            }
        }
        if (showCard1) {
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
    when (activeDialog) {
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
        ActiveDialog.DYNAMIC_BAR_EVENTS -> {
            DynamicBarEventsDialog(
                context = context,
                onDismiss = { activeDialog = ActiveDialog.NONE }
            )
        }
        else -> Unit
    }
}
