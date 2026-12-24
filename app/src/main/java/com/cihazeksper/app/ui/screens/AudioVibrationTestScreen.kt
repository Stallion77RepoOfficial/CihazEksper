package com.cihazeksper.app.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.*
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.cihazeksper.app.data.model.TestCategory
import com.cihazeksper.app.data.model.TestResult
import com.cihazeksper.app.data.model.TestStatus
import com.cihazeksper.app.ui.components.*
import com.cihazeksper.app.ui.theme.LocalSemanticColors
import kotlinx.coroutines.*
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

private data class AudioRouteSnapshot(
    val wiredDetected: Boolean,
    val wiredLabel: String,
    val bluetoothConnected: Boolean
)

private fun readAudioRoutes(am: AudioManager): AudioRouteSnapshot {
    val outputs = runCatching { am.getDevices(AudioManager.GET_DEVICES_OUTPUTS) }.getOrDefault(emptyArray())
    var wired = false
    var wiredName = "Takılı değil"
    var bt = false
    for (dev in outputs) {
        when (dev.type) {
            AudioDeviceInfo.TYPE_WIRED_HEADSET -> {
                wired = true
                wiredName = "3.5 mm Kulaklık (Mikrofonlu)"
            }
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> {
                wired = true
                wiredName = "3.5 mm Kulaklık"
            }
            AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_DEVICE -> {
                wired = true
                wiredName = "USB-C Ses Çıkışı"
            }
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> {
                bt = true
            }
        }
    }
    return AudioRouteSnapshot(wired, wiredName, bt)
}

