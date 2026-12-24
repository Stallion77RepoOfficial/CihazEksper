package com.cihazeksper.app.ui.screens

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.CancellationSignal
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.cihazeksper.app.ui.components.*
import com.cihazeksper.app.ui.theme.LocalSemanticColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private data class BiometricCapabilityState(
    val hasFingerprint: Boolean,
    val hasFace: Boolean,
    val canPrompt: Boolean,
    val enrollLabel: String
)

private data class CameraItemInfo(
    val id: String,
    val facingLabel: String,
    val megapixels: String,
    val aperture: String,
    val hasFlash: Boolean
)

private fun inspectBiometrics(context: Context): BiometricCapabilityState {
    val pm = context.packageManager
    val hasFp = pm.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
    val hasFace = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && pm.hasSystemFeature(PackageManager.FEATURE_FACE)

    if (!hasFp && !hasFace) {
        return BiometricCapabilityState(false, false, false, "Biyometrik donanım yok")
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val bm = context.getSystemService(BiometricManager::class.java)
        val res = runCatching {
            bm?.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK)
        }.getOrNull()
        return when (res) {
            BiometricManager.BIOMETRIC_SUCCESS ->
                BiometricCapabilityState(hasFp, hasFace, true, "Hazır")
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
                BiometricCapabilityState(hasFp, hasFace, false, "Kayıtlı biyometri yok")
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE ->
                BiometricCapabilityState(hasFp, hasFace, false, "Donanım meşgul")
            else ->
                BiometricCapabilityState(hasFp, hasFace, false, "Desteklenmiyor")
        }
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val bm = context.getSystemService(BiometricManager::class.java)
        @Suppress("DEPRECATION")
        val res = runCatching { bm?.canAuthenticate() }.getOrNull()
        return when (res) {
            BiometricManager.BIOMETRIC_SUCCESS ->
                BiometricCapabilityState(hasFp, hasFace, true, "Hazır")
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
                BiometricCapabilityState(hasFp, hasFace, false, "Kayıtlı biyometri yok")
            else ->
                BiometricCapabilityState(hasFp, hasFace, false, "Kullanılamıyor")
        }
    }

    return BiometricCapabilityState(hasFp, hasFace, Build.VERSION.SDK_INT >= Build.VERSION_CODES.P, "Hazır")
}

private fun inspectCameraModules(context: Context): Pair<List<CameraItemInfo>, String?> {
    return runCatching {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val list = mutableListOf<CameraItemInfo>()
        var backIdx = 0
        var frontIdx = 0
        for (id in cm.cameraIdList) {
            val ch = cm.getCameraCharacteristics(id)
            val facing = ch.get(CameraCharacteristics.LENS_FACING)
            val facingStr = when (facing) {
                CameraCharacteristics.LENS_FACING_BACK -> {
                    backIdx++
                    if (backIdx == 1) "Arka Ana" else "Arka #$backIdx"
                }
                CameraCharacteristics.LENS_FACING_FRONT -> {
                    frontIdx++
                    if (frontIdx == 1) "Ön Kamera" else "Ön #$frontIdx"
                }
                else -> "Harici #$id"
            }
            val px = ch.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)
            val mp = if (px != null && px.width > 0 && px.height > 0) {
                String.format(Locale.US, "%.1f MP", (px.width.toLong() * px.height.toLong()) / 1_000_000.0)
            } else "-"
            val ap = ch.get(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES)?.firstOrNull()
            val apStr = if (ap != null && ap > 0f) String.format(Locale.US, "f/%.1f", ap) else "-"
            val flash = ch.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            list += CameraItemInfo(id, facingStr, mp, apStr, flash)
        }
        list to null
    }.getOrElse { ex ->
        emptyList<CameraItemInfo>() to (ex.localizedMessage ?: "Kamera servisine erişilemedi")
    }
}

