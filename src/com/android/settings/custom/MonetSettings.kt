/*
 * SPDX-FileCopyrightText: CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.custom

import android.app.settings.SettingsEnums
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.os.UserHandle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.android.settings.R
import com.android.settings.SettingsPreferenceFragment
import com.android.settingslib.spa.framework.theme.SettingsTheme
import java.util.Locale

class MonetSettings : SettingsPreferenceFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SettingsTheme {
                    MonetSettingsScreen()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        requireActivity().setTitle(R.string.monet_engine_title)
    }

    override fun getMetricsCategory(): Int = SettingsEnums.PAGE_UNKNOWN
}

private const val DEFAULT_ACCENT_COLOR = 0xFF1B6EF3.toInt()

@Composable
private fun MonetSettingsScreen() {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = LocalHapticFeedback.current
    val isEs = remember { Locale.getDefault().language.equals("es", ignoreCase = true) }

    val styleEntries = stringArrayResource(R.array.monet_style_entries)
    val styleValues = stringArrayResource(R.array.monet_style_values)
    val presetEntries = stringArrayResource(R.array.monet_accent_preset_entries)
    val presetValues = stringArrayResource(R.array.monet_accent_preset_values)

    var style by remember {
        mutableStateOf(
            Settings.Secure.getStringForUser(cr, "custom_monet_style", UserHandle.USER_CURRENT)
                ?.takeIf { it.isNotBlank() } ?: "AUTO"
        )
    }
    var accentEnabled by remember {
        mutableStateOf(
            Settings.Secure.getIntForUser(cr, "custom_monet_accent_enabled", 0, UserHandle.USER_CURRENT) == 1
        )
    }
    var accentColorInt by remember {
        mutableIntStateOf(
            Settings.Secure.getIntForUser(cr, "custom_monet_accent_color", DEFAULT_ACCENT_COLOR, UserHandle.USER_CURRENT)
        )
    }
    var hexInput by remember {
        mutableStateOf(String.format("#%06X", 0xFFFFFF and accentColorInt))
    }
    var chroma by remember {
        mutableIntStateOf(
            Settings.Secure.getIntForUser(cr, "custom_monet_chroma_factor", 100, UserHandle.USER_CURRENT)
                .coerceIn(50, 200)
        )
    }
    var luminance by remember {
        mutableIntStateOf(
            Settings.Secure.getIntForUser(cr, "custom_monet_luminance_factor", 100, UserHandle.USER_CURRENT)
                .coerceIn(70, 130)
        )
    }
    var tintBackground by remember {
        mutableStateOf(
            Settings.Secure.getIntForUser(cr, "custom_monet_tint_background", 1, UserHandle.USER_CURRENT) == 1
        )
    }
    var amoledBlack by remember {
        mutableStateOf(
            Settings.Secure.getIntForUser(cr, "custom_monet_amoled_black", 0, UserHandle.USER_CURRENT) == 1
        )
    }

    val previewAccent = if (accentEnabled) Color(accentColorInt) else MaterialTheme.colorScheme.primary
    val activeStyleLabel = styleEntries.getOrNull(styleValues.indexOf(style).coerceAtLeast(0)) ?: style

    val nestedScrollConnection = rememberNestedScrollInteropConnection()
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Live Preview Hero Card
        item {
            MonetLivePreviewCard(
                previewAccent = previewAccent,
                styleLabel = activeStyleLabel,
                chroma = chroma,
                luminance = luminance,
                amoledBlack = amoledBlack,
                isEs = isEs
            )
        }

        // Palette Style Card
        item {
            MonetSectionCard(
                title = stringResource(R.string.monet_palette_category),
                icon = Icons.Rounded.AutoAwesome
            ) {
                Column(modifier = Modifier.padding(vertical = 14.dp)) {
                    Text(
                        text = stringResource(R.string.monet_style_title),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(styleValues.toList()) { idx, value ->
                            val label = styleEntries.getOrNull(idx) ?: value
                            val selected = style == value
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    style = value
                                    Settings.Secure.putStringForUser(
                                        cr, "custom_monet_style", value, UserHandle.USER_CURRENT
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                leadingIcon = if (selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                shape = RoundedCornerShape(16.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }
            }
        }

        // Custom Seed Accent Card
        item {
            MonetSectionCard(
                title = stringResource(R.string.monet_accent_category),
                icon = Icons.Rounded.ColorLens
            ) {
                MonetSwitchRow(
                    icon = Icons.Rounded.Palette,
                    title = stringResource(R.string.monet_accent_enabled_title),
                    summary = stringResource(R.string.monet_accent_enabled_summary),
                    checked = accentEnabled,
                    onCheckedChange = {
                        accentEnabled = it
                        Settings.Secure.putIntForUser(
                            cr, "custom_monet_accent_enabled", if (it) 1 else 0, UserHandle.USER_CURRENT
                        )
                    }
                )

                AnimatedVisibility(
                    visible = accentEnabled,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.monet_accent_preset_title),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            itemsIndexed(presetValues.toList()) { idx, hex ->
                                val parsed = runCatching { AndroidColor.parseColor(hex) }
                                    .getOrDefault(DEFAULT_ACCENT_COLOR)
                                val swatchColor = Color(parsed)
                                val isSelected = (parsed and 0xFFFFFF) == (accentColorInt and 0xFFFFFF)
                                val presetLabel = presetEntries.getOrNull(idx)?.substringBefore(" (") ?: hex

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            accentColorInt = parsed
                                            hexInput = String.format("#%06X", 0xFFFFFF and parsed)
                                            Settings.Secure.putIntForUser(
                                                cr, "custom_monet_accent_color", parsed, UserHandle.USER_CURRENT
                                            )
                                        }
                                        .padding(vertical = 4.dp, horizontal = 4.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                            .then(
                                                if (isSelected) {
                                                    Modifier.border(
                                                        width = 3.dp,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        shape = CircleShape
                                                    )
                                                } else {
                                                    Modifier.border(
                                                        width = 1.dp,
                                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                                        shape = CircleShape
                                                    )
                                                }
                                            )
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = if (swatchColor.luminance() > 0.5f) Color.Black else Color.White,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = presetLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        // 2D HSV Color Picker (inspired by BlueOS by m89wppy)
                        val initHsv = remember {
                            FloatArray(3).also { AndroidColor.colorToHSV(accentColorInt, it) }
                        }
                        var pickerHue by remember { mutableFloatStateOf(initHsv[0]) }
                        var pickerSat by remember { mutableFloatStateOf(initHsv[1]) }
                        var pickerVal by remember { mutableFloatStateOf(initHsv[2]) }
                        LaunchedEffect(accentColorInt) {
                            val currentRgb = AndroidColor.HSVToColor(floatArrayOf(pickerHue, pickerSat, pickerVal))
                            if ((currentRgb and 0xFFFFFF) != (accentColorInt and 0xFFFFFF)) {
                                val next = FloatArray(3).also { AndroidColor.colorToHSV(accentColorInt, it) }
                                pickerHue = next[0]
                                pickerSat = next[1]
                                pickerVal = next[2]
                            }
                        }
                        val commitHsv: (Float, Float, Float, Boolean) -> Unit = { h, s, v, persist ->
                            val cHue = h.coerceIn(0f, 360f)
                            val cSat = s.coerceIn(0f, 1f)
                            val cVal = v.coerceIn(0f, 1f)
                            pickerHue = cHue
                            pickerSat = cSat
                            pickerVal = cVal
                            val rgb = AndroidColor.HSVToColor(floatArrayOf(cHue, cSat, cVal))
                            accentColorInt = rgb
                            hexInput = String.format("#%06X", 0xFFFFFF and rgb)
                            if (persist) {
                                Settings.Secure.putIntForUser(
                                    cr, "custom_monet_accent_color", rgb, UserHandle.USER_CURRENT
                                )
                            }
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (isEs) "Selector de color HSV" else "HSV color picker",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val pureHueColor = remember(pickerHue) {
                                Color(AndroidColor.HSVToColor(floatArrayOf(pickerHue, 1f, 1f)))
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(148.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                        RoundedCornerShape(16.dp)
                                    )
                                    .pointerInput(Unit) {
                                        detectTapGestures { pos ->
                                            val s = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                            val v = 1f - (pos.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                            commitHsv(pickerHue, s, v, true)
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                    .pointerInput(Unit) {
                                        detectDragGestures(
                                            onDragEnd = {
                                                commitHsv(pickerHue, pickerSat, pickerVal, true)
                                            }
                                        ) { change, _ ->
                                            change.consume()
                                            val s = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                            val v = 1f - (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                            commitHsv(pickerHue, s, v, false)
                                        }
                                    }
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawRect(
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(Color.White, pureHueColor)
                                        )
                                    )
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, Color.Black)
                                        )
                                    )
                                    val cx = pickerSat * size.width
                                    val cy = (1f - pickerVal) * size.height
                                    drawCircle(
                                        color = Color.Black.copy(alpha = 0.45f),
                                        radius = 11.dp.toPx(),
                                        center = Offset(cx, cy),
                                        style = Stroke(width = 3.dp.toPx())
                                    )
                                    drawCircle(
                                        color = Color.White,
                                        radius = 9.dp.toPx(),
                                        center = Offset(cx, cy),
                                        style = Stroke(width = 2.5.dp.toPx())
                                    )
                                }
                            }
                            val hueSpectrum = remember {
                                listOf(
                                    Color(0xFFFF0000),
                                    Color(0xFFFFFF00),
                                    Color(0xFF00FF00),
                                    Color(0xFF00FFFF),
                                    Color(0xFF0000FF),
                                    Color(0xFFFF00FF),
                                    Color(0xFFFF0000),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(26.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                        RoundedCornerShape(13.dp)
                                    )
                                    .pointerInput(Unit) {
                                        detectTapGestures { pos ->
                                            val h = ((pos.x / size.width.coerceAtLeast(1)) * 360f).coerceIn(0f, 360f)
                                            commitHsv(h, pickerSat, pickerVal, true)
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                    .pointerInput(Unit) {
                                        detectDragGestures(
                                            onDragEnd = {
                                                commitHsv(pickerHue, pickerSat, pickerVal, true)
                                            }
                                        ) { change, _ ->
                                            change.consume()
                                            val h = ((change.position.x / size.width.coerceAtLeast(1)) * 360f).coerceIn(0f, 360f)
                                            commitHsv(h, pickerSat, pickerVal, false)
                                        }
                                    }
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawRoundRect(
                                        brush = Brush.horizontalGradient(colors = hueSpectrum),
                                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                                    )
                                    val hx = (pickerHue / 360f).coerceIn(0f, 1f) * size.width
                                    drawCircle(
                                        color = Color.Black.copy(alpha = 0.45f),
                                        radius = 10.dp.toPx(),
                                        center = Offset(hx, size.height / 2f),
                                        style = Stroke(width = 3.dp.toPx())
                                    )
                                    drawCircle(
                                        color = Color.White,
                                        radius = 8.dp.toPx(),
                                        center = Offset(hx, size.height / 2f),
                                        style = Stroke(width = 2.5.dp.toPx())
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            val liveParsed = runCatching {
                                val normalized = if (hexInput.trim().startsWith("#")) hexInput.trim() else "#${hexInput.trim()}"
                                Color(AndroidColor.parseColor(normalized))
                            }.getOrNull()
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(liveParsed ?: Color(accentColorInt))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                            )
                            OutlinedTextField(
                                value = hexInput,
                                onValueChange = { hexInput = it.take(9) },
                                label = { Text(stringResource(R.string.monet_accent_hex_title)) },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f)
                            )
                            FilledTonalButton(
                                onClick = {
                                    var raw = hexInput.trim()
                                    if (!raw.startsWith("#")) raw = "#$raw"
                                    val parsed = runCatching { AndroidColor.parseColor(raw) }.getOrNull()
                                    if (parsed != null) {
                                        val normalized = String.format("#%06X", 0xFFFFFF and parsed)
                                        val nextHsv = FloatArray(3).also { AndroidColor.colorToHSV(parsed, it) }
                                        pickerHue = nextHsv[0]
                                        pickerSat = nextHsv[1]
                                        pickerVal = nextHsv[2]
                                        accentColorInt = parsed
                                        hexInput = normalized
                                        Settings.Secure.putIntForUser(
                                            cr, "custom_monet_accent_color", parsed, UserHandle.USER_CURRENT
                                        )
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    } else {
                                        Toast.makeText(context, R.string.monet_invalid_hex, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text(if (isEs) "Aplicar" else "Apply")
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }

        // HCT Color Tuning Card
        item {
            MonetSectionCard(
                title = stringResource(R.string.monet_tuning_category),
                icon = Icons.Rounded.Tune
            ) {
                MonetSliderRow(
                    icon = Icons.Rounded.ColorLens,
                    title = stringResource(R.string.monet_chroma_title),
                    summary = stringResource(R.string.monet_chroma_summary),
                    value = chroma.toFloat(),
                    valueRange = 50f..200f,
                    step = 5,
                    valueLabel = "$chroma%",
                    onValueChange = {
                        val v = it.toInt().coerceIn(50, 200)
                        chroma = v
                        Settings.Secure.putIntForUser(cr, "custom_monet_chroma_factor", v, UserHandle.USER_CURRENT)
                    }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )
                MonetSliderRow(
                    icon = Icons.Rounded.WbSunny,
                    title = stringResource(R.string.monet_luminance_title),
                    summary = stringResource(R.string.monet_luminance_summary),
                    value = luminance.toFloat(),
                    valueRange = 70f..130f,
                    step = 5,
                    valueLabel = "$luminance%",
                    onValueChange = {
                        val v = it.toInt().coerceIn(70, 130)
                        luminance = v
                        Settings.Secure.putIntForUser(cr, "custom_monet_luminance_factor", v, UserHandle.USER_CURRENT)
                    }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )
                MonetSwitchRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = stringResource(R.string.monet_tint_background_title),
                    summary = stringResource(R.string.monet_tint_background_summary),
                    checked = tintBackground,
                    onCheckedChange = {
                        tintBackground = it
                        Settings.Secure.putIntForUser(
                            cr, "custom_monet_tint_background", if (it) 1 else 0, UserHandle.USER_CURRENT
                        )
                    }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )
                MonetSwitchRow(
                    icon = Icons.Rounded.Palette,
                    title = stringResource(R.string.monet_amoled_black_title),
                    summary = stringResource(R.string.monet_amoled_black_summary),
                    checked = amoledBlack,
                    onCheckedChange = {
                        amoledBlack = it
                        val v = if (it) 1 else 0
                        Settings.Secure.putIntForUser(cr, "custom_monet_amoled_black", v, UserHandle.USER_CURRENT)
                        Settings.Secure.putIntForUser(cr, "custom_amoled_black", v, UserHandle.USER_CURRENT)
                    }
                )
            }
        }

        // Reset Button
        item {
            FilledTonalButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    style = "AUTO"
                    accentEnabled = false
                    accentColorInt = DEFAULT_ACCENT_COLOR
                    hexInput = "#1B6EF3"
                    chroma = 100
                    luminance = 100
                    tintBackground = true
                    amoledBlack = false

                    Settings.Secure.putStringForUser(cr, "custom_monet_style", "AUTO", UserHandle.USER_CURRENT)
                    Settings.Secure.putIntForUser(cr, "custom_monet_accent_enabled", 0, UserHandle.USER_CURRENT)
                    Settings.Secure.putIntForUser(cr, "custom_monet_accent_color", DEFAULT_ACCENT_COLOR, UserHandle.USER_CURRENT)
                    Settings.Secure.putIntForUser(cr, "custom_monet_chroma_factor", 100, UserHandle.USER_CURRENT)
                    Settings.Secure.putIntForUser(cr, "custom_monet_luminance_factor", 100, UserHandle.USER_CURRENT)
                    Settings.Secure.putIntForUser(cr, "custom_monet_tint_background", 1, UserHandle.USER_CURRENT)
                    Settings.Secure.putIntForUser(cr, "custom_monet_amoled_black", 0, UserHandle.USER_CURRENT)
                    Settings.Secure.putIntForUser(cr, "custom_amoled_black", 0, UserHandle.USER_CURRENT)

                    Toast.makeText(context, R.string.monet_reset_done, Toast.LENGTH_SHORT).show()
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
                    text = stringResource(R.string.monet_reset_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun MonetLivePreviewCard(
    previewAccent: Color,
    styleLabel: String,
    chroma: Int,
    luminance: Int,
    amoledBlack: Boolean,
    isEs: Boolean
) {
    val bgBrush = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.tertiaryContainer
        )
    )
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(bgBrush)
                .padding(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isEs) "Vista previa Monet" else "Monet Live Preview",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "$styleLabel • $chroma% / $luminance%" +
                            if (amoledBlack) " • AMOLED" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(previewAccent)
                        .border(2.dp, MaterialTheme.colorScheme.surface.copy(alpha = 0.8f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = if (previewAccent.luminance() > 0.5f) Color.Black else Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Color palette token strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                PreviewColorSwatch("Primary", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary, Modifier.weight(1f))
                PreviewColorSwatch("Secondary", MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.onSecondary, Modifier.weight(1f))
                PreviewColorSwatch("Tertiary", MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.onTertiary, Modifier.weight(1f))
                PreviewColorSwatch(
                    "Surface",
                    if (amoledBlack) Color.Black else MaterialTheme.colorScheme.surface,
                    if (amoledBlack) Color.White else MaterialTheme.colorScheme.onSurface,
                    Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PreviewColorSwatch(
    label: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, fg.copy(alpha = 0.15f), RoundedCornerShape(14.dp))
            .padding(horizontal = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MonetSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 10.dp, bottom = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            content()
        }
    }
}

@Composable
private fun MonetSwitchRow(
    icon: ImageVector,
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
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
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        CustomSwitch(
            checked = checked,
            onCheckedChange = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(it)
            }
        )
    }
}

@Composable
private fun MonetSliderRow(
    icon: ImageVector,
    title: String,
    summary: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    step: Int,
    valueLabel: String,
    onValueChange: (Float) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val steps = (((valueRange.endInclusive - valueRange.start) / step).toInt() - 1).coerceAtLeast(0)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = valueLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
        Slider(
            value = value,
            onValueChange = { next ->
                if (next.toInt() != value.toInt()) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onValueChange(next)
            },
            valueRange = valueRange,
            steps = steps,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 54.dp, top = 4.dp)
        )
    }
}
