/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.custom

import android.content.Context
import android.content.Intent
import android.content.om.IOverlayManager
import android.content.om.OverlayInfo
import java.io.File
import android.os.ServiceManager
import android.os.UserHandle
import android.provider.Settings
import lineageos.providers.LineageSettings
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import com.android.settings.R
import kotlin.math.cos
import kotlin.math.sin

internal fun queryOmniStyleHeaderPacks(context: Context): Pair<Array<String>, Array<String>> {
    val pm = context.packageManager
    val byLabel = LinkedHashMap<String, String>()
    runCatching {
        pm.queryIntentActivities(Intent("org.omnirom.DaylightHeaderPack"), 0).forEach { r ->
            val label = r.activityInfo.loadLabel(pm)?.toString() ?: r.activityInfo.packageName
            byLabel[label] = r.activityInfo.packageName
        }
        pm.queryIntentActivities(Intent("org.omnirom.DaylightHeaderPack1"), 0).forEach { r ->
            if (r.activityInfo.name.endsWith(".theme")) return@forEach
            val label = r.activityInfo.loadLabel(pm)?.toString() ?: r.activityInfo.packageName
            byLabel[label] = "${r.activityInfo.packageName}/${r.activityInfo.name}"
        }
    }
    val sorted = byLabel.entries.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.key })
    return Pair(
        sorted.map { it.key }.toTypedArray(),
        sorted.map { it.value }.toTypedArray()
    )
}

internal fun copyHeaderImageToMediaStore(context: Context, inUri: Uri): Uri? {
    return runCatching {
        val cr = context.contentResolver
        val mime = cr.getType(inUri)?.takeIf { it.startsWith("image/") } ?: "image/jpeg"
        val values = android.content.ContentValues().apply {
            put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, "qs_header_${System.currentTimeMillis()}")
            put(android.provider.MediaStore.MediaColumns.MIME_TYPE, mime)
            put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/QSHeader")
            put(android.provider.MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val outUri = cr.insert(
            android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            values
        ) ?: return null
        try {
            cr.openInputStream(inUri)?.use { input ->
                cr.openOutputStream(outUri)?.use { output ->
                    input.copyTo(output)
                }
            } ?: run {
                cr.delete(outUri, null, null)
                return null
            }
            values.clear()
            values.put(android.provider.MediaStore.MediaColumns.IS_PENDING, 0)
            cr.update(outUri, values, null, null)
            outUri
        } catch (e: Exception) {
            cr.delete(outUri, null, null)
            null
        }
    }.getOrNull()
}

internal fun saveDepthSubjectUri(context: Context, uri: Uri): String? {
    return runCatching {
        val dir = File(android.os.Environment.getExternalStorageDirectory(), "CustomOS/DepthWallpaper")
        if (!dir.exists()) dir.mkdirs()
        val out = File(dir, "manual_subject_${System.currentTimeMillis()}.png")
        context.contentResolver.openInputStream(uri)?.use { input ->
            java.io.FileOutputStream(out).use { fos ->
                input.copyTo(fos)
            }
        } ?: return null
        out.absolutePath
    }.getOrNull()
}

internal fun savePresetSwitchThumb(context: Context, presetId: String): String? {
    return runCatching {
        val dir = File(android.os.Environment.getExternalStorageDirectory(), "CustomOS/SwitchThumbIcon")
        if (!dir.exists()) dir.mkdirs()
        val out = File(dir, "preset_$presetId.png")
        val size = 128
        val bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        when (presetId) {
            "customos" -> {
                val d = context.getDrawable(R.drawable.ic_settings_custom_expressive)?.mutate()
                d?.setTint(android.graphics.Color.WHITE)
                d?.setBounds(16, 16, size - 16, size - 16)
                d?.draw(canvas)
            }
            "star" -> {
                val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.WHITE
                    style = android.graphics.Paint.Style.FILL
                }
                val path = android.graphics.Path()
                val cx = size / 2f
                val cy = size / 2f
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) 48f else 22f
                    val a = Math.toRadians(i * 36.0 - 90.0)
                    val x = cx + (r * kotlin.math.cos(a)).toFloat()
                    val y = cy + (r * kotlin.math.sin(a)).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                canvas.drawPath(path, p)
            }
            "bolt" -> {
                val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.WHITE
                    style = android.graphics.Paint.Style.FILL
                }
                val path = android.graphics.Path().apply {
                    moveTo(74f, 14f)
                    lineTo(30f, 70f)
                    lineTo(60f, 70f)
                    lineTo(52f, 114f)
                    lineTo(98f, 56f)
                    lineTo(68f, 56f)
                    close()
                }
                canvas.drawPath(path, p)
            }
            else -> {
                val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.WHITE
                    style = android.graphics.Paint.Style.FILL
                }
                val path = android.graphics.Path().apply {
                    moveTo(64f, 106f)
                    cubicTo(20f, 74f, 14f, 44f, 34f, 28f)
                    cubicTo(48f, 18f, 60f, 28f, 64f, 38f)
                    cubicTo(68f, 28f, 80f, 18f, 94f, 28f)
                    cubicTo(114f, 44f, 108f, 74f, 64f, 106f)
                    close()
                }
                canvas.drawPath(path, p)
            }
        }
        java.io.FileOutputStream(out).use { fos ->
            bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, fos)
        }
        bmp.recycle()
        out.absolutePath
    }.getOrNull()
}