@Composable
fun BiometricCameraKeysScreen(
    volumeUpVerified: Boolean,
    volumeDownVerified: Boolean,
    onResetKeys: () -> Unit,
    onBack: () -> Unit,
    onResultRecorded: (TestResult) -> Unit,
    onNextInFlow: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
    val scope = rememberCoroutineScope()

    var bioCap by remember { mutableStateOf(inspectBiometrics(context)) }
    var bioStatus by rememberSaveable { mutableStateOf(TestStatus.PENDING.name) }
    var bioNote by rememberSaveable { mutableStateOf("") }
    var activeCancelSignal by remember { mutableStateOf<CancellationSignal?>(null) }

    var cameras by remember { mutableStateOf<List<CameraItemInfo>>(emptyList()) }
    var camError by remember { mutableStateOf<String?>(null) }
    var flashDurationMs by rememberSaveable { mutableLongStateOf(1000L) }
    var flashRunning by remember { mutableStateOf(false) }
    var camStatus by rememberSaveable { mutableStateOf(TestStatus.PENDING.name) }
    var camNote by rememberSaveable { mutableStateOf("") }

    var keysRecorded by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        bioCap = inspectBiometrics(context)
        val (list, err) = withContext(Dispatchers.IO) { inspectCameraModules(context) }
        cameras = list
        camError = err
    }

    LaunchedEffect(volumeUpVerified, volumeDownVerified) {
        if (volumeUpVerified && volumeDownVerified && !keysRecorded) {
            keysRecorded = true
            onResultRecorded(
                TestResult(
                    category = TestCategory.BIOMETRIC,
                    testName = "Fiziksel Ses Tuşları",
                    status = TestStatus.PASS,
                    measuredValue = "Ses Açma ve Ses Kısma algılandı"
                )
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose { runCatching { activeCancelSignal?.cancel() } }
    }

    fun launchBiometricTest() {
        bioCap = inspectBiometrics(context)
        if (!bioCap.hasFingerprint && !bioCap.hasFace) {
            bioNote = "Biyometrik donanım yok."
            return
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            bioStatus = TestStatus.WARN.name
            bioNote = "Android 9 ve üzeri gerekir."
            return
        }
        if (!bioCap.canPrompt) {
            bioStatus = TestStatus.WARN.name
            bioNote = bioCap.enrollLabel
            onResultRecorded(
                TestResult(
                    category = TestCategory.BIOMETRIC,
                    testName = "Biyometrik Sensör",
                    status = TestStatus.WARN,
                    measuredValue = bioCap.enrollLabel
                )
            )
            return
        }

        val signal = CancellationSignal()
        activeCancelSignal = signal
        val executor = ContextCompat.getMainExecutor(context)
        val promptStartMs = System.currentTimeMillis()

        val builder = BiometricPrompt.Builder(context)
            .setTitle("Biyometrik Doğrulama")
            .setSubtitle("Parmak izi veya yüz tanıma")
            .setNegativeButton("İptal", executor) { _, _ ->
                if (bioStatus != TestStatus.PASS.name) {
                    bioNote = "İptal edildi"
                }
            }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK
            )
        }
        val prompt = builder.build()

        runCatching {
            prompt.authenticate(
                signal,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        val elapsedMs = (System.currentTimeMillis() - promptStartMs).coerceAtLeast(100L)
                        val elapsedSec = elapsedMs / 1000.0
                        bioStatus = TestStatus.PASS.name
                        bioNote = String.format(Locale.US, "Doğrulandı, %.1f sn", elapsedSec)
                        onResultRecorded(
                            TestResult(
                                category = TestCategory.BIOMETRIC,
                                testName = "Biyometrik Sensör",
                                status = TestStatus.PASS,
                                measuredValue = String.format(Locale.US, "Canlı doğrulama, %.1f sn", elapsedSec),
                                durationMs = elapsedMs
                            )
                        )
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        val cancelled = errorCode == BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED ||
                            errorCode == BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                        if (cancelled) {
                            if (bioStatus != TestStatus.PASS.name) {
                                bioNote = "İptal edildi"
                            }
                            return
                        }
                        bioStatus = TestStatus.FAIL.name
                        bioNote = errString?.toString().orEmpty().ifBlank { "Doğrulama başarısız" }
                        onResultRecorded(
                            TestResult(
                                category = TestCategory.BIOMETRIC,
                                testName = "Biyometrik Sensör",
                                status = TestStatus.FAIL,
                                measuredValue = bioNote
                            )
                        )
                    }

                    override fun onAuthenticationFailed() {
                        bioNote = "Eşleşmedi, tekrar deneyin"
                    }
                }
            )
        }.onFailure { ex ->
            bioStatus = TestStatus.FAIL.name
            bioNote = ex.localizedMessage ?: "Biyometrik ekran açılamadı"
        }
    }

    fun runCameraFlashTest() {
        if (flashRunning) return
        scope.launch {
            flashRunning = true
            val t0 = System.currentTimeMillis()
            val (list, err) = withContext(Dispatchers.IO) { inspectCameraModules(context) }
            cameras = list
            camError = err

            val flashCam = list.firstOrNull { it.hasFlash }
            var flashOk = false
            var flashSummary = "Flaş yok"

            if (flashCam != null) {
                val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
                val res = runCatching {
                    cm.setTorchMode(flashCam.id, true)
                    delay(flashDurationMs)
                    cm.setTorchMode(flashCam.id, false)
                    true
                }
                if (res.isFailure) {
                    runCatching { cm.setTorchMode(flashCam.id, false) }
                    flashSummary = "Flaş açılamadı"
                } else {
                    flashOk = true
                    flashSummary = "Flaş ${flashDurationMs} ms"
                }
            }

            val st = when {
                err != null || list.isEmpty() -> TestStatus.FAIL
                flashCam != null && !flashOk -> TestStatus.WARN
                else -> TestStatus.PASS
            }
            camStatus = st.name
            camNote = "${list.size} sensör, $flashSummary"
            onResultRecorded(
                TestResult(
                    category = TestCategory.CAMERA,
                    testName = "Kamera ve Flaş",
                    status = st,
                    measuredValue = camNote,
                    durationMs = System.currentTimeMillis() - t0
                )
            )
            flashRunning = false
        }
    }

    val bioSt = TestStatus.valueOf(bioStatus)
    val camSt = TestStatus.valueOf(camStatus)
    val keysSt = when {
        volumeUpVerified && volumeDownVerified -> TestStatus.PASS
        volumeUpVerified || volumeDownVerified -> TestStatus.WARN
        else -> TestStatus.PENDING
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
                title = "Biyometrik, Kamera ve Tuşlar",
                onBack = onBack
            )

            // 1) Biyometrik
            FlatCard(borderColor = if (bioSt != TestStatus.PENDING) statusColorClean(bioSt) else null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Biyometrik Sensörler", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                    StatusTag(
                        label = if (!bioCap.hasFingerprint && !bioCap.hasFace) "Yok" else bioSt.label,
                        color = if (!bioCap.hasFingerprint && !bioCap.hasFace) cs.onSurfaceVariant else statusColorClean(bioSt)
                    )
                }
                val fpLabel = if (!bioCap.hasFingerprint) "Yok" else bioSt.label
                val faceLabel = if (!bioCap.hasFace) "Yok" else bioSt.label
                KeyValueRow("Parmak İzi", fpLabel, if (!bioCap.hasFingerprint) cs.onSurfaceVariant else statusColorClean(bioSt))
                KeyValueRow("Yüz Tanıma", faceLabel, if (!bioCap.hasFace) cs.onSurfaceVariant else statusColorClean(bioSt))
                if (bioNote.isNotBlank()) {
                    Text(bioNote, color = statusColorClean(bioSt), style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = { launchBiometricTest() },
                    enabled = bioCap.hasFingerprint || bioCap.hasFace,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text("Doğrulamayı Başlat")
                }
            }

            // 2) Kamera ve Flas
            FlatCard(borderColor = if (camSt != TestStatus.PENDING) statusColorClean(camSt) else null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Kamera ve Flaş", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                    StatusTag(camSt.label, statusColorClean(camSt))
                }
                if (camError != null) {
                    Text(camError!!, color = sem.fail, style = MaterialTheme.typography.bodySmall)
                } else if (cameras.isEmpty()) {
                    Text("Sensörler okunuyor", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                } else {
                    cameras.forEach { cam ->
                        KeyValueRow(
                            cam.facingLabel,
                            "${cam.megapixels}, ${cam.aperture}" + if (cam.hasFlash) ", Flaş" else "",
                            mono = true
                        )
                    }
                }

                OptionRow(
                    label = "Flaş Süresi",
                    options = listOf(500L to "500 ms", 1000L to "1 sn", 2000L to "2 sn"),
                    selected = flashDurationMs,
                    enabled = !flashRunning,
                    onSelect = { flashDurationMs = it }
                )

                if (camNote.isNotBlank()) {
                    Text(camNote, color = statusColorClean(camSt), style = MaterialTheme.typography.bodySmall)
                }

                Button(
                    onClick = { runCameraFlashTest() },
                    enabled = !flashRunning,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text(if (flashRunning) "Flaş Çalıştırılıyor" else "Kamera ve Flaşı Test Et")
                }
            }

            // 3) Fiziksel Ses Tuslari
            FlatCard(borderColor = if (keysSt == TestStatus.PASS) sem.pass else null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Fiziksel Ses Tuşları", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                    StatusTag(keysSt.label, statusColorClean(keysSt))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KeyStateBox("Ses Açma", volumeUpVerified, Modifier.weight(1f))
                    KeyStateBox("Ses Kısma", volumeDownVerified, Modifier.weight(1f))
                }
                if (volumeUpVerified || volumeDownVerified) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = {
                            keysRecorded = false
                            onResetKeys()
                        }) {
                            Text("Sıfırla")
                        }
                    }
                }
            }

            if (onNextInFlow != null) {
                OutlinedButton(
                    onClick = onNextInFlow,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text("Sonraki: Bağlantılar")
                }
            }
        }
    }
}

@Composable
private fun KeyStateBox(label: String, pressed: Boolean, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
    Surface(
        color = if (pressed) sem.passContainer.copy(alpha = 0.55f) else cs.surfaceContainerHigh,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (pressed) sem.pass else cs.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
            Text(
                text = if (pressed) "Geçti" else "Basın",
                color = if (pressed) sem.pass else cs.onSurfaceVariant,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
