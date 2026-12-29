/*
 * SPDX-FileCopyrightText: 2026 Lunaris-AOSP
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(ExperimentalMaterial3Api::class)

package com.android.settings.custom.automation

import android.app.TimePickerDialog
import android.app.settings.SettingsEnums
import android.content.Context
import android.os.Bundle
import android.os.UserHandle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.android.settings.SettingsPreferenceFragment
import com.android.settings.custom.CustomSwitch
import com.android.settingslib.spa.framework.theme.SettingsTheme
import java.util.Locale

class SleepModeSettings : SettingsPreferenceFragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SettingsTheme { SleepModeScreen() }
            }
        }
    }

    override fun getMetricsCategory(): Int = SettingsEnums.PAGE_UNKNOWN
}

private fun getSecInt(ctx: Context, key: String, def: Int): Int =
    Settings.Secure.getIntForUser(ctx.contentResolver, key, def, UserHandle.USER_CURRENT)

private fun putSecInt(ctx: Context, key: String, value: Int) {
    Settings.Secure.putIntForUser(ctx.contentResolver, key, value, UserHandle.USER_CURRENT)
}

@Composable
private fun SleepModeScreen() {
    val context = LocalContext.current
    val isEs = remember { Locale.getDefault().language.equals("es", ignoreCase = true) }

    var enabled by remember { mutableStateOf(getSecInt(context, Settings.Secure.SLEEP_MODE_ENABLED, 0) == 1) }
    var autoMode by remember { mutableIntStateOf(getSecInt(context, Settings.Secure.SLEEP_MODE_AUTO_MODE, 0).coerceIn(0, 4)) }
    val savedTime = remember {
        Settings.Secure.getStringForUser(
            context.contentResolver, Settings.Secure.SLEEP_MODE_AUTO_TIME, UserHandle.USER_CURRENT
        )?.takeIf { it.contains(",") } ?: "22:00,07:00"
    }
    var startTime by remember { mutableStateOf(savedTime.substringBefore(",").trim()) }
    var endTime by remember { mutableStateOf(savedTime.substringAfter(",").trim()) }

    var wifiOff by remember { mutableStateOf(getSecInt(context, Settings.Secure.SLEEP_MODE_WIFI_TOGGLE, 1) == 1) }
    var btOff by remember { mutableStateOf(getSecInt(context, Settings.Secure.SLEEP_MODE_BLUETOOTH_TOGGLE, 1) == 1) }
    var dataOff by remember { mutableStateOf(getSecInt(context, Settings.Secure.SLEEP_MODE_CELLULAR_TOGGLE, 0) == 1) }
    var sensorsOff by remember { mutableStateOf(getSecInt(context, Settings.Secure.SLEEP_MODE_SENSORS_TOGGLE, 0) == 1) }
    var grayscaleOn by remember { mutableStateOf(getSecInt(context, Settings.Secure.SLEEP_MODE_GRAYSCALE_TOGGLE, 1) == 1) }
    var batterySaverOn by remember { mutableStateOf(getSecInt(context, Settings.Secure.SLEEP_MODE_BATTERY_SAVER_TOGGLE, 1) == 1) }
    var ringerMode by remember { mutableIntStateOf(getSecInt(context, Settings.Secure.SLEEP_MODE_RINGER_MODE, 2).coerceIn(0, 3)) }

    fun saveTimes(s: String, e: String) {
        startTime = s
        endTime = e
        Settings.Secure.putStringForUser(
            context.contentResolver, Settings.Secure.SLEEP_MODE_AUTO_TIME, "$s,$e", UserHandle.USER_CURRENT
        )
    }

    fun pickTime(current: String, onPicked: (String) -> Unit) {
        val parts = current.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 22
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        TimePickerDialog(
            context,
            { _, hour, minute -> onPicked(String.format(Locale.US, "%02d:%02d", hour, minute)) },
            h,
            m,
            true,
        ).show()
    }

    val scheduleOptions = if (isEs) listOf(
        0 to "Manual",
        1 to "Ocaso → Amanecer",
        2 to "Horario fijo",
        3 to "Ocaso → Hora",
        4 to "Hora → Amanecer",
    ) else listOf(
        0 to "Manual",
        1 to "Sunset → Sunrise",
        2 to "Custom time",
        3 to "Sunset → Time",
        4 to "Time → Sunrise",
    )

    val ringerOptions = if (isEs) listOf("Igual", "Vibrar", "No molestar", "Silencio")
    else listOf("Unchanged", "Vibrate", "DND", "Silent")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header + Manual toggle
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            enabled = !enabled
                            putSecInt(context, Settings.Secure.SLEEP_MODE_ENABLED, if (enabled) 1 else 0)
                        }
                        .padding(16.dp),
                ) {
                    Icon(Icons.Rounded.Bedtime, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (isEs) "Modo Sueño activo" else "Sleep Mode active",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (isEs) "Aplica el perfil nocturno ahora y restaura todo al desactivar"
                            else "Apply night profile now and restore everything when turned off",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    CustomSwitch(
                        checked = enabled,
                        onCheckedChange = {
                            enabled = it
                            putSecInt(context, Settings.Secure.SLEEP_MODE_ENABLED, if (it) 1 else 0)
                        },
                    )
                }
            }
        }

        // Schedule Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Schedule, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isEs) "Programación automática" else "Automatic schedule",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        scheduleOptions.chunked(2).forEach { rowItems ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                rowItems.forEach { (id, label) ->
                                    FilterChip(
                                        selected = autoMode == id,
                                        onClick = {
                                            autoMode = id
                                            putSecInt(context, Settings.Secure.SLEEP_MODE_AUTO_MODE, id)
                                        },
                                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }

                    if (autoMode == 2 || autoMode == 3 || autoMode == 4) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            if (autoMode == 2 || autoMode == 4) {
                                OutlinedButton(
                                    onClick = { pickTime(startTime) { saveTimes(it, endTime) } },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(if (isEs) "Inicio: $startTime" else "Start: $startTime")
                                }
                            }
                            if (autoMode == 2 || autoMode == 3) {
                                OutlinedButton(
                                    onClick = { pickTime(endTime) { saveTimes(startTime, it) } },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(if (isEs) "Fin: $endTime" else "End: $endTime")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Actions Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isEs) "Acciones al entrar en Modo Sueño" else "Actions during Sleep Mode",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    SleepToggleRow(
                        title = if (isEs) "Apagar Wi-Fi" else "Turn off Wi-Fi",
                        checked = wifiOff,
                        onCheckedChange = {
                            wifiOff = it
                            putSecInt(context, Settings.Secure.SLEEP_MODE_WIFI_TOGGLE, if (it) 1 else 0)
                        },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                    SleepToggleRow(
                        title = if (isEs) "Apagar Bluetooth" else "Turn off Bluetooth",
                        checked = btOff,
                        onCheckedChange = {
                            btOff = it
                            putSecInt(context, Settings.Secure.SLEEP_MODE_BLUETOOTH_TOGGLE, if (it) 1 else 0)
                        },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                    SleepToggleRow(
                        title = if (isEs) "Apagar datos móviles" else "Turn off mobile data",
                        checked = dataOff,
                        onCheckedChange = {
                            dataOff = it
                            putSecInt(context, Settings.Secure.SLEEP_MODE_CELLULAR_TOGGLE, if (it) 1 else 0)
                        },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                    SleepToggleRow(
                        title = if (isEs) "Cortar todos los sensores (privacidad)" else "Disable all sensors (privacy)",
                        checked = sensorsOff,
                        onCheckedChange = {
                            sensorsOff = it
                            putSecInt(context, Settings.Secure.SLEEP_MODE_SENSORS_TOGGLE, if (it) 1 else 0)
                        },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                    SleepToggleRow(
                        title = if (isEs) "Activar escala de grises" else "Enable grayscale",
                        checked = grayscaleOn,
                        onCheckedChange = {
                            grayscaleOn = it
                            putSecInt(context, Settings.Secure.SLEEP_MODE_GRAYSCALE_TOGGLE, if (it) 1 else 0)
                        },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                    SleepToggleRow(
                        title = if (isEs) "Activar Ahorro de batería" else "Enable Battery Saver",
                        checked = batterySaverOn,
                        onCheckedChange = {
                            batterySaverOn = it
                            putSecInt(context, Settings.Secure.SLEEP_MODE_BATTERY_SAVER_TOGGLE, if (it) 1 else 0)
                        },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))

                    Text(
                        text = if (isEs) "Modo de sonido / No molestar" else "Ringer / Do Not Disturb",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ringerOptions.forEachIndexed { idx, label ->
                            SegmentedButton(
                                selected = ringerMode == idx,
                                onClick = {
                                    ringerMode = idx
                                    putSecInt(context, Settings.Secure.SLEEP_MODE_RINGER_MODE, idx)
                                },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = ringerOptions.size),
                                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SleepToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
        CustomSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
