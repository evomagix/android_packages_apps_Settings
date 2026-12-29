/*
 * SPDX-FileCopyrightText: 2026 GrapheneOS
 * SPDX-FileCopyrightText: 2026 VoltageOS
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(ExperimentalMaterial3Api::class)

package com.android.settings.custom.privacy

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
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.android.settings.SettingsPreferenceFragment
import com.android.settings.custom.CustomSwitch
import com.android.settingslib.spa.framework.theme.SettingsTheme
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val KEY_DEFAULT_PASTE_ONLY = "custom_secure_paste_default"
private const val KEY_BLOCKED_NOTIFY = "custom_secure_paste_notify"
private const val KEY_ALLOWED_PKGS = "custom_secure_paste_allowed_pkgs"
private const val KEY_BLOCKED_PKGS = "custom_secure_paste_blocked_pkgs"

private data class ClipboardAppEntry(
    val packageName: String,
    val label: String,
    val icon: Drawable?,
    val mode: Int, // 0 = default, 1 = always allow, 2 = paste only
)

class ClipboardAccessSettings : SettingsPreferenceFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SettingsTheme {
                    ClipboardAccessScreen()
                }
            }
        }
    }

    override fun getMetricsCategory(): Int = SettingsEnums.PAGE_UNKNOWN
}

@Composable
private fun ClipboardAccessScreen() {
    val context = LocalContext.current
    val isEs = remember { Locale.getDefault().language.equals("es", ignoreCase = true) }

    var defaultPasteOnly by remember {
        mutableStateOf(
            Settings.Secure.getIntForUser(
                context.contentResolver, KEY_DEFAULT_PASTE_ONLY, 0, UserHandle.USER_CURRENT
            ) == 1
        )
    }
    var notifyBlocked by remember {
        mutableStateOf(
            Settings.Secure.getIntForUser(
                context.contentResolver, KEY_BLOCKED_NOTIFY, 1, UserHandle.USER_CURRENT
            ) != 0
        )
    }
    var searchQuery by remember { mutableStateOf("") }
    var apps by remember { mutableStateOf<List<ClipboardAppEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { loadUserApps(context) }
        isLoading = false
    }

    fun updateAppMode(pkg: String, newMode: Int) {
        apps = apps.map { if (it.packageName == pkg) it.copy(mode = newMode) else it }
        val allowed = apps.filter { it.mode == 1 }.map { it.packageName }.joinToString("|")
        val blocked = apps.filter { it.mode == 2 }.map { it.packageName }.joinToString("|")
        Settings.Secure.putStringForUser(context.contentResolver, KEY_ALLOWED_PKGS, allowed, UserHandle.USER_CURRENT)
        Settings.Secure.putStringForUser(context.contentResolver, KEY_BLOCKED_PKGS, blocked, UserHandle.USER_CURRENT)
    }

    val filtered = remember(apps, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) apps
        else apps.filter {
            it.label.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (isEs) "Pegado seguro (Secure Paste)" else "Secure Paste",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (isEs)
                                    "Impide que apps de terceros lean el portapapeles en segundo plano sin pulsar Pegar"
                                else
                                    "Prevent third-party apps from reading clipboard content without an explicit Paste action",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                    Spacer(Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val next = !defaultPasteOnly
                                defaultPasteOnly = next
                                Settings.Secure.putIntForUser(
                                    context.contentResolver,
                                    KEY_DEFAULT_PASTE_ONLY,
                                    if (next) 1 else 0,
                                    UserHandle.USER_CURRENT,
                                )
                            }
                            .padding(vertical = 4.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (isEs) "Solo al pegar por defecto" else "Paste-only by default",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = if (isEs)
                                    "Bloquea lecturas automáticas en todas las apps instaladas salvo excepciones"
                                else
                                    "Block automatic clipboard reads for all third-party apps unless explicitly allowed",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        CustomSwitch(
                            checked = defaultPasteOnly,
                            onCheckedChange = {
                                defaultPasteOnly = it
                                Settings.Secure.putIntForUser(
                                    context.contentResolver,
                                    KEY_DEFAULT_PASTE_ONLY,
                                    if (it) 1 else 0,
                                    UserHandle.USER_CURRENT,
                                )
                            },
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                    Spacer(Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val next = !notifyBlocked
                                notifyBlocked = next
                                Settings.Secure.putIntForUser(
                                    context.contentResolver,
                                    KEY_BLOCKED_NOTIFY,
                                    if (next) 1 else 0,
                                    UserHandle.USER_CURRENT,
                                )
                            }
                            .padding(vertical = 4.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (isEs) "Avisar al bloquear lectura" else "Notify when reads are blocked",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = if (isEs)
                                    "Muestra un aviso cuando se bloquea a una app al intentar leer el portapapeles"
                                else
                                    "Show a toast message when Secure Paste blocks an app from reading the clipboard",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        CustomSwitch(
                            checked = notifyBlocked,
                            onCheckedChange = {
                                notifyBlocked = it
                                Settings.Secure.putIntForUser(
                                    context.contentResolver,
                                    KEY_BLOCKED_NOTIFY,
                                    if (it) 1 else 0,
                                    UserHandle.USER_CURRENT,
                                )
                            },
                        )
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
                placeholder = { Text(if (isEs) "Buscar aplicación…" else "Search apps…") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, null)
                        }
                    }
                },
            )
        }

        if (isLoading) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        } else {
            val modeLabels = if (isEs) listOf("Defecto", "Permitir", "Solo pegar")
            else listOf("Default", "Allow", "Paste only")
            items(filtered, key = { it.packageName }) { item ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val bmp = remember(item.packageName) {
                                runCatching { item.icon?.toBitmap(84, 84)?.asImageBitmap() }.getOrNull()
                            }
                            if (bmp != null) {
                                Image(bmp, null, modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)))
                            } else {
                                Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(item.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(item.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            modeLabels.forEachIndexed { idx, label ->
                                SegmentedButton(
                                    selected = item.mode == idx,
                                    onClick = { updateAppMode(item.packageName, idx) },
                                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = modeLabels.size),
                                    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun loadUserApps(context: Context): List<ClipboardAppEntry> {
    val pm = context.packageManager
    val cr = context.contentResolver
    val allowed = (Settings.Secure.getStringForUser(cr, KEY_ALLOWED_PKGS, UserHandle.USER_CURRENT) ?: "")
        .split("|").filter { it.isNotEmpty() }.toSet()
    val blocked = (Settings.Secure.getStringForUser(cr, KEY_BLOCKED_PKGS, UserHandle.USER_CURRENT) ?: "")
        .split("|").filter { it.isNotEmpty() }.toSet()

    return pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
        .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
        .map { info ->
            val mode = when (info.packageName) {
                in allowed -> 1
                in blocked -> 2
                else -> 0
            }
            ClipboardAppEntry(
                packageName = info.packageName,
                label = pm.getApplicationLabel(info).toString(),
                icon = runCatching { pm.getApplicationIcon(info) }.getOrNull(),
                mode = mode,
            )
        }
        .sortedBy { it.label.lowercase(Locale.getDefault()) }
}
