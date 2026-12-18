package com.cihazeksper.app.ui.screens

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.opengl.GLSurfaceView
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.cihazeksper.app.data.model.StressSample
import com.cihazeksper.app.data.model.StressTelemetrySummary
import com.cihazeksper.app.data.model.TestCategory
import com.cihazeksper.app.data.model.TestResult
import com.cihazeksper.app.data.model.TestStatus
import com.cihazeksper.app.hardware.Gpu3DStressRenderer
import com.cihazeksper.app.hardware.GpuLiveMetrics
import com.cihazeksper.app.hardware.GpuStressDifficulty
import com.cihazeksper.app.ui.components.*
import com.cihazeksper.app.ui.theme.*
import kotlinx.coroutines.*
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private fun readBatteryTempC(context: Context): Float {
    return runCatching {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        (intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
    }.getOrDefault(0f)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun ImmersiveModeEffect(enabled: Boolean) {
    val context = LocalContext.current
    DisposableEffect(enabled) {
        val window = context.findActivity()?.window
        if (enabled && window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                window.insetsController?.let { ctrl ->
                    ctrl.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                    ctrl.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                }
            } else {
                @Suppress("DEPRECATION")
                window.decorView.systemUiVisibility = (
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                        View.SYSTEM_UI_FLAG_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    )
            }
        }
        onDispose {
            if (window != null) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    window.insetsController?.show(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                } else {
                    @Suppress("DEPRECATION")
                    window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE
                }
            }
        }
    }
}

