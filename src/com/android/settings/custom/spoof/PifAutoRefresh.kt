/*
 * SPDX-FileCopyrightText: crDroid Android Project
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.custom.spoof

import android.app.ActivityManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import android.os.UserHandle
import android.os.UserManager
import android.provider.Settings
import android.util.Log
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.json.JSONObject

/**
 * Periodic auto-refresh (every 6, 12 or 24 hours) for online Google Pixel
 * Canary / Beta / QPR PIF profiles, inspired by crDroid 17.0.
 */
object PifAutoRefresh {
    private const val TAG = "PifAutoRefresh"

    val INTERVAL_OPTIONS = listOf(6, 12, 24)
    private const val DEFAULT_INTERVAL_HOURS = 24
    private const val JOB_ID = 0x7b0c03
    private const val CHANNEL_ID = "custom_pif_auto_refresh"
    private const val NOTIFY_ID = 94825
    private const val PREFS = "pif_auto_refresh"
    private const val PREF_LAST_CHECKED = "last_checked"
    private const val PREF_LAST_UPDATED = "last_updated"

    private val PRESERVED_TOGGLES = listOf(
        "spoofBuild",
        "spoofProps",
        "spoofProvider",
        "spoofSignature",
        "spoofVendingBuild",
        "spoofVendingSdk",
    )

    data class Source(val channel: String, val device: String, val model: String)

    fun isEnabled(context: Context): Boolean =
        Settings.Secure.getIntForUser(
            context.contentResolver,
            Settings.Secure.SPOOF_PIF_AUTO_REFRESH,
            1,
            UserHandle.USER_CURRENT,
        ) == 1

    fun setEnabled(context: Context, enabled: Boolean) {
        Settings.Secure.putIntForUser(
            context.contentResolver,
            Settings.Secure.SPOOF_PIF_AUTO_REFRESH,
            if (enabled) 1 else 0,
            UserHandle.USER_CURRENT,
        )
        sync(context)
    }

    fun isAutoSyncPatchEnabled(context: Context): Boolean =
        Settings.Secure.getIntForUser(
            context.contentResolver,
            Settings.Secure.SPOOF_PIF_AUTO_SYNC_PATCH,
            1,
            UserHandle.USER_CURRENT,
        ) == 1

    fun setAutoSyncPatchEnabled(context: Context, enabled: Boolean) {
        Settings.Secure.putIntForUser(
            context.contentResolver,
            Settings.Secure.SPOOF_PIF_AUTO_SYNC_PATCH,
            if (enabled) 1 else 0,
            UserHandle.USER_CURRENT,
        )
    }

    fun intervalHours(context: Context): Int =
        Settings.Secure.getIntForUser(
            context.contentResolver,
            Settings.Secure.SPOOF_PIF_AUTO_REFRESH_INTERVAL_HOURS,
            DEFAULT_INTERVAL_HOURS,
            UserHandle.USER_CURRENT,
        ).takeIf { it in INTERVAL_OPTIONS } ?: DEFAULT_INTERVAL_HOURS

    fun setIntervalHours(context: Context, hours: Int) {
        if (hours !in INTERVAL_OPTIONS) return
        Settings.Secure.putIntForUser(
            context.contentResolver,
            Settings.Secure.SPOOF_PIF_AUTO_REFRESH_INTERVAL_HOURS,
            hours,
            UserHandle.USER_CURRENT,
        )
        sync(context)
    }

    fun readSource(context: Context): Source? = runCatching {
        val raw = Settings.Secure.getStringForUser(
            context.contentResolver,
            Settings.Secure.SPOOF_PIF_AUTO_SOURCE,
            UserHandle.USER_CURRENT,
        )
        if (raw.isNullOrBlank()) return null
        val json = JSONObject(raw)
        val ch = json.optString("channel")
        val dev = json.optString("device")
        if (ch.isEmpty() || dev.isEmpty()) return null
        Source(channel = ch, device = dev, model = json.optString("model", dev))
    }.getOrNull()

    fun setSource(context: Context, channel: String, device: PifRepository.PifDevice) {
        val json = JSONObject()
            .put("channel", channel)
            .put("device", device.device)
            .put("model", device.model)
        Settings.Secure.putStringForUser(
            context.contentResolver,
            Settings.Secure.SPOOF_PIF_AUTO_SOURCE,
            json.toString(),
            UserHandle.USER_CURRENT,
        )
        sync(context)
    }

    fun clearSource(context: Context) {
        Settings.Secure.putStringForUser(
            context.contentResolver,
            Settings.Secure.SPOOF_PIF_AUTO_SOURCE,
            "",
            UserHandle.USER_CURRENT,
        )
        sync(context)
    }

    fun lastCheckedMs(context: Context): Long =
        if (!isUnlocked(context)) 0L else prefs(context).getLong(PREF_LAST_CHECKED, 0L)

