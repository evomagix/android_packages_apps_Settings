/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.custom

import android.animation.ValueAnimator
import android.content.ContentResolver
import android.content.Context
import android.database.ContentObserver
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.provider.Settings
import android.widget.Toast
import java.io.File
import java.util.concurrent.Executors
import com.mist.freeflow.ElixirPastelPalette
import com.mist.freeflow.VividSettingsIcons
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.settings.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal enum class SectionTone {
    PRIMARY,
    SECONDARY,
    TERTIARY
}

internal val LocalSectionTone = compositionLocalOf { SectionTone.PRIMARY }
internal val LocalSettingsIconStyle = compositionLocalOf { VividSettingsIcons.STYLE_STOCK }
internal val LocalPastelWarm = compositionLocalOf { false }

@Composable
internal fun StyledSettingsIcon(
    icon: ImageVector,
    key: String,
    size: Dp = 36.dp,
    iconSize: Dp = 19.dp,
    squareRadius: Dp = 12.dp,
    vividColorOverride: Color? = null,
) {
    val context = LocalContext.current
    val style = LocalSettingsIconStyle.current
    val pastelWarm = LocalPastelWarm.current
    val dark = isSystemInDarkTheme()

    val (shape, bgColor, fgColor, glyphSize) = remember(style, pastelWarm, dark, key, vividColorOverride, size, iconSize, squareRadius) {
        val hash = kotlin.math.abs(key.hashCode())
        when (style) {
            VividSettingsIcons.STYLE_STOCK -> Quad(
                RoundedCornerShape(squareRadius),
                Color.Transparent,
                Color.Unspecified,
                (iconSize + 3.dp).coerceAtMost(size)
            )
            VividSettingsIcons.STYLE_CIRCLE_VIVID -> {
                val bg = vividColorOverride ?: Color(VividSettingsIcons.colorForPreference(key, hash))
                Quad(CircleShape, bg, Color.White, iconSize)
            }
            VividSettingsIcons.STYLE_ROUNDED_SQUARE -> {
                val pair = VividSettingsIcons.monetSquareColors(context, key, hash)
                Quad(RoundedCornerShape(squareRadius), Color(pair[0]), Color(pair[1]), iconSize)
            }
            VividSettingsIcons.STYLE_CIRCLE_PASTEL -> {
                val palette = ElixirPastelPalette.from(context)
                Quad(CircleShape, Color(palette.badgeColorForIndex(hash)), Color(palette.pillText), iconSize)
            }
            else -> Quad(
                RoundedCornerShape(squareRadius),
                Color.Transparent,
                Color.Unspecified,
                (iconSize + 3.dp).coerceAtMost(size)
            )
        }
    }

    val resolvedTint = if (fgColor == Color.Unspecified) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        fgColor
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(bgColor)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = resolvedTint,
            modifier = Modifier.size(glyphSize)
        )
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

internal enum class EnhancementCategory(
    val labelEn: String,
    val labelEs: String,
    val descEn: String,
    val descEs: String,
    val icon: ImageVector,
    val tone: SectionTone
) {
    QS(
        "Quick Settings", "Panel Rápido",
        "Style, blur, tiles & Dynamic Bar", "Clásico, blur, tiles y Barra Dinámica",
        Icons.Rounded.DashboardCustomize, SectionTone.PRIMARY
    ),
    STATUS_BAR(
        "Status Bar", "Barra de Estado",
        "Clock chip, logo, icons & Wi-Fi", "Reloj, chip, emblema, batería y Wi-Fi",
        Icons.Rounded.SignalCellularAlt, SectionTone.PRIMARY
    ),
    LOCK(
        "Lockscreen", "Bloqueo",
        "Edge Light, Pulse FFT, UDFPS & PIN", "Edge, Pulse FFT, arte, huella y PIN",
        Icons.Rounded.PhoneAndroid, SectionTone.PRIMARY
    ),
    LOOK(
        "Theme & Audio", "Tema y Volumen",
        "Axion volume, adaptive, Monet & fonts", "Panel volumen, adaptativa, Monet y fuentes",
        Icons.Rounded.Palette, SectionTone.PRIMARY
    ),
    NOTIFICATIONS(
        "Notifications", "Notificaciones",
        "Smart heads-up, glass alpha & anti-spam", "Heads-Up, opacidad glass y anti-spam",
        Icons.Rounded.Notifications, SectionTone.PRIMARY
    ),
    GESTURES(
        "Gestures & Keys", "Gestos y Botones",
        "3-finger, torch, pill & rotation", "3 dedos, linterna, píldora y botones",
        Icons.Rounded.Gesture, SectionTone.PRIMARY
    ),
    PRIVACY(
        "Privacy", "Privacidad",
        "App Lock, USB guard, sensors & clip", "App Lock, firewall, USB y portapapeles",
        Icons.Rounded.Shield, SectionTone.PRIMARY
    ),
    SYSTEM(
        "System & Power", "Sistema y Batería",
        "Game Mode, thermal, 60Hz, Doze & calls", "Juegos, térmicos, 60 Hz, Doze y flash",
        Icons.Rounded.Speed, SectionTone.PRIMARY
    )
}

