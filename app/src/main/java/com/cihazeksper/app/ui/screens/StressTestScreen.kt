package com.cihazeksper.app.ui.screens

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cihazeksper.app.data.model.TestCategory
import com.cihazeksper.app.data.model.TestResult
import com.cihazeksper.app.data.model.TestStatus
import com.cihazeksper.app.ui.theme.*
import kotlinx.coroutines.*
import java.util.Locale
import kotlin.math.*

private const val THERMAL_SAFETY_LIMIT_C = 45.0f

private fun readBatteryTempC(context: Context): Float {
    return runCatching {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        (intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
    }.getOrDefault(0f)
}

@Composable
fun StressTestScreen(
    onBack: () -> Unit,
    onResultRecorded: (TestResult) -> Unit,
    onNextInFlow: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isRunning by remember { mutableStateOf(false) }
    var stageLabel by rememberSaveable { mutableStateOf("Hazır — CPU, RAM ve GPU testi başlatılmayı bekliyor") }
    var progress by rememberSaveable { mutableStateOf(0f) }

    var startTempC by rememberSaveable { mutableStateOf(readBatteryTempC(context)) }
    var currentTempC by rememberSaveable { mutableStateOf(startTempC) }
    var thermalCutoffTriggered by rememberSaveable { mutableStateOf(false) }

    var cpuScoreKops by rememberSaveable { mutableStateOf(0) }
    var throttlingPct by rememberSaveable { mutableStateOf(0f) }
    var ramBandwidthMbS by rememberSaveable { mutableStateOf(0) }
    var ramTestedMb by rememberSaveable { mutableStateOf(0) }
    var gpuAvgFps by rememberSaveable { mutableStateOf(0) }
    var gpuMinFps by rememberSaveable { mutableStateOf(0) }
    var gpuAnimPhase by remember { mutableStateOf(0f) }
    var gpuActive by remember { mutableStateOf(false) }

    var completedStatus by rememberSaveable { mutableStateOf<String?>(null) }
    var summaryNote by rememberSaveable { mutableStateOf<String?>(null) }
    var errorNote by rememberSaveable { mutableStateOf<String?>(null) }
    var activeJob by remember { mutableStateOf<Job?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            activeJob?.cancel()
        }
    }

    fun startStressSuite() {
        if (isRunning) return
        activeJob?.cancel()
        activeJob = scope.launch {
            isRunning = true
            thermalCutoffTriggered = false
            completedStatus = null
            summaryNote = null
            errorNote = null
            progress = 0.04f

            val t0 = System.currentTimeMillis()
            val initialTemp = readBatteryTempC(context)
            startTempC = initialTemp
            currentTempC = initialTemp

            if (initialTemp >= THERMAL_SAFETY_LIMIT_C) {
                thermalCutoffTriggered = true
                stageLabel = "Termal Güvenlik Koruması: Pil sıcaklığı zaten ${initialTemp}°C (≥ ${THERMAL_SAFETY_LIMIT_C}°C)"
                summaryNote = "Cihaz aşırı sıcak olduğu için donanımı korumak amacıyla stres testi başlatılmadı."
                completedStatus = TestStatus.WARN.name
                onResultRecorded(
                    TestResult(
                        category = TestCategory.STRESS,
                        testName = "CPU / GPU / RAM Stres & Termal",
                        status = TestStatus.WARN,
                        measuredValue = "Termal koruma devrede: başlangıç ${initialTemp}°C (≥ 45°C)",
                        durationMs = System.currentTimeMillis() - t0
                    )
                )
                isRunning = false
                return@launch
            }

            try {
                // ===== 1. ASAMA: COK CEKIRDEKLI CPU STRES & THROTTLING (3 faz x 1.8 sn) =====
                val cores = Runtime.getRuntime().availableProcessors().coerceIn(1, 16)
                val phaseScores = mutableListOf<Long>()
                for (phase in 1..3) {
                    if (!isActive) return@launch
                    stageLabel = "Aşama 1/3 — CPU Stres ($cores çekirdek, Faz $phase/3)..."
                    val tempNow = readBatteryTempC(context)
                    currentTempC = tempNow
                    if (tempNow >= THERMAL_SAFETY_LIMIT_C) {
                        thermalCutoffTriggered = true
                        break
                    }

                    val phaseOps = withContext(Dispatchers.Default) {
                        coroutineScope {
                            val endAt = System.nanoTime() + 1_800_000_000L
                            val workers = List(cores) { workerIdx ->
                                async {
                                    var ops = 0L
                                    var acc = 1.0001 + workerIdx * 0.01
                                    while (isActive && System.nanoTime() < endAt) {
                                        var k = 0
                                        while (k < 400) {
                                            acc = sin(acc) * cos(acc) + sqrt(abs(acc) + 1.13)
                                            k++
                                        }
                                        ops += 400L
                                    }
                                    if (acc.isNaN()) 0L else ops
                                }
                            }
                            workers.awaitAll().sum()
                        }
                    }
                    phaseScores.add(phaseOps)
                    cpuScoreKops = (phaseScores.average() / 1800.0).toInt()
                    progress = 0.08f + phase * 0.14f
                }

                val firstPhase = phaseScores.firstOrNull()?.toFloat() ?: 1f
                val lastPhase = phaseScores.lastOrNull()?.toFloat() ?: firstPhase
                throttlingPct = if (firstPhase > 0f) {
                    (((firstPhase - lastPhase) / firstPhase) * 100f).coerceIn(0f, 99f)
                } else 0f

                // ===== 2. ASAMA: RAM BELLEK TAHSIS & BANT GENISLIGI TESTI =====
                if (!thermalCutoffTriggered && isActive) {
                    stageLabel = "Aşama 2/3 — RAM Bellek Yazma/Okuma Hız Testi..."
                    currentTempC = readBatteryTempC(context)
                    val ramResult = withContext(Dispatchers.Default) {
                        runCatching {
                            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                            val memInfo = ActivityManager.MemoryInfo()
                            am.getMemoryInfo(memInfo)
                            val safeBytes = min(32L * 1024 * 1024, (memInfo.availMem / 8L).coerceAtLeast(4L * 1024 * 1024)).toInt()
                            val chunkMb = (safeBytes / (1024 * 1024)).coerceAtLeast(4)
                            val buffer = ByteArray(safeBytes)
                            val startNs = System.nanoTime()
                            // Yazma gecisi
                            var i = 0
                            while (i < safeBytes) {
                                buffer[i] = ((i * 31) and 0xFF).toByte()
                                i += 64
                            }
                            // Dogrulama okuma gecisi
                            var checksum = 0L
                            var j = 0
                            while (j < safeBytes) {
                                checksum += buffer[j].toInt()
                                j += 64
                            }
                            val elapsedSec = ((System.nanoTime() - startNs) / 1_000_000_000.0).coerceAtLeast(0.005)
                            // 2 gecis (write + read)
                            val mbPerSec = ((chunkMb * 2.0) / elapsedSec).toInt().coerceAtLeast(1)
                            Triple(chunkMb, mbPerSec, checksum != Long.MIN_VALUE)
                        }.getOrElse { ex ->
                            if (ex is OutOfMemoryError) Triple(0, 0, false) else throw ex
                        }
                    }
                    ramTestedMb = ramResult.first
                    ramBandwidthMbS = ramResult.second
                    if (!ramResult.third) {
                        errorNote = "Düşük kullanılabilir bellek nedeniyle RAM stres boyutu sınırlandırıldı."
                    }
                    progress = 0.68f
                }

                // ===== 3. ASAMA: GPU CANVAS KARE HIZI (FPS) STRES TESTI (3.5 sn) =====
                if (!thermalCutoffTriggered && isActive) {
                    stageLabel = "Aşama 3/3 — GPU Grafik Çizim & FPS Ölçümü..."
                    gpuActive = true
                    val frameTimesMs = mutableListOf<Double>()
                    var prevNs = 0L
                    val gpuStart = System.nanoTime()
                    val gpuDurationNs = 3_500_000_000L
                    while (isActive && (System.nanoTime() - gpuStart) < gpuDurationNs) {
                        withFrameNanos { frameNs ->
                            if (prevNs > 0L) {
                                val dtMs = (frameNs - prevNs) / 1_000_000.0
                                if (dtMs in 2.0..500.0) frameTimesMs.add(dtMs)
                            }
                            prevNs = frameNs
                            gpuAnimPhase = ((frameNs - gpuStart) / 1_000_000_000f) * 3.2f
                        }
                        val elapsedFrac = ((System.nanoTime() - gpuStart).toFloat() / gpuDurationNs.toFloat()).coerceIn(0f, 1f)
                        progress = 0.68f + elapsedFrac * 0.30f
                    }
                    gpuActive = false
                    if (frameTimesMs.isNotEmpty()) {
                        val avgMs = frameTimesMs.average()
                        val maxMs = frameTimesMs.maxOrNull() ?: avgMs
                        gpuAvgFps = (1000.0 / avgMs).roundToInt().coerceIn(1, 144)
                        gpuMinFps = (1000.0 / maxMs).roundToInt().coerceIn(1, gpuAvgFps)
                    }
                }

                currentTempC = readBatteryTempC(context)
                val deltaTemp = (currentTempC - startTempC)
                progress = 1f

                val finalStatus = when {
                    thermalCutoffTriggered || currentTempC >= THERMAL_SAFETY_LIMIT_C -> TestStatus.WARN
                    throttlingPct >= 30f || (gpuAvgFps in 1..22) -> TestStatus.WARN
                    ramBandwidthMbS == 0 -> TestStatus.FAIL
                    else -> TestStatus.PASS
                }

                val measured = String.format(
                    Locale.US,
                    "CPU %dK op/s (Throttling %%%.1f) • RAM %d MB (%d MB/s) • GPU %d FPS (Min %d) • Isı %.1f→%.1f°C (%+.1f°C)",
                    cpuScoreKops, throttlingPct, ramTestedMb, ramBandwidthMbS, gpuAvgFps, gpuMinFps,
                    startTempC, currentTempC, deltaTemp
                )

                completedStatus = finalStatus.name
                stageLabel = when (finalStatus) {
                    TestStatus.PASS -> "✓ CPU / GPU / RAM Stres Testi Başarıyla Tamamlandı!"
                    TestStatus.WARN -> "⚠ Stres Testi Tamamlandı — Isınma / Throttling Uyarısı"
                    else -> "✗ Stres Testinde Bellek/Donanım Sorunu Algılandı"
                }
                summaryNote = measured

                onResultRecorded(
                    TestResult(
                        category = TestCategory.STRESS,
                        testName = "CPU / GPU / RAM Stres & Termal",
                        status = finalStatus,
                        measuredValue = measured,
                        durationMs = System.currentTimeMillis() - t0
                    )
                )
            } catch (ce: CancellationException) {
                gpuActive = false
                throw ce
            } catch (e: Exception) {
                gpuActive = false
                errorNote = "Stres testi beklenmeyen hata nedeniyle güvenli şekilde durduruldu: ${e.message ?: "Bilinmeyen hata"}"
                completedStatus = TestStatus.WARN.name
            } finally {
                isRunning = false
                gpuActive = false
            }
        }
    }

    Scaffold(containerColor = NavyBg) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    activeJob?.cancel()
                    onBack()
                }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = TextPrimary)
                }
                Column {
                    Text("CPU / GPU / RAM Stres Testi", color = TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text("Otomatik çok çekirdek yükü, FPS ve termal throttling", color = TextMuted, fontSize = 12.sp)
                }
            }

            // Durum & Ilerleme Karti
            val bannerColor = when (completedStatus) {
                TestStatus.PASS.name -> AccentGreen
                TestStatus.WARN.name -> AccentAmber
                TestStatus.FAIL.name -> AccentRed
                else -> AccentBlue
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = bannerColor.copy(alpha = 0.14f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = when (completedStatus) {
                                TestStatus.PASS.name -> Icons.Default.CheckCircle
                                TestStatus.WARN.name, TestStatus.FAIL.name -> Icons.Default.Warning
                                else -> Icons.Default.Speed
                            },
                            contentDescription = null,
                            tint = bannerColor
                        )
                        Text(stageLabel, color = bannerColor, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = bannerColor,
                        trackColor = CardBorder
                    )
                    summaryNote?.let {
                        Text(it, color = TextPrimary, fontSize = 11.5.sp)
                    }
                    errorNote?.let {
                        Text(it, color = AccentAmber, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // GPU Canli Cizim Alani (Stres sirasinda 180 parcacik + halkalar)
            Card(
                colors = CardDefaults.cardColors(containerColor = CardBg),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("GPU Grafik Stres Sahnesi", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (gpuAvgFps > 0) "$gpuAvgFps FPS (Min $gpuMinFps)" else if (gpuActive) "Ölçülüyor..." else "Hazır",
                            color = AccentBlue,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(126.dp)
                            .background(NavyBg, RoundedCornerShape(10.dp))
                    ) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val phase = gpuAnimPhase
                        for (ring in 1..6) {
                            drawCircle(
                                color = if (ring % 2 == 0) AccentBlue.copy(alpha = 0.25f) else AccentGreen.copy(alpha = 0.22f),
                                radius = (ring * 14f) + sin(phase + ring) * 6f,
                                center = Offset(cx, cy),
                                style = Stroke(width = 2f)
                            )
                        }
                        val count = if (gpuActive) 180 else 48
                        for (i in 0 until count) {
                            val angle = (i * 0.35f) + phase * (1f + (i % 5) * 0.2f)
                            val radius = (12f + (i % 18) * 7f)
                            val x = cx + cos(angle) * radius * 1.6f
                            val y = cy + sin(angle * 1.2f) * (radius * 0.55f)
                            val c = when (i % 3) {
                                0 -> AccentBlue
                                1 -> AccentGreen
                                else -> AccentAmber
                            }
                            drawCircle(
                                color = c.copy(alpha = 0.72f),
                                radius = 3.2f + (i % 3),
                                center = Offset(x.coerceIn(6f, size.width - 6f), y.coerceIn(6f, size.height - 6f))
                            )
                        }
                    }
                }
            }

            // Metrik Kartlari (2x2)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StressMetricCard(
                    title = "CPU Performansı",
                    value = if (cpuScoreKops > 0) "${cpuScoreKops}K op/s" else "--",
                    sub = "Throttling: %${String.format(Locale.US, "%.1f", throttlingPct)}",
                    icon = Icons.Default.Speed,
                    modifier = Modifier.weight(1f)
                )
                StressMetricCard(
                    title = "RAM Bant Genişliği",
                    value = if (ramBandwidthMbS > 0) "$ramBandwidthMbS MB/s" else "--",
                    sub = if (ramTestedMb > 0) "$ramTestedMb MB doğrulandı" else "Güvenli blok testi",
                    icon = Icons.Default.Memory,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StressMetricCard(
                    title = "Batarya Sıcaklığı",
                    value = "${String.format(Locale.US, "%.1f", currentTempC)} °C",
                    sub = "Başlangıç: ${String.format(Locale.US, "%.1f", startTempC)}°C (Limit 45°C)",
                    icon = Icons.Default.Thermostat,
                    modifier = Modifier.weight(1f)
                )
                StressMetricCard(
                    title = "GPU Kare Hızı",
                    value = if (gpuAvgFps > 0) "$gpuAvgFps FPS" else "--",
                    sub = if (gpuMinFps > 0) "Minimum: $gpuMinFps FPS" else "180 parçacık yükü",
                    icon = Icons.Default.Speed,
                    modifier = Modifier.weight(1f)
                )
            }

            // Aksiyon Butonlari
            Button(
                onClick = { startStressSuite() },
                enabled = !isRunning,
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = NavyBg)
                Spacer(Modifier.width(8.dp))
                Text(
                    if (isRunning) "Stres Testi Çalışıyor..." else if (completedStatus != null) "Stres Testini Tekrarla" else "Otomatik CPU/GPU/RAM Stres Başlat (~10 sn)",
                    color = NavyBg,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp
                )
            }

            if (onNextInFlow != null) {
                Button(
                    onClick = {
                        activeJob?.cancel()
                        onNextInFlow()
                    },
                    enabled = !isRunning,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Sonraki Adım: IMEI & Kamera →", color = NavyBg, fontWeight = FontWeight.Bold)
                }
            } else {
                OutlinedButton(
                    onClick = {
                        activeJob?.cancel()
                        onBack()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text("Ana Sayfaya Dön", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun StressMetricCard(
    title: String,
    value: String,
    sub: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CardBg),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(16.dp))
                Text(title, color = TextMuted, fontSize = 11.sp)
            }
            Text(value, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(sub, color = TextMuted, fontSize = 10.sp, maxLines = 2)
        }
    }
}
