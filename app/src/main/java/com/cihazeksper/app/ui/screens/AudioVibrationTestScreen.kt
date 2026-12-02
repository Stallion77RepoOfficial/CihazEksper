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
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.cihazeksper.app.data.model.TestCategory
import com.cihazeksper.app.data.model.TestResult
import com.cihazeksper.app.data.model.TestStatus
import com.cihazeksper.app.ui.theme.*
import kotlinx.coroutines.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun AudioVibrationTestScreen(
    onBack: () -> Unit,
    onResultRecorded: (TestResult) -> Unit,
    onNextInFlow: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    var micStatus by remember { mutableStateOf(TestStatus.PENDING) }
    var micInfo by remember { mutableStateOf("Başlatınca mikrofona doğru konuşun veya el çırpın") }
    var micLevel by remember { mutableFloatStateOf(0f) }
    var micPeak by remember { mutableFloatStateOf(0f) }
    var isMicRunning by remember { mutableStateOf(false) }

    var speakerStatus by remember { mutableStateOf(TestStatus.PENDING) }
    var speakerInfo by remember { mutableStateOf("Hoparlör 1000/1400 Hz ton çalar, mikrofon otomatik doğrular") }
    var isSpeakerRunning by remember { mutableStateOf(false) }

    var vibrationStatus by remember { mutableStateOf(TestStatus.PENDING) }
    var vibrationInfo by remember { mutableStateOf("Motor titrerken ivmeölçer sarsıntıyı otomatik doğrular") }
    var isVibrationRunning by remember { mutableStateOf(false) }

    var activeJob by remember { mutableStateOf<Job?>(null) }

    fun cancelActive() {
        activeJob?.cancel()
        activeJob = null
        isMicRunning = false
        isSpeakerRunning = false
        isVibrationRunning = false
    }

    DisposableEffect(Unit) {
        onDispose { cancelActive() }
    }

    // 1) OTOMATIK MIKROFON TESTI (Dispatchers.IO - SIFIR DONMA!)
    fun startAutoMicTest() {
        if (!hasMicPermission) return
        cancelActive()
        isMicRunning = true
        micStatus = TestStatus.PENDING
        micLevel = 0f
        micPeak = 0f
        micInfo = "Dinleniyor... Mikrofona doğru konuşun veya el çırpın (8 sn)"

        activeJob = scope.launch {
            val result = withContext(Dispatchers.IO) {
                runMicCapture(durationMs = 8000L, passRmsThreshold = 1100.0) { norm ->
                    micLevel = norm
                    if (norm > micPeak) micPeak = norm
                }
            }
            isMicRunning = false
            if (result.error != null) {
                micStatus = TestStatus.FAIL
                micInfo = "Hata: ${result.error}"
                onResultRecorded(TestResult(category = TestCategory.AUDIO, testName = "Mikrofon (Otomatik)", status = TestStatus.FAIL, measuredValue = result.error))
            } else if (result.passed) {
                micStatus = TestStatus.PASS
                micInfo = "✓ Ses algılandı! (Tepe RMS: ${result.peakRms.toInt()})"
                onResultRecorded(TestResult(category = TestCategory.AUDIO, testName = "Mikrofon (Otomatik)", status = TestStatus.PASS, measuredValue = "Otomatik doğrulandı (RMS: ${result.peakRms.toInt()})"))
            } else {
                micStatus = TestStatus.FAIL
                micInfo = "8 saniyede yeterli ses algılanmadı (Tepe RMS: ${result.peakRms.toInt()}). Tekrar deneyin."
                onResultRecorded(TestResult(category = TestCategory.AUDIO, testName = "Mikrofon (Otomatik)", status = TestStatus.FAIL, measuredValue = "Ses eşiği aşılmadı (RMS: ${result.peakRms.toInt()})"))
            }
        }
    }

    // 2) OTOMATIK HOPARLOR AKUSTIK LOOPBACK TESTI (Dispatchers.IO)
    fun startAutoSpeakerTest() {
        cancelActive()
        isSpeakerRunning = true
        speakerStatus = TestStatus.PENDING

        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val curVol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        if (curVol == 0) {
            runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, (maxVol * 0.6f).toInt().coerceAtLeast(1), 0) }
        }

        speakerInfo = "Ortam sesi ölçülüyor, ardından Sol & Sağ test tonu çalınacak..."
        activeJob = scope.launch {
            val res = withContext(Dispatchers.IO) {
                runSpeakerLoopbackTest(hasMicPermission)
            }
            isSpeakerRunning = false
            if (res.passed) {
                speakerStatus = TestStatus.PASS
                speakerInfo = "✓ Hoparlör doğrulandı! (Taban: ${res.baselineRms.toInt()} → Ton: ${res.toneRms.toInt()} RMS)"
                onResultRecorded(
                    TestResult(
                        category = TestCategory.AUDIO,
                        testName = "Hoparlör Akustik Test (Otomatik)",
                        status = TestStatus.PASS,
                        measuredValue = "Loopback OK (Taban ${res.baselineRms.toInt()} → Ton ${res.toneRms.toInt()})"
                    )
                )
            } else {
                speakerStatus = TestStatus.FAIL
                speakerInfo = res.note
                onResultRecorded(
                    TestResult(
                        category = TestCategory.AUDIO,
                        testName = "Hoparlör Akustik Test (Otomatik)",
                        status = TestStatus.FAIL,
                        measuredValue = res.note
                    )
                )
            }
        }
    }

    // 3) OTOMATIK TITRESIM + IVMEOLCER DOGULAMA
    fun startAutoVibrationTest() {
        cancelActive()
        isVibrationRunning = true
        vibrationStatus = TestStatus.PENDING
        vibrationInfo = "Telefonu sabit tutun — motor titretilip ivmeölçerle ölçülüyor..."

        activeJob = scope.launch {
            val res = runAccelerometerVerifiedVibration(context)
            isVibrationRunning = false
            if (res.passed) {
                vibrationStatus = TestStatus.PASS
                vibrationInfo = "✓ Titreşim fiziksel olarak algılandı! (İvme değişimi: ${"%.2f".format(res.vibPeakDelta)} m/s²)"
                onResultRecorded(
                    TestResult(
                        category = TestCategory.AUDIO,
                        testName = "Titreşim Motoru (İvmeölçer Doğrulamalı)",
                        status = TestStatus.PASS,
                        measuredValue = "İvmeölçer tepkisi: ${"%.2f".format(res.vibPeakDelta)} m/s²"
                    )
                )
            } else {
                vibrationStatus = TestStatus.FAIL
                vibrationInfo = "Titreşim ivmeölçerde algılanmadı (${"%.2f".format(res.vibPeakDelta)} m/s²). Telefon sessiz/titreşim kapalı olabilir."
                onResultRecorded(
                    TestResult(
                        category = TestCategory.AUDIO,
                        testName = "Titreşim Motoru (İvmeölçer Doğrulamalı)",
                        status = TestStatus.FAIL,
                        measuredValue = "Algılanamadı (${"%.2f".format(res.vibPeakDelta)} m/s²)"
                    )
                )
            }
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            startAutoMicTest()
        } else {
            micStatus = TestStatus.WARN
            micInfo = "Mikrofon izni reddedildi (uygulama çökmeden devam eder)."
            onResultRecorded(TestResult(category = TestCategory.AUDIO, testName = "Mikrofon (Otomatik)", status = TestStatus.WARN, measuredValue = "İzin reddedildi"))
        }
    }

    // 3 test de otomatik gectiginde hizli akistaysa otomatik Sensor testine gec
    LaunchedEffect(micStatus, speakerStatus, vibrationStatus) {
        if (micStatus == TestStatus.PASS && speakerStatus == TestStatus.PASS && vibrationStatus == TestStatus.PASS && onNextInFlow != null) {
            delay(1100L)
            onNextInFlow()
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
                IconButton(onClick = { cancelActive(); onBack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = TextPrimary)
                }
                Column {
                    Text("Mikrofon, Hoparlör & Titreşim", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Otomatik akustik loopback ve ivmeölçer doğrulaması", color = TextMuted, fontSize = 12.sp)
                }
            }

            // 1) MIKROFON
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(if (micStatus == TestStatus.PASS) Icons.Default.CheckCircle else Icons.Default.Mic, contentDescription = null, tint = if (micStatus == TestStatus.PASS) AccentGreen else AccentBlue)
                            Text("1. Mikrofon (Otomatik)", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(micStatus.label, color = statusColor(micStatus), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    LinearProgressIndicator(
                        progress = { micLevel },
                        color = if (micStatus == TestStatus.PASS || micLevel > 0.2f) AccentGreen else AccentBlue,
                        trackColor = CardBorder,
                        modifier = Modifier.fillMaxWidth().height(10.dp)
                    )
                    Text(micInfo, color = if (micStatus == TestStatus.PASS) AccentGreen else TextMuted, fontSize = 12.sp)
                    Button(
                        onClick = {
                            if (isMicRunning) {
                                cancelActive()
                            } else if (!hasMicPermission) {
                                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            } else {
                                startAutoMicTest()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                        modifier = Modifier.fillMaxWidth().height(42.dp)
                    ) {
                        Text(if (isMicRunning) "Dinlemeyi Durdur" else "Mikrofon Testini Başlat", color = NavyBg, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            // 2) HOPARLOR (AKUSTIK LOOPBACK)
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(if (speakerStatus == TestStatus.PASS) Icons.Default.CheckCircle else Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = if (speakerStatus == TestStatus.PASS) AccentGreen else AccentBlue)
                            Text("2. Hoparlör (Otomatik Loopback)", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(speakerStatus.label, color = statusColor(speakerStatus), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(speakerInfo, color = if (speakerStatus == TestStatus.PASS) AccentGreen else TextMuted, fontSize = 12.sp)
                    Button(
                        onClick = {
                            if (!hasMicPermission) {
                                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            } else if (!isSpeakerRunning) {
                                startAutoSpeakerTest()
                            }
                        },
                        enabled = !isSpeakerRunning,
                        colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                        modifier = Modifier.fillMaxWidth().height(42.dp)
                    ) {
                        Text(if (isSpeakerRunning) "Ton Çalınıyor & Ölçülüyor..." else "Hoparlörü Otomatik Test Et", color = NavyBg, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            // 3) TITRESIM (IVMEOLCERLE OTOMATIK)
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(if (vibrationStatus == TestStatus.PASS) Icons.Default.CheckCircle else Icons.Default.Vibration, contentDescription = null, tint = if (vibrationStatus == TestStatus.PASS) AccentGreen else AccentBlue)
                            Text("3. Titreşim Motoru (Otomatik)", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(vibrationStatus.label, color = statusColor(vibrationStatus), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(vibrationInfo, color = if (vibrationStatus == TestStatus.PASS) AccentGreen else TextMuted, fontSize = 12.sp)
                    Button(
                        onClick = { if (!isVibrationRunning) startAutoVibrationTest() },
                        enabled = !isVibrationRunning,
                        colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                        modifier = Modifier.fillMaxWidth().height(42.dp)
                    ) {
                        Text(if (isVibrationRunning) "Titretiliyor & İvmeölçer Ölçülüyor..." else "Titreşimi Otomatik Test Et", color = NavyBg, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (onNextInFlow != null) {
                OutlinedButton(
                    onClick = { cancelActive(); onNextInFlow() },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Text("Sonraki Adıma Geç (Tüm Sensörler) →", color = AccentBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

private data class MicResult(val passed: Boolean, val peakRms: Double, val error: String? = null)
private data class LoopbackResult(val passed: Boolean, val baselineRms: Double, val toneRms: Double, val note: String)
private data class VibCheckResult(val passed: Boolean, val baseDelta: Float, val vibPeakDelta: Float)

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
    val minBuf = AudioRecord.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_IN_MONO,
        AudioFormat.ENCODING_PCM_16BIT
    )
    if (minBuf <= 0) return MicResult(false, 0.0, "Cihaz ses buffer'ı başlatılamadı")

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
            return MicResult(false, 0.0, "AudioRecord başlatılamadı")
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
                    delay(200L)
                    return MicResult(true, peakRms)
                }
            } else {
                delay(20L)
            }
        }
        MicResult(peakRms >= passRmsThreshold, peakRms)
    } catch (e: SecurityException) {
        MicResult(false, 0.0, "Mikrofon izni yok")
    } catch (e: Exception) {
        MicResult(false, 0.0, e.message ?: "Mikrofon hatası")
    } finally {
        runCatching {
            recorder?.stop()
            recorder?.release()
        }
    }
}

private suspend fun runSpeakerLoopbackTest(hasMicPerm: Boolean): LoopbackResult {
    if (!hasMicPerm) {
        return LoopbackResult(false, 0.0, 0.0, "Otomatik hoparlör doğrulaması için mikrofon izni gerekli.")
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

        // 1) 400ms ortam taban gurultusu olcumu
        val baseList = mutableListOf<Double>()
        val t0 = System.currentTimeMillis()
        while (currentCoroutineContext().isActive && System.currentTimeMillis() - t0 < 400L) {
            val r = recorder.read(buf, 0, buf.size)
            if (r > 0) baseList.add(computeRms(buf, r))
        }
        val baseline = if (baseList.isEmpty()) 0.0 else baseList.average()

        // 2) 1.2sn Sol (1000Hz) + Sag (1400Hz) ton cal
        val durSec = 1.2
        val totalFrames = (sampleRate * durSec).toInt()
        val pcm = ShortArray(totalFrames * 2)
        for (i in 0 until totalFrames) {
            val freq = if (i < totalFrames / 2) 1000.0 else 1400.0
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
            note = if (passed) "OK" else "Hoparlör tonu mikrofondan yeterince algılanmadı (Taban: ${baseline.toInt()}, Ton: ${tonePeak.toInt()}). Medya sesini açıp tekrar deneyin."
        )
    } catch (e: Exception) {
        LoopbackResult(false, 0.0, 0.0, e.message ?: "Hoparlör test hatası")
    } finally {
        runCatching { track?.stop(); track?.release() }
        runCatching { recorder?.stop(); recorder?.release() }
    }
}

private suspend fun runAccelerometerVerifiedVibration(context: Context): VibCheckResult {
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
        val effect = VibrationEffect.createOneShot(450L, VibrationEffect.DEFAULT_AMPLITUDE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator.vibrate(effect)
        } else {
            @Suppress("DEPRECATION")
            val vib = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            vib.vibrate(effect)
        }
        delay(550L)
    } finally {
        if (acc != null) sm.unregisterListener(listener)
    }

    val passed = vibMax >= 0.30f || (baseMax > 0f && vibMax > baseMax * 1.5f)
    return VibCheckResult(passed, baseMax, vibMax)
}
