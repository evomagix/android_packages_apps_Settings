/*
 * SPDX-FileCopyrightText: CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.custom

import android.app.ActivityManager
import android.app.settings.SettingsEnums
import android.content.Context
import android.os.Bundle
import android.os.UserHandle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.android.settings.R
import com.android.settings.SettingsPreferenceFragment
import com.android.settingslib.spa.framework.theme.SettingsTheme
import org.json.JSONObject
import java.util.Locale

class PlayIntegritySettings : SettingsPreferenceFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SettingsTheme {
                    PlayIntegrityScreen()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        requireActivity().setTitle(R.string.play_integrity_title)
    }

    override fun getMetricsCategory(): Int = SettingsEnums.PAGE_UNKNOWN
}

private data class ParsedPifStatus(
    val isValid: Boolean,
    val model: String,
    val patch: String,
    val fingerprint: String
)

private fun parsePifStatus(json: String?): ParsedPifStatus? {
    if (json.isNullOrBlank()) return null
    return try {
        val obj = JSONObject(json)
        val model = obj.optString("MODEL", obj.optString("model", "Unknown"))
        val fp = obj.optString("FINGERPRINT", obj.optString("fingerprint", ""))
        val patch = obj.optString("SECURITY_PATCH", obj.optString("security_patch", "--"))
        ParsedPifStatus(isValid = fp.isNotBlank(), model = model, patch = patch, fingerprint = fp)
    } catch (_: Exception) {
        ParsedPifStatus(isValid = false, model = "", patch = "", fingerprint = "")
    }
}

private fun restartGmsServices(context: Context) {
    try {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        if (am != null) {
            am.forceStopPackage("com.google.android.gms")
            am.forceStopPackage("com.android.vending")
        }
        Toast.makeText(context, R.string.pif_gms_restarted, Toast.LENGTH_SHORT).show()
    } catch (_: Exception) { }
}

@Composable
private fun PlayIntegrityScreen() {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = LocalHapticFeedback.current
    val isEs = remember { Locale.getDefault().language.equals("es", ignoreCase = true) }

    var pifEnabled by remember {
        mutableStateOf(
            Settings.Secure.getIntForUser(cr, "custom_pif_enabled", 1, UserHandle.USER_CURRENT) == 1
        )
    }
    var activeConfig by remember {
        mutableStateOf(
            Settings.Secure.getStringForUser(cr, "spoof_pif_config", UserHandle.USER_CURRENT).orEmpty()
        )
    }
    var jsonInput by remember {
        mutableStateOf(
            activeConfig.ifBlank {
                Settings.Secure.getStringForUser(cr, "custom_pif_json", UserHandle.USER_CURRENT).orEmpty()
            }
        )
    }
    val hasKeybox = remember {
        !Settings.Secure.getStringForUser(cr, "spoof_trickystore_keybox", UserHandle.USER_CURRENT).isNullOrBlank()
    }

    val status = remember(activeConfig) { parsePifStatus(activeConfig) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Status Hero Card
        item {
            val heroBrush = Brush.linearGradient(
                colors = if (pifEnabled) {
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.secondaryContainer
                    )
                } else {
                    listOf(
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                        MaterialTheme.colorScheme.surfaceContainerLow
                    )
                }
            )
            val heroFg = if (pifEnabled) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            }

            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(heroBrush)
                        .padding(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (pifEnabled) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = if (pifEnabled) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.play_integrity_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = heroFg
                            )
                            Text(
                                text = if (pifEnabled) {
                                    if (isEs) "Spoofing activo para Google Play y banca"
                                    else "Spoofing active for Play Store & banking apps"
                                } else {
                                    if (isEs) "Spoofing desactivado" else "Spoofing disabled"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = heroFg.copy(alpha = 0.85f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Status badges row
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        IntegrityStatusPill(
                            icon = Icons.Rounded.Shield,
                            label = if (pifEnabled) "PIF: ON" else "PIF: OFF",
                            active = pifEnabled,
                            modifier = Modifier.weight(1f)
                        )
                        IntegrityStatusPill(
                            icon = Icons.Rounded.VpnKey,
                            label = if (hasKeybox) {
                                if (isEs) "Keybox: Activo" else "Keybox: Active"
                            } else {
                                if (isEs) "Keybox: Fallback" else "Keybox: Fallback"
                            },
                            active = hasKeybox,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Active fingerprint summary box
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.pif_status_title),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        when {
                            status == null -> {
                                Text(
                                    text = stringResource(R.string.pif_status_empty),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            !status.isValid -> {
                                Text(
                                    text = stringResource(R.string.pif_invalid_json),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            else -> {
                                Text(
                                    text = "${status.model}  •  ${status.patch}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = status.fingerprint,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Toggle & JSON Config Card
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val next = !pifEnabled
                                pifEnabled = next
                                Settings.Secure.putIntForUser(cr, "custom_pif_enabled", if (next) 1 else 0, UserHandle.USER_CURRENT)
                                val saved = Settings.Secure.getStringForUser(cr, "custom_pif_json", UserHandle.USER_CURRENT).orEmpty()
                                val target = if (next) saved else ""
                                Settings.Secure.putStringForUser(cr, "spoof_pif_config", target, UserHandle.USER_CURRENT)
                                activeConfig = target
                                restartGmsServices(context)
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.pif_enabled_title),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = stringResource(R.string.pif_enabled_summary),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = pifEnabled,
                            onCheckedChange = { next ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                pifEnabled = next
                                Settings.Secure.putIntForUser(cr, "custom_pif_enabled", if (next) 1 else 0, UserHandle.USER_CURRENT)
                                val saved = Settings.Secure.getStringForUser(cr, "custom_pif_json", UserHandle.USER_CURRENT).orEmpty()
                                val target = if (next) saved else ""
                                Settings.Secure.putStringForUser(cr, "spoof_pif_config", target, UserHandle.USER_CURRENT)
                                activeConfig = target
                                restartGmsServices(context)
                            }
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    )

                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.pif_json_title),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = stringResource(R.string.pif_json_summary),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = jsonInput,
                            onValueChange = { jsonInput = it },
                            placeholder = {
                                Text(
                                    text = "{\"MODEL\": \"...\", \"FINGERPRINT\": \"...\"}",
                                    fontFamily = FontFamily.Monospace
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            minLines = 4,
                            maxLines = 8,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    jsonInput = ""
                                    activeConfig = ""
                                    Settings.Secure.putStringForUser(cr, "custom_pif_json", "", UserHandle.USER_CURRENT)
                                    Settings.Secure.putStringForUser(cr, "spoof_pif_config", "", UserHandle.USER_CURRENT)
                                    restartGmsServices(context)
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (isEs) "Limpiar" else "Clear")
                            }
                            FilledTonalButton(
                                onClick = {
                                    val raw = jsonInput.trim()
                                    if (raw.isEmpty()) {
                                        activeConfig = ""
                                        Settings.Secure.putStringForUser(cr, "custom_pif_json", "", UserHandle.USER_CURRENT)
                                        Settings.Secure.putStringForUser(cr, "spoof_pif_config", "", UserHandle.USER_CURRENT)
                                        restartGmsServices(context)
                                    } else {
                                        try {
                                            val obj = JSONObject(raw)
                                            if (!obj.has("FINGERPRINT") && !obj.has("fingerprint")) {
                                                Toast.makeText(context, R.string.pif_invalid_json, Toast.LENGTH_SHORT).show()
                                                return@FilledTonalButton
                                            }
                                            val compact = obj.toString()
                                            Settings.Secure.putStringForUser(cr, "custom_pif_json", compact, UserHandle.USER_CURRENT)
                                            if (pifEnabled) {
                                                Settings.Secure.putStringForUser(cr, "spoof_pif_config", compact, UserHandle.USER_CURRENT)
                                                activeConfig = compact
                                            }
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            restartGmsServices(context)
                                        } catch (_: Exception) {
                                            Toast.makeText(context, R.string.pif_invalid_json, Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isEs) "Aplicar" else "Apply")
                            }
                        }
                    }
                }
            }
        }

        // Restart GMS Action Button
        item {
            FilledTonalButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    restartGmsServices(context)
                },
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.pif_restart_gms_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun IntegrityStatusPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
