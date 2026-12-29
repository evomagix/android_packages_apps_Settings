/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(ExperimentalMaterial3Api::class)

package com.android.settings.custom.network

import android.app.settings.SettingsEnums
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.SystemClock
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.android.settings.SettingsPreferenceFragment
import com.android.settingslib.spa.framework.theme.SettingsTheme
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Collections
import java.util.Date
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class NetworkSpeedTestSettings : SettingsPreferenceFragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SettingsTheme { NetworkSpeedTestScreen() }
            }
        }
    }

    override fun getMetricsCategory(): Int = SettingsEnums.PAGE_UNKNOWN
}

private enum class SpeedPhase { IDLE, PING, DOWNLOAD, UPLOAD, DONE, ERROR }

private data class SpeedHistoryEntry(
    val timestampMs: Long,
    val networkLabel: String,
    val pingMs: Double,
    val jitterMs: Double,
    val downMbps: Double,
    val upMbps: Double,
)

private const val PREFS_NAME = "custom_speed_test_history"
private const val KEY_HISTORY = "entries"
private const val MAX_HISTORY = 5

private fun loadHistory(context: Context): List<SpeedHistoryEntry> = runCatching {
    val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getString(KEY_HISTORY, null) ?: return emptyList()
    val arr = JSONArray(raw)
    List(arr.length()) { idx ->
        val obj = arr.getJSONObject(idx)
        SpeedHistoryEntry(
            timestampMs = obj.optLong("ts"),
            networkLabel = obj.optString("net", ""),
            pingMs = obj.optDouble("ping", 0.0),
            jitterMs = obj.optDouble("jitter", 0.0),
            downMbps = obj.optDouble("down", 0.0),
            upMbps = obj.optDouble("up", 0.0),
        )
    }
}.getOrDefault(emptyList())

private fun saveHistory(context: Context, entries: List<SpeedHistoryEntry>) {
    val arr = JSONArray()
    entries.take(MAX_HISTORY).forEach { e ->
        arr.put(
            JSONObject()
                .put("ts", e.timestampMs)
                .put("net", e.networkLabel)
                .put("ping", e.pingMs)
                .put("jitter", e.jitterMs)
                .put("down", e.downMbps)
                .put("up", e.upMbps)
        )
    }
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_HISTORY, arr.toString())
        .apply()
}

private fun detectNetwork(context: Context, isEs: Boolean): Pair<String, Int> {
    val cm = context.getSystemService(ConnectivityManager::class.java)
    val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
    return when {
        caps == null || !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) ->
            (if (isEs) "Sin conexión a Internet" else "No internet connection") to 0
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ->
            "Wi-Fi" to 1
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ->
            (if (isEs) "Datos móviles" else "Mobile data") to 2
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ->
            "Ethernet" to 1
        else ->
            (if (isEs) "Red activa" else "Active network") to 1
    }
}

private class SpeedTestEngine {
    private val cancelled = AtomicBoolean(false)
    private val activeConnections = Collections.synchronizedSet(HashSet<HttpURLConnection>())

    fun cancel() {
        cancelled.set(true)
        synchronized(activeConnections) {
            activeConnections.forEach { runCatching { it.disconnect() } }
            activeConnections.clear()
        }
    }

