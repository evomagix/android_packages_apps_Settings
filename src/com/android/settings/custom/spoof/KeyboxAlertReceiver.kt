/*
 * SPDX-FileCopyrightText: 2026 Evolution-X
 * SPDX-FileCopyrightText: 2026 VoltageOS
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.custom.spoof

import android.app.ActivityManager
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.os.UserHandle
import android.provider.Settings
import android.util.Base64
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Periodically verifies the imported TrickyStore keybox against Google's
 * attestation CRL, automatically replaces it from a configured custom mirror URL
 * if revoked/expired (when auto-sync is enabled), and notifies the user.
 */
class KeyboxAlertReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val appCtx = context.applicationContext
        if (Intent.ACTION_BOOT_COMPLETED == action) {
            scheduleDailyCheck(appCtx)
            PifAutoRefresh.sync(appCtx)
        }
        val alertsEnabled = Settings.Secure.getIntForUser(
            appCtx.contentResolver,
            Settings.Secure.SPOOF_TRICKYSTORE_KEYBOX_ALERTS,
            1,
            UserHandle.USER_CURRENT,
        ) != 0
        val autoSyncEnabled = Settings.Secure.getIntForUser(
            appCtx.contentResolver,
            Settings.Secure.SPOOF_TRICKYSTORE_KEYBOX_AUTO_SYNC,
            0,
            UserHandle.USER_CURRENT,
        ) == 1
        if (!alertsEnabled && !autoSyncEnabled) return

        val pendingResult = goAsync()
        EXECUTOR.execute {
            try {
                val manager = KeyboxManager(appCtx)
                val bytes = manager.keyboxBytes ?: return@execute
                val checker = KeyboxRevocationChecker(appCtx)
                if (Intent.ACTION_BOOT_COMPLETED == action && !checker.shouldAutoCheck()) {
                    return@execute
                }
                val result = checker.check(bytes)
                val needsReplacement = result.status == KeyboxRevocationChecker.Status.REVOKED
                    || result.status == KeyboxRevocationChecker.Status.SUSPENDED
                    || result.status == KeyboxRevocationChecker.Status.EXPIRED

                if (needsReplacement && autoSyncEnabled) {
                    val url = Settings.Secure.getStringForUser(
                        appCtx.contentResolver,
                        Settings.Secure.SPOOF_TRICKYSTORE_KEYBOX_URL,
                        UserHandle.USER_CURRENT,
                    )?.trim().orEmpty()
                    if (url.startsWith("https://") || url.startsWith("http://")) {
                        val syncRes = syncKeyboxFromUrl(appCtx, url)
                        if (syncRes.isSuccess) {
                            if (alertsEnabled) postAutoSyncedNotification(appCtx)
                            return@execute
                        }
                    }
                }

                if (alertsEnabled && (needsReplacement
                        || result.status == KeyboxRevocationChecker.Status.EXPIRING_SOON)) {
                    postNotification(appCtx, result)
                }
            } catch (_: Throwable) {
                // Best-effort background check
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun postAutoSyncedNotification(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val isEs = Locale.getDefault().language.equals("es", ignoreCase = true)
        ensureChannel(nm, isEs)
        val notif = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_sync_noanim)
            .setContentTitle(if (isEs) "Keybox reemplazado automáticamente" else "Keybox auto-replaced")
            .setContentText(
                if (isEs) "Tu keybox anterior fue revocado o caducó y se descargó uno nuevo desde tu URL."
                else "Your previous keybox was revoked/expired and replaced from your mirror URL."
            )
            .setAutoCancel(true)
            .build()
        nm.notify(NOTIF_ID, notif)
    }

    private fun postNotification(context: Context, result: KeyboxRevocationChecker.Result) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val isEs = Locale.getDefault().language.equals("es", ignoreCase = true)
        ensureChannel(nm, isEs)

        val (title, body) = when (result.status) {
            KeyboxRevocationChecker.Status.REVOKED,
            KeyboxRevocationChecker.Status.SUSPENDED -> Pair(
                if (isEs) "Keybox revocado por Google" else "Keybox revoked by Google",
                if (isEs) "Tu keybox.xml figura como revocado en el CRL de Google. Importa uno nuevo para mantener Strong Integrity."
                else "Your keybox.xml is listed as revoked on Google's CRL. Import a new keybox to maintain Strong Integrity.",
            )
            KeyboxRevocationChecker.Status.EXPIRED -> Pair(
                if (isEs) "Certificado Keybox caducado" else "Keybox certificate expired",
                if (isEs) "El certificado de tu keybox.xml ha caducado (${result.reason ?: ""})."
                else "Your keybox.xml certificate has expired (${result.reason ?: ""}).",
            )
            else -> Pair(
                if (isEs) "Keybox próximo a caducar" else "Keybox expiring soon",
                if (isEs) "Tu keybox.xml caducará pronto (${result.reason ?: ""})."
                else "Your keybox.xml will expire soon (${result.reason ?: ""}).",
            )
        }

        val notif = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_warning)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .build()
        nm.notify(NOTIF_ID, notif)
    }

    private fun ensureChannel(nm: NotificationManager, isEs: Boolean) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            if (isEs) "Alertas de Keybox" else "Keybox alerts",
            NotificationManager.IMPORTANCE_DEFAULT,
        )
        nm.createNotificationChannel(channel)
    }

    companion object {
        const val ACTION_CHECK_KEYBOX = "com.android.settings.custom.action.CHECK_KEYBOX_STATUS"
        private const val CHANNEL_ID = "custom_keybox_alerts"
        private const val NOTIF_ID = 94821
        private val EXECUTOR = Executors.newSingleThreadExecutor()

        /**
         * Downloads a keybox XML (plain or Base64-encoded) from [urlString], validates
         * its structure and saves it via KeyboxManager + resets revocation cache.
         */
        fun syncKeyboxFromUrl(context: Context, urlString: String): Result<Unit> = runCatching {
            val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 15_000
                setRequestProperty("User-Agent", "CustomOS-KeyboxSync/1.0")
            }
            val code = conn.responseCode
            if (code != HttpURLConnection.HTTP_OK) {
                throw IllegalStateException("HTTP $code")
            }
            val rawBytes = conn.inputStream.use { it.readBytes() }
            if (rawBytes.isEmpty() || rawBytes.size > 512 * 1024) {
                throw IllegalArgumentException("Invalid keybox size")
            }
            val text = String(rawBytes, StandardCharsets.UTF_8).trim()
            val xmlBytes = if (text.startsWith("<")) {
                rawBytes
            } else {
                val decoded = Base64.decode(text, Base64.DEFAULT)
                if (!String(decoded, StandardCharsets.UTF_8).trim().startsWith("<")) {
                    throw IllegalArgumentException("Response is not valid XML")
                }
                decoded
            }
            val mgr = KeyboxManager(context)
            mgr.saveKeybox(xmlBytes)
            KeyboxRevocationChecker(context).clear()
            runCatching {
                val b64 = Base64.encodeToString(xmlBytes, Base64.NO_WRAP)
                ActivityManager.getService()?.setSpoofTrickyStoreKeyBox(b64)
            }
        }

        fun scheduleDailyCheck(context: Context) {
            val am = context.getSystemService(AlarmManager::class.java) ?: return
            val intent = Intent(context, KeyboxAlertReceiver::class.java).apply {
                action = ACTION_CHECK_KEYBOX
            }
            val pi = PendingIntent.getBroadcast(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            am.setInexactRepeating(
                AlarmManager.ELAPSED_REALTIME,
                SystemClock.elapsedRealtime() + AlarmManager.INTERVAL_HOUR,
                AlarmManager.INTERVAL_DAY,
                pi,
            )
        }
    }
}
