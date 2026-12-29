/*
 * SPDX-FileCopyrightText: 2026 VoltageOS
 * SPDX-FileCopyrightText: 2026 crDroid
 * SPDX-FileCopyrightText: 2026 Evolution-X
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(ExperimentalMaterial3Api::class)

package com.android.settings.custom.spoof

import android.app.ActivityManager
import android.app.settings.SettingsEnums
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Bundle
import android.os.UserHandle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.graphics.Color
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

class SpoofingSettings : SettingsPreferenceFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SettingsTheme {
                    SpoofingHubScreen()
                }
            }
        }
    }

    override fun getMetricsCategory(): Int = SettingsEnums.PAGE_UNKNOWN
}

internal data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val icon: Drawable?,
    val isSystem: Boolean,
)

private fun getSecStr(ctx: Context, key: String): String =
    Settings.Secure.getStringForUser(ctx.contentResolver, key, UserHandle.USER_CURRENT) ?: ""

private fun putSecStr(ctx: Context, key: String, value: String?) {
    Settings.Secure.putStringForUser(ctx.contentResolver, key, value, UserHandle.USER_CURRENT)
}

private fun readUriText(ctx: Context, uri: Uri): String? =
    runCatching {
        ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
    }.getOrNull()

private fun parsePifJsonSafe(raw: String): JSONObject {
    if (raw.isBlank()) return JSONObject()
    val trimmed = raw.trim()
    if (trimmed.startsWith("{")) {
        return runCatching { JSONObject(trimmed) }.getOrDefault(JSONObject())
    }
    // Also tolerate .prop key=value imports
    val obj = JSONObject()
    for (line in trimmed.lines()) {
        val t = line.trim()
        if (t.isEmpty() || t.startsWith("#")) continue
        val eq = t.indexOf('=')
        if (eq > 0) {
            val k = t.substring(0, eq).trim()
            val v = t.substring(eq + 1).substringBefore('#').trim()
            if (k.isNotEmpty() && v.isNotEmpty()) {
                obj.put(k, v)
            }
        }
    }
    return obj
}

private fun jsonBool(obj: JSONObject, key: String, default: Boolean): Boolean {
    if (!obj.has(key)) return default
    val v = obj.opt(key)
    return when (v) {
        is Boolean -> v
        is Number -> v.toInt() != 0
        is String -> v == "1" || v.equals("true", ignoreCase = true)
        else -> default
    }
}

private fun parseTargetMap(lines: List<String>): Map<String, Int> {
    // 0 = Off, 1 = Auto (pkg), 2 = Generate (pkg!), 3 = Leaf Hack (pkg?)
    val map = LinkedHashMap<String, Int>()
    for (raw in lines) {
        val line = raw.trim()
        if (line.isEmpty() || line.startsWith("#")) continue
        when {
            line.endsWith("!") -> map[line.dropLast(1)] = 2
            line.endsWith("?") -> map[line.dropLast(1)] = 3
            line.endsWith("-") -> map.remove(line.dropLast(1))
            else -> map[line] = 1
        }
    }
    return map
}

private fun serializeTargetMap(map: Map<String, Int>): List<String> {
    val out = ArrayList<String>(map.size)
    for ((pkg, mode) in map) {
        when (mode) {
            1 -> out.add(pkg)
            2 -> out.add("$pkg!")
            3 -> out.add("$pkg?")
        }
    }
    return out
}

private fun loadInstalledApps(context: Context): List<InstalledAppInfo> {
    val pm = context.packageManager
    return pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
        .map { info ->
            InstalledAppInfo(
                packageName = info.packageName,
                label = runCatching { pm.getApplicationLabel(info).toString() }.getOrDefault(info.packageName),
                icon = runCatching { pm.getApplicationIcon(info) }.getOrNull(),
                isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
            )
        }
        .sortedBy { it.label.lowercase(Locale.getDefault()) }
}

private fun restartIntegrityApps(context: Context, isEs: Boolean) {
    runCatching {
        val am = context.getSystemService(ActivityManager::class.java)
        am?.forceStopPackage("com.android.vending")
        am?.forceStopPackage("com.google.android.apps.walletnfcrel")
        am?.forceStopPackage("com.google.android.gms")
    }
    Toast.makeText(
        context,
        if (isEs) "GMS, Play Store y Wallet reiniciados" else "Restarted GMS, Play Store & Wallet",
        Toast.LENGTH_SHORT,
    ).show()
}

private fun parsePipeSet(raw: String): Set<String> =
    raw.split("|").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

private fun savePipeSet(context: Context, key: String, set: Set<String>) {
    putSecStr(context, key, set.sorted().joinToString("|"))
}

@Composable
private fun SpoofingHubScreen() {
    val context = LocalContext.current
    val isEs = remember { Locale.getDefault().language.equals("es", ignoreCase = true) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var installedApps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var appsLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        installedApps = withContext(Dispatchers.IO) { loadInstalledApps(context) }
        appsLoading = false
    }

    val tabTitles = if (isEs) listOf("PIF", "Keybox", "Apps", "Ocultar")
    else listOf("PIF", "Keybox", "Apps", "Stealth")

    Column(modifier = Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            tabTitles.forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabTitles.size),
                    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }

        when (selectedTab) {
            0 -> PifTab(context = context, isEs = isEs)
            1 -> TrickyStoreTab(
                context = context,
                isEs = isEs,
                installedApps = installedApps,
                appsLoading = appsLoading,
            )
            2 -> GamePropsTab(
                context = context,
                isEs = isEs,
                installedApps = installedApps,
                appsLoading = appsLoading,
            )
            else -> StealthTab(
                context = context,
                isEs = isEs,
                installedApps = installedApps,
                appsLoading = appsLoading,
            )
        }
    }
}

@Composable
private fun PifTab(context: Context, isEs: Boolean) {
    val scope = rememberCoroutineScope()
    val repo = remember { PifRepository() }

    var pifRaw by remember { mutableStateOf(getSecStr(context, Settings.Secure.SPOOF_PIF_CONFIG)) }
    val pifObj = remember(pifRaw) { parsePifJsonSafe(pifRaw) }
    var pifPhotos by remember {
        mutableStateOf(
            getSecStr(context, Settings.Secure.SPOOF_PIF_PHOTOS).let {
                it.isEmpty() || it == "1" || it.equals("true", true)
            }
        )
    }

    var fetchingChannel by remember { mutableStateOf<String?>(null) }
    var fetchedSource by remember { mutableStateOf<String?>(null) }
    var fetchedDeviceList by remember { mutableStateOf<PifRepository.DeviceList?>(null) }
    var buildingDevice by remember { mutableStateOf(false) }

    var autoRefreshEnabled by remember { mutableStateOf(PifAutoRefresh.isEnabled(context)) }
    var autoRefreshInterval by remember { mutableIntStateOf(PifAutoRefresh.intervalHours(context)) }
    var autoSyncPatch by remember { mutableStateOf(PifAutoRefresh.isAutoSyncPatchEnabled(context)) }
    var autoSource by remember { mutableStateOf(PifAutoRefresh.readSource(context)) }
    var refreshingNow by remember { mutableStateOf(false) }

    fun savePifJson(obj: JSONObject) {
        val serialized = obj.toString(2)
        pifRaw = serialized
        putSecStr(context, Settings.Secure.SPOOF_PIF_CONFIG, serialized)
    }

    fun updatePifBool(key: String, value: Boolean) {
        val next = parsePifJsonSafe(pifRaw)
        next.put(key, value)
        savePifJson(next)
    }

    fun startFetch(source: String) {
        fetchingChannel = source
        scope.launch {
            val list = withContext(Dispatchers.IO) {
                runCatching { repo.fetchDevices(source) }.getOrNull()
            }
            fetchingChannel = null
            if (list == null || list.isEmpty) {
                Toast.makeText(
                    context,
                    if (isEs) "No se pudieron obtener perfiles de Google" else "Could not fetch Pixel profiles from Google",
                    Toast.LENGTH_SHORT,
                ).show()
            } else {
                fetchedSource = source
                fetchedDeviceList = list
            }
        }
    }

    val pifPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val content = readUriText(context, uri)
            val parsed = if (content != null) parsePifJsonSafe(content) else JSONObject()
            if (parsed.length() > 0 && (parsed.has("FINGERPRINT") || parsed.has("MODEL"))) {
                savePifJson(parsed)
                Toast.makeText(
                    context,
                    if (isEs) "PIF validado y cargado" else "PIF validated and loaded",
                    Toast.LENGTH_SHORT,
                ).show()
            } else {
                Toast.makeText(
                    context,
                    if (isEs) "Archivo pif.json inválido" else "Invalid pif.json file",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Active PIF profile & Online Fetch
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Shield, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Play Integrity Fix (PIF)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            val model = pifObj.optString("MODEL", "")
                            val patch = pifObj.optString("SECURITY_PATCH", "")
                            Text(
                                text = if (model.isNotBlank()) {
                                    "$model${if (patch.isNotBlank()) " · $patch" else ""}"
                                } else {
                                    if (isEs) "Sin perfil cargado" else "No profile loaded"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    val fp = pifObj.optString("FINGERPRINT", "")
                    if (fp.isNotBlank()) {
                        Text(
                            text = fp,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Text(
                        text = if (isEs) "Descargar perfil oficial de Google:" else "Fetch official Google Pixel profile:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        FilledTonalButton(
                            onClick = { startFetch(PifRepository.SOURCE_CANARY) },
                            enabled = fetchingChannel == null && !buildingDevice,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        ) {
                            if (fetchingChannel == PifRepository.SOURCE_CANARY) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.CloudDownload, null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(4.dp))
                            Text("Canary", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = { startFetch(PifRepository.SOURCE_RETAIL) },
                            enabled = fetchingChannel == null && !buildingDevice,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        ) {
                            if (fetchingChannel == PifRepository.SOURCE_RETAIL) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.CloudDownload, null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(4.dp))
                            Text("Beta", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = { startFetch(PifRepository.SOURCE_QPR) },
                            enabled = fetchingChannel == null && !buildingDevice,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        ) {
                            if (fetchingChannel == PifRepository.SOURCE_QPR) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.CloudDownload, null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(4.dp))
                            Text("QPR", maxLines = 1)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { pifPicker.launch(arrayOf("application/json", "text/plain", "*/*")) }) {
                            Icon(Icons.Rounded.UploadFile, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isEs) "Importar" else "Import")
                        }
                        OutlinedButton(onClick = { restartIntegrityApps(context, isEs) }) {
                            Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isEs) "Reiniciar GMS" else "Restart GMS")
                        }
                        if (pifRaw.isNotBlank()) {
                            IconButton(onClick = {
                                pifRaw = ""
                                putSecStr(context, Settings.Secure.SPOOF_PIF_CONFIG, "")
                                Toast.makeText(context, if (isEs) "PIF limpiado" else "PIF cleared", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Rounded.Delete, null)
                            }
                        }
                    }
                }
            }
        }

        // Periodic Auto-Refresh Card (crDroid 17.0 style)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isEs) "Auto-renovación de PIF y parche" else "PIF & patch auto-refresh",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    SpoofToggleRow(
                        title = if (isEs) "Actualizar PIF automáticamente" else "Auto-refresh PIF profile",
                        summary = autoSource?.let { src ->
                            if (isEs) "Siguiendo ${src.model} (${src.channel.uppercase(Locale.US)})"
                            else "Tracking ${src.model} (${src.channel.uppercase(Locale.US)})"
                        } ?: (if (isEs) "Descarga un perfil Canary/Beta/QPR arriba para activar el seguimiento"
                        else "Fetch a Canary/Beta/QPR profile above to start auto-tracking"),
                        checked = autoRefreshEnabled,
                        onCheckedChange = {
                            autoRefreshEnabled = it
                            PifAutoRefresh.setEnabled(context, it)
                        },
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        PifAutoRefresh.INTERVAL_OPTIONS.forEachIndexed { idx, hrs ->
                            SegmentedButton(
                                selected = autoRefreshInterval == hrs,
                                onClick = {
                                    autoRefreshInterval = hrs
                                    PifAutoRefresh.setIntervalHours(context, hrs)
                                },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = PifAutoRefresh.INTERVAL_OPTIONS.size),
                                label = { Text("${hrs}h") },
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                    SpoofToggleRow(
                        title = if (isEs) "Auto-sincronizar parche con TrickyStore" else "Auto-sync security patch to TrickyStore",
                        summary = if (isEs) "Aplica el SECURITY_PATCH del pif.json descargado en TrickyStore"
                        else "Apply fetched PIF SECURITY_PATCH to TrickyStore automatically",
                        checked = autoSyncPatch,
                        onCheckedChange = {
                            autoSyncPatch = it
                            PifAutoRefresh.setAutoSyncPatchEnabled(context, it)
                        },
                    )
                    if (autoSource != null) {
                        OutlinedButton(
                            enabled = !refreshingNow,
                            onClick = {
                                refreshingNow = true
                                scope.launch {
                                    val updated = withContext(Dispatchers.IO) {
                                        PifAutoRefresh.runRefresh(context, force = true)
                                    }
                                    refreshingNow = false
                                    pifRaw = getSecStr(context, Settings.Secure.SPOOF_PIF_CONFIG)
                                    Toast.makeText(
                                        context,
                                        if (updated) (if (isEs) "PIF actualizado a una nueva build" else "PIF updated to newer build")
                                        else (if (isEs) "Ya tienes la build más reciente" else "Already on latest build"),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (refreshingNow) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(if (isEs) "Comprobar actualización ahora" else "Check for PIF update now")
                        }
                    }
                }
            }
        }

        // Granular PIF Toggles
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isEs) "Opciones avanzadas de PIF" else "Granular PIF controls",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    SpoofToggleRow(
                        title = if (isEs) "Spoof de campos Build" else "Spoof Build fields",
                        summary = if (isEs) "Aplica modelo, huella y parche al proceso DroidGuard"
                        else "Apply model, fingerprint, and patch to DroidGuard",
                        checked = jsonBool(pifObj, "spoofBuild", true),
                        onCheckedChange = { updatePifBool("spoofBuild", it) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                    SpoofToggleRow(
                        title = if (isEs) "Spoof de propiedades (VSR-12)" else "Spoof SystemProperties (VSR-12)",
                        summary = if (isEs) "Virtualiza propiedades nativas y fija ro.board.first_api_level=32"
                        else "Virtualize native props and pin ro.board.first_api_level=32",
                        checked = jsonBool(pifObj, "spoofProps", true),
                        onCheckedChange = { updatePifBool("spoofProps", it) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                    SpoofToggleRow(
                        title = if (isEs) "Spoof de Play Store (vending)" else "Spoof Play Store (vending)",
                        summary = if (isEs) "Emula la huella en Google Play Store"
                        else "Apply spoofed fingerprint to Google Play Store",
                        checked = jsonBool(pifObj, "spoofVendingBuild", true),
                        onCheckedChange = { updatePifBool("spoofVendingBuild", it) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                    SpoofToggleRow(
                        title = if (isEs) "Play Store SDK ≤ 32" else "Play Store SDK ≤ 32",
                        summary = if (isEs) "Fuerza SDK 32 en Play Store para compatibilidad sin Keybox"
                        else "Report SDK 32 to Play Store for keyless Device integrity",
                        checked = jsonBool(pifObj, "spoofVendingSdk", false),
                        onCheckedChange = { updatePifBool("spoofVendingSdk", it) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                    SpoofToggleRow(
                        title = if (isEs) "Spoof de proveedor KeyStore" else "Spoof KeyStore provider",
                        summary = if (isEs) "Desactívalo si usas TrickyStore + keybox.xml para Strong"
                        else "Disable when using TrickyStore + keybox.xml for Strong",
                        checked = jsonBool(pifObj, "spoofProvider", false),
                        onCheckedChange = { updatePifBool("spoofProvider", it) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                    SpoofToggleRow(
                        title = if (isEs) "Spoof de firma ROM a GMS" else "Spoof ROM signature to GMS",
                        summary = if (isEs) "Oculta firmas de compilación propia frente a Play Services"
                        else "Mask custom platform signing keys from Google Play Services",
                        checked = jsonBool(pifObj, "spoofSignature", false),
                        onCheckedChange = { updatePifBool("spoofSignature", it) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.PhotoLibrary, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (isEs) "Spoof de Google Fotos (Pixel XL)" else "Google Photos spoof (Pixel XL)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = if (isEs) "Identifica el dispositivo como Pixel XL en Google Fotos"
                                else "Identify as Pixel XL to Google Photos",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        CustomSwitch(
                            checked = pifPhotos,
                            onCheckedChange = {
                                pifPhotos = it
                                putSecStr(context, Settings.Secure.SPOOF_PIF_PHOTOS, if (it) "1" else "0")
                            },
                        )
                    }
                }
            }
        }
    }

    // Device Picker Dialog for fetched Google profiles
    val list = fetchedDeviceList
    val src = fetchedSource
    if (list != null && src != null) {
        AlertDialog(
            onDismissRequest = { if (!buildingDevice) fetchedDeviceList = null },
            title = {
                val chLabel = when (src) {
                    PifRepository.SOURCE_CANARY -> "Canary"
                    PifRepository.SOURCE_QPR -> "QPR"
                    else -> "Beta"
                }
                Text(
                    if (isEs) "Elegir dispositivo Pixel ($chLabel)"
                    else "Choose Pixel profile ($chLabel)"
                )
            },
            text = {
                if (buildingDevice) {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                        items(list.devices, key = { it.device }) { dev ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        buildingDevice = true
                                        scope.launch {
                                            val res = withContext(Dispatchers.IO) {
                                                repo.buildProfile(src, dev, list.apiKey)
                                            }
                                            buildingDevice = false
                                            fetchedDeviceList = null
                                            when (res) {
                                                is PifRepository.PifResult.Success -> {
                                                    // Preserve existing granular toggles
                                                    val merged = res.pifData
                                                    for (k in listOf("spoofBuild", "spoofProps", "spoofProvider", "spoofSignature", "spoofVendingBuild", "spoofVendingSdk")) {
                                                        if (pifObj.has(k)) merged.put(k, jsonBool(pifObj, k, true))
                                                    }
                                                    savePifJson(merged)
                                                    PifAutoRefresh.setSource(context, src, dev)
                                                    autoSource = PifAutoRefresh.readSource(context)
                                                    if (PifAutoRefresh.isAutoSyncPatchEnabled(context)) {
                                                        val sp = merged.optString("SECURITY_PATCH", "")
                                                        if (sp.isNotBlank()) {
                                                            putSecStr(context, Settings.Secure.SPOOF_TRICKYSTORE_PATCH, sp)
                                                        }
                                                    }
                                                    Toast.makeText(
                                                        context,
                                                        if (isEs) "Perfil ${res.model} aplicado" else "${res.model} profile applied",
                                                        Toast.LENGTH_SHORT,
                                                    ).show()
                                                }
                                                is PifRepository.PifResult.Error -> {
                                                    Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                                                }
                                            }
                                        }
                                    }
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(dev.model, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                    Text(
                                        text = "${dev.device} · ${dev.product}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { if (!buildingDevice) fetchedDeviceList = null }) {
                    Text(if (isEs) "Cerrar" else "Close")
                }
            },
        )
    }
}

@Composable
private fun TrickyStoreTab(
    context: Context,
    isEs: Boolean,
    installedApps: List<InstalledAppInfo>,
    appsLoading: Boolean,
) {
    val scope = rememberCoroutineScope()
    val keyboxManager = remember { KeyboxManager(context) }
    val revocationChecker = remember { KeyboxRevocationChecker(context) }

    var keyboxInfo by remember { mutableStateOf(keyboxManager.keyboxInfo) }
    var revocationResult by remember { mutableStateOf(revocationChecker.lastResult) }
    var checkingCrl by remember { mutableStateOf(false) }

    var patchText by remember { mutableStateOf(keyboxManager.patchConfig) }
    var targetMap by remember { mutableStateOf(parseTargetMap(keyboxManager.readTargetLines())) }
    var searchQuery by remember { mutableStateOf("") }
    var showSystem by remember { mutableStateOf(false) }

    var trickyMaster by remember {
        mutableStateOf(
            Settings.Secure.getIntForUser(
                context.contentResolver, Settings.Secure.SPOOF_TRICKYSTORE_ENABLED, 1, UserHandle.USER_CURRENT
            ) != 0
        )
    }
    var autoTargetNewApps by remember {
        mutableStateOf(
            Settings.Secure.getIntForUser(
                context.contentResolver, Settings.Secure.SPOOF_TRICKYSTORE_AUTO_TARGET, 0, UserHandle.USER_CURRENT
            ) == 1
        )
    }
    var keyboxUrl by remember { mutableStateOf(getSecStr(context, Settings.Secure.SPOOF_TRICKYSTORE_KEYBOX_URL)) }
    var keyboxAutoSync by remember {
        mutableStateOf(
            Settings.Secure.getIntForUser(
                context.contentResolver, Settings.Secure.SPOOF_TRICKYSTORE_KEYBOX_AUTO_SYNC, 0, UserHandle.USER_CURRENT
            ) == 1
        )
    }
    var syncingUrl by remember { mutableStateOf(false) }

    val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

    fun runCrlCheck() {
        val bytes = keyboxManager.keyboxBytes ?: return
        checkingCrl = true
        scope.launch {
            val res = withContext(Dispatchers.IO) { revocationChecker.check(bytes) }
            revocationResult = res
            checkingCrl = false
        }
    }

    val keyboxPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        val bytes = keyboxManager.readKeybox(uri)
                        keyboxManager.saveKeybox(bytes)
                        bytes
                    }
                }
                res.fold(
                    onSuccess = {
                        keyboxInfo = keyboxManager.keyboxInfo
                        revocationChecker.clear()
                        revocationResult = revocationChecker.lastResult
                        Toast.makeText(
                            context,
                            if (isEs) "Keybox validado y guardado" else "Keybox validated and saved",
                            Toast.LENGTH_SHORT,
                        ).show()
                        runCrlCheck()
                    },
                    onFailure = { err ->
                        Toast.makeText(
                            context,
                            err.message ?: (if (isEs) "Keybox inválido" else "Invalid keybox"),
                            Toast.LENGTH_LONG,
                        ).show()
                    },
                )
            }
        }
    }

    val targetFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                keyboxManager.importTargetFile(uri)
                targetMap = parseTargetMap(keyboxManager.readTargetLines())
                Toast.makeText(
                    context,
                    if (isEs) "target.txt importado (${targetMap.size} apps)" else "Imported target.txt (${targetMap.size} apps)",
                    Toast.LENGTH_SHORT,
                ).show()
            }.onFailure { err ->
                Toast.makeText(context, err.message ?: "Error", Toast.LENGTH_LONG).show()
            }
        }
    }

    fun setAppTargetMode(pkg: String, mode: Int) {
        val next = LinkedHashMap(targetMap)
        if (mode == 0) next.remove(pkg) else next[pkg] = mode
        targetMap = next
        keyboxManager.saveTargetLines(serializeTargetMap(next))
    }

    val filteredApps = remember(installedApps, searchQuery, showSystem, targetMap) {
        val q = searchQuery.trim()
        installedApps
            .filter { app ->
                val isTargeted = targetMap.containsKey(app.packageName)
                val visibleByType = showSystem || !app.isSystem || isTargeted
                val matchesQuery = q.isEmpty() ||
                    app.label.contains(q, ignoreCase = true) ||
                    app.packageName.contains(q, ignoreCase = true)
                visibleByType && matchesQuery
            }
            .sortedWith(compareByDescending<InstalledAppInfo> { targetMap.containsKey(it.packageName) }.thenBy { it.label.lowercase(Locale.getDefault()) })
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // TrickyStore Master Switch & Auto-Target
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SpoofToggleRow(
                        title = if (isEs) "TrickyStore activo (interruptor maestro)" else "TrickyStore enabled (master switch)",
                        summary = if (isEs) "Pausa TrickyStore temporalmente sin borrar tu keybox ni tus objetivos"
                        else "Pause TrickyStore without losing your keybox or target list",
                        checked = trickyMaster,
                        onCheckedChange = {
                            trickyMaster = it
                            Settings.Secure.putIntForUser(
                                context.contentResolver, Settings.Secure.SPOOF_TRICKYSTORE_ENABLED,
                                if (it) 1 else 0, UserHandle.USER_CURRENT,
                            )
                        },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                    SpoofToggleRow(
                        title = if (isEs) "Auto-añadir apps nuevas (Auto-Target)" else "Auto-target newly installed apps",
                        summary = if (isEs) "Añade apps nuevas en modo Auto excluyendo tiendas, VPNs y herramientas root"
                        else "Automatically add new installs in Auto mode, excluding stores, VPNs & root tools",
                        checked = autoTargetNewApps,
                        onCheckedChange = {
                            autoTargetNewApps = it
                            Settings.Secure.putIntForUser(
                                context.contentResolver, Settings.Secure.SPOOF_TRICKYSTORE_AUTO_TARGET,
                                if (it) 1 else 0, UserHandle.USER_CURRENT,
                            )
                        },
                    )
                }
            }
        }

        // Duck RKP V1 Automatic Provisioning
        item {
            DuckRkpCard(
                context = context,
                isEs = isEs,
                onStateChanged = { keyboxInfo = keyboxManager.keyboxInfo },
            )
        }

        // Keybox & Google CRL Revocation Inspector
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Key, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Keybox XML (KeyMint v4+)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (keyboxInfo.valid) {
                                    val algos = keyboxInfo.algorithms.joinToString("/")
                                    val exp = keyboxInfo.notAfter?.let { dateFmt.format(it) } ?: "-"
                                    if (isEs) "Válido · $algos · ${keyboxInfo.certificateCount} certs · Caduca: $exp"
                                    else "Valid · $algos · ${keyboxInfo.certificateCount} certs · Expires: $exp"
                                } else {
                                    keyboxInfo.error ?: (if (isEs) "Sin keybox.xml cargado" else "No keybox.xml loaded")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // CRL Status Badge
                    if (keyboxInfo.valid) {
                        val st = revocationResult.status
                        val (badgeColor, badgeIcon, badgeText) = when (st) {
                            KeyboxRevocationChecker.Status.VALID -> Triple(
                                Color(0xFF2E7D32),
                                Icons.Rounded.CheckCircle,
                                if (isEs) "Google CRL: Válido (no revocado)" else "Google CRL: Valid (unrevoked)",
                            )
                            KeyboxRevocationChecker.Status.REVOKED,
                            KeyboxRevocationChecker.Status.SUSPENDED -> Triple(
                                MaterialTheme.colorScheme.error,
                                Icons.Rounded.Error,
                                if (isEs) "Google CRL: REVOCADO (${revocationResult.reason ?: st.name})"
                                else "Google CRL: REVOKED (${revocationResult.reason ?: st.name})",
                            )
                            KeyboxRevocationChecker.Status.EXPIRED -> Triple(
                                MaterialTheme.colorScheme.error,
                                Icons.Rounded.Error,
                                if (isEs) "Certificado CADUCADO" else "Certificate EXPIRED",
                            )
                            KeyboxRevocationChecker.Status.EXPIRING_SOON -> Triple(
                                Color(0xFFEF6C00),
                                Icons.Rounded.Warning,
                                if (isEs) "Caduca pronto (${revocationResult.reason ?: ""})"
                                else "Expiring soon (${revocationResult.reason ?: ""})",
                            )
                            KeyboxRevocationChecker.Status.UNTRUSTED_ROOT -> Triple(
                                Color(0xFFEF6C00),
                                Icons.Rounded.Warning,
                                if (isEs) "Raíz no oficial de Google" else "Non-Google attestation root",
                            )
                            else -> Triple(
                                MaterialTheme.colorScheme.onSurfaceVariant,
                                Icons.Rounded.VerifiedUser,
                                if (isEs) "Sin comprobar contra Google CRL" else "Not checked against Google CRL",
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(badgeColor.copy(alpha = 0.12f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Icon(badgeIcon, null, tint = badgeColor, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = badgeColor,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = { keyboxPicker.launch(arrayOf("text/xml", "application/xml", "*/*")) }) {
                            Icon(Icons.Rounded.UploadFile, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isEs) "Importar XML" else "Import XML")
                        }
                        if (keyboxInfo.valid) {
                            OutlinedButton(onClick = { runCrlCheck() }, enabled = !checkingCrl) {
                                if (checkingCrl) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.VerifiedUser, null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(if (isEs) "Comprobar CRL" else "Check CRL")
                            }
                            IconButton(onClick = {
                                keyboxManager.deleteKeybox()
                                revocationChecker.clear()
                                keyboxInfo = keyboxManager.keyboxInfo
                                revocationResult = revocationChecker.lastResult
                                Toast.makeText(context, if (isEs) "Keybox eliminado" else "Keybox removed", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Rounded.Delete, null)
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = patchText,
                            onValueChange = { patchText = it },
                            label = { Text(if (isEs) "Parche de seguridad (ej. 2026-12-01)" else "Security patch (e.g. 2026-12-01)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f),
                        )
                        FilledTonalButton(onClick = {
                            keyboxManager.savePatchConfig(patchText.trim())
                            Toast.makeText(context, if (isEs) "Parche guardado" else "Patch saved", Toast.LENGTH_SHORT).show()
                        }) {
                            Text(if (isEs) "Guardar" else "Save")
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

                    Text(
                        text = if (isEs) "Auto-sincronización de Keybox por URL" else "Keybox URL auto-sync",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    OutlinedTextField(
                        value = keyboxUrl,
                        onValueChange = {
                            keyboxUrl = it
                            putSecStr(context, Settings.Secure.SPOOF_TRICKYSTORE_KEYBOX_URL, it.trim())
                        },
                        label = { Text(if (isEs) "URL propia de keybox.xml (https://…)" else "Custom keybox.xml URL (https://…)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SpoofToggleRow(
                        title = if (isEs) "Reemplazar automáticamente si se revoca o caduca" else "Auto-replace when revoked or expired",
                        summary = if (isEs) "Descarga un nuevo keybox desde tu URL durante la revisión CRL diaria"
                        else "Fetch replacement from your mirror URL during daily CRL checks",
                        checked = keyboxAutoSync,
                        onCheckedChange = {
                            keyboxAutoSync = it
                            Settings.Secure.putIntForUser(
                                context.contentResolver, Settings.Secure.SPOOF_TRICKYSTORE_KEYBOX_AUTO_SYNC,
                                if (it) 1 else 0, UserHandle.USER_CURRENT,
                            )
                            if (it) KeyboxAlertReceiver.scheduleDailyCheck(context)
                        },
                    )
                    OutlinedButton(
                        enabled = !syncingUrl && keyboxUrl.trim().startsWith("http"),
                        onClick = {
                            syncingUrl = true
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    KeyboxAlertReceiver.syncKeyboxFromUrl(context, keyboxUrl.trim())
                                }
                                syncingUrl = false
                                res.fold(
                                    onSuccess = {
                                        keyboxInfo = keyboxManager.keyboxInfo
                                        revocationResult = revocationChecker.lastResult
                                        Toast.makeText(context, if (isEs) "Keybox sincronizado desde URL" else "Keybox synced from URL", Toast.LENGTH_SHORT).show()
                                        runCrlCheck()
                                    },
                                    onFailure = { err ->
                                        Toast.makeText(context, err.message ?: "Sync error", Toast.LENGTH_LONG).show()
                                    },
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (syncingUrl) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.CloudDownload, null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(if (isEs) "Sincronizar keybox desde URL ahora" else "Sync keybox from URL now")
                    }
                }
            }
        }

        // Per-App Target Selector Header
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (isEs) "Apps objetivo (${targetMap.size})" else "Target apps (${targetMap.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (isEs) "Auto · Gen (!) generación · Leaf (?) re-firmado de hoja"
                                else "Auto · Gen (!) generate · Leaf (?) leaf hack",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = { showSystem = !showSystem }) {
                            Text(
                                if (showSystem) (if (isEs) "Ocultar sistema" else "Hide system")
                                else (if (isEs) "Ver sistema" else "Show system")
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            keyboxManager.restoreDefaultTargets()
                            targetMap = parseTargetMap(keyboxManager.readTargetLines())
                            Toast.makeText(
                                context,
                                if (isEs) "Lista GMS/recomendada restaurada" else "Default GMS target list restored",
                                Toast.LENGTH_SHORT,
                            ).show()
                        }) {
                            Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isEs) "Restaurar GMS" else "Restore GMS")
                        }
                        OutlinedButton(onClick = { targetFilePicker.launch(arrayOf("text/plain", "*/*")) }) {
                            Icon(Icons.Rounded.UploadFile, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("target.txt")
                        }
                    }
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        placeholder = { Text(if (isEs) "Buscar app o paquete…" else "Search app or package…") },
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) { Icon(Icons.Default.Clear, null) }
                            }
                        },
                    )
                }
            }
        }

        if (appsLoading) {
            item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else {
            val modeLabels = listOf("Off", "Auto", "Gen !", "Leaf ?")
            items(filteredApps, key = { it.packageName }) { app ->
                val curMode = targetMap[app.packageName] ?: 0
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val bmp = remember(app.packageName) {
                                runCatching { app.icon?.toBitmap(80, 80)?.asImageBitmap() }.getOrNull()
                            }
                            if (bmp != null) {
                                Image(bmp, null, modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)))
                            } else {
                                Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            modeLabels.forEachIndexed { idx, label ->
                                SegmentedButton(
                                    selected = curMode == idx,
                                    onClick = { setAppTargetMode(app.packageName, idx) },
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

@Composable
private fun GamePropsTab(
    context: Context,
    isEs: Boolean,
    installedApps: List<InstalledAppInfo>,
    appsLoading: Boolean,
) {
    var config by remember {
        mutableStateOf(GamePropsPresets.parse(getSecStr(context, Settings.Secure.SPOOF_GAMEPROPS_CONFIG)))
    }
    var searchQuery by remember { mutableStateOf("") }
    var editingApp by remember { mutableStateOf<InstalledAppInfo?>(null) }

    fun saveConfig(next: GamePropsConfig) {
        config = next
        putSecStr(context, Settings.Secure.SPOOF_GAMEPROPS_CONFIG, GamePropsPresets.serialize(next))
    }

    val gamePropsPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val content = readUriText(context, uri)
            if (!content.isNullOrBlank()) {
                val parsed = GamePropsPresets.parse(content)
                if (parsed.games.isNotEmpty()) {
                    saveConfig(parsed)
                    Toast.makeText(
                        context,
                        if (isEs) "GameProps cargado (${parsed.games.size} juegos)" else "GameProps loaded (${parsed.games.size} games)",
                        Toast.LENGTH_SHORT,
                    ).show()
                } else {
                    Toast.makeText(
                        context,
                        if (isEs) "JSON de GameProps inválido" else "Invalid GameProps JSON",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        }
    }

    val filteredApps = remember(installedApps, searchQuery, config.games) {
        val q = searchQuery.trim()
        installedApps
            .filter { app ->
                val isConfigured = config.games.containsKey(app.packageName)
                (!app.isSystem || isConfigured) &&
                    (q.isEmpty() || app.label.contains(q, ignoreCase = true) || app.packageName.contains(q, ignoreCase = true))
            }
            .sortedWith(compareByDescending<InstalledAppInfo> { config.games.containsKey(it.packageName) }.thenBy { it.label.lowercase(Locale.getDefault()) })
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            TimedTensorSpoofCard(
                context = context,
                isEs = isEs,
                installedApps = installedApps,
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.SportsEsports, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (isEs) "Spoof de dispositivo por app / GameProps" else "Per-app device spoof / GameProps",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (isEs) "${config.games.size} app(s) o juego(s) configurados" else "${config.games.size} app(s) or game(s) configured",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        CustomSwitch(
                            checked = config.enabled,
                            onCheckedChange = { saveConfig(config.copy(enabled = it)) },
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { gamePropsPicker.launch(arrayOf("application/json", "text/plain", "*/*")) }) {
                            Icon(Icons.Rounded.UploadFile, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isEs) "Importar JSON" else "Import JSON")
                        }
                        if (config.games.isNotEmpty()) {
                            OutlinedButton(onClick = {
                                saveConfig(GamePropsConfig(enabled = false, games = emptyMap()))
                                Toast.makeText(context, if (isEs) "GameProps limpiado" else "GameProps cleared", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Rounded.Delete, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isEs) "Limpiar" else "Clear")
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        placeholder = { Text(if (isEs) "Buscar juego o app…" else "Search game or app…") },
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) { Icon(Icons.Default.Clear, null) }
                            }
                        },
                    )
                }
            }
        }

        if (appsLoading) {
            item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else {
            items(filteredApps, key = { it.packageName }) { app ->
                val entry = config.games[app.packageName]
                val presetName = entry?.let { e ->
                    GamePropsPresets.PRESETS.firstOrNull { it.id == e.presetId }?.name
                        ?: e.props["MODEL"]
                        ?: (if (isEs) "Personalizado" else "Custom")
                } ?: (if (isEs) "Desactivado" else "Off")

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { editingApp = app },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp),
                    ) {
                        val bmp = remember(app.packageName) {
                            runCatching { app.icon?.toBitmap(80, 80)?.asImageBitmap() }.getOrNull()
                        }
                        if (bmp != null) {
                            Image(bmp, null, modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)))
                        } else {
                            Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = presetName,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (entry != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }

    // Preset Picker Dialog for selected game
    val targetApp = editingApp
    if (targetApp != null) {
        val currentEntry = config.games[targetApp.packageName]
        AlertDialog(
            onDismissRequest = { editingApp = null },
            title = { Text(targetApp.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val nextMap = LinkedHashMap(config.games)
                                    nextMap.remove(targetApp.packageName)
                                    saveConfig(config.copy(games = nextMap))
                                    editingApp = null
                                }
                                .padding(vertical = 10.dp),
                        ) {
                            Text(
                                text = if (isEs) "Desactivado (sin spoof)" else "Off (no spoofing)",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (currentEntry == null) FontWeight.Bold else FontWeight.Normal,
                                color = if (currentEntry == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                    }
                    items(GamePropsPresets.PRESETS, key = { it.id }) { preset ->
                        val isSelected = currentEntry?.presetId == preset.id
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val nextMap = LinkedHashMap(config.games)
                                    nextMap[targetApp.packageName] = GameSpoofEntry(
                                        presetId = preset.id,
                                        props = preset.props,
                                        hideAccessibility = currentEntry?.hideAccessibility ?: false,
                                        isolation = currentEntry?.isolation ?: false,
                                    )
                                    saveConfig(config.copy(enabled = true, games = nextMap))
                                    editingApp = null
                                }
                                .padding(vertical = 10.dp),
                        ) {
                            Text(
                                text = preset.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = preset.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { editingApp = null }) {
                    Text(if (isEs) "Cerrar" else "Close")
                }
            },
        )
    }
}

@Composable
private fun StealthTab(
    context: Context,
    isEs: Boolean,
    installedApps: List<InstalledAppInfo>,
    appsLoading: Boolean,
) {
    var hideRomProps by remember {
        mutableStateOf(
            Settings.Secure.getIntForUser(
                context.contentResolver, Settings.Secure.SPOOF_HIDE_ROM_PROPS, 1, UserHandle.USER_CURRENT
            ) != 0
        )
    }
    var spoofNetflix by remember {
        mutableStateOf(
            Settings.Secure.getIntForUser(
                context.contentResolver, Settings.Secure.SPOOF_NETFLIX, 0, UserHandle.USER_CURRENT
            ) == 1
        )
    }
    var keyboxAlerts by remember {
        mutableStateOf(
            Settings.Secure.getIntForUser(
                context.contentResolver, Settings.Secure.SPOOF_TRICKYSTORE_KEYBOX_ALERTS, 1, UserHandle.USER_CURRENT
            ) != 0
        )
    }
    var hideDevSet by remember {
        mutableStateOf(parsePipeSet(getSecStr(context, Settings.Secure.SPOOF_HIDE_DEV_APPS)))
    }
    var hideA11ySet by remember {
        mutableStateOf(parsePipeSet(getSecStr(context, Settings.Secure.SPOOF_HIDE_A11Y_APPS)))
    }
    var bankingAutoHide by remember {
        mutableStateOf(
            Settings.Secure.getIntForUser(
                context.contentResolver, Settings.Secure.SPOOF_BANKING_AUTO_HIDE, 0, UserHandle.USER_CURRENT
            ) == 1
        )
    }
    var searchQuery by remember { mutableStateOf("") }

    fun toggleDev(pkg: String, enable: Boolean) {
        val next = if (enable) hideDevSet + pkg else hideDevSet - pkg
        hideDevSet = next
        savePipeSet(context, Settings.Secure.SPOOF_HIDE_DEV_APPS, next)
    }

    fun toggleA11y(pkg: String, enable: Boolean) {
        val next = if (enable) hideA11ySet + pkg else hideA11ySet - pkg
        hideA11ySet = next
        savePipeSet(context, Settings.Secure.SPOOF_HIDE_A11Y_APPS, next)
    }

    val filteredApps = remember(installedApps, searchQuery, hideDevSet, hideA11ySet) {
        val q = searchQuery.trim()
        installedApps
            .filter { app ->
                val configured = app.packageName in hideDevSet || app.packageName in hideA11ySet
                (!app.isSystem || configured) &&
                    (q.isEmpty() || app.label.contains(q, ignoreCase = true) || app.packageName.contains(q, ignoreCase = true))
            }
            .sortedWith(
                compareByDescending<InstalledAppInfo> {
                    it.packageName in hideDevSet || it.packageName in hideA11ySet
                }.thenBy { it.label.lowercase(Locale.getDefault()) }
            )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isEs) "Sigilo anti-detección y utilidades" else "Anti-detection stealth & tools",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    SpoofToggleRow(
                        title = if (isEs) "Ocultar bootloader y propiedades ROM" else "Hide bootloader & ROM properties",
                        summary = if (isEs) "Enmascara verifiedbootstate, flash.locked y ro.lineage.* para apps de terceros"
                        else "Mask verifiedbootstate, flash.locked & ro.lineage.* from third-party apps",
                        checked = hideRomProps,
                        onCheckedChange = {
                            hideRomProps = it
                            Settings.Secure.putIntForUser(
                                context.contentResolver, Settings.Secure.SPOOF_HIDE_ROM_PROPS,
                                if (it) 1 else 0, UserHandle.USER_CURRENT,
                            )
                        },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                    SpoofToggleRow(
                        title = if (isEs) "Spoof de Netflix (Pixel 9 Pro XL)" else "Netflix spoof (Pixel 9 Pro XL)",
                        summary = if (isEs) "Emula modelo Pixel 9 Pro XL en Netflix para HDR / Widevine"
                        else "Identify as Pixel 9 Pro XL in Netflix for HDR / Widevine compatibility",
                        checked = spoofNetflix,
                        onCheckedChange = {
                            spoofNetflix = it
                            Settings.Secure.putIntForUser(
                                context.contentResolver, Settings.Secure.SPOOF_NETFLIX,
                                if (it) 1 else 0, UserHandle.USER_CURRENT,
                            )
                        },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                    SpoofToggleRow(
                        title = if (isEs) "Alertas automáticas de Keybox (CRL)" else "Automatic Keybox CRL alerts",
                        summary = if (isEs) "Notifica cada 24 h si Google revoca tu keybox.xml o si caduca pronto"
                        else "Notify every 24h if Google revokes your keybox.xml or it expires soon",
                        checked = keyboxAlerts,
                        onCheckedChange = {
                            keyboxAlerts = it
                            Settings.Secure.putIntForUser(
                                context.contentResolver, Settings.Secure.SPOOF_TRICKYSTORE_KEYBOX_ALERTS,
                                if (it) 1 else 0, UserHandle.USER_CURRENT,
                            )
                            if (it) KeyboxAlertReceiver.scheduleDailyCheck(context)
                        },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                    FilledTonalButton(
                        onClick = { restartIntegrityApps(context, isEs) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isEs) "Reiniciar GMS, Play Store y Google Wallet" else "Restart GMS, Play Store & Google Wallet")
                    }
                }
            }
        }

        item {
            SandboxVisibilityCard(
                context = context,
                isEs = isEs,
                installedApps = installedApps,
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isEs) "Ocultar Dev/ADB y Accesibilidad por app" else "Hide Dev/ADB & Accessibility per app",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (isEs) "Ideal para bancos (Santander, BBVA, CaixaBank, Revolut, Cl@ve) y juegos"
                        else "Ideal for banking apps, government IDs, and anti-cheat games",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SpoofToggleRow(
                        title = if (isEs) "Auto-proteger bancos nuevos al instalar" else "Auto-protect newly installed banking apps",
                        summary = if (isEs) "Activa Ocultar Dev/ADB y A11y automáticamente al instalar un banco"
                        else "Enable Hide Dev/ADB & A11y automatically when installing a banking app",
                        checked = bankingAutoHide,
                        onCheckedChange = {
                            bankingAutoHide = it
                            Settings.Secure.putIntForUser(
                                context.contentResolver, Settings.Secure.SPOOF_BANKING_AUTO_HIDE,
                                if (it) 1 else 0, UserHandle.USER_CURRENT,
                            )
                        },
                    )
                    FilledTonalButton(
                        onClick = {
                            val detected = installedApps
                                .filter { !it.isSystem && BankingAppDetector.isBankingOrFintech(it.packageName, it.label) }
                                .map { it.packageName }
                                .toSet()
                            if (detected.isEmpty()) {
                                Toast.makeText(
                                    context,
                                    if (isEs) "No se encontraron apps bancarias nuevas" else "No banking apps detected",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            } else {
                                val nextDev = hideDevSet + detected
                                val nextA11y = hideA11ySet + detected
                                hideDevSet = nextDev
                                hideA11ySet = nextA11y
                                savePipeSet(context, Settings.Secure.SPOOF_HIDE_DEV_APPS, nextDev)
                                savePipeSet(context, Settings.Secure.SPOOF_HIDE_A11Y_APPS, nextA11y)
                                Toast.makeText(
                                    context,
                                    if (isEs) "${detected.size} app(s) bancaria(s) protegida(s)" else "Protected ${detected.size} banking app(s)",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Shield, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isEs) "Auto-detectar y proteger bancos instalados" else "Auto-detect & protect installed banking apps")
                    }
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        placeholder = { Text(if (isEs) "Buscar app bancaria o juego…" else "Search banking app or game…") },
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) { Icon(Icons.Default.Clear, null) }
                            }
                        },
                    )
                }
            }
        }

        if (appsLoading) {
            item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else {
            items(filteredApps, key = { it.packageName }) { app ->
                val devHidden = app.packageName in hideDevSet
                val a11yHidden = app.packageName in hideA11ySet
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val bmp = remember(app.packageName) {
                                runCatching { app.icon?.toBitmap(80, 80)?.asImageBitmap() }.getOrNull()
                            }
                            if (bmp != null) {
                                Image(bmp, null, modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)))
                            } else {
                                Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { toggleDev(app.packageName, !devHidden) }
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = if (isEs) "Ocultar Dev/ADB" else "Hide Dev/ADB",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                CustomSwitch(
                                    checked = devHidden,
                                    onCheckedChange = { toggleDev(app.packageName, it) },
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { toggleA11y(app.packageName, !a11yHidden) }
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = if (isEs) "Ocultar A11y" else "Hide A11y",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                CustomSwitch(
                                    checked = a11yHidden,
                                    onCheckedChange = { toggleA11y(app.packageName, it) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpoofToggleRow(
    title: String,
    summary: String,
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
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(text = summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        CustomSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
