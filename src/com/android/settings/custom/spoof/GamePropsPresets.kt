/*
 * SPDX-FileCopyrightText: 2026 VoltageOS
 * SPDX-FileCopyrightText: 2026 crDroid
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.custom.spoof

import org.json.JSONObject

data class GameDevicePreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val props: Map<String, String>,
)

data class GameSpoofEntry(
    val presetId: String?,
    val props: Map<String, String>,
    val hideAccessibility: Boolean = false,
    val isolation: Boolean = false,
)

data class GamePropsConfig(
    val enabled: Boolean,
    val games: Map<String, GameSpoofEntry>,
)

object GamePropsPresets {
    val PRESETS: List<GameDevicePreset> = listOf(
        GameDevicePreset(
            id = "rog9",
            name = "ASUS ROG Phone 9 Pro",
            subtitle = "120 FPS · PUBG / CODM / Genshin",
            props = mapOf(
                "BRAND" to "asus",
                "MANUFACTURER" to "asus",
                "MODEL" to "ASUS_AI2501_A",
                "DEVICE" to "AI2501",
                "PRODUCT" to "WW_AI2501",
            ),
        ),
        GameDevicePreset(
            id = "redmagic9",
            name = "RedMagic 9 Pro",
            subtitle = "120 FPS · Battle Royale / FPS",
            props = mapOf(
                "BRAND" to "nubia",
                "MANUFACTURER" to "ZTE",
                "MODEL" to "NX769J",
                "DEVICE" to "NX769J",
                "PRODUCT" to "NX769J",
            ),
        ),
        GameDevicePreset(
            id = "poco_f6p",
            name = "POCO F6 Pro",
            subtitle = "120 FPS · MLBB / Free Fire / CODM",
            props = mapOf(
                "BRAND" to "POCO",
                "MANUFACTURER" to "Xiaomi",
                "MODEL" to "23113RKC6G",
                "DEVICE" to "vermeer",
                "PRODUCT" to "vermeer_global",
            ),
        ),
        GameDevicePreset(
            id = "oneplus12",
            name = "OnePlus 12",
            subtitle = "120 FPS · Genshin / Honkai",
            props = mapOf(
                "BRAND" to "OnePlus",
                "MANUFACTURER" to "OnePlus",
                "MODEL" to "CPH2581",
                "DEVICE" to "OP5929L1",
                "PRODUCT" to "CPH2581EEA",
            ),
        ),
        GameDevicePreset(
            id = "mi11tp",
            name = "Xiaomi 11T Pro",
            subtitle = "90/120 FPS · Universal",
            props = mapOf(
                "BRAND" to "Xiaomi",
                "MANUFACTURER" to "Xiaomi",
                "MODEL" to "2107113SG",
                "DEVICE" to "vili",
                "PRODUCT" to "vili_global",
            ),
        ),
        GameDevicePreset(
            id = "y700",
            name = "Lenovo Legion Y700",
            subtitle = "120 FPS · Tablet / Wide FOV",
            props = mapOf(
                "BRAND" to "Lenovo",
                "MANUFACTURER" to "Lenovo",
                "MODEL" to "TB-9707F",
                "DEVICE" to "TB-9707F",
                "PRODUCT" to "TB-9707F",
            ),
        ),
        GameDevicePreset(
            id = "s24u",
            name = "Samsung Galaxy S24 Ultra",
            subtitle = "120 FPS · Fortnite / Apex",
            props = mapOf(
                "BRAND" to "samsung",
                "MANUFACTURER" to "samsung",
                "MODEL" to "SM-S928B",
                "DEVICE" to "e3q",
                "PRODUCT" to "e3qxxx",
            ),
        ),
        GameDevicePreset(
            id = "bs5",
            name = "Black Shark 5 Pro",
            subtitle = "120 FPS · Classic High-FPS",
            props = mapOf(
                "BRAND" to "blackshark",
                "MANUFACTURER" to "blackshark",
                "MODEL" to "KTUS-A0",
                "DEVICE" to "katyusha",
                "PRODUCT" to "KTUS-A0",
            ),
        ),
    )

    fun findPresetByModel(model: String?): GameDevicePreset? =
        if (model.isNullOrBlank()) null
        else PRESETS.firstOrNull { it.props["MODEL"].equals(model, ignoreCase = true) }

    fun parse(raw: String): GamePropsConfig {
        if (raw.isBlank()) return GamePropsConfig(enabled = false, games = emptyMap())
        return runCatching {
            val root = JSONObject(raw)
            val enabled = root.optBoolean("enabled", true)
            val gamesObj = root.optJSONObject("games") ?: JSONObject()
            val map = LinkedHashMap<String, GameSpoofEntry>()
            val it = gamesObj.keys()
            while (it.hasNext()) {
                val pkg = it.next()
                val entryObj = gamesObj.optJSONObject(pkg) ?: continue
                val propsObj = entryObj.optJSONObject("props")
                val props = LinkedHashMap<String, String>()
                if (propsObj != null) {
                    val pk = propsObj.keys()
                    while (pk.hasNext()) {
                        val k = pk.next()
                        props[k] = propsObj.optString(k, "")
                    }
                } else {
                    val pk = entryObj.keys()
                    while (pk.hasNext()) {
                        val k = pk.next()
                        if (k != "hideAccessibility" && k != "isolation" && k != "showRealSettings") {
                            props[k] = entryObj.optString(k, "")
                        }
                    }
                }
                if (props.isNotEmpty()) {
                    val matched = findPresetByModel(props["MODEL"])
                    map[pkg] = GameSpoofEntry(
                        presetId = matched?.id,
                        props = props,
                        hideAccessibility = entryObj.optBoolean("hideAccessibility", false),
                        isolation = entryObj.optBoolean("isolation", false),
                    )
                }
            }
            GamePropsConfig(enabled = enabled, games = map)
        }.getOrDefault(GamePropsConfig(enabled = false, games = emptyMap()))
    }

    fun serialize(config: GamePropsConfig): String {
        val root = JSONObject()
        root.put("enabled", config.enabled)
        val gamesObj = JSONObject()
        for ((pkg, entry) in config.games) {
            val entryObj = JSONObject()
            val propsObj = JSONObject()
            for ((k, v) in entry.props) {
                propsObj.put(k, v)
            }
            entryObj.put("props", propsObj)
            if (entry.hideAccessibility) entryObj.put("hideAccessibility", true)
            if (entry.isolation) entryObj.put("isolation", true)
            gamesObj.put(pkg, entryObj)
        }
        root.put("games", gamesObj)
        return root.toString(2)
    }
}