@Composable
fun AudioVibrationTestScreen(
    onBack: () -> Unit,
    onResultRecorded: (TestResult) -> Unit,
    onNextInFlow: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
    val scope = rememberCoroutineScope()
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var pendingPermAction by rememberSaveable { mutableStateOf("MIC") }

    var micDurationSec by rememberSaveable { mutableIntStateOf(8) }
    var speakerFreqHz by rememberSaveable { mutableIntStateOf(1000) }
    var vibrationMs by rememberSaveable { mutableLongStateOf(500L) }

    var micStatusName by rememberSaveable { mutableStateOf(TestStatus.PENDING.name) }
    var micInfo by rememberSaveable { mutableStateOf("") }
    var micLevel by remember { mutableFloatStateOf(0f) }
    var isMicRunning by remember { mutableStateOf(false) }

    var speakerStatusName by rememberSaveable { mutableStateOf(TestStatus.PENDING.name) }
    var speakerInfo by rememberSaveable { mutableStateOf("") }
    var isSpeakerRunning by remember { mutableStateOf(false) }

    var audioRoute by remember { mutableStateOf(readAudioRoutes(audioManager)) }
    var headsetStatusName by rememberSaveable { mutableStateOf(TestStatus.PENDING.name) }
    var headsetRecorded by rememberSaveable { mutableStateOf(false) }

    var vibrationStatusName by rememberSaveable { mutableStateOf(TestStatus.PENDING.name) }
    var vibrationInfo by rememberSaveable { mutableStateOf("") }
    var isVibrationRunning by remember { mutableStateOf(false) }

    var activeJob by remember { mutableStateOf<Job?>(null) }

    val micStatus = TestStatus.valueOf(micStatusName)
    val speakerStatus = TestStatus.valueOf(speakerStatusName)
    val hsStatus = TestStatus.valueOf(headsetStatusName)
    val vibrationStatus = TestStatus.valueOf(vibrationStatusName)

    val hasVibrator = remember(context) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator.hasVibrator()
            } else {
                @Suppress("DEPRECATION")
                (context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator).hasVibrator()
            }
        }.getOrDefault(false)
    }

    fun cancelActive() {
        activeJob?.cancel()
        activeJob = null
        isMicRunning = false
        isSpeakerRunning = false
        isVibrationRunning = false
    }

    DisposableEffect(audioManager) {
        fun updateRoutes() {
            val route = readAudioRoutes(audioManager)
            audioRoute = route
            if (route.wiredDetected && !headsetRecorded) {
                headsetRecorded = true
                headsetStatusName = TestStatus.PASS.name
                onResultRecorded(
                    TestResult(
                        category = TestCategory.AUDIO,
                        testName = "Kablolu Kulaklık / Jack",
                        status = TestStatus.PASS,
                        measuredValue = route.wiredLabel
                    )
                )
            }
        }
        updateRoutes()
        val cb = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) = updateRoutes()
            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) = updateRoutes()
        }
        audioManager.registerAudioDeviceCallback(cb, Handler(Looper.getMainLooper()))
        onDispose {
            cancelActive()
            runCatching { audioManager.unregisterAudioDeviceCallback(cb) }
        }
    }

    fun startMicTest() {
        if (!hasMicPermission) return
        cancelActive()
        isMicRunning = true
        micStatusName = TestStatus.PENDING.name
        micLevel = 0f
        micInfo = "Dinleniyor ($micDurationSec sn)"

        activeJob = scope.launch {
            val result = withContext(Dispatchers.IO) {
                runMicCapture(durationMs = micDurationSec * 1000L, passRmsThreshold = 1100.0) { norm ->
                    micLevel = norm
                }
            }
            isMicRunning = false
            if (result.error != null) {
                micStatusName = TestStatus.FAIL.name
                micInfo = result.error
                onResultRecorded(TestResult(category = TestCategory.AUDIO, testName = "Mikrofon", status = TestStatus.FAIL, measuredValue = result.error))
            } else if (result.passed) {
                micStatusName = TestStatus.PASS.name
                micInfo = "Tepe RMS ${result.peakRms.toInt()}"
                onResultRecorded(TestResult(category = TestCategory.AUDIO, testName = "Mikrofon", status = TestStatus.PASS, measuredValue = "RMS ${result.peakRms.toInt()}"))
            } else {
                micStatusName = TestStatus.FAIL.name
                micInfo = "Ses algılanmadı (RMS ${result.peakRms.toInt()})"
                onResultRecorded(TestResult(category = TestCategory.AUDIO, testName = "Mikrofon", status = TestStatus.FAIL, measuredValue = "Eşik altı, RMS ${result.peakRms.toInt()}"))
            }
        }
    }

    fun startSpeakerTest() {
        cancelActive()
        isSpeakerRunning = true
        speakerStatusName = TestStatus.PENDING.name

        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        if (curVol == 0) {
            runCatching { audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (maxVol * 0.6f).toInt().coerceAtLeast(1), 0) }
        }

        speakerInfo = "$speakerFreqHz Hz ton çalınıyor"
        activeJob = scope.launch {
            val res = withContext(Dispatchers.IO) {
                runSpeakerLoopbackTest(hasMicPermission, speakerFreqHz.toDouble())
            }
            isSpeakerRunning = false
            if (res.passed) {
                speakerStatusName = TestStatus.PASS.name
                speakerInfo = "Taban ${res.baselineRms.toInt()} RMS · Ton ${res.toneRms.toInt()} RMS"
                onResultRecorded(
                    TestResult(
                        category = TestCategory.AUDIO,
                        testName = "Hoparlör",
                        status = TestStatus.PASS,
                        measuredValue = "${speakerFreqHz} Hz, Taban ${res.baselineRms.toInt()}, Ton ${res.toneRms.toInt()}"
                    )
                )
            } else {
                speakerStatusName = TestStatus.FAIL.name
                speakerInfo = res.note
                onResultRecorded(
                    TestResult(
                        category = TestCategory.AUDIO,
                        testName = "Hoparlör",
                        status = TestStatus.FAIL,
                        measuredValue = res.note
                    )
                )
            }
        }
    }

    fun startVibrationTest() {
        if (!hasVibrator) return
        cancelActive()
        isVibrationRunning = true
        vibrationStatusName = TestStatus.PENDING.name
        vibrationInfo = "Ölçülüyor ($vibrationMs ms)"

        activeJob = scope.launch {
            val res = runAccelerometerVerifiedVibration(context, vibrationMs)
            isVibrationRunning = false
            when {
                !res.hasAccelerometer -> {
                    vibrationStatusName = TestStatus.WARN.name
                    vibrationInfo = "İvmeölçer yok, titreşim doğrulanamadı"
                    onResultRecorded(
                        TestResult(
                            category = TestCategory.AUDIO,
                            testName = "Titreşim Motoru",
                            status = TestStatus.WARN,
                            measuredValue = "İvmeölçer yok"
                        )
                    )
                }
                res.passed -> {
                    vibrationStatusName = TestStatus.PASS.name
                    vibrationInfo = String.format(Locale.US, "Tepki %.2f m/s²", res.vibPeakDelta)
                    onResultRecorded(
                        TestResult(
                            category = TestCategory.AUDIO,
                            testName = "Titreşim Motoru",
                            status = TestStatus.PASS,
                            measuredValue = String.format(Locale.US, "%.2f m/s², %d ms", res.vibPeakDelta, vibrationMs)
                        )
                    )
                }
                else -> {
                    vibrationStatusName = TestStatus.FAIL.name
                    vibrationInfo = String.format(Locale.US, "Algılanmadı (%.2f m/s²)", res.vibPeakDelta)
                    onResultRecorded(
                        TestResult(
                            category = TestCategory.AUDIO,
                            testName = "Titreşim Motoru",
                            status = TestStatus.FAIL,
                            measuredValue = String.format(Locale.US, "Algılanamadı, %.2f m/s²", res.vibPeakDelta)
                        )
                    )
                }
            }
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            if (pendingPermAction == "SPEAKER") startSpeakerTest() else startMicTest()
        } else {
            if (pendingPermAction == "SPEAKER") {
                speakerStatusName = TestStatus.WARN.name
                speakerInfo = "Mikrofon izni reddedildi"
                onResultRecorded(TestResult(category = TestCategory.AUDIO, testName = "Hoparlör", status = TestStatus.WARN, measuredValue = "Mikrofon izni reddedildi"))
            } else {
                micStatusName = TestStatus.WARN.name
                micInfo = "Mikrofon izni reddedildi"
                onResultRecorded(TestResult(category = TestCategory.AUDIO, testName = "Mikrofon", status = TestStatus.WARN, measuredValue = "İzin reddedildi"))
            }
        }
    }

    Scaffold(containerColor = cs.background) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DiagnosticTopBar(
                title = "Ses ve Titreşim",
                onBack = { cancelActive(); onBack() }
            )

            // 1) Mikrofon
            FlatCard(borderColor = if (micStatus != TestStatus.PENDING) statusColorClean(micStatus) else null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Mikrofon", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                    StatusTag(micStatus.label, statusColorClean(micStatus))
                }
                OptionRow(
                    label = "Süre",
                    options = listOf(5 to "5 sn", 8 to "8 sn", 15 to "15 sn"),
                    selected = micDurationSec,
                    enabled = !isMicRunning,
                    onSelect = { micDurationSec = it }
                )
                LinearProgressIndicator(
                    progress = { micLevel },
                    color = if (micStatus == TestStatus.PASS || micLevel > 0.2f) sem.pass else cs.primary,
                    trackColor = cs.surfaceContainerHighest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                )
                if (micInfo.isNotBlank()) {
                    Text(micInfo, color = if (micStatus == TestStatus.PASS) sem.pass else cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = {
                        if (isMicRunning) cancelActive()
                        else if (!hasMicPermission) {
                            pendingPermAction = "MIC"
                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else startMicTest()
                    },
                    colors = if (isMicRunning) {
                        ButtonDefaults.buttonColors(containerColor = sem.fail, contentColor = Color.White)
                    } else ButtonDefaults.buttonColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text(if (isMicRunning) "Durdur" else "Mikrofonu Test Et")
                }
            }

            // 2) Hoparlor
            FlatCard(borderColor = if (speakerStatus != TestStatus.PENDING) statusColorClean(speakerStatus) else null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Hoparlör", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                    StatusTag(speakerStatus.label, statusColorClean(speakerStatus))
                }
                OptionRow(
                    label = "Frekans",
                    options = listOf(440 to "440 Hz", 1000 to "1000 Hz", 2000 to "2000 Hz"),
                    selected = speakerFreqHz,
                    enabled = !isSpeakerRunning,
                    onSelect = { speakerFreqHz = it }
                )
                if (speakerInfo.isNotBlank()) {
                    Text(speakerInfo, color = if (speakerStatus == TestStatus.PASS) sem.pass else cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = {
                        if (!hasMicPermission) {
                            pendingPermAction = "SPEAKER"
                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else if (!isSpeakerRunning) startSpeakerTest()
                    },
                    enabled = !isSpeakerRunning,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text(if (isSpeakerRunning) "Ölçülüyor" else "Hoparlörü Test Et")
                }
            }

            // 3) Kablolu Kulaklik
            FlatCard(borderColor = if (hsStatus != TestStatus.PENDING) statusColorClean(hsStatus) else null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Kablolu Kulaklık / USB-C", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                    StatusTag(hsStatus.label, statusColorClean(hsStatus))
                }
                KeyValueRow(
                    "Kablolu Çıkış",
                    audioRoute.wiredLabel,
                    if (audioRoute.wiredDetected) sem.pass else cs.onSurfaceVariant
                )
                KeyValueRow(
                    "Bluetooth Ses",
                    if (audioRoute.bluetoothConnected) "Bağlı" else "Bağlı değil",
                    if (audioRoute.bluetoothConnected) cs.primary else cs.onSurfaceVariant
                )
            }

            // 4) Titresim Motoru
            FlatCard(borderColor = if (vibrationStatus != TestStatus.PENDING) statusColorClean(vibrationStatus) else null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Titreşim Motoru", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                    StatusTag(
                        label = if (!hasVibrator) "Yok" else vibrationStatus.label,
                        color = if (!hasVibrator) cs.onSurfaceVariant else statusColorClean(vibrationStatus)
                    )
                }
                OptionRow(
                    label = "Süre",
                    options = listOf(300L to "300 ms", 500L to "500 ms", 1000L to "1 sn"),
                    selected = vibrationMs,
                    enabled = hasVibrator && !isVibrationRunning,
                    onSelect = { vibrationMs = it }
                )
                if (vibrationInfo.isNotBlank()) {
                    Text(vibrationInfo, color = if (vibrationStatus == TestStatus.PASS) sem.pass else cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = { if (!isVibrationRunning) startVibrationTest() },
                    enabled = hasVibrator && !isVibrationRunning,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text(if (!hasVibrator) "Titreşim Donanımı Yok" else if (isVibrationRunning) "Ölçülüyor" else "Titreşimi Test Et")
                }
            }

            if (onNextInFlow != null) {
                OutlinedButton(
                    onClick = { cancelActive(); onNextInFlow() },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text("Sonraki: Sensörler")
                }
            }
        }
    }
}