internal enum class ActiveDialog {
    NONE,
    SIGNAL_ICON,
    WIFI_ICON,
    BATTERY_STYLE,
    BATTERY_PERCENT,
    VOLUME_STYLE,
    FP_ICON,
    DYNAMIC_BAR_EVENTS,
    QS_TILE_ANIM,
    QS_BRIGHTNESS_SHOW,
    QS_BRIGHTNESS_POS,
    QS_COLUMNS,
    QS_TILE_SHAPE,
    QS_HEADER_PACK,
    SCREEN_OFF_ANIM,
    STATUS_BAR_ICONS
}


internal data class FreeFlowListItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val circleColor: Color,
    val onClick: () -> Unit
)

@Composable
internal fun FreeFlowHeroCard() {
    val animate = remember { ValueAnimator.areAnimatorsEnabled() }
    val badgeScale = remember { Animatable(if (animate) 0.4f else 1f) }
    val badgeRotation = remember { Animatable(if (animate) -90f else 0f) }
    val badgeAlpha = remember { Animatable(if (animate) 0f else 1f) }

    LaunchedEffect(Unit) {
        if (!animate) return@LaunchedEffect
        val spec = spring<Float>(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        )
        launch { badgeScale.animateTo(1f, spec) }
        launch { badgeRotation.animateTo(0f, spec) }
        launch { badgeAlpha.animateTo(1f, spec) }
    }

    val badgeColor = MaterialTheme.colorScheme.primary
    val onBadgeColor = MaterialTheme.colorScheme.onPrimary

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(184.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(148.dp)
                .align(Alignment.CenterEnd)
                .offset(x = 22.dp)
                .graphicsLayer {
                    scaleX = badgeScale.value
                    scaleY = badgeScale.value
                    rotationZ = badgeRotation.value
                    alpha = badgeAlpha.value
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val points = 144
                val path = Path()
                val cx = size.width / 2f
                val cy = size.height / 2f
                val half = minOf(size.width, size.height) / 2f
                for (i in 0 until points) {
                    val a = 2.0 * PI * i / points
                    val r = half * (0.915 + 0.085 * cos(9.0 * a)).toFloat()
                    val x = cx + (r * cos(a)).toFloat()
                    val y = cy + (r * sin(a)).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                drawPath(path = path, color = badgeColor)
            }
            Icon(
                painter = painterResource(R.drawable.ic_settings_custom_expressive),
                contentDescription = null,
                tint = onBadgeColor,
                modifier = Modifier.size(46.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 24.dp, top = 22.dp, end = 140.dp, bottom = 22.dp)
        ) {
            Text(
                text = stringResource(R.string.ff_hero_customise),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = stringResource(R.string.ff_mistify),
                fontSize = 36.sp,
                lineHeight = 40.sp,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.ff_hero_mistify_desc),
                fontSize = 14.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

@Composable
internal fun FreeFlowGroupedSection(items: List<FreeFlowListItem>) {
    val haptic = LocalHapticFeedback.current
    val rowBg = if (isSystemInDarkTheme()) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surfaceBright
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items.forEachIndexed { index, item ->
            val top = if (index == 0) 26.dp else 4.dp
            val bottom = if (index == items.lastIndex) 26.dp else 4.dp
            val shape = RoundedCornerShape(
                topStart = top,
                topEnd = top,
                bottomStart = bottom,
                bottomEnd = bottom
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 80.dp)
                    .clip(shape)
                    .background(rowBg)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        item.onClick()
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                StyledSettingsIcon(
                    icon = item.icon,
                    key = item.title,
                    size = 44.dp,
                    iconSize = 22.dp,
                    squareRadius = 14.dp,
                    vividColorOverride = item.circleColor
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.subtitle.isNotEmpty()) {
                        Text(
                            text = item.subtitle,
                            fontSize = 14.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun BentoCategoryCard(
    category: EnhancementCategory,
    isEs: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val (badgeBg, badgeFg) = when (category.tone) {
        SectionTone.PRIMARY -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        SectionTone.SECONDARY -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        SectionTone.TERTIARY -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    }
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f)),
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                StyledSettingsIcon(
                    icon = category.icon,
                    key = category.name,
                    size = 42.dp,
                    iconSize = 22.dp,
                    squareRadius = 14.dp
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isEs) category.labelEs else category.labelEn,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isEs) category.descEs else category.descEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun QuickShortcutChip(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.10f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun sectionIconColors(): Pair<Color, Color> =
    MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer

@Composable
internal fun SectionCard(
    title: String,
    icon: ImageVector? = null,
    tone: SectionTone = SectionTone.PRIMARY,
    content: @Composable ColumnScope.() -> Unit
) {
    val headerTint = MaterialTheme.colorScheme.primary
    val headerBadgeBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
    val headerBadgeFg = MaterialTheme.colorScheme.onPrimaryContainer
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 6.dp, bottom = 10.dp)
        ) {
            if (icon != null) {
                StyledSettingsIcon(
                    icon = icon,
                    key = title,
                    size = 28.dp,
                    iconSize = 16.dp,
                    squareRadius = 9.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.25.sp,
                color = headerTint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(12.dp))
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                thickness = 1.dp,
                color = headerTint.copy(alpha = 0.22f)
            )
        }
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            border = BorderStroke(1.dp, headerTint.copy(alpha = 0.16f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            CompositionLocalProvider(LocalSectionTone provides SectionTone.PRIMARY) {
                Column(modifier = Modifier.fillMaxWidth(), content = content)
            }
        }
    }
}

@Composable
internal fun SectionDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f)
    )
}

private object CustomSwitchThumbStore {
    var icon: ImageBitmap? by mutableStateOf(null)
    var isPreset: Boolean by mutableStateOf(false)
    private var started = false
    private val mainHandler = Handler(Looper.getMainLooper())
    private val ioExecutor = Executors.newSingleThreadExecutor()

    fun ensureStarted(context: Context) {
        if (started) return
        synchronized(this) {
            if (started) return
            started = true
            val cr = context.applicationContext.contentResolver
            val obs = object : ContentObserver(mainHandler) {
                override fun onChange(selfChange: Boolean) = reload(cr)
            }
            cr.registerContentObserver(
                Settings.Secure.getUriFor("mist_switch_thumb_icon_enabled"), false, obs
            )
            cr.registerContentObserver(
                Settings.Secure.getUriFor("mist_switch_thumb_icon_path"), false, obs
            )
            reload(cr)
        }
    }

    private fun reload(cr: ContentResolver) {
        ioExecutor.execute {
            val enabled = Settings.Secure.getIntForUser(
                cr, "mist_switch_thumb_icon_enabled", 0, UserHandle.USER_CURRENT
            ) == 1
            val path = if (enabled) {
                Settings.Secure.getStringForUser(
                    cr, "mist_switch_thumb_icon_path", UserHandle.USER_CURRENT
                )
            } else null
            var loaded: ImageBitmap? = null
            var preset = false
            if (!path.isNullOrBlank()) {
                runCatching {
                    val file = File(path)
                    if (file.isFile) {
                        val bmp = BitmapFactory.decodeFile(file.path)
                        if (bmp != null) {
                            loaded = bmp.asImageBitmap()
                            preset = file.name.startsWith("preset_")
                        }
                    }
                }
            }
            mainHandler.post {
                icon = loaded
                isPreset = preset
            }
        }
    }
}

@Composable
fun CustomSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val context = LocalContext.current
    CustomSwitchThumbStore.ensureStarted(context)
    val thumbBitmap = CustomSwitchThumbStore.icon
    val isPreset = CustomSwitchThumbStore.isPreset
    val thumbContent: (@Composable () -> Unit)? = if (checked && thumbBitmap != null) {
        {
            val tint = LocalContentColor.current
            Image(
                bitmap = thumbBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = if (isPreset) ColorFilter.tint(tint) else null,
                modifier = Modifier
                    .size(if (isPreset) SwitchDefaults.IconSize else 20.dp)
                    .clip(CircleShape)
            )
        }
    } else null
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        thumbContent = thumbContent
    )
}

