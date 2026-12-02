package com.cihazeksper.app.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.*
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun AudioVibrationTestScreen(
    onBack: () -> Unit,
    onResultRecorded: (TestResult) -> Unit,
    onNextInFlow: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var speakerStatus by remember { mutableStateOf(TestStatus.PENDING) }
    var vibrationStatus by remember { mutableStateOf(TestStatus.PENDING) }
    var micStatus by remember { mutableStateOf(TestStatus.PENDING) }

    var playingLabel by remember { mutableStateOf<String?>(null) }
    var activeTrack by remember { mutableStateOf<AudioTrack?>(null) }

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var micDeniedMessage by remember { mutableStateOf<String?>(null) }
    var isMicListening by remember { mutableStateOf(false) }
    var micLevelNorm by remember { mutableStateOf(0f) }
    var peakLevelNorm by remember { mutableStateOf(0f) }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            micDeniedMessage = null
            isMicListening = true
        } else {
            micDeniedMessage = "Mikrofon izni reddedildi. Test için ayarlardan izin verilebilir (uygulama çökmeden devam eder)."
            micStatus = TestStatus.WARN
        }
    }

    fun stopTone() {
        runCatching {
            activeTrack?.stop()
            activeTrack?.release()
        }
        activeTrack = null
        playingLabel = null
    }

    fun playTone(freqHz: Double, leftGain: Float, rightGain: Float, label: String) {
        stopTone()
        playingLabel = label
        scope.launch(Dispatchers.Default) {
            val sampleRate = 44100
            val durationSec = 1.2
            val numSamples = (sampleRate * durationSec).toInt()
            val pcm = ShortArray(numSamples * 2) // Stereo
            for (i in 0 until numSamples) {
                val sample = (sin(2.0 * PI * i * freqHz / sampleRate) * 24000).toInt().toShort()
                pcm[i * 2] = (sample * leftGain).toInt().toShort()
                pcm[i * 2 + 1] = (sample * rightGain).toInt().toShort()
            }
            val track = AudioTrack.Builder()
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
            try {
                activeTrack = track
                track.write(pcm, 0, pcm.size)
                track.play()
                kotlinx.coroutines.delay((durationSec * 1000).toLong() + 100L)
            } finally {
                runCatching {
                    track.stop()
                    track.release()
                }
                if (activeTrack == track) {
                    activeTrack = null
                    playingLabel = null
                }
            }
        }
    }

    // Canli Mikrofon Dinleme (izin verildiyse)
    LaunchedEffect(isMicListening, hasMicPermission) {
        if (!isMicListening || !hasMicPermission) return@LaunchedEffect
        val sampleRate = 8000
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(1024)
        var recorder: AudioRecord? = null
        try {
            recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf
            )
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                isMicListening = false
                return@LaunchedEffect
            }
            recorder.startRecording()
            val buf = ShortArray(minBuf)
            while (isActive && isMicListening) {
                val read = recorder.read(buf, 0, buf.size)
                if (read > 0) {
                    var maxAmp = 0
                    for (i in 0 until read) {
                        val v = abs(buf[i].toInt())
                        if (v > maxAmp) maxAmp = v
                    }
                    val norm = (maxAmp / 16000f).coerceIn(0f, 1f)
                    micLevelNorm = norm
                    if (norm > peakLevelNorm) {
                        peakLevelNorm = norm
                        if (norm >= 0.12f && micStatus == TestStatus.PENDING) {
                            micStatus = TestStatus.PASS
                            onResultRecorded(
                                TestResult(
                                    category = TestCategory.AUDIO,
                                    testName = "Mikrofon Ses Algılama",
                                    status = TestStatus.PASS,
                                    measuredValue = "Tepe seviye: %${(norm * 100).toInt()}"
                                )
                            )
                        }
                    }
                }
            }
        } catch (_: SecurityException) {
            micDeniedMessage = "Mikrofon izni alınamadı."
        } finally {
            runCatching {
                recorder?.stop()
                recorder?.release()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            isMicListening = false
            stopTone()
        }
    }

    Scaffold(containerColor = NavyBg) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = TextPrimary)
                }
                Column {
                    Text("Hoparlör, Mikrofon & Titreşim", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Stereo frekans tonu, canlı mikrofon seviyesi ve motor", color = TextMuted, fontSize = 12.sp)
                }
            }

            // 1) Hoparlor Karti
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.VolumeUp, contentDescription = null, tint = AccentBlue)
                        Text("1. Hoparlör Stereo & Frekans Testi (${speakerStatus.label})", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { playTone(440.0, 1f, 0f, "Sol 440Hz") }, modifier = Modifier.weight(1f)) {
                            Text("Sol", fontSize = 11.sp)
                        }
                        OutlinedButton(onClick = { playTone(880.0, 0f, 1f, "Sağ 880Hz") }, modifier = Modifier.weight(1f)) {
                            Text("Sağ", fontSize = 11.sp)
                        }
                        OutlinedButton(onClick = { playTone(260.0, 1f, 1f, "Bas 260Hz") }, modifier = Modifier.weight(1f)) {
                            Text("Bas", fontSize = 11.sp)
                        }
                    }
                    if (playingLabel != null) {
                        Text("Çalıyor: $playingLabel", color = AccentGreen, fontSize = 11.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                speakerStatus = TestStatus.PASS
                                onResultRecorded(TestResult(category = TestCategory.AUDIO, testName = "Hoparlör (Stereo/Bas)", status = TestStatus.PASS, measuredValue = "Cızırtısız ses doğrulandı"))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                            modifier = Modifier.weight(1f)
                        ) { Text("Ses Net", color = NavyBg, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                        Button(
                            onClick = {
                                speakerStatus = TestStatus.FAIL
                                onResultRecorded(TestResult(category = TestCategory.AUDIO, testName = "Hoparlör (Stereo/Bas)", status = TestStatus.FAIL, measuredValue = "Ses zayıf/cızırtılı"))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentRed),
                            modifier = Modifier.weight(1f)
                        ) { Text("Cızırtı / Yok", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                    }
                }
            }

            // 2) Titresim Karti
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Vibration, contentDescription = null, tint = AccentBlue)
                        Text("2. Titreşim Motoru Testi (${vibrationStatus.label})", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { triggerVibrationPattern(context) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Titret", fontSize = 12.sp) }
                        Button(
                            onClick = {
                                vibrationStatus = TestStatus.PASS
                                onResultRecorded(TestResult(category = TestCategory.AUDIO, testName = "Titreşim Motoru", status = TestStatus.PASS, measuredValue = "3 kademeli patern doğrulandı"))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                            modifier = Modifier.weight(1f)
                        ) { Text("Çalışıyor", color = NavyBg, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                        Button(
                            onClick = {
                                vibrationStatus = TestStatus.FAIL
                                onResultRecorded(TestResult(category = TestCategory.AUDIO, testName = "Titreşim Motoru", status = TestStatus.FAIL, measuredValue = "Titreşim alınmadı"))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentRed),
                            modifier = Modifier.weight(1f)
                        ) { Text("Yok", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                    }
                }
            }

            // 3) Mikrofon Karti
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Mic, contentDescription = null, tint = AccentBlue)
                        Text("3. Mikrofon Canlı Seviye (${micStatus.label})", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    LinearProgressIndicator(
                        progress = { micLevelNorm },
                        color = if (micLevelNorm > 0.12f) AccentGreen else AccentBlue,
                        trackColor = CardBorder,
                        modifier = Modifier.fillMaxWidth().height(10.dp)
                    )
                    if (micDeniedMessage != null) {
                        Text(micDeniedMessage!!, color = AccentAmber, fontSize = 11.sp)
                    } else {
                        Text("Anlık: %${(micLevelNorm * 100).toInt()} | Tepe: %${(peakLevelNorm * 100).toInt()}", color = TextMuted, fontSize = 11.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                if (!hasMicPermission) {
                                    micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                } else {
                                    isMicListening = !isMicListening
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isMicListening) "Dinlemeyi Durdur" else "Mikrofonu Dinle", color = NavyBg, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Button(
                            onClick = {
                                isMicListening = false
                                micStatus = TestStatus.FAIL
                                onResultRecorded(TestResult(category = TestCategory.AUDIO, testName = "Mikrofon Ses Algılama", status = TestStatus.FAIL, measuredValue = "Ses algılanmadı / arızalı"))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentRed),
                            modifier = Modifier.weight(0.7f)
                        ) { Text("Sorunlu", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            if (onNextInFlow != null) {
                Button(
                    onClick = {
                        isMicListening = false
                        stopTone()
                        onNextInFlow()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text("Sonraki Adım: Tüm Donanım Sensörleri →", color = NavyBg, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun triggerVibrationPattern(context: Context) {
    val timings = longArrayOf(0, 140, 90, 260, 90, 140)
    val effect = VibrationEffect.createWaveform(timings, -1)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        vm.defaultVibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION")
        val vib = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        vib.vibrate(effect)
    }
}