    private fun openConn(url: String, connectMs: Int = 8_000, readMs: Int = 12_000): HttpURLConnection {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = connectMs
            readTimeout = readMs
            useCaches = false
            setRequestProperty("Connection", "keep-alive")
            setRequestProperty("User-Agent", "CustomOS-SpeedTest/1.0")
        }
        activeConnections.add(conn)
        return conn
    }

    private fun releaseConn(conn: HttpURLConnection) {
        activeConnections.remove(conn)
        runCatching { conn.disconnect() }
    }

    fun measurePingAndJitter(): Pair<Double, Double> {
        // Warm-up DNS + TLS handshake (discarded from RTT stats)
        if (!cancelled.get()) {
            val warm = openConn("https://speed.cloudflare.com/__down?bytes=0", 6_000, 6_000)
            try {
                warm.inputStream.use { it.read() }
            } finally {
                releaseConn(warm)
            }
        }

        val samples = ArrayList<Double>(6)
        repeat(6) {
            if (cancelled.get()) return 0.0 to 0.0
            val t0 = SystemClock.elapsedRealtimeNanos()
            val conn = openConn("https://speed.cloudflare.com/__down?bytes=0", 6_000, 6_000)
            try {
                conn.inputStream.use { it.read() }
            } finally {
                releaseConn(conn)
            }
            val dtMs = (SystemClock.elapsedRealtimeNanos() - t0) / 1_000_000.0
            if (dtMs > 0.0) samples.add(dtMs)
        }
        if (samples.isEmpty()) return 0.0 to 0.0
        val sorted = samples.sorted()
        val median = sorted[sorted.size / 2]
        val jitter = if (samples.size >= 2) {
            var diffSum = 0.0
            for (i in 1 until samples.size) {
                diffSum += abs(samples[i] - samples[i - 1])
            }
            diffSum / (samples.size - 1)
        } else 0.0
        return median to jitter
    }

    fun measureDownload(
        durationMs: Long = 6_000L,
        threads: Int = 4,
        onProgress: (mbps: Double, fraction: Float) -> Unit,
    ): Double {
        val totalBytes = AtomicLong(0L)
        val startNs = SystemClock.elapsedRealtimeNanos()
        val endAtMs = SystemClock.elapsedRealtime() + durationMs
        val lastUiMs = AtomicLong(0L)
        val latch = CountDownLatch(threads)
        val pool = Executors.newFixedThreadPool(threads)

        try {
            repeat(threads) {
                pool.execute {
                    val buf = ByteArray(65_536)
                    try {
                        while (!cancelled.get() && SystemClock.elapsedRealtime() < endAtMs) {
                            val conn = openConn("https://speed.cloudflare.com/__down?bytes=25000000")
                            try {
                                conn.inputStream.use { input ->
                                    while (!cancelled.get() && SystemClock.elapsedRealtime() < endAtMs) {
                                        val n = input.read(buf)
                                        if (n <= 0) break
                                        val bytes = totalBytes.addAndGet(n.toLong())
                                        val nowMs = SystemClock.elapsedRealtime()
                                        val prev = lastUiMs.get()
                                        if (nowMs - prev >= 150L && lastUiMs.compareAndSet(prev, nowMs)) {
                                            val sec = (SystemClock.elapsedRealtimeNanos() - startNs) / 1_000_000_000.0
                                            if (sec > 0.15) {
                                                val mbps = (bytes * 8.0) / (sec * 1_000_000.0)
                                                val frac = ((durationMs - (endAtMs - nowMs)).toFloat() / durationMs).coerceIn(0f, 1f)
                                                onProgress(mbps, frac)
                                            }
                                        }
                                    }
                                }
                            } finally {
                                releaseConn(conn)
                            }
                        }
                    } catch (_: Exception) {
                    } finally {
                        latch.countDown()
                    }
                }
            }
            latch.await()
        } finally {
            pool.shutdownNow()
        }

        val elapsedSec = (SystemClock.elapsedRealtimeNanos() - startNs) / 1_000_000_000.0
        val bytes = totalBytes.get()
        return if (elapsedSec > 0.05 && bytes > 0L) (bytes * 8.0) / (elapsedSec * 1_000_000.0) else 0.0
    }

    fun measureUpload(
        durationMs: Long = 5_000L,
        threads: Int = 3,
        onProgress: (mbps: Double, fraction: Float) -> Unit,
    ): Double {
        val totalBytes = AtomicLong(0L)
        val startNs = SystemClock.elapsedRealtimeNanos()
        val endAtMs = SystemClock.elapsedRealtime() + durationMs
        val lastUiMs = AtomicLong(0L)
        val latch = CountDownLatch(threads)
        val pool = Executors.newFixedThreadPool(threads)
        val chunkSize = 2 * 1024 * 1024
        val block = ByteArray(65_536) { 0x41 }

        try {
            repeat(threads) {
                pool.execute {
                    try {
                        while (!cancelled.get() && SystemClock.elapsedRealtime() < endAtMs) {
                            val conn = openConn("https://speed.cloudflare.com/__up").apply {
                                requestMethod = "POST"
                                doOutput = true
                                setFixedLengthStreamingMode(chunkSize)
                            }
                            try {
                                conn.outputStream.use { out ->
                                    var sent = 0
                                    while (sent < chunkSize && !cancelled.get() && SystemClock.elapsedRealtime() < endAtMs) {
                                        val toWrite = minOf(block.size, chunkSize - sent)
                                        out.write(block, 0, toWrite)
                                        sent += toWrite
                                        val bytes = totalBytes.addAndGet(toWrite.toLong())
                                        val nowMs = SystemClock.elapsedRealtime()
                                        val prev = lastUiMs.get()
                                        if (nowMs - prev >= 150L && lastUiMs.compareAndSet(prev, nowMs)) {
                                            val sec = (SystemClock.elapsedRealtimeNanos() - startNs) / 1_000_000_000.0
                                            if (sec > 0.15) {
                                                val mbps = (bytes * 8.0) / (sec * 1_000_000.0)
                                                val frac = ((durationMs - (endAtMs - nowMs)).toFloat() / durationMs).coerceIn(0f, 1f)
                                                onProgress(mbps, frac)
                                            }
                                        }
                                    }
                                    out.flush()
                                }
                                runCatching { conn.inputStream.use { it.readBytes() } }
                            } finally {
                                releaseConn(conn)
                            }
                        }
                    } catch (_: Exception) {
                    } finally {
                        latch.countDown()
                    }
                }
            }
            latch.await()
        } finally {
            pool.shutdownNow()
        }

        val elapsedSec = (SystemClock.elapsedRealtimeNanos() - startNs) / 1_000_000_000.0
        val bytes = totalBytes.get()
        return if (elapsedSec > 0.05 && bytes > 0L) (bytes * 8.0) / (elapsedSec * 1_000_000.0) else 0.0
    }
}

