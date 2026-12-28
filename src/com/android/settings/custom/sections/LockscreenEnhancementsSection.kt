/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.custom

import android.content.ComponentName
import android.content.Intent
import android.os.UserHandle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.android.settings.R
import kotlinx.coroutines.launch
import java.util.Locale
import androidx.compose.foundation.lazy.LazyListScope

private val LOCK_KEYWORDS_0 = arrayOf(
    "lock", "bloqueo", "glance", "capsule", "capsul", "wifi", "datos", "mobile",
                "edge", "bordes", "aod", "smartspace", "weather", "clima", "omnijaws",
                "fingerprint", "huella", "udfps", "anillo", "ring", "qs", "carga", "charging", "watts",
                "album", "caratula", "media", "blur", "pulso", "pulse", "pin", "scramble", "aleatorio", "bolsillo", "pocket",
                "depth", "profundidad", "espacial", "spatial", "3d", "parallax", "wallpaper", "fondo",
                "fastfetch", "matrix", "dot", "matriz", "terminal", "neofetch", "blueos", "reloj", "clock"
)

internal fun LazyListScope.lockscreenEnhancementsSection(
    shouldShowSection: (EnhancementCategory, Array<out String>) -> Boolean,
) {
    val showCard0 = shouldShowSection(EnhancementCategory.LOCK, LOCK_KEYWORDS_0)
    if (!showCard0) return
    item(key = "section_lock") {
        LockscreenEnhancementsSectionContent(
            showCard0 = showCard0,
        )
    }
}

