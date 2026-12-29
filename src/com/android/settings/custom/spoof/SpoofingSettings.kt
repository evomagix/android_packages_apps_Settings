/*
 * SPDX-FileCopyrightText: 2026 VoltageOS
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(ExperimentalMaterial3Api::class)

package com.android.settings.custom.spoof

import android.app.settings.SettingsEnums
import android.content.Context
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.android.settings.SettingsPreferenceFragment
import com.android.settings.custom.CustomSwitch
import com.android.settingslib.spa.framework.theme.SettingsTheme
import java.util.Locale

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
                    SpoofingScreen()
                }
            }
        }
    }

    override fun getMetricsCategory(): Int = SettingsEnums.PAGE_UNKNOWN
}

private fun getSecStr(ctx: Context, key: String): String =
    Settings.Secure.getStringForUser(ctx.contentResolver, key, UserHandle.USER_CURRENT) ?: ""

private fun putSecStr(ctx: Context, key: String, value: String?) {
    Settings.Secure.putStringForUser(ctx.contentResolver, key, value, UserHandle.USER_CURRENT)
}

private fun readUriText(ctx: Context, uri: Uri): String? =
    runCatching {
        ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
    }.getOrNull()

@Composable
private fun SpoofingScreen() {
    val context = LocalContext.current
    val isEs = remember { Locale.getDefault().language.equals("es", ignoreCase = true) }

    var pifConfig by remember { mutableStateOf(getSecStr(context, Settings.Secure.SPOOF_PIF_CONFIG)) }
    var pifPhotos by remember {
        mutableStateOf(getSecStr(context, Settings.Secure.SPOOF_PIF_PHOTOS).let { it.isEmpty() || it == "1" || it.equals("true", true) })
    }
    var keyboxXml by remember { mutableStateOf(getSecStr(context, Settings.Secure.SPOOF_TRICKYSTORE_KEYBOX)) }
    var trickyTarget by remember { mutableStateOf(getSecStr(context, Settings.Secure.SPOOF_TRICKYSTORE_TARGET)) }
    var trickyPatch by remember { mutableStateOf(getSecStr(context, Settings.Secure.SPOOF_TRICKYSTORE_PATCH)) }
    var gamePropsJson by remember { mutableStateOf(getSecStr(context, Settings.Secure.SPOOF_GAMEPROPS_CONFIG)) }

    val pifPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val content = readUriText(context, uri)
            if (!content.isNullOrBlank()) {
                pifConfig = content
                putSecStr(context, Settings.Secure.SPOOF_PIF_CONFIG, content)
                Toast.makeText(context, if (isEs) "PIF JSON cargado" else "PIF JSON loaded", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val keyboxPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val content = readUriText(context, uri)
            if (!content.isNullOrBlank()) {
                keyboxXml = content
                putSecStr(context, Settings.Secure.SPOOF_TRICKYSTORE_KEYBOX, content)
                Toast.makeText(context, if (isEs) "Keybox XML cargado" else "Keybox XML loaded", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val gamePropsPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val content = readUriText(context, uri)
            if (!content.isNullOrBlank()) {
                gamePropsJson = content
                putSecStr(context, Settings.Secure.SPOOF_GAMEPROPS_CONFIG, content)
                Toast.makeText(context, if (isEs) "GameProps cargado" else "GameProps loaded", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Play Integrity (PIF) & Google Photos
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
                                text = "Play Integrity (PIF)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (pifConfig.isNotBlank())
                                    (if (isEs) "Configurado (${pifConfig.length} bytes)" else "Configured (${pifConfig.length} bytes)")
                                else
                                    (if (isEs) "Sin pif.json cargado" else "No pif.json loaded"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilledTonalButton(onClick = { pifPicker.launch(arrayOf("application/json", "text/plain", "*/*")) }) {
                            Icon(Icons.Rounded.UploadFile, null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (isEs) "Cargar pif.json" else "Load pif.json")
                        }
                        if (pifConfig.isNotBlank()) {
                            OutlinedButton(onClick = {
                                pifConfig = ""
                                putSecStr(context, Settings.Secure.SPOOF_PIF_CONFIG, "")
                                Toast.makeText(context, if (isEs) "PIF limpiado" else "PIF cleared", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Rounded.Delete, null)
                                Spacer(Modifier.width(4.dp))
                                Text(if (isEs) "Limpiar" else "Clear")
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.PhotoLibrary, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (isEs) "Spoof de Google Fotos" else "Google Photos spoof",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = if (isEs) "Emula Pixel XL en Google Fotos para copia en calidad original"
                                else "Identify as Pixel XL to Google Photos for original-quality backup",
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

        // TrickyStore (Keybox + Targets + Security Patch)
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
                                text = "TrickyStore (KeyMint v4+)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (keyboxXml.isNotBlank())
                                    (if (isEs) "keybox.xml cargado (${keyboxXml.length} bytes)" else "keybox.xml loaded (${keyboxXml.length} bytes)")
                                else
                                    (if (isEs) "Sin keybox.xml cargado" else "No keybox.xml loaded"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilledTonalButton(onClick = { keyboxPicker.launch(arrayOf("text/xml", "application/xml", "*/*")) }) {
                            Icon(Icons.Rounded.UploadFile, null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (isEs) "Cargar keybox.xml" else "Load keybox.xml")
                        }
                        if (keyboxXml.isNotBlank()) {
                            OutlinedButton(onClick = {
                                keyboxXml = ""
                                putSecStr(context, Settings.Secure.SPOOF_TRICKYSTORE_KEYBOX, "")
                                Toast.makeText(context, if (isEs) "Keybox limpiado" else "Keybox cleared", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Rounded.Delete, null)
                                Spacer(Modifier.width(4.dp))
                                Text(if (isEs) "Limpiar" else "Clear")
                            }
                        }
                    }
                    OutlinedTextField(
                        value = trickyPatch,
                        onValueChange = { trickyPatch = it },
                        label = { Text(if (isEs) "Nivel de parche (ej. 2026-12-01)" else "Security patch override (e.g. 2026-12-01)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = trickyTarget,
                        onValueChange = { trickyTarget = it },
                        label = { Text(if (isEs) "Paquetes objetivo (uno por línea)" else "Target packages (one per line)") },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FilledTonalButton(onClick = {
                        putSecStr(context, Settings.Secure.SPOOF_TRICKYSTORE_PATCH, trickyPatch.trim())
                        putSecStr(context, Settings.Secure.SPOOF_TRICKYSTORE_TARGET, trickyTarget.trim())
                        Toast.makeText(context, if (isEs) "Configuración TrickyStore guardada" else "TrickyStore config saved", Toast.LENGTH_SHORT).show()
                    }) {
                        Text(if (isEs) "Guardar objetivos y parche" else "Save targets & patch")
                    }
                }
            }
        }

        // GameProps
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
                                text = "GameProps",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (gamePropsJson.isNotBlank())
                                    (if (isEs) "Configuración activa (${gamePropsJson.length} bytes)" else "Active config (${gamePropsJson.length} bytes)")
                                else
                                    (if (isEs) "Desbloquea FPS altos emulando perfiles de dispositivo por juego" else "Unlock higher FPS by spoofing device profiles per game"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilledTonalButton(onClick = { gamePropsPicker.launch(arrayOf("application/json", "text/plain", "*/*")) }) {
                            Icon(Icons.Rounded.UploadFile, null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (isEs) "Cargar gameprops.json" else "Load gameprops.json")
                        }
                        if (gamePropsJson.isNotBlank()) {
                            OutlinedButton(onClick = {
                                gamePropsJson = ""
                                putSecStr(context, Settings.Secure.SPOOF_GAMEPROPS_CONFIG, "")
                                Toast.makeText(context, if (isEs) "GameProps limpiado" else "GameProps cleared", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Rounded.Delete, null)
                                Spacer(Modifier.width(4.dp))
                                Text(if (isEs) "Limpiar" else "Clear")
                            }
                        }
                    }
                }
            }
        }
    }
}
