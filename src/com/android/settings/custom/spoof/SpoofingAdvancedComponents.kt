/*
 * SPDX-FileCopyrightText: 2026 Evolution-X
 * SPDX-FileCopyrightText: 2026 Lunaris-AOSP
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(ExperimentalMaterial3Api::class)

package com.android.settings.custom.spoof

import android.app.ActivityManager
import android.content.Context
import android.os.Bundle
import android.os.UserHandle
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.android.settings.custom.CustomSwitch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Duck RKP V1 automatic RKP certificate provisioning & health card. */
@Composable
internal fun DuckRkpCard(
    context: Context,
    isEs: Boolean,
    onStateChanged: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<Bundle?>(null) }
    var busyAction by remember { mutableStateOf(false) }
    val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US) }

    fun reloadState() {
        scope.launch {
            state = withContext(Dispatchers.IO) {
                runCatching { ActivityManager.getService()?.getDuckRkpState() }.getOrNull()
            }
        }
    }

    LaunchedEffect(Unit) { reloadState() }

    val available = state?.getBoolean("available", false) ?: false
    val enabled = state?.getBoolean("enabled", false) ?: false
    val active = state?.getBoolean("active", false) ?: false
    val imported = state?.getBoolean("imported", false) ?: false
    val busy = (state?.getBoolean("busy", false) ?: false) || busyAction
    val stage = state?.getString("stage").orEmpty()
    val error = state?.getString("error").orEmpty()
    val expiresAt = state?.getLong("expires_at", 0L) ?: 0L

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Memory, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Duck RKP V1",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = when {
                            !available -> if (isEs) "HAL RKP no disponible en este dispositivo" else "RKP HAL unavailable on this device"
                            imported -> if (isEs) "Pausado mientras haya un keybox.xml importado" else "Paused while an imported keybox.xml is loaded"
                            active -> {
                                val exp = if (expiresAt > 0L) dateFmt.format(Date(expiresAt)) else "-"
                                if (isEs) "Activo · Caduca: $exp" else "Active · Expires: $exp"
                            }
                            busy -> if (isEs) "Aprovisionando ($stage)…" else "Provisioning ($stage)…"
                            error.isNotEmpty() -> if (isEs) "Estado: $error" else "Status: $error"
                            enabled -> if (isEs) "Activado · Pendiente de aprovisionar" else "Enabled · Ready to provision"
                            else -> if (isEs) "Aprovisionamiento automático de certificados RKP" else "Automatic RKP certificate provisioning"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                CustomSwitch(
                    checked = enabled,
                    enabled = available && !imported && !busy,
                    onCheckedChange = { want ->
                        busyAction = true
                        scope.launch {
                            val err = withContext(Dispatchers.IO) {
                                runCatching {
                                    ActivityManager.getService()?.setDuckRkpEnabled(want)
                                }.exceptionOrNull()
                            }
                            busyAction = false
                            if (err != null) {
                                Toast.makeText(context, err.message ?: "Error", Toast.LENGTH_SHORT).show()
                            }
                            reloadState()
                            onStateChanged()
                        }
                    },
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    enabled = available && enabled && !imported && !busy,
                    onClick = {
                        busyAction = true
                        scope.launch {
                            val err = withContext(Dispatchers.IO) {
                                runCatching {
                                    ActivityManager.getService()?.provisionDuckRkp()
                                }.exceptionOrNull()
                            }
                            busyAction = false
                            Toast.makeText(
                                context,
                                err?.message ?: (if (isEs) "Aprovisionamiento RKP iniciado" else "RKP provisioning started"),
                                Toast.LENGTH_SHORT,
                            ).show()
                            reloadState()
                        }
                    },
                ) {
                    if (busy) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.CloudSync, null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(if (isEs) "Aprovisionar ahora" else "Provision now")
                }
                OutlinedButton(onClick = { reloadState() }) {
                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isEs) "Estado" else "Status")
                }
            }
        }
    }
}

