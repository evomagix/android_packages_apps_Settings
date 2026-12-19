/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(ExperimentalMaterial3Api::class)

package com.android.settings.custom.thermal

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
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.rounded.Speed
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

private const val KEY_THERMAL_PROFILES = "custom_thermal_profiles"

private data class ThermalAppItem(
    val packageName: String,
    val label: String,
    val icon: Drawable?,
    val profile: Int, // 0: Equilibrado, 1: Ahorro, 2: Rendimiento, 3: Juego
)

class ThermalProfilesSettings : SettingsPreferenceFragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SettingsTheme {
                    ThermalProfilesScreen()
                }
            }
        }
    }

    override fun getMetricsCategory(): Int = SettingsEnums.PAGE_UNKNOWN
}

@Composable
private fun ThermalProfilesScreen() {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<ThermalAppItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var onlyCustom by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { loadThermalApps(context) }
        isLoading = false
    }

    fun cycleProfile(pkg: String) {
        val updated = apps.map { item ->
            if (item.packageName != pkg) item else item.copy(profile = (item.profile + 1) % 4)
        }
        apps = updated
        saveProfiles(context, updated)
    }

    val filtered = remember(apps, searchQuery, onlyCustom) {
        val q = searchQuery.trim().lowercase()
        apps.filter {
            (!onlyCustom || it.profile != 0) &&
                (q.isEmpty() || it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q))
        }
    }

    val customCount = remember(apps) { apps.count { it.profile != 0 } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceBright)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Speed,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Perfiles térmicos por app",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Pulsa una app para alternar: Equilibrado, Ahorro, Rendimiento o Juego",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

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
                label = { Text("Todas (${apps.size})") }
            )
            FilterChip(
                selected = onlyCustom,
                onClick = { onlyCustom = true },
                label = { Text("Personalizadas ($customCount)") }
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
                items(filtered, key = { it.packageName }) { item ->
                    val (badgeText, badgeContainer, badgeContent) = when (item.profile) {
                        1 -> Triple(
                            "Ahorro",
                            MaterialTheme.colorScheme.tertiaryContainer,
                            MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        2 -> Triple(
                            "Rendimiento",
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        3 -> Triple(
                            "Juego",
                            MaterialTheme.colorScheme.errorContainer,
                            MaterialTheme.colorScheme.onErrorContainer
                        )
                        else -> Triple(
                            "Equilibrado",
                            MaterialTheme.colorScheme.surfaceVariant,
                            MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { cycleProfile(item.packageName) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceBright)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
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
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(badgeContainer)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = badgeContent
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun loadThermalApps(context: Context): List<ThermalAppItem> {
    val pm = context.packageManager
    val raw = Settings.Secure.getStringForUser(
        context.contentResolver, KEY_THERMAL_PROFILES, UserHandle.USER_CURRENT
    ).orEmpty()

    val saved = raw.split("|").mapNotNull { entry ->
        val sep = entry.lastIndexOf(':')
        if (sep > 0) {
            val pkg = entry.substring(0, sep)
            val mode = entry.substring(sep + 1).toIntOrNull()
            if (mode != null) pkg to mode else null
        } else null
    }.toMap()

    return pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
        .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 || pm.getLaunchIntentForPackage(it.packageName) != null }
        .map { info ->
            ThermalAppItem(
                packageName = info.packageName,
                label = info.loadLabel(pm).toString(),
                icon = runCatching { info.loadIcon(pm) }.getOrNull(),
                profile = saved[info.packageName] ?: 0
            )
        }
        .sortedWith(compareByDescending<ThermalAppItem> { it.profile != 0 }.thenBy { it.label.lowercase() })
}

private fun saveProfiles(context: Context, items: List<ThermalAppItem>) {
    val existingRaw = Settings.Secure.getStringForUser(
        context.contentResolver, KEY_THERMAL_PROFILES, UserHandle.USER_CURRENT
    ) ?: ""
    val merged = LinkedHashMap<String, Int>()
    existingRaw.split("|").forEach { entry ->
        val sep = entry.lastIndexOf(':')
        if (sep > 0) {
            val pkg = entry.substring(0, sep)
            val mode = entry.substring(sep + 1).toIntOrNull()
            if (mode != null && mode != 0) merged[pkg] = mode
        }
    }
    items.forEach { item ->
        if (item.profile != 0) merged[item.packageName] = item.profile
        else merged.remove(item.packageName)
    }
    val serialized = merged.entries.joinToString("|") { "${it.key}:${it.value}" }
    Settings.Secure.putStringForUser(
        context.contentResolver, KEY_THERMAL_PROFILES, serialized, UserHandle.USER_CURRENT
    )
}
