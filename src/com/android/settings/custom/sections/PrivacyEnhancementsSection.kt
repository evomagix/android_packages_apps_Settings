/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.custom

import android.hardware.SensorPrivacyManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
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

private val PRIVACY_KEYWORDS_0 = arrayOf(
    "privacy", "privacidad", "obscura",
                "applock", "bloqueo", "firewall", "seguridad", "security",
                "tracker", "rastreador", "appwatch", "spoof", "pif", "trickystore", "keybox", "gameprops", "voltage"
)
private val PRIVACY_KEYWORDS_1 = arrayOf(
    "privacy", "privacidad", "sensor", "usb", "clipboard", "portapapeles", "power", "bloqueo", "secure", "captura", "paste", "pegado"
)

internal fun LazyListScope.privacyEnhancementsSection(
    shouldShowSection: (EnhancementCategory, Array<out String>) -> Boolean,
    onLaunchSubSetting: (String, Int) -> Unit,
) {
    val showCard0 = shouldShowSection(EnhancementCategory.PRIVACY, PRIVACY_KEYWORDS_0)
    val showCard1 = shouldShowSection(EnhancementCategory.PRIVACY, PRIVACY_KEYWORDS_1)
    if (!showCard0 && !showCard1) return
    item(key = "section_privacy") {
        PrivacyEnhancementsSectionContent(
            showCard0 = showCard0,
            showCard1 = showCard1,
            onLaunchSubSetting = onLaunchSubSetting,
        )
    }
}

@Composable
private fun PrivacyEnhancementsSectionContent(
    showCard0: Boolean,
    showCard1: Boolean,
    onLaunchSubSetting: (String, Int) -> Unit,
) {
    val context = LocalContext.current
    val isEs = remember { Locale.getDefault().language.equals("es", ignoreCase = true) }

    var showClipboardOverlay by remember { mutableStateOf(getSecureBool(context, "custom_show_clipboard_overlay", true)) }
    var clipboardAutoClearSec by remember { mutableIntStateOf(getSecureInt(context, "custom_clipboard_auto_clear_sec", 0)) }
    val sensorPrivacy = remember { context.getSystemService(SensorPrivacyManager::class.java) }
    var allSensorsOff by remember { mutableStateOf(sensorPrivacy?.isAllSensorPrivacyEnabled ?: false) }
    var usbBlockLocked by remember { mutableStateOf(getSecureBool(context, "custom_usb_block_locked", false)) }
    var lockBlockPower by remember { mutableStateOf(getSecureBool(context, "custom_lockscreen_block_power", false)) }
    var disableSecureWin by remember { mutableStateOf(getSecureBool(context, "disable_secure_windows", false)) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        if (showCard0) {
            SectionCard(
                title = if (isEs) "Control y bloqueo de apps" else "App protection & control",
                icon = Icons.Rounded.Lock,
                tone = SectionTone.PRIMARY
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
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Shield,
                    title = stringResource(R.string.custom_tracker_shield_title),
                    summary = if (isEs) "Detecta y bloquea rastreadores DNS/SDK y audita cambios en apps (AppWatch)"
                    else "Detect and block DNS/SDK trackers and monitor app changes (AppWatch)",
                    onClick = {
                        onLaunchSubSetting("com.android.settings.tracker.PrivacyHomeSettings", R.string.custom_tracker_shield_title)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Security,
                    title = stringResource(R.string.custom_spoofing_title),
                    summary = if (isEs) "Gestiona pif.json, keybox.xml (KeyMint v4+), Google Fotos y GameProps"
                    else "Manage pif.json, keybox.xml (KeyMint v4+), Google Photos, and GameProps",
                    onClick = {
                        onLaunchSubSetting("com.android.settings.custom.spoof.SpoofingSettings", R.string.custom_spoofing_title)
                    }
                )
            }
        }
        if (showCard1) {
            SectionCard(
                title = if (isEs) "Dispositivo, sensores y pantalla" else "Device, sensors & screen",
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
            }

            SectionCard(
                title = if (isEs) "Portapapeles" else "Clipboard",
                icon = Icons.Rounded.Tune,
                tone = SectionTone.PRIMARY
            ) {
                NavigationRow(
                    icon = Icons.Rounded.Shield,
                    title = stringResource(R.string.custom_secure_paste_title),
                    summary = if (isEs) "Controla qué apps pueden leer el portapapeles sin pulsar Pegar"
                    else "Control which apps can read clipboard content without an explicit Paste",
                    onClick = {
                        onLaunchSubSetting("com.android.settings.custom.privacy.ClipboardAccessSettings", R.string.custom_secure_paste_title)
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
}