@Composable
private fun LockscreenEnhancementsSectionContent(
    showCard0: Boolean,
) {
    val context = LocalContext.current
    val isEs = remember { Locale.getDefault().language.equals("es", ignoreCase = true) }

    var activeDialog by remember { mutableStateOf(ActiveDialog.NONE) }
    var dt2sLockscreen by remember { mutableStateOf(getSecureBool(context, "custom_dt2s_lockscreen", false)) }
    var unlockRipple by remember { mutableStateOf(getSecureBool(context, "custom_unlock_ripple_effect", true)) }
    var unlockAnimStyle by remember { mutableIntStateOf(getSystemInt(context, "lockscreen_unlock_animation", 0).coerceIn(0, 4)) }
    var unlockWaterFullscreen by remember { mutableStateOf(getSystemBool(context, "lockscreen_water_ripple_fullscreen", false)) }
    var unlockEffectHfr by remember { mutableStateOf(getSystemBool(context, "lockscreen_unlock_effect_hfr", false)) }
    var lsClockStyle by remember { mutableIntStateOf(getSystemInt(context, "custom_ls_clock_style", 0).coerceIn(0, 2)) }
    var lsClockGlass by remember { mutableStateOf(getSystemBool(context, "custom_ls_clock_glass", false)) }
    var lsClockShadow by remember { mutableStateOf(getSystemBool(context, "custom_ls_clock_shadow", false)) }
    var lsClockTilt by remember { mutableIntStateOf(getSystemInt(context, "custom_ls_clock_tilt", 0).coerceIn(-12, 12)) }
    // BlueOS Fastfetch & Dot Matrix lockscreen clocks
    var fastfetchTheme by remember { mutableIntStateOf(getSecureInt(context, "custom_fastfetch_theme", 0).coerceIn(0, 9)) }
    var fastfetchLayout by remember { mutableIntStateOf(getSecureInt(context, "custom_fastfetch_layout", 0).coerceIn(0, 2)) }
    var fastfetchFrame by remember { mutableIntStateOf(getSecureInt(context, "custom_fastfetch_frame", 0).coerceIn(0, 3)) }
    var fastfetchDigits by remember { mutableIntStateOf(getSecureInt(context, "custom_fastfetch_digits", 0).coerceIn(0, 2)) }
    var matrixShape by remember { mutableIntStateOf(getSecureInt(context, "custom_matrix_clock_shape", 0).coerceIn(0, 2)) }
    var matrixLayout by remember { mutableIntStateOf(getSecureInt(context, "custom_matrix_clock_layout", 0).coerceIn(0, 1)) }
    var matrixGrid by remember { mutableStateOf(getSecureBool(context, "custom_matrix_clock_grid", true)) }
    var matrixInfo by remember { mutableStateOf(getSecureBool(context, "custom_matrix_clock_info", true)) }
    var showFastfetchThemeDialog by remember { mutableStateOf(false) }
    var showFastfetchFrameDialog by remember { mutableStateOf(false) }
    val fastfetchThemeEntries = remember(isEs) {
        arrayOf(
            if (isEs) "Monet (Sistema)" else "Monet (System)",
            "Catppuccin Mocha", "Tokyo Night", "Gruvbox", "Nord",
            "Dracula", "Rosé Pine",
            if (isEs) "Verde fósforo" else "Phosphor Green",
            if (isEs) "Ámbar CRT" else "Amber CRT",
            if (isEs) "Océano profundo" else "Deep Ocean"
        )
    }
    val fastfetchThemeValues = remember { arrayOf("0", "1", "2", "3", "4", "5", "6", "7", "8", "9") }
    val fastfetchFrameEntries = remember(isEs) {
        if (isEs) arrayOf("Redondeado", "Terminal", "Recto", "Sin marco")
        else arrayOf("Rounded", "Terminal", "Sharp", "Frameless")
    }
    val fastfetchFrameValues = remember { arrayOf("0", "1", "2", "3") }
    val lockPatternUtils = remember { com.android.internal.widget.LockPatternUtils(context) }
    val canAutoPinConfirm = remember { runCatching { lockPatternUtils.getPinLength(UserHandle.myUserId()) >= 4 }.getOrDefault(false) }
    var autoPinConfirm by remember { mutableStateOf(runCatching { lockPatternUtils.isAutoPinConfirmEnabled(UserHandle.myUserId()) }.getOrDefault(false)) }
    var pulseEnabled by remember { mutableStateOf(getSecureBool(context, "custom_pulse_enabled", false)) }
    var pulseColorMode by remember { mutableIntStateOf(getSecureInt(context, "custom_pulse_color_mode", 0).coerceIn(0, 3)) }
    var pulseBars by remember { mutableIntStateOf(getSecureInt(context, "custom_pulse_bars", 28).coerceIn(16, 48)) }
    var pulseRounded by remember { mutableStateOf(getSecureBool(context, "custom_pulse_rounded", true)) }
    var edgeLighting by remember { mutableStateOf(getSecureBool(context, "custom_edge_lighting", true)) }
    var edgeStyle by remember { mutableIntStateOf(getSecureInt(context, "custom_edge_lighting_style", 0).coerceIn(0, 3)) }
    var edgeWidth by remember { mutableIntStateOf(getSecureInt(context, "custom_edge_lighting_width", 6).coerceIn(3, 10)) }
    var screenOffUdfps by remember { mutableStateOf(getSecureBool(context, Settings.Secure.SCREEN_OFF_UNLOCK_UDFPS_ENABLED, false)) }
    var lockscreenTimeoutMs by remember { mutableIntStateOf(getSystemInt(context, Settings.System.LOCKSCREEN_DISPLAY_TIMEOUT, -1)) }
    var aodFpOnly by remember { mutableStateOf(getSecureBool(context, Settings.Secure.DOZE_FP_ONLY, false)) }
    var dozeOnCharge by remember { mutableStateOf(getSecureBool(context, "doze_on_charge", false)) }
    var pickupFpOnly by remember { mutableStateOf(getSecureBool(context, Settings.Secure.DOZE_PICK_UP_GESTURE_AMBIENT_FP_ONLY, false)) }
    var faceUnlockRequireSwipe by remember { mutableStateOf(getSecureBool(context, "face_unlock_always_require_swipe", false)) }
    var fpIcon by remember { mutableStateOf(getSystemString(context, "custom_fp_icon", "0")) }
    var lockGlance by remember { mutableStateOf(getSecureBool(context, "custom_lockscreen_glance", true)) }
    var depthWallpaperEnabled by remember { mutableStateOf(getSystemBool(context, "depth_wallpaper_enabled", false)) }
    var depthAutoSubject by remember { mutableStateOf(getSystemBool(context, "depth_wallpaper_auto_subject", false)) }
    var depthSpatialEffect by remember { mutableStateOf(getSystemBool(context, "depth_wallpaper_spatial_effect", false)) }
    var depthSpatialSensitivity by remember { mutableIntStateOf(getSystemInt(context, "depth_wallpaper_spatial_sensitivity", 100).coerceIn(0, 100)) }
    var depthOpacity by remember { mutableIntStateOf(getSystemInt(context, "depth_wallpaper_opacity", 100).coerceIn(1, 100)) }
    var depthBottomFade by remember { mutableIntStateOf(getSystemInt(context, "depth_wallpaper_bottom_fade", 100).coerceIn(0, 600)) }
    var depthFadeCurve by remember { mutableIntStateOf(getSystemInt(context, "depth_wallpaper_fade_curve", 50).coerceIn(0, 100)) }
    var depthBottomInset by remember { mutableIntStateOf(getSystemInt(context, "depth_wallpaper_bottom_inset", 180).coerceIn(0, 400)) }
    val depthSubjectPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val savedPath = saveDepthSubjectUri(context, uri)
            if (savedPath != null) {
                putSystemString(context, "depth_wallpaper_subject_image_uri", savedPath)
                Toast.makeText(
                    context,
                    if (isEs) "Sujeto de profundidad aplicado" else "Depth subject image applied",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
    var iosCapsules by remember { mutableStateOf(getSecureBool(context, "ios_keyguard_capsules_enabled", false)) }
    var lockStackedNotifs by remember { mutableStateOf(getSecureBool(context, "lock_screen_stacked_notifications", false)) }
    var lockNotifsBottom by remember { mutableStateOf(getSecureBool(context, "lock_screen_notifications_bottom_anchored", false)) }
    var lockMotoCompact by remember { mutableStateOf(getSecureBool(context, "lock_screen_moto_compact_notifications", false)) }
    var lockIconsCentered by remember { mutableStateOf(getSystemBool(context, "notification_icons_center_aligned", false)) }
    var lockBlockQs by remember { mutableStateOf(getSecureBool(context, "custom_lockscreen_block_qs", false)) }
    var lockChargingInfo by remember { mutableStateOf(getSecureBool(context, "custom_lockscreen_charging_info", true)) }
    var lockMediaArt by remember { mutableStateOf(getSecureBool(context, "custom_lockscreen_media_art", true)) }
    var lockMediaArtBlur by remember { mutableIntStateOf(getSecureInt(context, "custom_lockscreen_media_art_blur", 1).coerceIn(0, 2)) }
    var chargingPulse by remember { mutableStateOf(getSecureBool(context, "custom_charging_pulse", true)) }
    var chargingPlugAnim by remember { mutableIntStateOf(getSystemInt(context, "charging_plug_animation", 0).coerceIn(0, 4)) }
    var scramblePin by remember { mutableStateOf(getSecureBool(context, "lockscreen_scramble_pin_layout", false)) }
    var fpSuccessVib by remember { mutableStateOf(getSecureBool(context, "custom_fp_success_vib", true)) }
    var fpErrorVib by remember { mutableStateOf(getSecureBool(context, "custom_fp_error_vib", true)) }
    var pocketMode by remember { mutableStateOf(getSecureBool(context, "custom_pocket_mode", false)) }
    var lockSmartspace by remember { mutableStateOf(getSecureBool(context, "lockscreen_smartspace_enabled", true)) }
    var lockWeather by remember { mutableStateOf(getSystemBool(context, "lockscreen_weather_enabled", false)) }
    var lockWeatherLoc by remember { mutableStateOf(getSystemBool(context, "lockscreen_weather_location", false)) }
    var lockWeatherText by remember { mutableStateOf(getSystemBool(context, "lockscreen_weather_text", true)) }
    var lockWeatherWind by remember { mutableStateOf(getSystemBool(context, "lockscreen_weather_wind_info", false)) }
    var lockWeatherHumidity by remember { mutableStateOf(getSystemBool(context, "lockscreen_weather_humidity_info", false)) }
    var udfpsRing by remember { mutableIntStateOf(getSecureInt(context, "custom_udfps_ring", 0).coerceIn(0, 2)) }
    val fpEntries = stringArrayResource(R.array.custom_fp_icon_entries)
    val fpValues = stringArrayResource(R.array.custom_fp_icon_values)
    val fpSummary = fpEntries.getOrNull(fpValues.indexOf(fpIcon).coerceAtLeast(0)) ?: ""

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        if (showCard0) {
            SectionCard(
                title = if (isEs) "Reloj y fondo con profundidad" else "Clock & depth wallpaper",
                icon = Icons.Rounded.Schedule,
                tone = SectionTone.PRIMARY
            ) {
                SegmentedRow(
                    icon = Icons.Rounded.Schedule,
                    title = if (isEs) "Estilo de reloj de bloqueo" else "Lockscreen clock style",
                    options = listOf("Stock", "HyperOS", "Graffiti"),
                    selectedIndex = lsClockStyle,
                    onSelect = { idx ->
                        lsClockStyle = idx
                        putSystemInt(context, "custom_ls_clock_style", idx)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.BlurOn,
                    title = if (isEs) "Texto cristal (Glass) en reloj" else "Clock glass text effect",
                    summary = if (isEs) "Degradado translúcido luminoso sobre los dígitos del reloj"
                    else "Apply luminous translucent glass shader to lockscreen clock digits",
                    checked = lsClockGlass,
                    onCheckedChange = {
                        lsClockGlass = it
                        putSystemBool(context, "custom_ls_clock_glass", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Contrast,
                    title = if (isEs) "Sombra en reloj de bloqueo" else "Lockscreen clock shadow",
                    summary = if (isEs) "Añade sombra proyectada suave para mejorar la legibilidad"
                    else "Add crisp soft drop shadow to lockscreen clock text",
                    checked = lsClockShadow,
                    onCheckedChange = {
                        lsClockShadow = it
                        putSystemBool(context, "custom_ls_clock_shadow", it)
                    }
                )
                SectionDivider()
                SliderRow(
                    icon = Icons.Rounded.Tune,
                    title = if (isEs) "Inclinación del reloj" else "Clock tilt angle",
                    value = lsClockTilt.toFloat(),
                    valueRange = -12f..12f,
                    step = 1,
                    valueLabel = "${lsClockTilt}°",
                    onValueChange = {
                        val v = it.toInt().coerceIn(-12, 12)
                        lsClockTilt = v
                        putSystemInt(context, "custom_ls_clock_tilt", v)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.PhotoLibrary,
                    title = if (isEs) "Fondo con profundidad (Depth Wallpaper)" else "Depth wallpaper",
                    summary = if (isEs) "Superpone el sujeto del fondo delante del reloj en la pantalla de bloqueo"
                    else "Layer the wallpaper foreground subject over the lock screen clock",
                    checked = depthWallpaperEnabled,
                    onCheckedChange = { enabled ->
                        depthWallpaperEnabled = enabled
                        putSystemBool(context, "depth_wallpaper_enabled", enabled)
                        val svc = Intent(context, com.android.settings.custom.depth.WallpaperSubjectExtractorService::class.java)
                        if (enabled && depthAutoSubject) {
                            runCatching { context.startService(svc) }
                        } else if (!enabled) {
                            runCatching { context.stopService(svc) }
                        }
                    }
                )
                AnimatedVisibility(
                    visible = depthWallpaperEnabled,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        SwitchRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = if (isEs) "Recorte automático con IA" else "Automatic AI subject extraction",
                            summary = if (isEs) "Extrae automáticamente el sujeto con TensorFlow Lite al cambiar el fondo"
                            else "Automatically extract the foreground subject with TensorFlow Lite on wallpaper change",
                            checked = depthAutoSubject,
                            onCheckedChange = { enabled ->
                                depthAutoSubject = enabled
                                putSystemBool(context, "depth_wallpaper_auto_subject", enabled)
                                val svc = Intent(context, com.android.settings.custom.depth.WallpaperSubjectExtractorService::class.java)
                                if (enabled) {
                                    svc.action = com.android.settings.custom.depth.WallpaperSubjectExtractorService.ACTION_EXTRACT_NOW
                                    runCatching { context.startService(svc) }
                                } else {
                                    runCatching { context.stopService(svc) }
                                }
                            }
                        )
                        SectionDivider()
                        NavigationRow(
                            icon = Icons.Rounded.Refresh,
                            title = if (isEs) "Extraer sujeto ahora" else "Extract subject now",
                            summary = if (isEs) "Ejecutar el modelo IA sobre el fondo actual de bloqueo"
                            else "Run the AI segmentation model on the current lock screen wallpaper",
                            onClick = {
                                val svc = Intent(context, com.android.settings.custom.depth.WallpaperSubjectExtractorService::class.java).apply {
                                    action = com.android.settings.custom.depth.WallpaperSubjectExtractorService.ACTION_EXTRACT_NOW
                                }
                                runCatching { context.startService(svc) }
                                Toast.makeText(
                                    context,
                                    if (isEs) "Extrayendo sujeto con IA…" else "Extracting subject with AI…",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        )
                        SectionDivider()
                        NavigationRow(
                            icon = Icons.Rounded.PhotoLibrary,
                            title = if (isEs) "Elegir recorte manual (PNG)" else "Select manual subject PNG",
                            summary = if (isEs) "Importar una imagen transparente de primer plano desde la galería"
                            else "Import a transparent foreground cutout image from storage",
                            onClick = { depthSubjectPicker.launch(arrayOf("image/*")) }
                        )
                        SectionDivider()
                        NavigationRow(
                            icon = Icons.Rounded.Close,
                            title = if (isEs) "Limpiar sujeto actual" else "Clear current subject",
                            summary = if (isEs) "Quitar el recorte guardado del fondo de profundidad"
                            else "Remove the saved depth wallpaper subject cutout",
                            onClick = {
                                putSystemString(context, "depth_wallpaper_subject_image_uri", "")
                                Toast.makeText(
                                    context,
                                    if (isEs) "Sujeto eliminado" else "Subject cleared",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        )
                        SectionDivider()
                        SwitchRow(
                            icon = Icons.Rounded.Gesture,
                            title = if (isEs) "Efecto espacial 3D (Giroscopio)" else "3D spatial parallax effect",
                            summary = if (isEs) "Desplaza suavemente el fondo y el sujeto al inclinar el teléfono"
                            else "Subtly shift foreground and background layers as you tilt the phone",
                            checked = depthSpatialEffect,
                            onCheckedChange = {
                                depthSpatialEffect = it
                                putSystemBool(context, "depth_wallpaper_spatial_effect", it)
                            }
                        )
                        if (depthSpatialEffect) {
                            SectionDivider()
                            SliderRow(
                                icon = Icons.Rounded.Tune,
                                title = if (isEs) "Sensibilidad espacial 3D" else "Spatial 3D sensitivity",
                                value = depthSpatialSensitivity.toFloat(),
                                valueRange = 0f..100f,
                                step = 5,
                                valueLabel = "$depthSpatialSensitivity%",
                                onValueChange = {
                                    val v = ((it / 5f).toInt() * 5).coerceIn(0, 100)
                                    depthSpatialSensitivity = v
                                    putSystemInt(context, "depth_wallpaper_spatial_sensitivity", v)
                                }
                            )
                        }
                        SectionDivider()
                        SliderRow(
                            icon = Icons.Rounded.BlurOn,
                            title = if (isEs) "Opacidad de profundidad" else "Depth layer opacity",
                            value = depthOpacity.toFloat(),
                            valueRange = 1f..100f,
                            step = 5,
                            valueLabel = "$depthOpacity%",
                            onValueChange = {
                                val v = it.toInt().coerceIn(1, 100)
                                depthOpacity = v
                                putSystemInt(context, "depth_wallpaper_opacity", v)
                            }
                        )
                        SectionDivider()
                        SliderRow(
                            icon = Icons.Rounded.Tune,
                            title = if (isEs) "Degradado inferior" else "Bottom fade height",
                            value = depthBottomFade.toFloat(),
                            valueRange = 0f..600f,
                            step = 20,
                            valueLabel = "$depthBottomFade dp",
                            onValueChange = {
                                val v = ((it / 20f).toInt() * 20).coerceIn(0, 600)
                                depthBottomFade = v
                                putSystemInt(context, "depth_wallpaper_bottom_fade", v)
                            }
                        )
                        SectionDivider()
                        SliderRow(
                            icon = Icons.Rounded.Tune,
                            title = if (isEs) "Curva del degradado" else "Bottom fade curve",
                            value = depthFadeCurve.toFloat(),
                            valueRange = 0f..100f,
                            step = 5,
                            valueLabel = "$depthFadeCurve%",
                            onValueChange = {
                                val v = ((it / 5f).toInt() * 5).coerceIn(0, 100)
                                depthFadeCurve = v
                                putSystemInt(context, "depth_wallpaper_fade_curve", v)
                            }
                        )
                        SectionDivider()
                        SliderRow(
                            icon = Icons.Rounded.Tune,
                            title = if (isEs) "Margen inferior" else "Bottom inset",
                            value = depthBottomInset.toFloat(),
                            valueRange = 0f..400f,
                            step = 10,
                            valueLabel = "$depthBottomInset dp",
                            onValueChange = {
                                val v = ((it / 10f).toInt() * 10).coerceIn(0, 400)
                                depthBottomInset = v
                                putSystemInt(context, "depth_wallpaper_bottom_inset", v)
                            }
                        )
                    }
                }
            }

            SectionCard(
                title = if (isEs) "Relojes Fastfetch y Dot Matrix" else "Fastfetch & Dot Matrix clocks",
                icon = Icons.Rounded.Schedule,
                tone = SectionTone.PRIMARY
            ) {
                NavigationRow(
                    icon = Icons.Rounded.ColorLens,
                    title = if (isEs) "Fastfetch: tema de color" else "Fastfetch: color theme",
                    summary = fastfetchThemeEntries.getOrElse(fastfetchTheme) { fastfetchThemeEntries[0] },
                    onClick = { showFastfetchThemeDialog = true }
                )
                SectionDivider()
                SegmentedRow(
                    icon = Icons.Rounded.DashboardCustomize,
                    title = if (isEs) "Fastfetch: diseño" else "Fastfetch: layout",
                    options = if (isEs) listOf("Clásico", "Banner", "Minimal") else listOf("Classic", "Banner", "Minimal"),
                    selectedIndex = fastfetchLayout,
                    onSelect = { idx ->
                        fastfetchLayout = idx
                        putSecureInt(context, "custom_fastfetch_layout", idx)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Tune,
                    title = if (isEs) "Fastfetch: estilo de marco" else "Fastfetch: frame style",
                    summary = fastfetchFrameEntries.getOrElse(fastfetchFrame) { fastfetchFrameEntries[0] },
                    onClick = { showFastfetchFrameDialog = true }
                )
                SectionDivider()
                SegmentedRow(
                    icon = Icons.Rounded.Schedule,
                    title = if (isEs) "Fastfetch: dígitos" else "Fastfetch: digits",
                    options = if (isEs) listOf("Limpios", "Matriz", "ASCII") else listOf("Clean", "Matrix", "ASCII"),
                    selectedIndex = fastfetchDigits,
                    onSelect = { idx ->
                        fastfetchDigits = idx
                        putSecureInt(context, "custom_fastfetch_digits", idx)
                    }
                )
                SectionDivider()
                SegmentedRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = if (isEs) "Dot Matrix: forma de puntos" else "Dot Matrix: dot shape",
                    options = if (isEs) listOf("Redondo", "Cuadrado", "Rombo") else listOf("Round", "Square", "Diamond"),
                    selectedIndex = matrixShape,
                    onSelect = { idx ->
                        matrixShape = idx
                        putSecureInt(context, "custom_matrix_clock_shape", idx)
                    }
                )
                SectionDivider()
                SegmentedRow(
                    icon = Icons.Rounded.DashboardCustomize,
                    title = if (isEs) "Dot Matrix: orientación" else "Dot Matrix: layout",
                    options = if (isEs) listOf("Horizontal", "Apilado") else listOf("Row", "Stacked"),
                    selectedIndex = matrixLayout,
                    onSelect = { idx ->
                        matrixLayout = idx
                        putSecureInt(context, "custom_matrix_clock_layout", idx)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.BlurOn,
                    title = if (isEs) "Dot Matrix: rejilla tenue" else "Dot Matrix: dim background grid",
                    summary = if (isEs) "Muestra los LEDs inactivos de la matriz 7×9 (elige el reloj en Fondo y estilo)"
                    else "Show dim unlit LEDs behind the 7×9 matrix (select the clock in Wallpaper & style)",
                    checked = matrixGrid,
                    onCheckedChange = {
                        matrixGrid = it
                        putSecureBool(context, "custom_matrix_clock_grid", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Schedule,
                    title = if (isEs) "Dot Matrix: mostrar fecha y batería" else "Dot Matrix: show date & battery",
                    summary = if (isEs) "Muestra la fecha actual y el porcentaje de batería debajo del reloj"
                    else "Display current date and battery percentage below the clock",
                    checked = matrixInfo,
                    onCheckedChange = {
                        matrixInfo = it
                        putSecureBool(context, "custom_matrix_clock_info", it)
                    }
                )
            }

            SectionCard(
                title = if (isEs) "Widgets, clima y Smartspace" else "Widgets, weather & Smartspace",
                icon = Icons.Rounded.WbSunny,
                tone = SectionTone.PRIMARY
            ) {
                SwitchRow(
                    icon = Icons.Rounded.PhoneAndroid,
                    title = stringResource(R.string.custom_glance_title),
                    summary = stringResource(R.string.custom_glance_summary),
                    checked = lockGlance,
                    onCheckedChange = {
                        lockGlance = it
                        putSecureBool(context, "custom_lockscreen_glance", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.DashboardCustomize,
                    title = stringResource(R.string.custom_ios_capsules_title),
                    summary = stringResource(R.string.custom_ios_capsules_summary),
                    checked = iosCapsules,
                    onCheckedChange = {
                        iosCapsules = it
                        putSecureBool(context, "ios_keyguard_capsules_enabled", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.DashboardCustomize,
                    title = stringResource(R.string.custom_smartspace_title),
                    summary = stringResource(R.string.custom_smartspace_summary),
                    checked = lockSmartspace,
                    onCheckedChange = {
                        lockSmartspace = it
                        putSecureBool(context, "lockscreen_smartspace_enabled", it)
                    }
                )
                AnimatedVisibility(
                    visible = !lockSmartspace,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        SwitchRow(
                            icon = Icons.Rounded.WbSunny,
                            title = stringResource(R.string.custom_lockscreen_weather_title),
                            summary = stringResource(R.string.custom_lockscreen_weather_summary),
                            checked = lockWeather,
                            onCheckedChange = {
                                lockWeather = it
                                putSystemBool(context, "lockscreen_weather_enabled", it)
                            }
                        )
                        AnimatedVisibility(
                            visible = lockWeather,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column {
                                SectionDivider()
                                SwitchRow(
                                    icon = Icons.Rounded.Tune,
                                    title = stringResource(R.string.custom_lockscreen_weather_location_title),
                                    summary = stringResource(R.string.custom_lockscreen_weather_location_summary),
                                    checked = lockWeatherLoc,
                                    onCheckedChange = {
                                        lockWeatherLoc = it
                                        putSystemBool(context, "lockscreen_weather_location", it)
                                    }
                                )
                                SectionDivider()
                                SwitchRow(
                                    icon = Icons.Rounded.Tune,
                                    title = stringResource(R.string.custom_lockscreen_weather_text_title),
                                    summary = stringResource(R.string.custom_lockscreen_weather_text_summary),
                                    checked = lockWeatherText,
                                    onCheckedChange = {
                                        lockWeatherText = it
                                        putSystemBool(context, "lockscreen_weather_text", it)
                                    }
                                )
                                SectionDivider()
                                SwitchRow(
                                    icon = Icons.Rounded.Tune,
                                    title = stringResource(R.string.custom_lockscreen_weather_wind_title),
                                    summary = stringResource(R.string.custom_lockscreen_weather_wind_summary),
                                    checked = lockWeatherWind,
                                    onCheckedChange = {
                                        lockWeatherWind = it
                                        putSystemBool(context, "lockscreen_weather_wind_info", it)
                                    }
                                )
                                SectionDivider()
                                SwitchRow(
                                    icon = Icons.Rounded.Tune,
                                    title = stringResource(R.string.custom_lockscreen_weather_humidity_title),
                                    summary = stringResource(R.string.custom_lockscreen_weather_humidity_summary),
                                    checked = lockWeatherHumidity,
                                    onCheckedChange = {
                                        lockWeatherHumidity = it
                                        putSystemBool(context, "lockscreen_weather_humidity_info", it)
                                    }
                                )
                                SectionDivider()
                                NavigationRow(
                                    icon = Icons.Rounded.WbSunny,
                                    title = stringResource(R.string.custom_omnijaws_settings_title),
                                    summary = stringResource(R.string.custom_omnijaws_settings_summary),
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_MAIN).apply {
                                            component = ComponentName(
                                                "org.omnirom.omnijaws",
                                                "org.omnirom.omnijaws.SettingsActivity"
                                            )
                                        }
                                        runCatching { context.startActivity(intent) }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            SectionCard(
                title = if (isEs) "Notificaciones e iluminación de bordes" else "Notifications & Edge Lighting",
                icon = Icons.Rounded.Notifications,
                tone = SectionTone.PRIMARY
            ) {
                SwitchRow(
                    icon = Icons.Rounded.DynamicFeed,
                    title = if (isEs) "Notificaciones apiladas (estilo iOS)" else "Stacked notifications (iOS style)",
                    summary = if (isEs) "Agrupa las notificaciones en la pantalla de bloqueo en una pila expandible"
                    else "Stack lock screen notifications into an expandable card deck",
                    checked = lockStackedNotifs,
                    onCheckedChange = {
                        lockStackedNotifs = it
                        putSecureBool(context, "lock_screen_stacked_notifications", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Tune,
                    title = if (isEs) "Anclar notificaciones abajo" else "Bottom-anchored lockscreen notifications",
                    summary = if (isEs) "Alinea las notificaciones hacia la parte inferior de la pantalla de bloqueo"
                    else "Anchor lock screen notifications towards the bottom of the screen",
                    checked = lockNotifsBottom,
                    onCheckedChange = {
                        lockNotifsBottom = it
                        putSecureBool(context, "lock_screen_notifications_bottom_anchored", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Notifications,
                    title = if (isEs) "Notificaciones compactas estilo Moto" else "Moto compact notifications",
                    summary = if (isEs) "Muestra iconos circulares translúcidos con vista previa al tocar (con vista compacta)"
                    else "Show frosted circular app icons with tap-to-preview (requires compact mode)",
                    checked = lockMotoCompact,
                    onCheckedChange = {
                        lockMotoCompact = it
                        putSecureBool(context, "lock_screen_moto_compact_notifications", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = if (isEs) "Centrar iconos de notificación en bloqueo" else "Center lockscreen notification icons",
                    summary = if (isEs) "Centra horizontalmente la fila de iconos compactos bajo el reloj"
                    else "Horizontally center compact notification icons under the lock screen clock",
                    checked = lockIconsCentered,
                    onCheckedChange = {
                        lockIconsCentered = it
                        putSystemBool(context, "notification_icons_center_aligned", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = stringResource(R.string.custom_edge_lighting_title),
                    summary = stringResource(R.string.custom_edge_lighting_summary),
                    checked = edgeLighting,
                    onCheckedChange = {
                        edgeLighting = it
                        putSecureBool(context, "custom_edge_lighting", it)
                    }
                )
                AnimatedVisibility(
                    visible = edgeLighting,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        SegmentedRow(
                            icon = Icons.Rounded.ColorLens,
                            title = stringResource(R.string.custom_edge_style_title),
                            options = listOf(
                                stringResource(R.string.custom_edge_style_monet),
                                stringResource(R.string.custom_edge_style_rainbow),
                                stringResource(R.string.custom_edge_style_neon),
                                stringResource(R.string.custom_edge_style_white),
                            ),
                            selectedIndex = edgeStyle,
                            onSelect = { idx ->
                                edgeStyle = idx
                                putSecureInt(context, "custom_edge_lighting_style", idx)
                            }
                        )
                        SectionDivider()
                        SliderRow(
                            icon = Icons.Rounded.Tune,
                            title = stringResource(R.string.custom_edge_width_title),
                            value = edgeWidth.toFloat(),
                            valueRange = 3f..10f,
                            step = 1,
                            valueLabel = "$edgeWidth dp",
                            onValueChange = {
                                val v = it.toInt().coerceIn(3, 10)
                                edgeWidth = v
                                putSecureInt(context, "custom_edge_lighting_width", v)
                            }
                        )
                        SectionDivider()
                        NavigationRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = stringResource(R.string.custom_edge_preview_title),
                            summary = stringResource(R.string.custom_edge_preview_summary),
                            onClick = {
                                context.sendBroadcastAsUser(
                                    Intent("org.custom.action.EDGE_LIGHTING_PULSE")
                                        .setPackage("com.android.systemui")
                                        .putExtra("preview", true),
                                    UserHandle.CURRENT
                                )
                            }
                        )
                    }
                }
            }

            SectionCard(
                title = if (isEs) "Huella, desbloqueo y pantalla ambiente" else "Fingerprint, unlock & AOD",
                icon = Icons.Rounded.Fingerprint,
                tone = SectionTone.PRIMARY
            ) {
                NavigationRow(
                    icon = Icons.Rounded.Fingerprint,
                    title = stringResource(R.string.custom_fp_icon_title),
                    summary = fpSummary,
                    onClick = { activeDialog = ActiveDialog.FP_ICON }
                )
                SectionDivider()
                SegmentedRow(
                    icon = Icons.Rounded.Fingerprint,
                    title = stringResource(R.string.custom_udfps_ring_title),
                    options = listOf(
                        stringResource(R.string.custom_udfps_ring_off),
                        stringResource(R.string.custom_udfps_ring_white),
                        stringResource(R.string.custom_udfps_ring_monet),
                    ),
                    selectedIndex = udfpsRing,
                    onSelect = {
                        udfpsRing = it
                        putSecureInt(context, "custom_udfps_ring", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Fingerprint,
                    title = stringResource(R.string.custom_screen_off_udfps_title),
                    summary = stringResource(R.string.custom_screen_off_udfps_summary),
                    checked = screenOffUdfps,
                    onCheckedChange = {
                        screenOffUdfps = it
                        putSecureBool(context, Settings.Secure.SCREEN_OFF_UNLOCK_UDFPS_ENABLED, it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Vibration,
                    title = stringResource(R.string.custom_fp_success_vib_title),
                    summary = stringResource(R.string.custom_fp_success_vib_summary),
                    checked = fpSuccessVib,
                    onCheckedChange = {
                        fpSuccessVib = it
                        putSecureBool(context, "custom_fp_success_vib", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Vibration,
                    title = stringResource(R.string.custom_fp_error_vib_title),
                    summary = stringResource(R.string.custom_fp_error_vib_summary),
                    checked = fpErrorVib,
                    onCheckedChange = {
                        fpErrorVib = it
                        putSecureBool(context, "custom_fp_error_vib", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.LockOpen,
                    title = stringResource(R.string.custom_face_swipe_title),
                    summary = stringResource(R.string.custom_face_swipe_summary),
                    checked = faceUnlockRequireSwipe,
                    onCheckedChange = {
                        faceUnlockRequireSwipe = it
                        putSecureBool(context, "face_unlock_always_require_swipe", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = stringResource(R.string.custom_unlock_ripple_title),
                    summary = stringResource(R.string.custom_unlock_ripple_summary),
                    checked = unlockRipple,
                    onCheckedChange = {
                        unlockRipple = it
                        putSecureBool(context, "custom_unlock_ripple_effect", it)
                        putSystemBool(context, "enable_ripple_effect", it)
                    }
                )
                AnimatedVisibility(
                    visible = unlockRipple,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        SegmentedRow(
                            icon = Icons.Rounded.Fingerprint,
                            title = if (isEs) "Estilo de animación al desbloquear" else "Unlock animation style",
                            options = if (isEs) listOf("Ripple", "Agua", "Acuarela", "Glow", "Arcoíris")
                            else listOf("Ripple", "Water", "Watercolor", "Glow", "Rainbow"),
                            selectedIndex = unlockAnimStyle,
                            onSelect = { idx ->
                                unlockAnimStyle = idx
                                putSystemInt(context, "lockscreen_unlock_animation", idx)
                            }
                        )
                        if (unlockAnimStyle == 1) {
                            SectionDivider()
                            SwitchRow(
                                icon = Icons.Rounded.AutoAwesome,
                                title = if (isEs) "Onda de agua a pantalla completa" else "Fullscreen water waves",
                                summary = if (isEs) "Las ondas cruzan toda la pantalla hasta los bordes"
                                else "Expand water waves across the full screen edges",
                                checked = unlockWaterFullscreen,
                                onCheckedChange = {
                                    unlockWaterFullscreen = it
                                    putSystemBool(context, "lockscreen_water_ripple_fullscreen", it)
                                }
                            )
                        }
                        if (unlockAnimStyle != 0) {
                            SectionDivider()
                            SwitchRow(
                                icon = Icons.Rounded.Speed,
                                title = if (isEs) "Animación a alta tasa de refresco" else "High frame rate unlock effect",
                                summary = if (isEs) "Renderiza el efecto personalizado a la frecuencia máxima de la pantalla"
                                else "Render custom unlock animation at display max refresh rate",
                                checked = unlockEffectHfr,
                                onCheckedChange = {
                                    unlockEffectHfr = it
                                    putSystemBool(context, "lockscreen_unlock_effect_hfr", it)
                                }
                            )
                        }
                    }
                }
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Fingerprint,
                    title = if (isEs) "AOD solo huella" else "Fingerprint-only AOD",
                    summary = if (isEs) "Muestra únicamente el icono de huella en Always-On Display"
                    else "Show only the fingerprint icon on Always-On Display",
                    checked = aodFpOnly,
                    onCheckedChange = {
                        aodFpOnly = it
                        putSecureBool(context, Settings.Secure.DOZE_FP_ONLY, it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Fingerprint,
                    title = if (isEs) "Solo huella al levantar" else "Fingerprint-only on lift",
                    summary = if (isEs) "Al levantar el teléfono muestra únicamente el sensor de huella"
                    else "Show only the fingerprint icon when lifting to wake ambient display",
                    checked = pickupFpOnly,
                    onCheckedChange = {
                        pickupFpOnly = it
                        putSecureBool(context, Settings.Secure.DOZE_PICK_UP_GESTURE_AMBIENT_FP_ONLY, it)
                    }
                )
                SectionDivider()
                val lsTimeoutValues = listOf(-1, 5000, 10000, 15000, 30000)
                val lsTimeoutIdx = lsTimeoutValues.indexOf(lockscreenTimeoutMs).let { if (it >= 0) it else 0 }
                SegmentedRow(
                    icon = Icons.Rounded.Lock,
                    title = if (isEs) "Tiempo de espera en pantalla de bloqueo" else "Lock screen display timeout",
                    options = listOf(if (isEs) "Auto" else "Default", "5 s", "10 s", "15 s", "30 s"),
                    selectedIndex = lsTimeoutIdx,
                    onSelect = { idx ->
                        val ms = lsTimeoutValues[idx]
                        lockscreenTimeoutMs = ms
                        putSystemInt(context, Settings.System.LOCKSCREEN_DISPLAY_TIMEOUT, ms)
                    }
                )
            }

            SectionCard(
                title = if (isEs) "Carga y multimedia" else "Charging & media",
                icon = Icons.Rounded.BatteryChargingFull,
                tone = SectionTone.PRIMARY
            ) {
                SwitchRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = stringResource(R.string.custom_lockscreen_charging_info_title),
                    summary = stringResource(R.string.custom_lockscreen_charging_info_summary),
                    checked = lockChargingInfo,
                    onCheckedChange = {
                        lockChargingInfo = it
                        putSecureBool(context, "custom_lockscreen_charging_info", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Bolt,
                    title = stringResource(R.string.custom_charging_pulse_title),
                    summary = stringResource(R.string.custom_charging_pulse_summary),
                    checked = chargingPulse,
                    onCheckedChange = {
                        chargingPulse = it
                        putSecureBool(context, "custom_charging_pulse", it)
                    }
                )
                SectionDivider()
                SegmentedRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = if (isEs) "Animación al conectar el cargador" else "Plug-in charging animation",
                    options = if (isEs) listOf("Stock", "One UI", "HyperOS", "OriginOS", "SuperCharge")
                    else listOf("Default", "One UI", "HyperOS", "OriginOS", "SuperCharge"),
                    selectedIndex = chargingPlugAnim,
                    onSelect = { idx ->
                        chargingPlugAnim = idx
                        putSystemInt(context, "charging_plug_animation", idx)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = stringResource(R.string.doze_on_charge_title),
                    summary = stringResource(R.string.doze_on_charge_summary),
                    checked = dozeOnCharge,
                    onCheckedChange = {
                        dozeOnCharge = it
                        putSecureBool(context, "doze_on_charge", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.MusicNote,
                    title = stringResource(R.string.custom_lock_media_art_title),
                    summary = stringResource(R.string.custom_lock_media_art_summary),
                    checked = lockMediaArt,
                    onCheckedChange = {
                        lockMediaArt = it
                        putSecureBool(context, "custom_lockscreen_media_art", it)
                    }
                )
                AnimatedVisibility(
                    visible = lockMediaArt,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        SegmentedRow(
                            icon = Icons.Rounded.BlurOn,
                            title = stringResource(R.string.custom_lock_media_art_blur_title),
                            options = listOf(
                                stringResource(R.string.custom_blur_soft),
                                stringResource(R.string.custom_blur_medium),
                                stringResource(R.string.custom_blur_strong),
                            ),
                            selectedIndex = lockMediaArtBlur,
                            onSelect = {
                                lockMediaArtBlur = it
                                putSecureInt(context, "custom_lockscreen_media_art_blur", it)
                            }
                        )
                    }
                }
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.MusicNote,
                    title = stringResource(R.string.custom_pulse_title),
                    summary = stringResource(R.string.custom_pulse_summary),
                    checked = pulseEnabled,
                    onCheckedChange = {
                        pulseEnabled = it
                        putSecureBool(context, "custom_pulse_enabled", it)
                    }
                )
                AnimatedVisibility(
                    visible = pulseEnabled,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        SegmentedRow(
                            icon = Icons.Rounded.ColorLens,
                            title = stringResource(R.string.custom_pulse_color_title),
                            options = listOf(
                                stringResource(R.string.custom_edge_style_monet),
                                stringResource(R.string.custom_edge_style_rainbow),
                                stringResource(R.string.custom_edge_style_neon),
                                stringResource(R.string.custom_edge_style_white),
                            ),
                            selectedIndex = pulseColorMode,
                            onSelect = { idx ->
                                pulseColorMode = idx
                                putSecureInt(context, "custom_pulse_color_mode", idx)
                            }
                        )
                        SectionDivider()
                        SliderRow(
                            icon = Icons.Rounded.Tune,
                            title = stringResource(R.string.custom_pulse_bars_title),
                            value = pulseBars.toFloat(),
                            valueRange = 16f..48f,
                            step = 4,
                            valueLabel = "$pulseBars",
                            onValueChange = {
                                val v = ((it / 4f).toInt() * 4).coerceIn(16, 48)
                                pulseBars = v
                                putSecureInt(context, "custom_pulse_bars", v)
                            }
                        )
                        SectionDivider()
                        SwitchRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = stringResource(R.string.custom_pulse_rounded_title),
                            summary = stringResource(R.string.custom_pulse_rounded_summary),
                            checked = pulseRounded,
                            onCheckedChange = {
                                pulseRounded = it
                                putSecureBool(context, "custom_pulse_rounded", it)
                            }
                        )
                    }
                }
            }

            SectionCard(
                title = if (isEs) "Seguridad y gestos en bloqueo" else "Security & lock gestures",
                icon = Icons.Rounded.Security,
                tone = SectionTone.PRIMARY
            ) {
                SwitchRow(
                    icon = Icons.Rounded.Lock,
                    title = stringResource(R.string.custom_lockscreen_block_qs_title),
                    summary = stringResource(R.string.custom_lockscreen_block_qs_summary),
                    checked = lockBlockQs,
                    onCheckedChange = {
                        lockBlockQs = it
                        putSecureBool(context, "custom_lockscreen_block_qs", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Security,
                    title = stringResource(R.string.custom_scramble_pin_title),
                    summary = stringResource(R.string.custom_scramble_pin_summary),
                    checked = scramblePin,
                    onCheckedChange = {
                        scramblePin = it
                        putSecureBool(context, "lockscreen_scramble_pin_layout", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.LockOpen,
                    title = stringResource(R.string.custom_auto_pin_confirm_title),
                    summary = if (canAutoPinConfirm) {
                        stringResource(R.string.custom_auto_pin_confirm_summary)
                    } else {
                        stringResource(R.string.custom_auto_pin_confirm_unavailable)
                    },
                    checked = autoPinConfirm && canAutoPinConfirm,
                    onCheckedChange = {
                        if (canAutoPinConfirm) {
                            autoPinConfirm = it
                            runCatching { lockPatternUtils.setAutoPinConfirm(it, UserHandle.myUserId()) }
                        }
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.PowerSettingsNew,
                    title = stringResource(R.string.custom_dt2s_lockscreen_title),
                    summary = stringResource(R.string.custom_dt2s_lockscreen_summary),
                    checked = dt2sLockscreen,
                    onCheckedChange = {
                        dt2sLockscreen = it
                        putSecureBool(context, "custom_dt2s_lockscreen", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.PhoneAndroid,
                    title = stringResource(R.string.custom_pocket_mode_title),
                    summary = stringResource(R.string.custom_pocket_mode_summary),
                    checked = pocketMode,
                    onCheckedChange = {
                        pocketMode = it
                        putSecureBool(context, "custom_pocket_mode", it)
                    }
                )
            }
        }
    }
    if (showFastfetchThemeDialog) {
        SingleChoiceListDialog(
            title = if (isEs) "Fastfetch: tema de color" else "Fastfetch: color theme",
            entries = fastfetchThemeEntries,
            values = fastfetchThemeValues,
            selectedValue = fastfetchTheme.toString(),
            onSelect = {
                val v = (it.toIntOrNull() ?: 0).coerceIn(0, 9)
                fastfetchTheme = v
                putSecureInt(context, "custom_fastfetch_theme", v)
                showFastfetchThemeDialog = false
            },
            onDismiss = { showFastfetchThemeDialog = false }
        )
    }
    if (showFastfetchFrameDialog) {
        SingleChoiceListDialog(
            title = if (isEs) "Fastfetch: estilo de marco" else "Fastfetch: frame style",
            entries = fastfetchFrameEntries,
            values = fastfetchFrameValues,
            selectedValue = fastfetchFrame.toString(),
            onSelect = {
                val v = (it.toIntOrNull() ?: 0).coerceIn(0, 3)
                fastfetchFrame = v
                putSecureInt(context, "custom_fastfetch_frame", v)
                showFastfetchFrameDialog = false
            },
            onDismiss = { showFastfetchFrameDialog = false }
        )
    }
    when (activeDialog) {
        ActiveDialog.FP_ICON -> {
            SingleChoiceListDialog(
                title = stringResource(R.string.custom_fp_icon_title),
                entries = fpEntries,
                values = fpValues,
                selectedValue = fpIcon,
                onSelect = {
                    fpIcon = it
                    putSystemString(context, "custom_fp_icon", it)
                    activeDialog = ActiveDialog.NONE
                },
                onDismiss = { activeDialog = ActiveDialog.NONE }
            )
        }
        else -> Unit
    }
}