private data class MicResult(val passed: Boolean, val peakRms: Double, val error: String? = null)
private data class LoopbackResult(val passed: Boolean, val baselineRms: Double, val toneRms: Double, val note: String)
private data class VibCheckResult(val hasAccelerometer: Boolean, val passed: Boolean, val baseDelta: Float, val vibPeakDelta: Float)

private fun computeRms(buf: ShortArray, count: Int): Double {
    if (count <= 0) return 0.0
    var sum = 0.0
    for (i in 0 until count) {
        val v = buf[i].toDouble()
        sum += v * v
    }
    return sqrt(sum / count)
}

private suspend fun runMicCapture(
    durationMs: Long,
    passRmsThreshold: Double,
    onLevel: (Float) -> Unit
): MicResult {
    val sampleRate = 44100
    val minBuf = AudioRecord.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
    if (minBuf <= 0) return MicResult(false, 0.0, "Ses tamponu başlatılamadı")

    val chunkSize = (sampleRate / 15).coerceAtLeast(minBuf / 2)
    var recorder: AudioRecord? = null
    return try {
        recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            chunkSize * 4
        )
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            return MicResult(false, 0.0, "Mikrofon başlatılamadı")
        }
        recorder.startRecording()
        val buf = ShortArray(chunkSize)
        val start = System.currentTimeMillis()
        var peakRms = 0.0

        while (currentCoroutineContext().isActive && System.currentTimeMillis() - start < durationMs) {
            val read = recorder.read(buf, 0, buf.size)
            if (read > 0) {
                val rms = computeRms(buf, read)
                if (rms > peakRms) peakRms = rms
                val norm = (rms / 6000.0).toFloat().coerceIn(0f, 1f)
                withContext(Dispatchers.Main) { onLevel(norm) }
                if (rms >= passRmsThreshold) {
                    delay(180L)
                    return MicResult(true, peakRms)
                }
            } else {
                delay(20L)
            }
        }
        MicResult(peakRms >= passRmsThreshold, peakRms)
    } catch (_: SecurityException) {
        MicResult(false, 0.0, "Mikrofon izni yok")
    } catch (e: Exception) {
        MicResult(false, 0.0, e.message ?: "Mikrofon hatası")
    } finally {
        runCatching { recorder?.stop(); recorder?.release() }
    }
}

