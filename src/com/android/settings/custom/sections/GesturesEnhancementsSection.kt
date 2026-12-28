/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.custom

import android.hardware.display.ColorDisplayManager
import android.os.UserHandle
import android.provider.Settings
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
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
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

private val GESTURES_KEYWORDS_0 = arrayOf(
    "power", "encendido", "menu", "gestos", "gesture", "linterna", "torch", "3 dedos", "screenshot", "captura", "doble toque",
    "pildora", "navbar", "back", "atras", "rotacion", "rotation", "haptic", "vibracion", "brillo", "dim", "proximidad", "colgar",
    "fan", "abanico", "radial", "flotante", "float", "blueos", "notas", "notes"
)

internal fun LazyListScope.gesturesEnhancementsSection(
    shouldShowSection: (EnhancementCategory, Array<out String>) -> Boolean,
    onLaunchLineagePart: (String) -> Unit,
) {
    val showCard0 = shouldShowSection(EnhancementCategory.GESTURES, GESTURES_KEYWORDS_0)
    if (!showCard0) return
    item(key = "section_gestures") {
        GesturesEnhancementsSectionContent(
            showCard0 = showCard0,
            onLaunchLineagePart = onLaunchLineagePart,
        )
    }
}

@Composable
private fun GesturesEnhancementsSectionContent(
    showCard0: Boolean,
    onLaunchLineagePart: (String) -> Unit,
) {
    val context = LocalContext.current
    val isEs = remember { Locale.getDefault().language.equals("es", ignoreCase = true) }

    var hideGesturePill by remember { mutableStateOf(!getLineageSystemBool(context, LineageSettings.System.NAVIGATION_BAR_HINT, true)) }
    var powerTorchTimeout by remember { mutableIntStateOf(getLineageSystemInt(context, LineageSettings.System.TORCH_LONG_PRESS_POWER_TIMEOUT, 0)) }
    var powerEndCall by remember {
        mutableStateOf(
            getSecureInt(context, Settings.Secure.INCALL_POWER_BUTTON_BEHAVIOR, Settings.Secure.INCALL_POWER_BUTTON_BEHAVIOR_DEFAULT) ==
                Settings.Secure.INCALL_POWER_BUTTON_BEHAVIOR_HANGUP
        )
    }
    var proximityOnWake by remember { mutableStateOf(getLineageSystemBool(context, LineageSettings.System.PROXIMITY_ON_WAKE, false)) }
    var rotationButton by remember { mutableStateOf(getSecureBool(context, "custom_rotation_button", true)) }
    var backGestureArrow by remember { mutableStateOf(getSecureBool(context, "back_gesture_arrow", true)) }
    var threeFingerScreenshot by remember { mutableStateOf(getSystemBool(context, Settings.System.THREE_FINGER_GESTURE, false)) }
    var doubleTapSleep by remember { mutableStateOf(getLineageSystemBool(context, LineageSettings.System.DOUBLE_TAP_SLEEP_GESTURE, false)) }
    var powerTorch by remember { mutableStateOf(getLineageSystemBool(context, LineageSettings.System.TORCH_LONG_PRESS_POWER_GESTURE, false)) }
    var screenshotSound by remember { mutableStateOf(getSecureBool(context, "custom_screenshot_sound", true)) }
    val colorDisplay = remember { context.getSystemService(ColorDisplayManager::class.java) }
    var extraDimOn by remember { mutableStateOf(colorDisplay?.isReduceBrightColorsActivated ?: false) }
    var volMusicSkip by remember { mutableStateOf(getLineageSystemBool(context, LineageSettings.System.VOLBTN_MUSIC_CONTROLS, true)) }
    var sbBrightness by remember { mutableStateOf(getLineageSecureBool(context, "status_bar_brightness_control", false)) }
    var backScaleLeft by remember { mutableStateOf(Settings.Secure.getFloatForUser(context.contentResolver, "back_gesture_inset_scale_left", 1.0f, UserHandle.USER_CURRENT)) }
    var backScaleRight by remember { mutableStateOf(Settings.Secure.getFloatForUser(context.contentResolver, "back_gesture_inset_scale_right", 1.0f, UserHandle.USER_CURRENT)) }
    var navBarHint by remember { mutableStateOf(getSystemBool(context, "navigation_bar_hint", true)) }
    var hapticLevel by remember { mutableIntStateOf(getSystemInt(context, "haptic_feedback_intensity", 2).coerceIn(0, 3)) }
    // BlueOS Back Fan Menu
    var backFanEnabled by remember { mutableStateOf(getSecureBool(context, "custom_back_fan_enabled", false)) }
    var backFanTop by remember {
        mutableStateOf(
            Settings.Secure.getStringForUser(context.contentResolver, "custom_back_fan_top", UserHandle.USER_CURRENT)
                ?.takeIf { it.isNotBlank() } ?: "flash"
        )
    }
    var backFanMid by remember {
        mutableStateOf(
            Settings.Secure.getStringForUser(context.contentResolver, "custom_back_fan_mid", UserHandle.USER_CURRENT)
                ?.takeIf { it.isNotBlank() } ?: "window"
        )
    }
    var backFanBot by remember {
        mutableStateOf(
            Settings.Secure.getStringForUser(context.contentResolver, "custom_back_fan_bot", UserHandle.USER_CURRENT)
                ?.takeIf { it.isNotBlank() } ?: "screen"
        )
    }
    var backFanSlotDialog by remember { mutableStateOf<String?>(null) }
    val backFanActionValues = remember { arrayOf("flash", "window", "screen", "home", "notes", "volume") }
    val backFanActionEntries = remember(isEs) {
        if (isEs) arrayOf("Linterna", "Ventana flotante", "Captura de pantalla", "Inicio", "Notas", "Volumen")
        else arrayOf("Torch", "Floating window", "Screenshot", "Home", "Notes", "Volume")
    }
    val backFanLabel: (String) -> String = { v ->
        backFanActionEntries.getOrElse(backFanActionValues.indexOf(v).coerceAtLeast(0)) { v }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        if (showCard0) {
            SectionCard(
                title = if (isEs) "Gestos de pantalla y botones" else "Screen gestures & buttons",
                icon = Icons.Rounded.Gesture,
                tone = SectionTone.PRIMARY
            ) {
                NavigationRow(
                    icon = Icons.Rounded.PowerSettingsNew,
                    title = stringResource(R.string.custom_power_menu_title),
                    summary = stringResource(R.string.custom_power_menu_summary),
                    onClick = { onLaunchLineagePart("power_menu") }
                )
                SectionDivider()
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
            }

            SectionCard(
                title = if (isEs) "Navegación por gestos" else "Gesture navigation",
                icon = Icons.Rounded.ArrowBack,
                tone = SectionTone.PRIMARY
            ) {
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
            }

            SectionCard(
                title = if (isEs) "Menú radial al mantener Atrás" else "Hold-Back radial menu",
                icon = Icons.Rounded.ArrowBack,
                tone = SectionTone.PRIMARY
            ) {
                SwitchRow(
                    icon = Icons.Rounded.Gesture,
                    title = if (isEs) "Activar menú radial (Back Fan)" else "Enable Back Fan menu",
                    summary = if (isEs) "Mantén el gesto atrás hacia adentro 0,4 s para desplegar 3 acciones rápidas"
                    else "Hold an inward back-edge swipe for 0.4s to bloom 3 quick actions",
                    checked = backFanEnabled,
                    onCheckedChange = {
                        backFanEnabled = it
                        putSecureBool(context, "custom_back_fan_enabled", it)
                    }
                )
                AnimatedVisibility(
                    visible = backFanEnabled,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        NavigationRow(
                            icon = Icons.Rounded.Tune,
                            title = if (isEs) "Acción superior" else "Top action",
                            summary = backFanLabel(backFanTop),
                            onClick = { backFanSlotDialog = "custom_back_fan_top" }
                        )
                        SectionDivider()
                        NavigationRow(
                            icon = Icons.Rounded.Tune,
                            title = if (isEs) "Acción central" else "Middle action",
                            summary = backFanLabel(backFanMid),
                            onClick = { backFanSlotDialog = "custom_back_fan_mid" }
                        )
                        SectionDivider()
                        NavigationRow(
                            icon = Icons.Rounded.Tune,
                            title = if (isEs) "Acción inferior" else "Bottom action",
                            summary = backFanLabel(backFanBot),
                            onClick = { backFanSlotDialog = "custom_back_fan_bot" }
                        )
                    }
                }
            }

            SectionCard(
                title = if (isEs) "Pantalla y vibración" else "Display & haptics",
                icon = Icons.Rounded.Vibration,
                tone = SectionTone.PRIMARY
            ) {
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
    backFanSlotDialog?.let { slotKey ->
        val currentVal = when (slotKey) {
            "custom_back_fan_top" -> backFanTop
            "custom_back_fan_mid" -> backFanMid
            else -> backFanBot
        }
        val title = when (slotKey) {
            "custom_back_fan_top" -> if (isEs) "Acción superior" else "Top action"
            "custom_back_fan_mid" -> if (isEs) "Acción central" else "Middle action"
            else -> if (isEs) "Acción inferior" else "Bottom action"
        }
        SingleChoiceListDialog(
            title = title,
            entries = backFanActionEntries,
            values = backFanActionValues,
            selectedValue = currentVal,
            onSelect = { picked ->
                when (slotKey) {
                    "custom_back_fan_top" -> backFanTop = picked
                    "custom_back_fan_mid" -> backFanMid = picked
                    else -> backFanBot = picked
                }
                Settings.Secure.putStringForUser(
                    context.contentResolver, slotKey, picked, UserHandle.USER_CURRENT
                )
                backFanSlotDialog = null
            },
            onDismiss = { backFanSlotDialog = null }
        )
    }
}