/** Timed Pixel / Tensor per-app spoofing card (with auto-expiry). */
@Composable
internal fun TimedTensorSpoofCard(
    context: Context,
    isEs: Boolean,
    installedApps: List<InstalledAppInfo>,
) {
    var entries by remember { mutableStateOf(parseTensorTargets(context)) }
    var showAddDialog by remember { mutableStateOf(false) }

    fun saveEntries(next: List<Pair<String, Long>>) {
        entries = next
        val serialized = next.joinToString("\n") { (pkg, exp) ->
            if (exp > 0L) "$pkg:$exp" else pkg
        }
        Settings.Secure.putStringForUser(
            context.contentResolver,
            Settings.Secure.SPOOF_TENSOR_TARGETS,
            serialized,
            UserHandle.USER_CURRENT,
        )
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (isEs) "Spoof temporal Pixel / Tensor por app" else "Timed Pixel / Tensor per-app spoof",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (isEs) "Expone funciones Pixel/Tensor a una app y se desactiva solo al expirar"
                        else "Expose Pixel/Tensor features to an app with automatic expiration",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FilledTonalButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isEs) "Añadir" else "Add")
                }
            }

            val now = System.currentTimeMillis()
            val active = entries.filter { (_, exp) -> exp == 0L || exp > now }
            if (active.isEmpty()) {
                Text(
                    text = if (isEs) "Sin apps con spoof temporal activo" else "No active timed Tensor spoofs",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                active.forEach { (pkg, exp) ->
                    val label = installedApps.firstOrNull { it.packageName == pkg }?.label ?: pkg
                    val remText = if (exp == 0L) {
                        if (isEs) "Permanente" else "Permanent"
                    } else {
                        val mins = ((exp - now) / 60_000L).coerceAtLeast(1L)
                        if (mins >= 60L) "${mins / 60L}h ${mins % 60L}m" else "${mins} min"
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("$pkg · $remText", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { saveEntries(entries.filterNot { it.first == pkg }) }) {
                            Icon(Icons.Rounded.Delete, null)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var query by remember { mutableStateOf("") }
        var durationIdx by remember { mutableIntStateOf(1) } // 0=15m, 1=1h, 2=24h, 3=Permanent
        val durations = if (isEs) listOf("15 min" to 15L * 60_000L, "1 h" to 3_600_000L, "24 h" to 86_400_000L, "Siempre" to 0L)
        else listOf("15 min" to 15L * 60_000L, "1 h" to 3_600_000L, "24 h" to 86_400_000L, "Always" to 0L)
        val filtered = remember(installedApps, query) {
            val q = query.trim()
            installedApps.filter {
                q.isEmpty() || it.label.contains(q, true) || it.packageName.contains(q, true)
            }.take(60)
        }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(if (isEs) "Añadir spoof Pixel / Tensor" else "Add Pixel / Tensor spoof") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        durations.forEachIndexed { idx, (label, _) ->
                            FilterChip(
                                selected = durationIdx == idx,
                                onClick = { durationIdx = idx },
                                label = { Text(label) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(if (isEs) "Buscar app…" else "Search app…") },
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Default.Clear, null) }
                        },
                    )
                    LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                        items(filtered, key = { it.packageName }) { app ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val durMs = durations[durationIdx].second
                                        val exp = if (durMs > 0L) System.currentTimeMillis() + durMs else 0L
                                        val next = entries.filterNot { it.first == app.packageName } + (app.packageName to exp)
                                        saveEntries(next)
                                        showAddDialog = false
                                    }
                                    .padding(vertical = 8.dp),
                            ) {
                                Text(app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(if (isEs) "Cerrar" else "Close") }
            },
        )
    }
}

private fun parseTensorTargets(context: Context): List<Pair<String, Long>> {
    val raw = Settings.Secure.getStringForUser(
        context.contentResolver, Settings.Secure.SPOOF_TENSOR_TARGETS, UserHandle.USER_CURRENT
    ).orEmpty()
    val out = ArrayList<Pair<String, Long>>()
    for (token in raw.split('\n', ',', '|')) {
        val entry = token.trim()
        if (entry.isEmpty()) continue
        val sep = entry.indexOf(':')
        if (sep > 0) {
            val pkg = entry.substring(0, sep).trim()
            val exp = entry.substring(sep + 1).trim().toLongOrNull() ?: 0L
            if (pkg.isNotEmpty()) out.add(pkg to exp)
        } else {
            out.add(entry to 0L)
        }
    }
    return out
}