@Composable
internal fun SwitchRow(
    icon: ImageVector,
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val (badgeBg, badgeFg) = sectionIconColors()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            }
            .padding(horizontal = 16.dp, vertical = 13.dp)
    ) {
        StyledSettingsIcon(
            icon = icon,
            key = title
        )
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
internal fun SegmentedRow(
    icon: ImageVector,
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val (badgeBg, badgeFg) = sectionIconColors()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StyledSettingsIcon(
                icon = icon,
                key = title
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth()
        ) {
            options.forEachIndexed { index, label ->
                SegmentedButton(
                    selected = index == selectedIndex,
                    onClick = {
                        if (index != selectedIndex) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(index)
                        }
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                    label = {
                        Text(
                            text = label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                )
            }
        }
    }
}

@Composable
internal fun SliderRow(
    icon: ImageVector,
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    step: Int,
    valueLabel: String,
    onValueChange: (Float) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val (badgeBg, badgeFg) = sectionIconColors()
    val steps = if (step > 0) {
        (((valueRange.endInclusive - valueRange.start) / step).toInt() - 1).coerceAtLeast(0)
    } else {
        0
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StyledSettingsIcon(
                icon = icon,
                key = title
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(badgeBg.copy(alpha = 0.78f))
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    text = valueLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = badgeFg
                )
            }
        }
        Slider(
            value = value,
            onValueChange = { next ->
                if (step > 0 && next.toInt() != value.toInt()) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onValueChange(next)
            },
            valueRange = valueRange,
            steps = steps,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
        )
    }
}