private suspend fun runSpeakerLoopbackTest(hasMicPerm: Boolean, baseFreqHz: Double): LoopbackResult {
    if (!hasMicPerm) {
        return LoopbackResult(false, 0.0, 0.0, "Mikrofon izni gerekli")
    }
    val sampleRate = 44100
    val minBuf = AudioRecord.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
    if (minBuf <= 0) return LoopbackResult(false, 0.0, 0.0, "Ses kaydı başlatılamadı")
    val chunkSize = (sampleRate / 15).coerceAtLeast(minBuf / 2)

    var recorder: AudioRecord? = null
    var track: AudioTrack? = null
    return try {
        recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            chunkSize * 4
        )
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            return LoopbackResult(false, 0.0, 0.0, "Mikrofon hazır değil")
        }
        recorder.startRecording()
        val buf = ShortArray(chunkSize)

        val baseList = mutableListOf<Double>()
        val t0 = System.currentTimeMillis()
        while (currentCoroutineContext().isActive && System.currentTimeMillis() - t0 < 400L) {
            val r = recorder.read(buf, 0, buf.size)
            if (r > 0) baseList.add(computeRms(buf, r))
        }
        val baseline = if (baseList.isEmpty()) 0.0 else baseList.average()

        val durSec = 1.2
        val totalFrames = (sampleRate * durSec).toInt()
        val pcm = ShortArray(totalFrames * 2)
        val rightFreq = baseFreqHz * 1.35
        for (i in 0 until totalFrames) {
            val freq = if (i < totalFrames / 2) baseFreqHz else rightFreq
            val sample = (sin(2.0 * PI * i * freq / sampleRate) * 28000).toInt().toShort()
            if (i < totalFrames / 2) {
                pcm[i * 2] = sample
                pcm[i * 2 + 1] = (sample * 0.4f).toInt().toShort()
            } else {
                pcm[i * 2] = (sample * 0.4f).toInt().toShort()
                pcm[i * 2 + 1] = sample
            }
        }
        track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build()
            )
            .setBufferSizeInBytes(pcm.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(pcm, 0, pcm.size)
        track.play()

        var tonePeak = 0.0
        val t1 = System.currentTimeMillis()
        while (currentCoroutineContext().isActive && System.currentTimeMillis() - t1 < 1250L) {
            val r = recorder.read(buf, 0, buf.size)
            if (r > 0) {
                val rms = computeRms(buf, r)
                if (rms > tonePeak) tonePeak = rms
            }
        }

        val passed = tonePeak >= 550.0 && (tonePeak > baseline * 1.45 || tonePeak > baseline + 350.0)
        LoopbackResult(
            passed = passed,
            baselineRms = baseline,
            toneRms = tonePeak,
            note = if (passed) "Geçti" else "Ton algılanmadı (Taban ${baseline.toInt()}, Ton ${tonePeak.toInt()})"
        )
    } catch (e: Exception) {
        LoopbackResult(false, 0.0, 0.0, e.message ?: "Hoparlör hatası")
    } finally {
        runCatching { track?.stop(); track?.release() }
        runCatching { recorder?.stop(); recorder?.release() }
    }
}