@Composable
private fun NetworkSpeedTestScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isEs = remember { Locale.getDefault().language.equals("es", ignoreCase = true) }
    val dateFmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }

    var phase by remember { mutableStateOf(SpeedPhase.IDLE) }
    var progress by remember { mutableFloatStateOf(0f) }
    var liveMbps by remember { mutableDoubleStateOf(0.0) }
    var pingMs by remember { mutableDoubleStateOf(0.0) }
    var jitterMs by remember { mutableDoubleStateOf(0.0) }
    var downMbps by remember { mutableDoubleStateOf(0.0) }
    var upMbps by remember { mutableDoubleStateOf(0.0) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var history by remember { mutableStateOf(loadHistory(context)) }
    var activeEngine by remember { mutableStateOf<SpeedTestEngine?>(null) }

    val (netLabel, netType) = detectNetwork(context, isEs)
    val running = phase == SpeedPhase.PING || phase == SpeedPhase.DOWNLOAD || phase == SpeedPhase.UPLOAD
    val animatedProgress by animateFloatAsState(targetValue = progress, label = "speed_progress")

    DisposableEffect(Unit) {
        onDispose { activeEngine?.cancel() }
    }

    fun startTest() {
        if (running) return
        val engine = SpeedTestEngine()
        activeEngine = engine
        errorMsg = null
        pingMs = 0.0
        jitterMs = 0.0
        downMbps = 0.0
        upMbps = 0.0
        liveMbps = 0.0
        progress = 0.05f
        phase = SpeedPhase.PING

        scope.launch {
            try {
                val (p, j) = withContext(Dispatchers.IO) { engine.measurePingAndJitter() }
                if (activeEngine !== engine) return@launch
                pingMs = p
                jitterMs = j
                progress = 0.2f
                phase = SpeedPhase.DOWNLOAD

                val down = withContext(Dispatchers.IO) {
                    engine.measureDownload { mbps, frac ->
                        scope.launch(Dispatchers.Main) {
                            if (activeEngine === engine) {
                                liveMbps = mbps
                                downMbps = mbps
                                progress = 0.2f + frac * 0.45f
                            }
                        }
                    }
                }
                if (activeEngine !== engine) return@launch
                downMbps = down
                liveMbps = 0.0
                progress = 0.65f
                phase = SpeedPhase.UPLOAD

                val up = withContext(Dispatchers.IO) {
                    engine.measureUpload { mbps, frac ->
                        scope.launch(Dispatchers.Main) {
                            if (activeEngine === engine) {
                                liveMbps = mbps
                                upMbps = mbps
                                progress = 0.65f + frac * 0.35f
                            }
                        }
                    }
                }
                if (activeEngine !== engine) return@launch
                upMbps = up
                liveMbps = down
                progress = 1f
                phase = SpeedPhase.DONE

                val entry = SpeedHistoryEntry(
                    timestampMs = System.currentTimeMillis(),
                    networkLabel = detectNetwork(context, isEs).first,
                    pingMs = p,
                    jitterMs = j,
                    downMbps = down,
                    upMbps = up,
                )
                val updated = listOf(entry) + history.take(MAX_HISTORY - 1)
                history = updated
                saveHistory(context, updated)
            } catch (e: Exception) {
                if (activeEngine === engine) {
                    errorMsg = e.message ?: (if (isEs) "Error de red" else "Network error")
                    phase = SpeedPhase.ERROR
                    progress = 0f
                }
            } finally {
                if (activeEngine === engine) activeEngine = null
            }
        }
    }

    fun cancelTest() {
        activeEngine?.cancel()
        activeEngine = null
        phase = SpeedPhase.IDLE
        progress = 0f
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Active Network Banner
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp),
                ) {
                    Icon(
                        imageVector = when (netType) {
                            1 -> Icons.Rounded.Wifi
                            2 -> Icons.Rounded.CellTower
                            else -> Icons.Rounded.WifiOff
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(netLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (isEs) "Servidor Cloudflare Edge · Multi-hilo" else "Cloudflare Edge Server · Multi-stream",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Main Speed Gauge Card
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                ) {
                    val phaseLabel = when (phase) {
                        SpeedPhase.IDLE -> if (isEs) "Listo para medir" else "Ready to test"
                        SpeedPhase.PING -> if (isEs) "Midiendo latencia y jitter…" else "Measuring latency & jitter…"
                        SpeedPhase.DOWNLOAD -> if (isEs) "Midiendo descarga…" else "Measuring download…"
                        SpeedPhase.UPLOAD -> if (isEs) "Midiendo subida…" else "Measuring upload…"
                        SpeedPhase.DONE -> if (isEs) "Prueba completada" else "Test completed"
                        SpeedPhase.ERROR -> errorMsg ?: (if (isEs) "Error en la prueba" else "Test failed")
                    }
                    Text(
                        text = phaseLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (phase == SpeedPhase.ERROR) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )

                    val headline = if (phase == SpeedPhase.PING) {
                        if (pingMs > 0.0) String.format(Locale.US, "%.1f ms", pingMs) else "…"
                    } else if (liveMbps > 0.0) {
                        String.format(Locale.US, "%.1f", liveMbps)
                    } else {
                        "--"
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = headline,
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        if (phase != SpeedPhase.PING) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Mbps",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                        }
                    }

                    if (running || phase == SpeedPhase.DONE) {
                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier.fillMaxWidth().height(8.dp),
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        MetricTile(
                            label = if (isEs) "Ping / Jitter" else "Ping / Jitter",
                            value = if (pingMs > 0.0) String.format(Locale.US, "%.0f / %.0f ms", pingMs, jitterMs) else "--",
                            icon = Icons.Rounded.Speed,
                            modifier = Modifier.weight(1f),
                        )
                        MetricTile(
                            label = if (isEs) "Descarga" else "Download",
                            value = if (downMbps > 0.0) String.format(Locale.US, "%.1f Mbps", downMbps) else "--",
                            icon = Icons.Rounded.ArrowDownward,
                            modifier = Modifier.weight(1f),
                        )
                        MetricTile(
                            label = if (isEs) "Subida" else "Upload",
                            value = if (upMbps > 0.0) String.format(Locale.US, "%.1f Mbps", upMbps) else "--",
                            icon = Icons.Rounded.ArrowUpward,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(Modifier.height(4.dp))
                    if (running) {
                        OutlinedButton(
                            onClick = { cancelTest() },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.Cancel, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (isEs) "Cancelar" else "Cancel")
                        }
                    } else {
                        FilledTonalButton(
                            enabled = netType != 0,
                            onClick = { startTest() },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (isEs) "Iniciar test de velocidad" else "Start speed test")
                        }
                    }
                }
            }
        }

        // Recent History
        if (history.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (isEs) "Últimas mediciones" else "Recent tests",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = {
                                history = emptyList()
                                saveHistory(context, emptyList())
                            }) {
                                Icon(Icons.Rounded.Delete, null)
                            }
                        }
                        history.forEachIndexed { idx, item ->
                            if (idx > 0) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.networkLabel} · ${dateFmt.format(Date(item.timestampMs))}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = String.format(
                                            Locale.US,
                                            "↓ %.1f Mbps  ·  ↑ %.1f Mbps  ·  %.0f ms",
                                            item.downMbps,
                                            item.upMbps,
                                            item.pingMs,
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 6.dp),
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
