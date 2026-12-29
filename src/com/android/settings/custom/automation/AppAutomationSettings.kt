@file:OptIn(ExperimentalMaterial3Api::class)

package com.android.settings.custom.automation

import android.app.settings.SettingsEnums
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.UserHandle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.SensorsOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.android.settings.R
import com.android.settings.SettingsPreferenceFragment
import com.android.settings.custom.CustomSwitch
import com.android.settingslib.spa.framework.theme.SettingsTheme
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val KEY_APP_AUTOMATION = "custom_app_automation"

private data class AutoAppItem(
    val packageName: String,
    val label: String,
    val icon: Drawable?,
    val hz: Int,           // 0=Auto, 60=60Hz, 120=120Hz
    val rotation: Int,     // 0=Sistema, 1=Girar, 2=Vertical
    val grayscale: Boolean,
    val blockSensors: Boolean,
) {
    val hasAutomationRule: Boolean get() = hz != 0 || rotation != 0 || grayscale
    val hasRule: Boolean get() = hasAutomationRule || blockSensors
}

class AppAutomationSettings : SettingsPreferenceFragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SettingsTheme { AppAutomationScreen() }
            }
        }
    }

    override fun getMetricsCategory(): Int = SettingsEnums.PAGE_UNKNOWN
}

@Composable
private fun AppAutomationScreen() {
    val context = LocalContext.current
    val isEs = remember { Locale.getDefault().language.equals("es", ignoreCase = true) }
    var apps by remember { mutableStateOf<List<AutoAppItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var onlyConfigured by remember { mutableStateOf(false) }
    var sensorBlockGlobal by remember {
        mutableStateOf(Settings.Global.getInt(context.contentResolver, Settings.Global.SENSOR_BLOCK, 0) == 1)
    }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { loadAutoApps(context) }
        isLoading = false
    }

    fun updateApp(pkg: String, transform: (AutoAppItem) -> AutoAppItem) {
        val updated = apps.map { if (it.packageName == pkg) transform(it) else it }
        apps = updated
        val serialized = updated.filter { it.hasAutomationRule }.joinToString("|") {
            "${it.packageName}:${it.hz},${it.rotation},${if (it.grayscale) 1 else 0}"
        }
        Settings.Secure.putStringForUser(
            context.contentResolver, KEY_APP_AUTOMATION, serialized, UserHandle.USER_CURRENT
        )
        val blockedSensors = updated.filter { it.blockSensors }.map { it.packageName }.sorted()
        Settings.Global.putString(
            context.contentResolver,
            Settings.Global.SENSOR_BLOCKED_APP,
            blockedSensors.joinToString("|"),
        )
        if (blockedSensors.isNotEmpty() && !sensorBlockGlobal) {
            sensorBlockGlobal = true
            Settings.Global.putInt(context.contentResolver, Settings.Global.SENSOR_BLOCK, 1)
        }
    }

    val filtered = remember(apps, searchQuery, onlyConfigured) {
        val q = searchQuery.trim().lowercase()
        apps.filter {
            (!onlyConfigured || it.hasRule) &&
                (q.isEmpty() || it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q))
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceBright)
        ) {
            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(stringResource(R.string.custom_app_auto_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        if (isEs) "Hz, rotación, modo lectura y bloqueo de sensores de movimiento por app"
                        else "Hz, rotation, reading mode, and motion sensor blocking per app",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.SensorsOff, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (isEs) "SensorBlock (bloquear sensores de movimiento)" else "SensorBlock (block motion sensors)",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        if (isEs) "Impide que las apps marcadas lean acelerómetro, giroscopio y podómetro"
                        else "Stop marked apps from reading accelerometer, gyroscope, and step counter",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(8.dp))
                CustomSwitch(
                    checked = sensorBlockGlobal,
                    onCheckedChange = {
                        sensorBlockGlobal = it
                        Settings.Global.putInt(
                            context.contentResolver,
                            Settings.Global.SENSOR_BLOCK,
                            if (it) 1 else 0,
                        )
                    }
                )
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            placeholder = { Text(stringResource(R.string.search_apps)) },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) { Icon(Icons.Default.Clear, null) }
                }
            }
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !onlyConfigured, onClick = { onlyConfigured = false }, label = { Text(stringResource(R.string.custom_filter_all, apps.size)) })
            FilterChip(selected = onlyConfigured, onClick = { onlyConfigured = true }, label = { Text(stringResource(R.string.custom_filter_active, apps.count { it.hasRule })) })
        }

        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.packageName }) { item ->
                    val hzLabel = when (item.hz) { 60 -> "60Hz"; 120 -> "120Hz"; else -> stringResource(R.string.custom_hz_auto) }
                    val rotLabel = when (item.rotation) { 1 -> stringResource(R.string.custom_rot_rotate); 2 -> stringResource(R.string.custom_rot_portrait); else -> stringResource(R.string.custom_rot_system) }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceBright)
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val bmp = remember(item.packageName) { runCatching { item.icon?.toBitmap(96, 96)?.asImageBitmap() }.getOrNull() }
                                if (bmp != null) {
                                    Image(bmp, null, modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)))
                                } else {
                                    Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant))
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(item.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                            ) {
                                FilterChip(
                                    selected = item.hz != 0,
                                    onClick = {
                                        val nextHz = when (item.hz) { 0 -> 60; 60 -> 120; else -> 0 }
                                        updateApp(item.packageName) { it.copy(hz = nextHz) }
                                    },
                                    label = { Text(hzLabel) }
                                )
                                FilterChip(
                                    selected = item.rotation != 0,
                                    onClick = {
                                        val nextRot = (item.rotation + 1) % 3
                                        updateApp(item.packageName) { it.copy(rotation = nextRot) }
                                    },
                                    label = { Text(rotLabel) }
                                )
                                FilterChip(
                                    selected = item.grayscale,
                                    onClick = {
                                        updateApp(item.packageName) { it.copy(grayscale = !it.grayscale) }
                                    },
                                    label = { Text(if (item.grayscale) stringResource(R.string.custom_gray_on) else stringResource(R.string.custom_gray_read)) }
                                )
                                FilterChip(
                                    selected = item.blockSensors,
                                    onClick = {
                                        updateApp(item.packageName) { it.copy(blockSensors = !it.blockSensors) }
                                    },
                                    label = {
                                        Text(
                                            if (item.blockSensors) (if (isEs) "Sensores OFF" else "Sensors OFF")
                                            else (if (isEs) "Sensores" else "Sensors")
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun loadAutoApps(context: Context): List<AutoAppItem> {
    val pm = context.packageManager
    val raw = Settings.Secure.getStringForUser(context.contentResolver, KEY_APP_AUTOMATION, UserHandle.USER_CURRENT).orEmpty()
    val saved = raw.split("|").mapNotNull { entry ->
        val sep = entry.lastIndexOf(':')
        if (sep > 0) {
            val parts = entry.substring(sep + 1).split(",")
            if (parts.size == 3) entry.substring(0, sep) to Triple(parts[0].toIntOrNull() ?: 0, parts[1].toIntOrNull() ?: 0, parts[2] == "1")
            else null
        } else null
    }.toMap()

    val blockedSensors = Settings.Global.getString(
        context.contentResolver, Settings.Global.SENSOR_BLOCKED_APP
    ).orEmpty().split("|").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    return pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
        .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 || pm.getLaunchIntentForPackage(it.packageName) != null }
        .map { info ->
            val r = saved[info.packageName]
            AutoAppItem(
                packageName = info.packageName,
                label = info.loadLabel(pm).toString(),
                icon = runCatching { info.loadIcon(pm) }.getOrNull(),
                hz = r?.first ?: 0,
                rotation = r?.second ?: 0,
                grayscale = r?.third ?: false,
                blockSensors = info.packageName in blockedSensors,
            )
        }
        .sortedWith(compareByDescending<AutoAppItem> { it.hasRule }.thenBy { it.label.lowercase() })
}
