/*
 * SPDX-FileCopyrightText: 2026 Evolution-X
 * SPDX-FileCopyrightText: 2026 VoltageOS
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.custom.spoof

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
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Periodically verifies the imported TrickyStore keybox against Google's
 * attestation CRL and notifies the user if it is revoked, suspended, expired,
 * or expiring soon.
 */
class KeyboxAlertReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val appCtx = context.applicationContext
        if (Intent.ACTION_BOOT_COMPLETED == action) {
            scheduleDailyCheck(appCtx)
        }
        val alertsEnabled = Settings.Secure.getIntForUser(
            appCtx.contentResolver,
            Settings.Secure.SPOOF_TRICKYSTORE_KEYBOX_ALERTS,
            1,
            UserHandle.USER_CURRENT,
        ) != 0
        if (!alertsEnabled) return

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
                if (result.status == KeyboxRevocationChecker.Status.REVOKED
                    || result.status == KeyboxRevocationChecker.Status.SUSPENDED
                    || result.status == KeyboxRevocationChecker.Status.EXPIRED
                    || result.status == KeyboxRevocationChecker.Status.EXPIRING_SOON
                ) {
                    postNotification(appCtx, result)
                }
            } catch (_: Throwable) {
                // Best-effort background check
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun postNotification(context: Context, result: KeyboxRevocationChecker.Result) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val isEs = Locale.getDefault().language.equals("es", ignoreCase = true)
        val channel = NotificationChannel(
            CHANNEL_ID,
            if (isEs) "Alertas de Keybox" else "Keybox alerts",
            NotificationManager.IMPORTANCE_DEFAULT,
        )
        nm.createNotificationChannel(channel)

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

    companion object {
        const val ACTION_CHECK_KEYBOX = "com.android.settings.custom.action.CHECK_KEYBOX_STATUS"
        private const val CHANNEL_ID = "custom_keybox_alerts"
        private const val NOTIF_ID = 94821
        private val EXECUTOR = Executors.newSingleThreadExecutor()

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