@Composable
fun StressTestScreen(
    defaultDurationSec: Int = 30,
    defaultThermalLimitC: Float = 45f,
    lastTelemetry: StressTelemetrySummary? = null,
    onBack: () -> Unit,
    onResultRecorded: (TestResult) -> Unit,
    onTelemetryRecorded: (StressTelemetrySummary) -> Unit = {},
    onNextInFlow: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val maxCores = remember { Runtime.getRuntime().availableProcessors().coerceIn(1, 16) }

    // Ayarlanabilir test parametreleri
    var durationSec by rememberSaveable(defaultDurationSec) { mutableIntStateOf(defaultDurationSec) } // 0 = Suresiz
    var difficultyName by rememberSaveable { mutableStateOf(GpuStressDifficulty.HIGH.name) }
    val difficulty = remember(difficultyName) { GpuStressDifficulty.valueOf(difficultyName) }
    var cpuCoreTarget by rememberSaveable { mutableIntStateOf(maxCores) }
    var ramTargetMb by rememberSaveable { mutableIntStateOf(64) }
    var thermalLimitC by rememberSaveable(defaultThermalLimitC) { mutableFloatStateOf(defaultThermalLimitC) } // 0f = Kapali

    var enableGpu by rememberSaveable { mutableStateOf(true) }
    var enableCpu by rememberSaveable { mutableStateOf(true) }
    var enableRam by rememberSaveable { mutableStateOf(true) }

    // Canli durum
    var isRunning by remember { mutableStateOf(false) }
    var showHud by remember { mutableStateOf(true) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var startTempC by rememberSaveable { mutableFloatStateOf(readBatteryTempC(context)) }
    var currentTempC by rememberSaveable { mutableFloatStateOf(startTempC) }
    var thermalStopped by rememberSaveable { mutableStateOf(false) }

    var gpuMetrics by remember { mutableStateOf(GpuLiveMetrics()) }
    var cpuKops by rememberSaveable { mutableIntStateOf(0) }
    var cpuBaselineKops by rememberSaveable { mutableIntStateOf(0) }
    var throttlingPct by rememberSaveable { mutableFloatStateOf(0f) }
    var ramBandwidthMbS by rememberSaveable { mutableIntStateOf(0) }
    var ramTestedMb by rememberSaveable { mutableIntStateOf(0) }

    var finalStatusName by rememberSaveable { mutableStateOf<String?>(null) }
    var summaryLine by rememberSaveable { mutableStateOf<String?>(null) }
    var runStartMs by remember { mutableLongStateOf(0L) }
    var liveSamples by remember { mutableStateOf(lastTelemetry?.samples ?: emptyList()) }
    var latestTelemetry by remember(lastTelemetry) { mutableStateOf(lastTelemetry) }
    var throttlingOnsetSec by remember { mutableStateOf<Int?>(lastTelemetry?.throttlingOnsetSec) }
    var throttlingOnsetTempC by remember { mutableStateOf<Float?>(lastTelemetry?.throttlingOnsetTempC) }

    val scope = rememberCoroutineScope()
    var stressJob by remember { mutableStateOf<Job?>(null) }
    var activeRenderer by remember { mutableStateOf<Gpu3DStressRenderer?>(null) }

    fun finishAndRecord(stoppedByThermal: Boolean, stoppedManually: Boolean) {
        if (!isRunning) return
        isRunning = false
        activeRenderer?.stop()
        activeRenderer = null
        stressJob?.cancel()
        stressJob = null

        val endTemp = readBatteryTempC(context)
        currentTempC = endTemp
        thermalStopped = stoppedByThermal
        val durMs = (System.currentTimeMillis() - runStartMs).coerceAtLeast(1000L)
        val endSec = (durMs / 1000L).toInt().coerceAtLeast(1)

        val finalSamples = liveSamples.toMutableList()
        if (finalSamples.isEmpty() || finalSamples.last().elapsedSec < endSec) {
            finalSamples += StressSample(
                elapsedSec = endSec,
                tempC = endTemp,
                fps = if (enableGpu) gpuMetrics.currentFps else 0,
                cpuKops = if (enableCpu) cpuKops else 0,
                throttlingPct = if (enableCpu) throttlingPct else 0f
            )
        }
        liveSamples = finalSamples

        val peakTemp = finalSamples.maxOfOrNull { it.tempC }?.coerceAtLeast(endTemp) ?: endTemp
        val peakThrottle = finalSamples.maxOfOrNull { it.throttlingPct }?.coerceAtLeast(throttlingPct) ?: throttlingPct

        val telemetrySummary = StressTelemetrySummary(
            samples = finalSamples,
            throttlingOnsetSec = throttlingOnsetSec,
            throttlingOnsetTempC = throttlingOnsetTempC,
            startTempC = startTempC,
            peakTempC = peakTemp,
            endTempC = endTemp,
            peakThrottlingPct = peakThrottle,
            avgFps = gpuMetrics.avgFps,
            minFps = gpuMetrics.minFps,
            gpuRenderer = gpuMetrics.gpuRenderer,
            gpuEnabled = enableGpu,
            cpuEnabled = enableCpu
        )
        latestTelemetry = telemetrySummary
        onTelemetryRecorded(telemetrySummary)

        val status = when {
            stoppedByThermal -> TestStatus.WARN
            enableRam && ramBandwidthMbS == 0 -> TestStatus.FAIL
            peakThrottle >= 30f || (enableGpu && gpuMetrics.avgFps in 1..20) -> TestStatus.WARN
            else -> TestStatus.PASS
        }

        val parts = mutableListOf<String>()
        if (enableGpu) {
            parts += "GPU ${gpuMetrics.avgFps} FPS, Min ${gpuMetrics.minFps}, ${difficulty.label}"
        }
        if (enableCpu) {
            parts += String.format(Locale.US, "CPU %dK op/s, Kısma %%%.0f", cpuKops, peakThrottle)
        }
        if (enableRam) {
            parts += "RAM $ramBandwidthMbS MB/s, $ramTestedMb MB"
        }
        parts += String.format(Locale.US, "Isı %.1f -> %.1f C", startTempC, endTemp)
        throttlingOnsetTempC?.let { onsetT ->
            parts += String.format(Locale.US, "Kısma başlangıcı %.1f C", onsetT)
        }
        if (stoppedByThermal) parts += "Termal kesme"
        if (stoppedManually) parts += "Erken durduruldu"

        val measured = parts.joinToString(", ")
        finalStatusName = status.name
        summaryLine = measured

        onResultRecorded(
            TestResult(
                category = TestCategory.STRESS,
                testName = "CPU / GPU / RAM Stres",
                status = status,
                measuredValue = measured,
                durationMs = durMs
            )
        )
    }

    fun startStress() {
        if (isRunning || (!enableGpu && !enableCpu && !enableRam)) return
        val initTemp = readBatteryTempC(context)
        startTempC = initTemp
        currentTempC = initTemp
        thermalStopped = false
        finalStatusName = null
        summaryLine = null
        elapsedSec = 0
        cpuKops = 0
        cpuBaselineKops = 0
        throttlingPct = 0f
        ramBandwidthMbS = 0
        ramTestedMb = 0
        gpuMetrics = GpuLiveMetrics()
        throttlingOnsetSec = null
        throttlingOnsetTempC = null
        liveSamples = listOf(
            StressSample(
                elapsedSec = 0,
                tempC = initTemp,
                fps = 0,
                cpuKops = 0,
                throttlingPct = 0f
            )
        )
        showHud = true
        runStartMs = System.currentTimeMillis()

        if (thermalLimitC > 0f && initTemp >= thermalLimitC) {
            thermalStopped = true
            finalStatusName = TestStatus.WARN.name
            val msg = String.format(Locale.US, "Pil sıcaklığı zaten %.1f C (Limit %.0f C)", initTemp, thermalLimitC)
            summaryLine = msg
            onResultRecorded(
                TestResult(
                    category = TestCategory.STRESS,
                    testName = "CPU / GPU / RAM Stres",
                    status = TestStatus.WARN,
                    measuredValue = msg
                )
            )
            return
        }

        isRunning = true

        stressJob = scope.launch {
            val subJobs = mutableListOf<Job>()

            // 1) Cok cekirdekli CPU surekli yuk ve throttling olcumu
            if (enableCpu) {
                subJobs += launch(Dispatchers.Default) {
                    val cores = cpuCoreTarget.coerceIn(1, maxCores)
                    var firstWindowKops = 0
                    while (isActive) {
                        val sliceEnd = System.nanoTime() + 1_000_000_000L
                        val totalOps = coroutineScope {
                            List(cores) { idx ->
                                async {
                                    var ops = 0L
                                    var acc = 1.001 + idx * 0.03
                                    while (isActive && System.nanoTime() < sliceEnd) {
                                        var k = 0
                                        while (k < 400) {
                                            acc = sin(acc) * cos(acc) + sqrt(abs(acc) + 1.17)
                                            k++
                                        }
                                        ops += 400L
                                    }
                                    if (acc.isNaN()) 0L else ops
                                }
                            }.awaitAll().sum()
                        }
                        val kops = (totalOps / 1000L).toInt().coerceAtLeast(1)
                        if (firstWindowKops == 0) {
                            firstWindowKops = kops
                            withContext(Dispatchers.Main) { cpuBaselineKops = kops }
                        }
                        val throttle = if (firstWindowKops > 0) {
                            (((firstWindowKops - kops).toFloat() / firstWindowKops.toFloat()) * 100f).coerceIn(0f, 99f)
                        } else 0f
                        withContext(Dispatchers.Main) {
                            cpuKops = kops
                            throttlingPct = throttle
                        }
                    }
                }
            }

            // 2) RAM surekli yazma/okuma bant genisligi testi
            if (enableRam) {
                subJobs += launch(Dispatchers.Default) {
                    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                    val memInfo = ActivityManager.MemoryInfo()
                    am.getMemoryInfo(memInfo)
                    val safeMaxBytes = (memInfo.availMem / 4L).coerceAtLeast(8L * 1024 * 1024)
                    val requestedBytes = ramTargetMb.toLong() * 1024L * 1024L
                    val allocBytes = min(requestedBytes, min(safeMaxBytes, 256L * 1024 * 1024)).toInt()
                    val allocMb = (allocBytes / (1024 * 1024)).coerceAtLeast(4)

                    val buffer = try {
                        ByteArray(allocBytes)
                    } catch (_: OutOfMemoryError) {
                        ByteArray(16 * 1024 * 1024)
                    }
                    val actualMb = (buffer.size / (1024 * 1024)).coerceAtLeast(1)
                    withContext(Dispatchers.Main) { ramTestedMb = actualMb }

                    var pass = 0
                    while (isActive) {
                        val t0 = System.nanoTime()
                        val seed = (pass * 17) and 0xFF
                        var i = 0
                        while (i < buffer.size) {
                            buffer[i] = ((i + seed) and 0xFF).toByte()
                            i += 64
                        }
                        var check = 0L
                        var j = 0
                        while (j < buffer.size) {
                            check += buffer[j].toInt()
                            j += 64
                        }
                        val sec = ((System.nanoTime() - t0) / 1_000_000_000.0).coerceAtLeast(0.004)
                        val mbS = if (check != Long.MIN_VALUE) ((actualMb * 2.0) / sec).toInt().coerceAtLeast(1) else 0
                        withContext(Dispatchers.Main) { ramBandwidthMbS = mbS }
                        pass++
                        delay(250L)
                    }
                }
            }

            // 3) Zamanlayici, zaman serisi kaydi ve termal izleme
            var lastSampleSec = 0
            val baselineFpsSamples = mutableListOf<Int>()
            var gpuBaselineFps = 0f
            while (isActive) {
                delay(500L)
                val secNow = ((System.currentTimeMillis() - runStartMs) / 1000L).toInt()
                elapsedSec = secNow
                val temp = readBatteryTempC(context)
                currentTempC = temp

                if (secNow > lastSampleSec) {
                    lastSampleSec = secNow
                    val curFps = if (enableGpu) gpuMetrics.currentFps else 0
                    val curCpu = if (enableCpu) cpuKops else 0
                    val curThrottle = if (enableCpu) throttlingPct else 0f

                    if (enableGpu && curFps > 0 && secNow in 1..3) {
                        baselineFpsSamples += curFps
                        gpuBaselineFps = baselineFpsSamples.average().toFloat()
                    }
                    val gpuDropPct = if (enableGpu && gpuBaselineFps >= 20f && curFps > 0) {
                        (((gpuBaselineFps - curFps) / gpuBaselineFps) * 100f).coerceIn(0f, 99f)
                    } else 0f
                    val effectiveThrottle = maxOf(curThrottle, gpuDropPct)

                    if (secNow >= 3 && throttlingOnsetSec == null) {
                        val cpuThrottled = enableCpu && curThrottle >= 10f
                        val gpuThrottled = enableGpu && gpuBaselineFps >= 20f && gpuDropPct >= 15f
                        if (cpuThrottled || gpuThrottled) {
                            throttlingOnsetSec = secNow
                            throttlingOnsetTempC = temp
                        }
                    }

                    liveSamples = liveSamples + StressSample(
                        elapsedSec = secNow,
                        tempC = temp,
                        fps = curFps,
                        cpuKops = curCpu,
                        throttlingPct = effectiveThrottle
                    )
                }

                if (thermalLimitC > 0f && temp >= thermalLimitC) {
                    subJobs.forEach { it.cancel() }
                    finishAndRecord(stoppedByThermal = true, stoppedManually = false)
                    return@launch
                }
                if (durationSec > 0 && secNow >= durationSec) {
                    subJobs.forEach { it.cancel() }
                    finishAndRecord(stoppedByThermal = false, stoppedManually = false)
                    return@launch
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activeRenderer?.stop()
            stressJob?.cancel()
        }
    }

    ImmersiveModeEffect(enabled = isRunning)

    BackHandler(enabled = isRunning) {
        finishAndRecord(stoppedByThermal = false, stoppedManually = true)
    }

    // ===== TAM EKRAN 3B STRES MODU =====
    if (isRunning) {
        val lifecycleOwner = LocalLifecycleOwner.current
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (enableGpu) Modifier else Modifier.background(Color(0xFF090C13)))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { showHud = !showHud }
        ) {
            if (enableGpu) {
                val mainHandler = remember { Handler(Looper.getMainLooper()) }
                val renderer = remember(difficulty) {
                    Gpu3DStressRenderer(difficulty) { m ->
                        mainHandler.post { gpuMetrics = m }
                    }
                }
                val glView = remember(context, renderer) {
                    GLSurfaceView(context).apply {
                        setEGLContextClientVersion(2)
                        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
                        preserveEGLContextOnPause = false
                        setRenderer(renderer)
                        renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    }
                }

                DisposableEffect(lifecycleOwner, glView, renderer) {
                    activeRenderer = renderer
                    glView.onResume()
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_RESUME -> glView.onResume()
                            Lifecycle.Event.ON_PAUSE -> glView.onPause()
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                        renderer.stop()
                        glView.onPause()
                        if (activeRenderer === renderer) activeRenderer = null
                    }
                }

                AndroidView(
                    factory = { glView },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Yalnizca CPU/RAM secildiginde sade tam ekran yuk gostergesi
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("CPU / RAM Yük Testi", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${elapsedSec} sn",
                        color = AccentBlue,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            if (showHud) {
                // Ust seffaf HUD
                Surface(
                    color = Color(0xCC0B0E14),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HudStat("FPS", if (enableGpu) "${gpuMetrics.currentFps}" else "-", AccentGreen)
                        HudStat("Ort / Min", if (enableGpu) "${gpuMetrics.avgFps} / ${gpuMetrics.minFps}" else "-", TextPrimary)
                        HudStat("Kare", if (enableGpu) String.format(Locale.US, "%.1f ms", gpuMetrics.frameTimeMs) else "-", TextPrimary)
                        HudStat(
                            "Üçgen",
                            if (enableGpu) "${(gpuMetrics.trianglesPerFrame / 1000)}K" else "-",
                            AccentBlue
                        )
                        HudStat(
                            "Pil",
                            String.format(Locale.US, "%.1f C", currentTempC),
                            if (thermalLimitC > 0f && currentTempC >= thermalLimitC - 3f) AccentRed else AccentAmber
                        )
                    }
                }

                // Alt seffaf HUD
                Surface(
                    color = Color(0xCC0B0E14),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            HudStat("CPU", if (enableCpu) "${cpuKops}K op/s" else "Kapalı", TextPrimary)
                            HudStat(
                                "Throttling",
                                if (enableCpu) String.format(Locale.US, "%%%.0f", throttlingPct) else "-",
                                if (throttlingPct >= 25f) AccentAmber else AccentGreen
                            )
                            HudStat("RAM", if (enableRam) "$ramBandwidthMbS MB/s" else "Kapalı", TextPrimary)
                            HudStat(
                                "Süre",
                                if (durationSec > 0) "${(durationSec - elapsedSec).coerceAtLeast(0)} sn" else "${elapsedSec} sn",
                                AccentBlue
                            )
                        }

                        if (durationSec > 0) {
                            LinearProgressIndicator(
                                progress = { (elapsedSec.toFloat() / durationSec.toFloat()).coerceIn(0f, 1f) },
                                color = AccentBlue,
                                trackColor = CardBorder,
                                modifier = Modifier.fillMaxWidth().height(4.dp)
                            )
                        }

                        if (liveSamples.size >= 2) {
                            HudMiniCorrelationSparkline(
                                samples = liveSamples,
                                gpuEnabled = enableGpu,
                                onsetSec = throttlingOnsetSec
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = gpuMetrics.gpuRenderer.ifBlank { "OpenGL ES 3B (${difficulty.label})" },
                                color = TextMuted,
                                fontSize = 11.sp,
                                maxLines = 1,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(12.dp))
                            Button(
                                onClick = { finishAndRecord(stoppedByThermal = false, stoppedManually = true) },
                                colors = ButtonDefaults.buttonColors(containerColor = AccentRed),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
                            ) {
                                Text("Durdur", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
        return
    }

    // ===== AYARLAR VE SONUC EKRANI =====
    Scaffold(containerColor = NavyBg) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DiagnosticTopBar(
                title = "CPU / GPU / RAM Stres",
                subtitle = "Tam ekran 3B OpenGL ES, çok çekirdek ve bellek yükü",
                onBack = onBack
            )

            // Son olcum sonuclari (test bitince hemen ustte gorunur)
            finalStatusName?.let { stName ->
                val status = TestStatus.valueOf(stName)
                FlatCard(borderColor = statusColorClean(status)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Son Ölçüm", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        StatusTag(status.label, statusColorClean(status))
                    }
                    HorizontalDivider(color = CardBorder)
                    if (gpuMetrics.gpuRenderer.isNotBlank()) {
                        KeyValueRow("GPU Birimi", gpuMetrics.gpuRenderer)
                    }
                    if (enableGpu && gpuMetrics.avgFps > 0) {
                        KeyValueRow("GPU Kare Hızı", "${gpuMetrics.avgFps} FPS (Min ${gpuMetrics.minFps})", mono = true)
                        KeyValueRow("Üçgen / Kare", "${gpuMetrics.trianglesPerFrame}", mono = true)
                    }
                    if (enableCpu && cpuKops > 0) {
                        KeyValueRow("CPU Hızı", "${cpuKops}K op/s", mono = true)
                        KeyValueRow(
                            "Termal Kısma",
                            String.format(Locale.US, "%%%.1f", throttlingPct),
                            valueColor = if (throttlingPct >= 25f) AccentAmber else AccentGreen,
                            mono = true
                        )
                    }
                    if (enableRam && ramTestedMb > 0) {
                        KeyValueRow("RAM Bant Genişliği", "$ramBandwidthMbS MB/s ($ramTestedMb MB)", mono = true)
                    }
                    KeyValueRow(
                        "Pil Sıcaklığı",
                        String.format(Locale.US, "%.1f C -> %.1f C", startTempC, currentTempC),
                        valueColor = if (thermalStopped) AccentAmber else TextPrimary,
                        mono = true
                    )
                    summaryLine?.let {
                        Text(it, color = TextMuted, fontSize = 11.5.sp)
                    }
                }
            }

            // Zamana bagli Sicaklik <-> FPS / Kisma korelasyon grafigi
            latestTelemetry?.takeIf { it.samples.size >= 2 }?.let { telemetry ->
                ThermalCorrelationCard(telemetry = telemetry)
            }

            // Aktif yuk secimi
            FlatCard {
                SectionLabel("Test Bileşenleri")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TogglePill("3B GPU", enableGpu, Modifier.weight(1f)) { enableGpu = !enableGpu }
                    TogglePill("CPU", enableCpu, Modifier.weight(1f)) { enableCpu = !enableCpu }
                    TogglePill("RAM", enableRam, Modifier.weight(1f)) { enableRam = !enableRam }
                }
            }

            // Yapilandirma secenekleri
            FlatCard {
                SectionLabel("Yapılandırma")

                OptionRow(
                    label = "Test Süresi",
                    options = listOf(15 to "15 sn", 30 to "30 sn", 60 to "60 sn", 120 to "120 sn", 0 to "Süresiz"),
                    selected = durationSec,
                    onSelect = { durationSec = it }
                )

                OptionRow(
                    label = "3B Sahne Yoğunluğu (Torus, Küre, Dalga, Shader)",
                    options = GpuStressDifficulty.entries.map { it.name to it.label },
                    selected = difficultyName,
                    enabled = enableGpu,
                    onSelect = { difficultyName = it }
                )

                val coreOptions = buildList {
                    if (maxCores > 2) add(2 to "2")
                    if (maxCores > 4) add(4 to "4")
                    if (maxCores > 6) add(6 to "6")
                    add(maxCores to "Tümü ($maxCores)")
                }.distinctBy { it.first }

                OptionRow(
                    label = "CPU Çekirdek Sayısı",
                    options = coreOptions,
                    selected = cpuCoreTarget.coerceAtMost(maxCores),
                    enabled = enableCpu,
                    onSelect = { cpuCoreTarget = it }
                )

                OptionRow(
                    label = "RAM Blok Boyutu",
                    options = listOf(32 to "32 MB", 64 to "64 MB", 128 to "128 MB", 256 to "256 MB"),
                    selected = ramTargetMb,
                    enabled = enableRam,
                    onSelect = { ramTargetMb = it }
                )

                OptionRow(
                    label = "Termal Güvenlik Limiti",
                    options = listOf(42f to "42 C", 45f to "45 C", 48f to "48 C", 0f to "Kapalı"),
                    selected = thermalLimitC,
                    onSelect = { thermalLimitC = it }
                )
            }

            Button(
                onClick = { startStress() },
                enabled = enableGpu || enableCpu || enableRam,
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(
                    text = if (finalStatusName != null) "Tam Ekran Testi Tekrarla" else "Tam Ekran Stres Testini Başlat",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
            }

            if (onNextInFlow != null) {
                OutlinedButton(
                    onClick = onNextInFlow,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Text("Sonraki Test: Depolama", color = TextPrimary, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun TogglePill(
    label: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (checked) AccentBlue.copy(alpha = 0.18f) else SurfaceElevated,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (checked) AccentBlue else CardBorder),
        modifier = modifier.height(38.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = if (checked) AccentBlue else TextMuted,
                fontSize = 13.sp,
                fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun HudStat(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(label, color = TextMuted, fontSize = 10.sp)
        Text(value, color = valueColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun HudMiniCorrelationSparkline(
    samples: List<StressSample>,
    gpuEnabled: Boolean,
    onsetSec: Int?
) {
    val useFps = gpuEnabled && samples.any { it.fps > 0 }
    val perfValues = samples.map { if (useFps) it.fps.toFloat() else it.cpuKops.toFloat() }
    val minPerf = (perfValues.filter { it > 0f }.minOrNull() ?: 0f).let { (it * 0.85f).coerceAtLeast(0f) }
    val maxPerf = (perfValues.maxOrNull() ?: 60f).coerceAtLeast(minPerf + 10f)
    val minTemp = (samples.minOfOrNull { it.tempC } ?: 25f) - 1f
    val maxTemp = (samples.maxOfOrNull { it.tempC } ?: 45f) + 1f
    val tempSpan = (maxTemp - minTemp).coerceAtLeast(3f)
    val perfSpan = (maxPerf - minPerf).coerceAtLeast(10f)

    Canvas(modifier = Modifier.fillMaxWidth().height(34.dp)) {
        val count = samples.size
        val stepX = size.width / (count - 1).coerceAtLeast(1)

        val perfPath = Path()
        val tempPath = Path()
        var startedPerf = false
        samples.forEachIndexed { idx, s ->
            val x = idx * stepX
            val tY = size.height - (((s.tempC - minTemp) / tempSpan).coerceIn(0f, 1f) * size.height)
            if (idx == 0) tempPath.moveTo(x, tY) else tempPath.lineTo(x, tY)

            val pv = if (useFps) s.fps.toFloat() else s.cpuKops.toFloat()
            if (pv > 0f) {
                val pY = size.height - (((pv - minPerf) / perfSpan).coerceIn(0f, 1f) * size.height)
                if (!startedPerf) {
                    perfPath.moveTo(x, pY)
                    startedPerf = true
                } else {
                    perfPath.lineTo(x, pY)
                }
            }
        }
        if (startedPerf) {
            drawPath(
                path = perfPath,
                color = AccentBlue,
                style = Stroke(width = 2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
        drawPath(
            path = tempPath,
            color = AccentAmber,
            style = Stroke(width = 2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        if (onsetSec != null) {
            val onsetIdx = samples.indexOfFirst { it.elapsedSec >= onsetSec }
            if (onsetIdx >= 0) {
                val ox = onsetIdx * stepX
                drawLine(
                    color = AccentRed,
                    start = Offset(ox, 0f),
                    end = Offset(ox, size.height),
                    strokeWidth = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
                )
            }
        }
    }
}

@Composable
private fun ThermalCorrelationCard(telemetry: StressTelemetrySummary) {
    val samples = telemetry.samples
    val useFps = telemetry.gpuEnabled && samples.any { it.fps > 0 }
    val perfLabel = if (useFps) "FPS" else "CPU K op/s"
    val perfValues = samples.map { if (useFps) it.fps.toFloat() else it.cpuKops.toFloat() }
    val minPerf = (perfValues.filter { it > 0f }.minOrNull() ?: 0f).let { (it * 0.85f).coerceAtLeast(0f) }
    val maxPerf = (perfValues.maxOrNull() ?: if (useFps) 60f else 100f).coerceAtLeast(minPerf + 10f)
    val perfSpan = (maxPerf - minPerf).coerceAtLeast(10f)

    val rawMinTemp = samples.minOfOrNull { it.tempC } ?: 25f
    val rawMaxTemp = samples.maxOfOrNull { it.tempC } ?: 45f
    val minTemp = rawMinTemp - 1f
    val maxTemp = rawMaxTemp + 1f
    val tempSpan = (maxTemp - minTemp).coerceAtLeast(3f)
    val maxSec = samples.lastOrNull()?.elapsedSec?.coerceAtLeast(1) ?: 1

    val onsetLabel = if (telemetry.throttlingOnsetTempC != null && telemetry.throttlingOnsetSec != null) {
        String.format(Locale.US, "%.1f C, %d. sn", telemetry.throttlingOnsetTempC, telemetry.throttlingOnsetSec)
    } else {
        "Kısma gözlenmedi"
    }
    val onsetColor = if (telemetry.throttlingOnsetTempC != null) AccentAmber else AccentGreen

    FlatCard(borderColor = if (telemetry.throttlingOnsetTempC != null) AccentAmber.copy(alpha = 0.7f) else CardBorder) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionLabel("Sıcaklık ve Kısma Eğrisi")
            Text(
                text = "${samples.size} örnek",
                color = TextMuted,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        // Aciklama satiri
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChartLegendItem(color = AccentAmber, label = "Sıcaklık °C")
            ChartLegendItem(color = AccentBlue, label = perfLabel)
            ChartLegendItem(color = AccentRed, label = "Kısma %")
        }

        // Eksen ust sinirlari
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (useFps) "${maxPerf.toInt()} FPS" else "${maxPerf.toInt()}K",
                color = AccentBlue,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = String.format(Locale.US, "%.1f C", maxTemp),
                color = AccentAmber,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .background(SurfaceElevated, RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            val w = size.width
            val h = size.height

            // Yatay kilavuz cizgileri
            for (g in 0..3) {
                val gy = h * (g / 3f)
                drawLine(
                    color = CardBorder.copy(alpha = 0.65f),
                    start = Offset(0f, gy),
                    end = Offset(w, gy),
                    strokeWidth = 1f
                )
            }

            fun xAt(sec: Int): Float = (sec.toFloat() / maxSec.toFloat()).coerceIn(0f, 1f) * w

            // Kisma yuzdesi dolgu cubuklari (arka planda)
            val barW = (w / samples.size.coerceAtLeast(1)).coerceIn(3f, 14f)
            samples.forEach { s ->
                if (s.throttlingPct > 0f) {
                    val bx = xAt(s.elapsedSec)
                    val bh = ((s.throttlingPct / 100f).coerceIn(0f, 1f)) * h
                    drawLine(
                        color = AccentRed.copy(alpha = 0.28f),
                        start = Offset(bx, h),
                        end = Offset(bx, h - bh),
                        strokeWidth = barW
                    )
                }
            }

            // Performans (FPS veya CPU) egrisi
            val perfPath = Path()
            var perfStarted = false
            var lastPerfPoint: Offset? = null
            samples.forEach { s ->
                val pv = if (useFps) s.fps.toFloat() else s.cpuKops.toFloat()
                if (pv > 0f) {
                    val x = xAt(s.elapsedSec)
                    val y = h - (((pv - minPerf) / perfSpan).coerceIn(0f, 1f) * h)
                    if (!perfStarted) {
                        perfPath.moveTo(x, y)
                        perfStarted = true
                    } else {
                        perfPath.lineTo(x, y)
                    }
                    lastPerfPoint = Offset(x, y)
                }
            }
            if (perfStarted) {
                drawPath(
                    path = perfPath,
                    color = AccentBlue,
                    style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                lastPerfPoint?.let { pt ->
                    drawCircle(color = AccentBlue, radius = 5f, center = pt)
                }
            }

            // Sicaklik egrisi
            val tempPath = Path()
            var lastTempPoint: Offset? = null
            samples.forEachIndexed { idx, s ->
                val x = xAt(s.elapsedSec)
                val y = h - (((s.tempC - minTemp) / tempSpan).coerceIn(0f, 1f) * h)
                if (idx == 0) tempPath.moveTo(x, y) else tempPath.lineTo(x, y)
                lastTempPoint = Offset(x, y)
            }
            drawPath(
                path = tempPath,
                color = AccentAmber,
                style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            lastTempPoint?.let { pt ->
                drawCircle(color = AccentAmber, radius = 5f, center = pt)
            }

            // Kisma baslangic dikey isareti
            val oSec = telemetry.throttlingOnsetSec
            val oTemp = telemetry.throttlingOnsetTempC
            if (oSec != null && oTemp != null) {
                val ox = xAt(oSec)
                val oy = h - (((oTemp - minTemp) / tempSpan).coerceIn(0f, 1f) * h)
                drawLine(
                    color = AccentRed,
                    start = Offset(ox, 0f),
                    end = Offset(ox, h),
                    strokeWidth = 2.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                )
                drawCircle(color = AccentRed, radius = 7f, center = Offset(ox, oy))
                drawCircle(color = Color.White, radius = 3f, center = Offset(ox, oy))
            }
        }

        // Eksen alt sinirlari ve zaman araligi
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (useFps) "${minPerf.toInt()} FPS · 0 sn" else "${minPerf.toInt()}K · 0 sn",
                color = TextMuted,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "${maxSec / 2} sn",
                color = TextMuted,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = String.format(Locale.US, "%d sn · %.1f C", maxSec, minTemp),
                color = TextMuted,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        HorizontalDivider(color = CardBorder)
        KeyValueRow("Kısma Başlangıcı", onsetLabel, onsetColor, mono = true)
        KeyValueRow(
            "Tepe Sıcaklık / Artış",
            String.format(Locale.US, "%.1f C (+%.1f C)", telemetry.peakTempC, (telemetry.peakTempC - telemetry.startTempC).coerceAtLeast(0f)),
            if (telemetry.peakTempC >= 43f) AccentAmber else TextPrimary,
            mono = true
        )
        KeyValueRow(
            "Tepe Kısma",
            String.format(Locale.US, "%%%.1f", telemetry.peakThrottlingPct),
            if (telemetry.peakThrottlingPct >= 20f) AccentAmber else AccentGreen,
            mono = true
        )
    }
}

@Composable
private fun ChartLegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(modifier = Modifier.size(8.dp).background(color, CircleShape))
        Text(label, color = TextMuted, fontSize = 11.sp)
    }
}