    fun lastUpdatedMs(context: Context): Long =
        if (!isUnlocked(context)) 0L else prefs(context).getLong(PREF_LAST_UPDATED, 0L)

    fun sync(context: Context) {
        val ctx = context.applicationContext
        val js = ctx.getSystemService(JobScheduler::class.java) ?: return
        if (readSource(ctx) == null || !isEnabled(ctx)) {
            js.cancel(JOB_ID)
            return
        }
        val intervalMs = TimeUnit.HOURS.toMillis(intervalHours(ctx).toLong())
        if (js.getPendingJob(JOB_ID)?.intervalMillis == intervalMs) return
        js.schedule(
            JobInfo.Builder(JOB_ID, ComponentName(ctx, PifRefreshJobService::class.java))
                .setPeriodic(intervalMs)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPersisted(true)
                .build()
        )
    }

    /**
     * Checks Google's channel for a newer build for the tracked Pixel profile.
     * Returns true if a newer profile was downloaded and applied.
     */
    @Synchronized
    fun runRefresh(context: Context, force: Boolean = false): Boolean {
        val ctx = context.applicationContext
        if (!isUnlocked(ctx)) return false
        if (!force && !isEnabled(ctx)) return false
        val source = readSource(ctx) ?: return false

        val cr = ctx.contentResolver
        val beforeRaw = Settings.Secure.getStringForUser(
            cr, Settings.Secure.SPOOF_PIF_CONFIG, UserHandle.USER_CURRENT
        )
        val before = beforeRaw?.takeIf { it.isNotBlank() }
            ?.let { runCatching { JSONObject(it.trim()) }.getOrNull() }
        if (before == null) {
            clearSource(ctx)
            return false
        }

        prefs(ctx).edit().putLong(PREF_LAST_CHECKED, System.currentTimeMillis()).apply()

        val repo = PifRepository()
        val result = runCatching {
            val list = repo.fetchDevices(source.channel)
            val dev = list.devices.firstOrNull { it.device == source.device } ?: return@runCatching null
            repo.buildProfile(source.channel, dev, list.apiKey)
        }.onFailure { Log.w(TAG, "PIF refresh failed", it) }.getOrNull()

        if (result !is PifRepository.PifResult.Success) return false

        val newFp = result.pifData.optString("FINGERPRINT", "")
        val oldFp = before.optString("FINGERPRINT", "")
        if (newFp.isBlank() || newFp == oldFp) return false

        val newPatch = result.pifData.optString("SECURITY_PATCH", "")
        val oldPatch = before.optString("SECURITY_PATCH", "")
        if (newPatch.isNotEmpty() && oldPatch.isNotEmpty() && newPatch < oldPatch) {
            return false
        }

        // Preserve user's existing granular PIF toggles
        val merged = result.pifData
        for (k in PRESERVED_TOGGLES) {
            if (before.has(k)) {
                merged.put(k, before.opt(k))
            }
        }
        Settings.Secure.putStringForUser(
            cr, Settings.Secure.SPOOF_PIF_CONFIG, merged.toString(2), UserHandle.USER_CURRENT
        )

        if (isAutoSyncPatchEnabled(ctx) && newPatch.isNotBlank()) {
            Settings.Secure.putStringForUser(
                cr, Settings.Secure.SPOOF_TRICKYSTORE_PATCH, newPatch, UserHandle.USER_CURRENT
            )
        }

        runCatching {
            val am = ctx.getSystemService(ActivityManager::class.java)
            am?.forceStopPackage("com.android.vending")
            am?.forceStopPackage("com.google.android.apps.walletnfcrel")
        }
        prefs(ctx).edit().putLong(PREF_LAST_UPDATED, System.currentTimeMillis()).apply()
        postUpdatedNotification(ctx, result.model, newPatch)
        Log.i(TAG, "Auto-refreshed PIF to $newFp")
        return true
    }

    private fun prefs(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun isUnlocked(ctx: Context): Boolean =
        ctx.getSystemService(UserManager::class.java)?.isUserUnlocked != false

    private fun postUpdatedNotification(ctx: Context, model: String, patch: String) {
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        val isEs = Locale.getDefault().language.equals("es", ignoreCase = true)
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                if (isEs) "Auto-actualización de PIF" else "PIF auto-refresh",
                NotificationManager.IMPORTANCE_LOW,
            )
        )
        val title = if (isEs) "Perfil PIF actualizado automáticamente" else "PIF profile auto-updated"
        val body = if (isEs) "$model actualizado (parche ${patch.ifEmpty { "-" }})."
        else "$model updated (patch ${patch.ifEmpty { "-" }})."
        val notif = Notification.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_sync_noanim)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .build()
        nm.notify(NOTIFY_ID, notif)
    }
}

class PifRefreshJobService : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        EXECUTOR.execute {
            runCatching { PifAutoRefresh.runRefresh(applicationContext) }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean = true

    companion object {
        private val EXECUTOR = Executors.newSingleThreadExecutor()
    }
}
