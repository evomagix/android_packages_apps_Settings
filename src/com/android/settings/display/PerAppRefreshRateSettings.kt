/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(ExperimentalMaterial3Api::class)

package com.android.settings.display

import android.app.settings.SettingsEnums
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.provider.Settings
import android.view.Display
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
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
import com.android.settingslib.spa.framework.theme.SettingsTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private data class AppRefreshItem(
    val packageName: String,
    val label: String,
    val icon: Drawable?,
    val refreshRate: Int, // 0 = Default
)

class PerAppRefreshRateSettings : SettingsPreferenceFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SettingsTheme {
                    PerAppRefreshRateScreen()
                }
            }
        }
    }

    override fun getMetricsCategory(): Int = SettingsEnums.PAGE_UNKNOWN
}

@Composable
private fun PerAppRefreshRateScreen() {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<AppRefreshItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var onlyCustom by remember { mutableStateOf(false) }

    val availableRates = remember { getSupportedRefreshRates(context) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { loadAppsWithRates(context) }
        isLoading = false
    }

    val filteredApps = remember(apps, searchQuery, onlyCustom) {
        val q = searchQuery.trim().lowercase()
        apps.filter { item ->
            (!onlyCustom || item.refreshRate > 0) &&
                (q.isEmpty() || item.label.lowercase().contains(q) || item.packageName.lowercase().contains(q))
        }
    }

    val customCount = remember(apps) { apps.count { it.refreshRate > 0 } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            placeholder = { Text(stringResource(R.string.search_apps)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = null)
                    }
                }
            }
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !onlyCustom,
                onClick = { onlyCustom = false },
                label = { Text("${stringResource(R.string.per_app_refresh_rate_filter_all)} (${apps.size})") }
            )
            FilterChip(
                selected = onlyCustom,
                onClick = { onlyCustom = true },
                label = { Text("${stringResource(R.string.per_app_refresh_rate_filter_custom)} ($customCount)") }
            )
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredApps, key = { it.packageName }) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceBright
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val bmp = remember(item.packageName) {
                                    runCatching { item.icon?.toBitmap(96, 96)?.asImageBitmap() }.getOrNull()
                                }
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.packageName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = item.refreshRate == 0,
                                    onClick = {
                                        apps = updateAppRate(context, apps, item.packageName, 0)
                                    },
                                    label = { Text(stringResource(R.string.per_app_refresh_rate_default)) }
                                )
                                availableRates.forEach { hz ->
                                    FilterChip(
                                        selected = item.refreshRate == hz,
                                        onClick = {
                                            apps = updateAppRate(context, apps, item.packageName, hz)
                                        },
                                        label = { Text("${hz}Hz") }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun getSupportedRefreshRates(context: Context): List<Int> {
    val dm = context.getSystemService(DisplayManager::class.java)
    val display = dm?.getDisplay(Display.DEFAULT_DISPLAY) ?: return listOf(60, 120)
    val rates = display.supportedModes
        .map { it.refreshRate.roundToInt() }
        .filter { it >= 60 }
        .distinct()
        .sorted()
    return rates.ifEmpty { listOf(60, 120) }
}

private fun loadAppsWithRates(context: Context): List<AppRefreshItem> {
    val pm = context.packageManager
    val savedMap = readSavedRates(context)
    val flags = PackageManager.ApplicationInfoFlags.of(0)
    return pm.getInstalledApplications(flags)
        .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 || pm.getLaunchIntentForPackage(it.packageName) != null }
        .map { info ->
            AppRefreshItem(
                packageName = info.packageName,
                label = info.loadLabel(pm).toString(),
                icon = runCatching { info.loadIcon(pm) }.getOrNull(),
                refreshRate = savedMap[info.packageName] ?: 0
            )
        }
        .sortedWith(compareByDescending<AppRefreshItem> { it.refreshRate > 0 }.thenBy { it.label.lowercase() })
}

private fun readSavedRates(context: Context): Map<String, Int> {
    val raw = Settings.System.getString(context.contentResolver, Settings.System.PER_APP_REFRESH_RATE)
        ?: return emptyMap()
    val map = mutableMapOf<String, Int>()
    for (entry in raw.split(",")) {
        val sep = entry.indexOf(':')
        if (sep > 0 && sep < entry.length - 1) {
            val pkg = entry.substring(0, sep).trim()
            val hz = entry.substring(sep + 1).trim().toFloatOrNull()?.roundToInt() ?: 0
            if (pkg.isNotEmpty() && hz > 0) map[pkg] = hz
        }
    }
    return map
}

private fun updateAppRate(
    context: Context,
    current: List<AppRefreshItem>,
    packageName: String,
    newRate: Int
): List<AppRefreshItem> {
    val updated = current.map {
        if (it.packageName == packageName) it.copy(refreshRate = newRate) else it
    }
    val serialized = updated
        .filter { it.refreshRate > 0 }
        .joinToString(",") { "${it.packageName}:${it.refreshRate}" }
    Settings.System.putString(context.contentResolver, Settings.System.PER_APP_REFRESH_RATE, serialized)
    return updated
}