internal fun saveCustomSwitchThumbUri(context: Context, uri: Uri): String? {
    return runCatching {
        val dir = File(android.os.Environment.getExternalStorageDirectory(), "CustomOS/SwitchThumbIcon")
        if (!dir.exists()) dir.mkdirs()
        val out = File(dir, "custom_${System.currentTimeMillis()}.png")
        val raw = context.contentResolver.openInputStream(uri)?.use {
            android.graphics.BitmapFactory.decodeStream(it)
        } ?: return null
        val scaled = android.graphics.Bitmap.createScaledBitmap(raw, 128, 128, true)
        java.io.FileOutputStream(out).use { fos ->
            scaled.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, fos)
        }
        if (scaled !== raw) scaled.recycle()
        raw.recycle()
        out.absolutePath
    }.getOrNull()
}

internal fun getSecureBool(context: Context, key: String, default: Boolean): Boolean =
    Settings.Secure.getIntForUser(context.contentResolver, key, if (default) 1 else 0, UserHandle.USER_CURRENT) == 1

internal fun putSecureBool(context: Context, key: String, value: Boolean) {
    Settings.Secure.putIntForUser(context.contentResolver, key, if (value) 1 else 0, UserHandle.USER_CURRENT)
}

internal fun getSecureInt(context: Context, key: String, default: Int): Int =
    Settings.Secure.getIntForUser(context.contentResolver, key, default, UserHandle.USER_CURRENT)

internal fun putSecureInt(context: Context, key: String, value: Int) {
    Settings.Secure.putIntForUser(context.contentResolver, key, value, UserHandle.USER_CURRENT)
}

internal fun getLineageSecureBool(context: Context, key: String, default: Boolean): Boolean =
    LineageSettings.Secure.getIntForUser(context.contentResolver, key, if (default) 1 else 0, UserHandle.USER_CURRENT) == 1

internal fun putLineageSecureBool(context: Context, key: String, value: Boolean) {
    LineageSettings.Secure.putIntForUser(context.contentResolver, key, if (value) 1 else 0, UserHandle.USER_CURRENT)
}

internal fun getLineageSecureInt(context: Context, key: String, default: Int): Int =
    LineageSettings.Secure.getIntForUser(context.contentResolver, key, default, UserHandle.USER_CURRENT)

internal fun putLineageSecureInt(context: Context, key: String, value: Int) {
    LineageSettings.Secure.putIntForUser(context.contentResolver, key, value, UserHandle.USER_CURRENT)
}

internal fun getLineageSystemBool(context: Context, key: String, default: Boolean): Boolean =
    LineageSettings.System.getIntForUser(context.contentResolver, key, if (default) 1 else 0, UserHandle.USER_CURRENT) == 1

internal fun putLineageSystemBool(context: Context, key: String, value: Boolean) {
    LineageSettings.System.putIntForUser(context.contentResolver, key, if (value) 1 else 0, UserHandle.USER_CURRENT)
}

