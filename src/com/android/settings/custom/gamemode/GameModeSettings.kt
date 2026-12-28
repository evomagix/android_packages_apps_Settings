@file:OptIn(ExperimentalMaterial3Api::class)

package com.android.settings.custom.gamemode

import com.android.settings.custom.CustomSwitch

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
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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

private data class GameAppItem(
    val packageName: String,
    val label: String,
    val icon: Drawable?,
    val isCategoryGame: Boolean,
    val isManual: Boolean
)

class GameModeSettings : SettingsPreferenceFragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SettingsTheme { GameModeScreen() }
            }
        }
    }

    override fun getMetricsCategory(): Int = SettingsEnums.PAGE_UNKNOWN
}

@Composable
private fun GameModeScreen() {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(getBool(context, "custom_game_mode_enabled", true)) }
    var autoDetect by remember { mutableStateOf(getBool(context, "custom_game_mode_auto_detect", true)) }
    var perf by remember { mutableStateOf(getBool(context, "custom_game_mode_perf", true)) }
    var hz120 by remember { mutableStateOf(getBool(context, "custom_game_mode_120hz", true)) }
    var lockBright by remember { mutableStateOf(getBool(context, "custom_game_mode_lock_brightness", true)) }
    var blockHeadsup by remember { mutableStateOf(getBool(context, "custom_game_mode_block_headsup", true)) }
    var dnd by remember { mutableStateOf(getBool(context, "custom_game_mode_dnd", false)) }
    var blockGestures by remember { mutableStateOf(getBool(context, "custom_game_mode_block_gestures", true)) }

    var apps by remember { mutableStateOf<List<GameAppItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { loadGameApps(context) }
        isLoading = false
    }

    fun toggleManualPkg(pkg: String, enable: Boolean) {
        val updated = apps.map { if (it.packageName == pkg) it.copy(isManual = enable) else it }
        apps = updated
        val serialized = updated.filter { it.isManual }.joinToString("|") { it.packageName }
        Settings.Secure.putStringForUser(
            context.contentResolver, "custom_game_mode_packages", serialized, UserHandle.USER_CURRENT
        )
    }

    val filtered = remember(apps, searchQuery) {
        val q = searchQuery.trim().lowercase()
        apps.filter { q.isEmpty() || it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceBright)
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.SportsEsports, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.custom_gamemode_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.custom_gamemode_summary), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    CustomSwitch(checked = enabled, onCheckedChange = { enabled = it; putBool(context, "custom_game_mode_enabled", it) })
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(Modifier.fillMaxWidth()) {
                    GameSwitchRow(stringResource(R.string.custom_gamemode_autodetect_title), stringResource(R.string.custom_gamemode_autodetect_summary), autoDetect) {
                        autoDetect = it; putBool(context, "custom_game_mode_auto_detect", it)
                    }
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    GameSwitchRow(stringResource(R.string.custom_gamemode_perf_title), stringResource(R.string.custom_gamemode_perf_summary), perf) {
                        perf = it; putBool(context, "custom_game_mode_perf", it)
                    }
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    GameSwitchRow(stringResource(R.string.custom_gamemode_120hz_title), stringResource(R.string.custom_gamemode_120hz_summary), hz120) {
                        hz120 = it; putBool(context, "custom_game_mode_120hz", it)
                    }
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    GameSwitchRow(stringResource(R.string.custom_gamemode_bright_title), stringResource(R.string.custom_gamemode_bright_summary), lockBright) {
                        lockBright = it; putBool(context, "custom_game_mode_lock_brightness", it)
                    }
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    GameSwitchRow(stringResource(R.string.custom_gamemode_headsup_title), stringResource(R.string.custom_gamemode_headsup_summary), blockHeadsup) {
                        blockHeadsup = it; putBool(context, "custom_game_mode_block_headsup", it)
                    }
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    GameSwitchRow(stringResource(R.string.custom_gamemode_dnd_title), stringResource(R.string.custom_gamemode_dnd_summary), dnd) {
                        dnd = it; putBool(context, "custom_game_mode_dnd", it)
                    }
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    GameSwitchRow(stringResource(R.string.custom_gamemode_gestures_title), stringResource(R.string.custom_gamemode_gestures_summary), blockGestures) {
                        blockGestures = it; putBool(context, "custom_game_mode_block_gestures", it)
                    }
                }
            }
        }

        item {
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
        }

        if (isLoading) {
            item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
        } else {
            items(filtered, key = { it.packageName }) { item ->
                val isAutoGame = autoDetect && item.isCategoryGame
                val activeForApp = item.isManual || isAutoGame
                Card(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = !isAutoGame) { toggleManualPkg(item.packageName, !item.isManual) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceBright)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val bmp = remember(item.packageName) { runCatching { item.icon?.toBitmap(96, 96)?.asImageBitmap() }.getOrNull() }
                        if (bmp != null) {
                            Image(bmp, null, modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)))
                        } else {
                            Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = if (item.isCategoryGame) stringResource(R.string.custom_gamemode_detected_pkg, item.packageName) else item.packageName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        CustomSwitch(
                            checked = activeForApp,
                            enabled = !isAutoGame,
                            onCheckedChange = { toggleManualPkg(item.packageName, it) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GameSwitchRow(title: String, summary: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }.padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        CustomSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun getBool(context: Context, key: String, def: Boolean): Boolean =
    Settings.Secure.getIntForUser(context.contentResolver, key, if (def) 1 else 0, UserHandle.USER_CURRENT) == 1

private fun putBool(context: Context, key: String, value: Boolean) {
    Settings.Secure.putIntForUser(context.contentResolver, key, if (value) 1 else 0, UserHandle.USER_CURRENT)
}

private fun loadGameApps(context: Context): List<GameAppItem> {
    val pm = context.packageManager
    val raw = Settings.Secure.getStringForUser(context.contentResolver, "custom_game_mode_packages", UserHandle.USER_CURRENT).orEmpty()
    val manualSet = raw.split("|").filter { it.isNotEmpty() }.toSet()

    return pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
        .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 || pm.getLaunchIntentForPackage(it.packageName) != null }
        .map { info ->
            GameAppItem(
                packageName = info.packageName,
                label = info.loadLabel(pm).toString(),
                icon = runCatching { info.loadIcon(pm) }.getOrNull(),
                isCategoryGame = info.category == ApplicationInfo.CATEGORY_GAME,
                isManual = info.packageName in manualSet
            )
        }
        .sortedWith(compareByDescending<GameAppItem> { it.isManual || it.isCategoryGame }.thenBy { it.label.lowercase() })
}
