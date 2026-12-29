/*
 * SPDX-FileCopyrightText: 2026 m89wppy (BlueOS)
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 *
 * JSON settings backup & restore inspired by BlueOS by m89wppy: https://github.com/m89wppy/BlueOS
 * Reusing this code (as it is, changed or renamed)? Keep this notice, copy NOTICE and say
 * "based on BlueOS by m89wppy" with the link in your project's description.
 */

package com.android.settings.custom

import android.content.Context
import android.net.Uri
import android.os.UserHandle
import android.provider.Settings
import org.json.JSONObject

/**
 * Exports and restores CustomOS preferences (Settings.Secure / Settings.System / Settings.Global)
 * to/from a human-readable JSON file via SAF (CreateDocument / OpenDocument).
 */
object CustomSettingsBackup {
    private val SECURE_PREFIXES = listOf("custom_", "ax_", "blueos_", "lockscreen_", "doze_", "spoof_", "sleep_mode_")
    private val SYSTEM_PREFIXES = listOf("custom_", "status_bar_", "qs_", "screen_off_", "volbtn_", "double_tap_")
    private val GLOBAL_KEYS = listOf(
        "blueos_charging_stopped_sound",
        "blueos_battery_full_sound",
        "custom_touch_sound",
        Settings.Global.CHARGING_STARTED_SOUND,
        Settings.Global.WIRELESS_CHARGING_STARTED_SOUND,
        Settings.Global.LOW_BATTERY_SOUND,
        Settings.Global.SENSOR_BLOCK,
        Settings.Global.SENSOR_BLOCKED_APP,
    )

    fun exportToUri(context: Context, uri: Uri): Int {
        val cr = context.contentResolver
        val root = JSONObject()
        root.put("format", "customos_settings_v1")
        root.put("timestamp", System.currentTimeMillis())

        val secObj = JSONObject()
        var count = 0
        cr.query(Settings.Secure.CONTENT_URI, arrayOf("name", "value"), null, null, null)?.use { c ->
            while (c.moveToNext()) {
                val name = c.getString(0) ?: continue
                val value = c.getString(1) ?: continue
                if (SECURE_PREFIXES.any { name.startsWith(it) }) {
                    secObj.put(name, value)
                    count++
                }
            }
        }
        root.put("secure", secObj)

        val sysObj = JSONObject()
        cr.query(Settings.System.CONTENT_URI, arrayOf("name", "value"), null, null, null)?.use { c ->
            while (c.moveToNext()) {
                val name = c.getString(0) ?: continue
                val value = c.getString(1) ?: continue
                if (SYSTEM_PREFIXES.any { name.startsWith(it) }) {
                    sysObj.put(name, value)
                    count++
                }
            }
        }
        root.put("system", sysObj)

        val globObj = JSONObject()
        for (k in GLOBAL_KEYS) {
            val v = Settings.Global.getString(cr, k)
            if (v != null) {
                globObj.put(k, v)
                count++
            }
        }
        root.put("global", globObj)

        cr.openOutputStream(uri)?.use { out ->
            out.write(root.toString(2).toByteArray(Charsets.UTF_8))
        }
        return count
    }

    fun importFromUri(context: Context, uri: Uri): Int {
        val cr = context.contentResolver
        val raw = cr.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } ?: return 0
        val root = JSONObject(raw)
        var restored = 0

        root.optJSONObject("secure")?.let { sec ->
            val keys = sec.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                if (SECURE_PREFIXES.any { k.startsWith(it) }) {
                    val v = sec.optString(k, null)
                    if (v != null && runCatching {
                            Settings.Secure.putStringForUser(cr, k, v, UserHandle.USER_CURRENT)
                        }.isSuccess) {
                        restored++
                    }
                }
            }
        }

        root.optJSONObject("system")?.let { sys ->
            val keys = sys.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                if (SYSTEM_PREFIXES.any { k.startsWith(it) }) {
                    val v = sys.optString(k, null)
                    if (v != null && runCatching {
                            Settings.System.putStringForUser(cr, k, v, UserHandle.USER_CURRENT)
                        }.isSuccess) {
                        restored++
                    }
                }
            }
        }

        root.optJSONObject("global")?.let { glob ->
            val keys = glob.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                if (k in GLOBAL_KEYS) {
                    val v = glob.optString(k, null)
                    if (v != null && runCatching {
                            Settings.Global.putString(cr, k, v)
                        }.isSuccess) {
                        restored++
                    }
                }
            }
        }
        return restored
    }
}
