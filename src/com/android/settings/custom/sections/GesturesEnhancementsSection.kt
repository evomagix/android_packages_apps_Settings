/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.custom

import android.content.ComponentName
import android.content.Intent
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
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TouchApp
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
import com.android.settings.gestures.quicklaunch.QuickLaunchHelper
import kotlinx.coroutines.launch
import java.util.Locale
import androidx.compose.foundation.lazy.LazyListScope

private val GESTURES_KEYWORDS_0 = arrayOf(
    "button", "botones", "power", "gestos", "gesture", "touch", "columbus", "quick tap", "toque rapido", "trasero"
)
private val GESTURES_KEYWORDS_1 = arrayOf(
    "gestos", "gesture", "linterna", "torch", "3 dedos", "screenshot", "captura", "doble toque",
                "pildora", "navbar", "back", "atras", "rotacion", "rotation", "haptic", "vibracion", "brillo", "dim", "proximidad", "colgar",
                "huella", "fingerprint", "quick launch", "inicio rapido", "atajos"
)

internal fun LazyListScope.gesturesEnhancementsSection(
    shouldShowSection: (EnhancementCategory, Array<out String>) -> Boolean,
    onLaunchLineagePart: (String) -> Unit,
) {
    val showCard0 = shouldShowSection(EnhancementCategory.GESTURES, GESTURES_KEYWORDS_0)
    val showCard1 = shouldShowSection(EnhancementCategory.GESTURES, GESTURES_KEYWORDS_1)
    if (!showCard0 && !showCard1) return
    item(key = "section_gestures") {
        GesturesEnhancementsSectionContent(
            showCard0 = showCard0,
            showCard1 = showCard1,
            onLaunchLineagePart = onLaunchLineagePart,
        )
    }
}

@Composable
private fun GesturesEnhancementsSectionContent(
    showCard0: Boolean,
    showCard1: Boolean,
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

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        val udfpsQuickLaunchSupported = remember(context) {
            QuickLaunchHelper.getInstance(context).isUdfpsSupported()
        }
        if (showCard0) {
            SectionCard(
                title = if (isEs) "Botones físicos y accesos" else "Hardware buttons & shortcuts",
                icon = Icons.Rounded.TouchApp,
                tone = SectionTone.PRIMARY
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
                if (udfpsQuickLaunchSupported) {
                    SectionDivider()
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
                }
            }
        }
        if (showCard1) {
            SectionCard(
                title = if (isEs) "Gestos de pantalla y linterna" else "Screen gestures & torch",
                icon = Icons.Rounded.Gesture,
                tone = SectionTone.PRIMARY
            ) {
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
}