@Composable
internal fun NavigationRow(
    icon: ImageVector,
    title: String,
    summary: String,
    onClick: () -> Unit
) {
    val (badgeBg, badgeFg) = sectionIconColors()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp)
    ) {
        StyledSettingsIcon(
            icon = icon,
            key = title
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            if (summary.isNotEmpty()) {
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
internal fun SingleChoiceListDialog(
    title: String,
    entries: Array<String>,
    values: Array<String>,
    selectedValue: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                entries.forEachIndexed { index, label ->
                    val value = values.getOrNull(index) ?: return@forEachIndexed
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(value) }
                            .padding(vertical = 8.dp)
                    ) {
                        RadioButton(
                            selected = value == selectedValue,
                            onClick = { onSelect(value) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(android.R.string.cancel))
            }
        }
    )
}

@Composable
internal fun OverlayChoiceDialog(
    context: Context,
    category: String,
    title: String,
    defaultLabelRes: Int,
    onDismiss: () -> Unit,
    onApplied: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val items = remember(category) { getOverlayItems(context, category, defaultLabelRes) }
    val currentSelected = remember(category) { getSelectedOverlayPkg(context, category) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                items.forEach { (label, pkg) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) {
                                        applyOverlayPkg(category, pkg)
                                    }
                                    if (!ok) {
                                        Toast.makeText(
                                            context,
                                            R.string.overlay_toast_failed_to_apply,
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                    onApplied()
                                }
                            }
                            .padding(vertical = 8.dp)
                    ) {
                        RadioButton(
                            selected = pkg == currentSelected,
                            onClick = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(android.R.string.cancel))
            }
        }
    )
}