private suspend fun runAccelerometerVerifiedVibration(context: Context, durationMs: Long): VibCheckResult {
    val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    val acc = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    var prev: FloatArray? = null
    var measuringVib = false
    var baseMax = 0f
    var vibMax = 0f

    val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            val cur = event.values
            val p = prev
            if (p != null) {
                val delta = abs(cur[0] - p[0]) + abs(cur[1] - p[1]) + abs(cur[2] - p[2])
                if (!measuringVib) {
                    if (delta > baseMax) baseMax = delta
                } else {
                    if (delta > vibMax) vibMax = delta
                }
            }
            prev = cur.clone()
        }
        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    if (acc != null) {
        sm.registerListener(listener, acc, SensorManager.SENSOR_DELAY_FASTEST)
    }
    try {
        delay(250L)
        measuringVib = true
        val effect = VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator.vibrate(effect)
        } else {
            @Suppress("DEPRECATION")
            val vib = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            vib.vibrate(effect)
        }
        delay(durationMs + 120L)
    } finally {
        if (acc != null) sm.unregisterListener(listener)
    }

    if (acc == null) return VibCheckResult(hasAccelerometer = false, passed = false, baseDelta = 0f, vibPeakDelta = 0f)
    val passed = vibMax >= 0.30f || (baseMax > 0f && vibMax > baseMax * 1.5f)
    return VibCheckResult(hasAccelerometer = true, passed = passed, baseDelta = baseMax, vibPeakDelta = vibMax)
}
