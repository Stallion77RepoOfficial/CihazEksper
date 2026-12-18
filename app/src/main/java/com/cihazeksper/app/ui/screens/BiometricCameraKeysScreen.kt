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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.cihazeksper.app.data.model.TestCategory
import com.cihazeksper.app.data.model.TestResult
import com.cihazeksper.app.data.model.TestStatus
import com.cihazeksper.app.ui.components.*
import com.cihazeksper.app.ui.theme.*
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
                BiometricCapabilityState(hasFp, hasFace, false, "Ayarlarda kayıtlı biyometri yok")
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
                BiometricCapabilityState(hasFp, hasFace, false, "Ayarlarda kayıtlı biyometri yok")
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
        onDispose {
            runCatching { activeCancelSignal?.cancel() }
        }
    }

    fun launchBiometricTest() {
        bioCap = inspectBiometrics(context)
        if (!bioCap.hasFingerprint && !bioCap.hasFace) {
            bioNote = "Bu cihazda biyometrik sensör yok."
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
            .setSubtitle("Parmak izi veya yüz tanıma sensörünü doğrulayın")
            .setNegativeButton("İptal", executor) { _, _ ->
                bioStatus = TestStatus.WARN.name
                bioNote = "Doğrulama iptal edildi"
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
                        bioNote = String.format(Locale.US, "Canlı eşleşme doğrulandı, %.1f sn", elapsedSec)
                        onResultRecorded(
                            TestResult(
                                category = TestCategory.BIOMETRIC,
                                testName = "Biyometrik Sensör",
                                status = TestStatus.PASS,
                                measuredValue = String.format(Locale.US, "Canlı doğrulama başarılı, %.1f sn", elapsedSec),
                                durationMs = elapsedMs
                            )
                        )
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        val cancelled = errorCode == BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED ||
                            errorCode == BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                        val st = if (cancelled) TestStatus.WARN else TestStatus.FAIL
                        bioStatus = st.name
                        bioNote = errString?.toString().orEmpty().ifBlank { "Doğrulama tamamlanamadı" }
                        onResultRecorded(
                            TestResult(
                                category = TestCategory.BIOMETRIC,
                                testName = "Biyometrik Sensör",
                                status = st,
                                measuredValue = bioNote
                            )
                        )
                    }

                    override fun onAuthenticationFailed() {
                        bioNote = "Eşleşme başarısız, tekrar deneyin"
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
            var flashSummary = "Flaş donanımı yok"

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
                    flashSummary = "Flaş açılamadı (${res.exceptionOrNull()?.localizedMessage ?: "meşgul"})"
                } else {
                    flashOk = true
                    flashSummary = "Flaş ${flashDurationMs} ms çalıştırıldı"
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
                title = "Biyometrik, Kamera ve Tuşlar",
                subtitle = "Parmak izi, yüz tanıma, kamera ve ses tuşları",
                onBack = onBack
            )

            // 1) Biyometrik
            FlatCard(borderColor = if (bioSt != TestStatus.PENDING) statusColorClean(bioSt) else CardBorder) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Biyometrik Sensörler", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    StatusTag(
                        label = if (!bioCap.hasFingerprint && !bioCap.hasFace) "Yok" else bioSt.label,
                        color = if (!bioCap.hasFingerprint && !bioCap.hasFace) TextMuted else statusColorClean(bioSt)
                    )
                }
                val fpLabel = when {
                    !bioCap.hasFingerprint -> "Yok"
                    bioSt == TestStatus.PASS -> "Geçti"
                    bioSt == TestStatus.FAIL -> "Kaldı"
                    bioSt == TestStatus.WARN -> "Uyarı"
                    else -> "Bekliyor"
                }
                val fpColor = when {
                    !bioCap.hasFingerprint -> TextMuted
                    bioSt != TestStatus.PENDING -> statusColorClean(bioSt)
                    else -> TextMuted
                }
                val faceLabel = when {
                    !bioCap.hasFace -> "Yok"
                    bioSt == TestStatus.PASS -> "Geçti"
                    bioSt == TestStatus.FAIL -> "Kaldı"
                    bioSt == TestStatus.WARN -> "Uyarı"
                    else -> "Bekliyor"
                }
                val faceColor = when {
                    !bioCap.hasFace -> TextMuted
                    bioSt != TestStatus.PENDING -> statusColorClean(bioSt)
                    else -> TextMuted
                }
                KeyValueRow("Parmak İzi", fpLabel, fpColor)
                KeyValueRow("Yüz Tanıma", faceLabel, faceColor)
                if (bioNote.isNotBlank()) {
                    Text(bioNote, color = statusColorClean(bioSt), fontSize = 12.sp)
                }
                Button(
                    onClick = { launchBiometricTest() },
                    enabled = bioCap.hasFingerprint || bioCap.hasFace,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().height(42.dp)
                ) {
                    Text("Doğrulamayı Başlat", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }

            // 2) Kamera ve Flas
            FlatCard(borderColor = if (camSt != TestStatus.PENDING) statusColorClean(camSt) else CardBorder) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Kamera ve Flaş", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    StatusTag(camSt.label, statusColorClean(camSt))
                }
                if (camError != null) {
                    Text(camError!!, color = AccentRed, fontSize = 12.sp)
                } else if (cameras.isEmpty()) {
                    Text("Kamera sensörleri okunuyor", color = TextMuted, fontSize = 12.sp)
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
                    label = "Flaş Test Süresi",
                    options = listOf(500L to "500 ms", 1000L to "1 sn", 2000L to "2 sn"),
                    selected = flashDurationMs,
                    enabled = !flashRunning,
                    onSelect = { flashDurationMs = it }
                )

                if (camNote.isNotBlank()) {
                    Text(camNote, color = statusColorClean(camSt), fontSize = 12.sp)
                }

                Button(
                    onClick = { runCameraFlashTest() },
                    enabled = !flashRunning,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().height(42.dp)
                ) {
                    Text(
                        if (flashRunning) "Flaş Çalıştırılıyor" else "Kamera ve Flaşı Test Et",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
            }

            // 3) Fiziksel Ses Tuslari
            FlatCard(borderColor = if (keysSt == TestStatus.PASS) AccentGreen else CardBorder) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Fiziksel Ses Tuşları", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    StatusTag(keysSt.label, statusColorClean(keysSt))
                }
                Text("Cihazın yanındaki Ses Açma ve Ses Kısma tuşlarına basın.", color = TextMuted, fontSize = 12.sp)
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
                            Text("Sıfırla", color = TextMuted, fontSize = 12.sp)
                        }
                    }
                }
            }

            if (onNextInFlow != null) {
                OutlinedButton(
                    onClick = onNextInFlow,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Text("Sonraki Test: Bağlantılar", color = TextPrimary, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun KeyStateBox(label: String, pressed: Boolean, modifier: Modifier = Modifier) {
    Surface(
        color = if (pressed) AccentGreen.copy(alpha = 0.14f) else SurfaceElevated,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (pressed) AccentGreen else CardBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(
                if (pressed) "Geçti" else "Bekliyor",
                color = if (pressed) AccentGreen else TextMuted,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
