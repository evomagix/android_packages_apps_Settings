@file:OptIn(ExperimentalMaterial3Api::class)

package com.android.settings.custom.audio

import android.app.settings.SettingsEnums
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.media.AudioManager
import android.os.Bundle
import android.os.UserHandle
import android.provider.Settings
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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

private const val KEY_APP_VOLUMES = "custom_app_volumes"

private data class AppVolumeItem(
    val packageName: String,
    val label: String,
    val icon: Drawable?,
    val volumePercent: Int
)

class AppVolumeSettings : SettingsPreferenceFragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SettingsTheme { AppVolumeScreen() }
            }
        }
    }

    override fun getMetricsCategory(): Int = SettingsEnums.PAGE_UNKNOWN
}

@Composable
private fun AppVolumeScreen() {
    val context = LocalContext.current
    val audioManager = remember { context.getSystemService(AudioManager::class.java) }
    var apps by remember { mutableStateOf<List<AppVolumeItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { loadAudioApps(context) }
        isLoading = false
    }

    fun updateVolume(pkg: String, percent: Int) {
        val updated = apps.map { if (it.packageName == pkg) it.copy(volumePercent = percent) else it }
        apps = updated
        val serialized = updated.filter { it.volumePercent < 100 }.joinToString("|") {
            "${it.packageName}:${it.volumePercent}"
        }
        Settings.Secure.putStringForUser(
            context.contentResolver, KEY_APP_VOLUMES, serialized, UserHandle.USER_CURRENT
        )
        runCatching {
            val method = AudioManager::class.java.getMethod(
                "setAppVolume", String::class.java, Float::class.javaPrimitiveType
            )
            method.invoke(audioManager, pkg, percent / 100f)
        }
    }

    val filtered = remember(apps, searchQuery) {
        val q = searchQuery.trim().lowercase()
        apps.filter { q.isEmpty() || it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceBright)
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.VolumeUp, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(stringResource(R.string.custom_appvol_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.custom_appvol_summary), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) { Icon(Icons.Default.Clear, null) }
                }
            }
        )

        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.packageName }) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceBright)
                    ) {
                        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val bmp = remember(item.packageName) { runCatching { item.icon?.toBitmap(96, 96)?.asImageBitmap() }.getOrNull() }
                                if (bmp != null) {
                                    Image(bmp, null, modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)))
                                } else {
                                    Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant))
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(item.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Text("${item.volumePercent}%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                            Slider(
                                value = item.volumePercent.toFloat(),
                                onValueChange = { updateVolume(item.packageName, it.roundToInt()) },
                                valueRange = 0f..100f
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun loadAudioApps(context: Context): List<AppVolumeItem> {
    val pm = context.packageManager
    val raw = Settings.Secure.getStringForUser(context.contentResolver, KEY_APP_VOLUMES, UserHandle.USER_CURRENT).orEmpty()
    val saved = raw.split("|").mapNotNull { entry ->
        val sep = entry.lastIndexOf(':')
        if (sep > 0) {
            val pct = entry.substring(sep + 1).toIntOrNull()
            if (pct != null) entry.substring(0, sep) to pct else null
        } else null
    }.toMap()

    return pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
        .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 || pm.getLaunchIntentForPackage(it.packageName) != null }
        .map { info ->
            AppVolumeItem(
                packageName = info.packageName,
                label = info.loadLabel(pm).toString(),
                icon = runCatching { info.loadIcon(pm) }.getOrNull(),
                volumePercent = saved[info.packageName] ?: 100
            )
        }
        .sortedWith(compareBy<AppVolumeItem> { it.volumePercent == 100 }.thenBy { it.label.lowercase() })
}