internal fun getLineageSystemInt(context: Context, key: String, default: Int): Int =
    LineageSettings.System.getIntForUser(context.contentResolver, key, default, UserHandle.USER_CURRENT)

internal fun putLineageSystemInt(context: Context, key: String, value: Int) {
    LineageSettings.System.putIntForUser(context.contentResolver, key, value, UserHandle.USER_CURRENT)
}

internal fun getSystemBool(context: Context, key: String, default: Boolean): Boolean =
    Settings.System.getIntForUser(context.contentResolver, key, if (default) 1 else 0, UserHandle.USER_CURRENT) == 1

internal fun putSystemBool(context: Context, key: String, value: Boolean) {
    Settings.System.putIntForUser(context.contentResolver, key, if (value) 1 else 0, UserHandle.USER_CURRENT)
}

internal fun getSystemInt(context: Context, key: String, default: Int): Int =
    Settings.System.getIntForUser(context.contentResolver, key, default, UserHandle.USER_CURRENT)

internal fun putSystemInt(context: Context, key: String, value: Int) {
    Settings.System.putIntForUser(context.contentResolver, key, value, UserHandle.USER_CURRENT)
}

internal fun getSystemString(context: Context, key: String, default: String): String =
    Settings.System.getStringForUser(context.contentResolver, key, UserHandle.USER_CURRENT) ?: default

internal fun putSystemString(context: Context, key: String, value: String) {
    Settings.System.putStringForUser(context.contentResolver, key, value, UserHandle.USER_CURRENT)
}

internal fun getOverlayManager(): IOverlayManager? =
    IOverlayManager.Stub.asInterface(ServiceManager.getService(Context.OVERLAY_SERVICE))

internal fun listCategoryOverlays(om: IOverlayManager?, category: String, target: String): List<OverlayInfo> {
    if (om == null) return emptyList()
    return runCatching {
        om.getOverlayInfosForTarget(target, UserHandle.USER_SYSTEM)
            .filter { category == it.category }
    }.getOrDefault(emptyList())
}

internal fun getOverlayItems(context: Context, category: String, defaultLabelRes: Int): List<Pair<String, String>> {
    val om = getOverlayManager()
    val pm = context.packageManager
    var list = listCategoryOverlays(om, category, "android")
    if (list.isEmpty()) list = listCategoryOverlays(om, category, "com.android.systemui")

    val mapped = list.map { info ->
        val label = runCatching {
            pm.getApplicationInfo(info.packageName, 0).loadLabel(pm).toString()
        }.getOrDefault(info.packageName)
        label to info.packageName
    }.sortedBy { it.first.lowercase() }

    return listOf(context.getString(defaultLabelRes) to "default") + mapped
}

internal fun getSelectedOverlayPkg(context: Context, category: String): String {
    val om = getOverlayManager()
    var list = listCategoryOverlays(om, category, "android")
    if (list.isEmpty()) list = listCategoryOverlays(om, category, "com.android.systemui")
    return list.firstOrNull { it.isEnabled }?.packageName ?: "default"
}

internal fun getSelectedOverlayLabel(context: Context, category: String, defaultLabelRes: Int): String {
    val selected = getSelectedOverlayPkg(context, category)
    return getOverlayItems(context, category, defaultLabelRes)
        .firstOrNull { it.second == selected }?.first ?: context.getString(defaultLabelRes)
}

internal fun applyOverlayPkg(category: String, pkg: String): Boolean {
    val om = getOverlayManager() ?: return false
    return runCatching {
        if (pkg == "default") {
            for (target in listOf("android", "com.android.systemui")) {
                for (info in listCategoryOverlays(om, category, target)) {
                    if (info.isEnabled) {
                        om.setEnabled(info.packageName, false, UserHandle.USER_SYSTEM)
                    }
                }
            }
            true
        } else {
            val ok = om.setEnabledExclusiveInCategory(pkg, UserHandle.USER_SYSTEM)
            if (om.getOverlayInfo("$pkg.systemui", UserHandle.USER_SYSTEM) != null) {
                om.setEnabledExclusiveInCategory("$pkg.systemui", UserHandle.USER_SYSTEM)
            }
            ok
        }
    }.getOrDefault(false)
}