/** Per-app package visibility Sandbox rules (hide specific apps from specific caller apps). */
@Composable
internal fun SandboxVisibilityCard(
    context: Context,
    isEs: Boolean,
    installedApps: List<InstalledAppInfo>,
) {
    var rules by remember { mutableStateOf(parseSandboxRules(context)) }
    var editingCaller by remember { mutableStateOf<String?>(null) }
    var pickingCaller by remember { mutableStateOf(false) }

    fun saveRules(next: Map<String, Set<String>>) {
        val cleaned = next.filterValues { it.isNotEmpty() }
        rules = cleaned
        val serialized = cleaned.entries.joinToString(";") { (caller, hidden) ->
            "$caller=${hidden.sorted().joinToString(",")}"
        }
        Settings.Secure.putStringForUser(
            context.contentResolver,
            Settings.Secure.CUSTOM_SANDBOX_HIDE_RULES,
            serialized,
            UserHandle.USER_CURRENT,
        )
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.VisibilityOff, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (isEs) "Sandbox de visibilidad por app" else "Per-app package visibility Sandbox",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (isEs) "Elige qué apps instaladas se ocultan a un banco, juego o app concreta"
                        else "Choose which installed packages are hidden from a specific bank, game, or app",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FilledTonalButton(onClick = { pickingCaller = true }) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isEs) "Regla" else "Rule")
                }
            }

            if (rules.isEmpty()) {
                Text(
                    text = if (isEs) "Sin reglas personalizadas (la lista global ROM/Root sigue activa)"
                    else "No custom per-app rules (global ROM/Root hide list remains active)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                rules.forEach { (caller, hidden) ->
                    val callerLabel = if (caller == "*") {
                        if (isEs) "Todas las apps de terceros (*)" else "All third-party apps (*)"
                    } else {
                        installedApps.firstOrNull { it.packageName == caller }?.label ?: caller
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .clickable { editingCaller = caller }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(callerLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = if (isEs) "${hidden.size} app(s) oculta(s): ${hidden.take(3).joinToString(", ")}"
                                else "${hidden.size} hidden app(s): ${hidden.take(3).joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = { saveRules(rules - caller) }) {
                            Icon(Icons.Rounded.Delete, null)
                        }
                    }
                }
            }
        }
    }

    // Step 1: Pick caller app (the app that will NOT see hidden apps)
    if (pickingCaller) {
        var query by remember { mutableStateOf("") }
        val filtered = remember(installedApps, query) {
            val q = query.trim()
            installedApps.filter {
                !it.isSystem && (q.isEmpty() || it.label.contains(q, true) || it.packageName.contains(q, true))
            }.take(60)
        }
        AlertDialog(
            onDismissRequest = { pickingCaller = false },
            title = { Text(if (isEs) "¿A qué app ocultar paquetes?" else "Hide packages from which app?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(if (isEs) "Buscar app (p. ej. banco)…" else "Search app (e.g. bank)…") },
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                    )
                    LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        pickingCaller = false
                                        editingCaller = "*"
                                    }
                                    .padding(vertical = 8.dp),
                            ) {
                                Text(
                                    text = if (isEs) "Todas las apps de terceros (*)" else "All third-party apps (*)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                        }
                        items(filtered, key = { it.packageName }) { app ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        pickingCaller = false
                                        editingCaller = app.packageName
                                    }
                                    .padding(vertical = 8.dp),
                            ) {
                                Text(app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickingCaller = false }) { Text(if (isEs) "Cerrar" else "Close") }
            },
        )
    }

    // Step 2: Pick which apps are hidden from editingCaller
    val caller = editingCaller
    if (caller != null) {
        var query by remember { mutableStateOf("") }
        var selected by remember(caller) { mutableStateOf(rules[caller] ?: emptySet()) }
        val filtered = remember(installedApps, query, selected) {
            val q = query.trim()
            installedApps
                .filter { it.packageName != caller }
                .filter {
                    q.isEmpty() || it.label.contains(q, true) || it.packageName.contains(q, true)
                }
                .sortedWith(compareByDescending<InstalledAppInfo> { it.packageName in selected }.thenBy { it.label.lowercase() })
                .take(80)
        }
        val callerName = if (caller == "*") "*" else (installedApps.firstOrNull { it.packageName == caller }?.label ?: caller)
        AlertDialog(
            onDismissRequest = { editingCaller = null },
            title = { Text(if (isEs) "Ocultar a $callerName" else "Hide from $callerName", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(if (isEs) "Buscar apps a ocultar…" else "Search apps to hide…") },
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                    )
                    LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                        items(filtered, key = { it.packageName }) { app ->
                            val checked = app.packageName in selected
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selected = if (checked) selected - app.packageName else selected + app.packageName
                                    }
                                    .padding(vertical = 4.dp),
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { want ->
                                        selected = if (want) selected + app.packageName else selected - app.packageName
                                    },
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(app.label, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val next = LinkedHashMap(rules)
                    if (selected.isEmpty()) next.remove(caller) else next[caller] = selected
                    saveRules(next)
                    editingCaller = null
                }) {
                    Text(if (isEs) "Guardar" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingCaller = null }) { Text(if (isEs) "Cancelar" else "Cancel") }
            },
        )
    }
}

private fun parseSandboxRules(context: Context): Map<String, Set<String>> {
    val raw = Settings.Secure.getStringForUser(
        context.contentResolver, Settings.Secure.CUSTOM_SANDBOX_HIDE_RULES, UserHandle.USER_CURRENT
    ).orEmpty()
    val out = LinkedHashMap<String, Set<String>>()
    for (part in raw.split(';')) {
        val eq = part.indexOf('=')
        if (eq <= 0 || eq >= part.length - 1) continue
        val caller = part.substring(0, eq).trim()
        val hidden = part.substring(eq + 1).split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        if (caller.isNotEmpty() && hidden.isNotEmpty()) out[caller] = hidden
    }
    return out
}