@Composable
internal fun DynamicBarEventsDialog(
    context: Context,
    onDismiss: () -> Unit
) {
    val events = listOf(
        Triple("ax_dynamic_bar_event_media", R.string.custom_dbe_media_title, true),
        Triple("ax_dynamic_bar_event_call", R.string.custom_dbe_call_title, true),
        Triple("ax_dynamic_bar_event_promoted_ongoing", R.string.custom_dbe_promoted_ongoing_title, true),
        Triple("ax_dynamic_bar_event_timer", R.string.custom_dbe_timer_title, true),
        Triple("ax_dynamic_bar_event_stopwatch", R.string.custom_dbe_stopwatch_title, true),
        Triple("ax_dynamic_bar_event_audio_recording", R.string.custom_dbe_audio_recording_title, true),
        Triple("ax_dynamic_bar_event_aosp_chip", R.string.custom_dbe_aosp_chip_title, true),
        Triple("ax_dynamic_bar_event_notification", R.string.custom_dbe_notification_title, false),
        Triple("ax_dynamic_bar_event_charging", R.string.custom_dbe_charging_title, false),
        Triple("ax_dynamic_bar_event_bluetooth", R.string.custom_dbe_bluetooth_title, false),
        Triple("ax_dynamic_bar_event_alarm", R.string.custom_dbe_alarm_title, false),
        Triple("ax_dynamic_bar_event_ringer", R.string.custom_dbe_ringer_title, false),
        Triple("ax_dynamic_bar_event_torch", R.string.custom_dbe_torch_title, false),
        Triple("ax_dynamic_bar_event_vpn", R.string.custom_dbe_vpn_title, false),
        Triple("ax_dynamic_bar_event_hotspot", R.string.custom_dbe_hotspot_title, false),
        Triple("ax_dynamic_bar_event_clipboard", R.string.custom_dbe_clipboard_title, false),
        Triple("ax_dynamic_bar_event_app_switch", R.string.custom_dbe_app_switch_title, false),
        Triple("ax_dynamic_bar_event_biometric_unlock", R.string.custom_dbe_biometric_unlock_title, false),
        Triple("ax_dynamic_bar_event_sports", R.string.custom_dbe_sports_title, false)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.custom_dynamic_bar_events_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                events.forEach { (key, titleRes, defVal) ->
                    var checked by remember { mutableStateOf(getSecureBool(context, key, defVal)) }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                checked = !checked
                                putSecureBool(context, key, checked)
                            }
                            .padding(vertical = 6.dp)
                    ) {
                        Text(
                            text = stringResource(titleRes),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        CustomSwitch(
                            checked = checked,
                            onCheckedChange = {
                                checked = it
                                putSecureBool(context, key, it)
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(android.R.string.ok))
            }
        }
    )
}

@Composable
internal fun StatusBarIconTunerDialog(
    context: Context,
    isEs: Boolean,
    onDismiss: () -> Unit
) {
    val slots = remember(isEs) {
        listOf(
            "bluetooth" to "Bluetooth",
            "alarm_clock" to if (isEs) "Alarma" else "Alarm",
            "vpn" to "VPN",
            "nfc" to "NFC",
            "zen" to if (isEs) "No molestar" else "Do Not Disturb",
            "volume" to if (isEs) "Silencio / Vibración" else "Silent / Vibrate",
            "headset" to if (isEs) "Auriculares" else "Headset",
            "rotate" to if (isEs) "Giro automático" else "Auto-rotate",
            "data_saver" to if (isEs) "Ahorro de datos" else "Data saver",
            "hotspot" to if (isEs) "Zona Wi-Fi" else "Hotspot",
            "cast" to if (isEs) "Enviar pantalla (Cast)" else "Cast",
        )
    }
    var hiddenSet by remember {
        val raw = Settings.Secure.getStringForUser(
            context.contentResolver, "icon_blacklist", UserHandle.USER_CURRENT
        ).orEmpty()
        mutableStateOf(raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet())
    }

    fun toggleSlot(slot: String, visible: Boolean) {
        val next = if (visible) hiddenSet - slot else hiddenSet + slot
        hiddenSet = next
        Settings.Secure.putStringForUser(
            context.contentResolver,
            "icon_blacklist",
            next.joinToString(","),
            UserHandle.USER_CURRENT
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.custom_sb_icon_tuner_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                slots.forEach { (slot, label) ->
                    val visible = slot !in hiddenSet
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { toggleSlot(slot, !visible) }
                            .padding(vertical = 6.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        CustomSwitch(
                            checked = visible,
                            onCheckedChange = { toggleSlot(slot, it) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(android.R.string.ok))
            }
        }
    )
}

