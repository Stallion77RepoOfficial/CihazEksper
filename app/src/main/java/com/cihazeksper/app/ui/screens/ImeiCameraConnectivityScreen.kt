package com.cihazeksper.app.ui.screens

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cihazeksper.app.data.model.TestCategory
import com.cihazeksper.app.data.model.TestResult
import com.cihazeksper.app.data.model.TestStatus
import com.cihazeksper.app.hardware.DeviceInfoProvider
import com.cihazeksper.app.hardware.ImeiValidationResult
import com.cihazeksper.app.hardware.ImeiValidator
import com.cihazeksper.app.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private data class CameraHardwareInfo(
    val totalCameras: Int,
    val backCount: Int,
    val frontCount: Int,
    val backCameraIdWithFlash: String?,
    val summary: String,
    val error: String? = null
)

private data class ConnectivityHardwareInfo(
    val hasWifi: Boolean,
    val hasBluetooth: Boolean,
    val hasNfc: Boolean,
    val isOnline: Boolean,
    val networkLabel: String
)

private fun inspectCameras(context: Context): CameraHardwareInfo {
    return runCatching {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val ids = cm.cameraIdList
        var back = 0
        var front = 0
        var flashCamId: String? = null
        val details = mutableListOf<String>()

        for (id in ids) {
            val chars = cm.getCameraCharacteristics(id)
            val facing = chars.get(CameraCharacteristics.LENS_FACING)
            val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            val pxSize = chars.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)
            val mpStr = if (pxSize != null && pxSize.width > 0 && pxSize.height > 0) {
                val mp = (pxSize.width.toLong() * pxSize.height.toLong()) / 1_000_000.0
                String.format(Locale.US, "%.1f MP", mp)
            } else {
                "Sensör OK"
            }
            when (facing) {
                CameraCharacteristics.LENS_FACING_BACK -> {
                    back++
                    if (hasFlash && flashCamId == null) flashCamId = id
                    if (back == 1) details.add("Arka: $mpStr")
                }
                CameraCharacteristics.LENS_FACING_FRONT -> {
                    front++
                    if (front == 1) details.add("Ön: $mpStr")
                }
            }
        }
        val flashText = if (flashCamId != null) "Flaş Var" else "Flaş Yok"
        CameraHardwareInfo(
            totalCameras = ids.size,
            backCount = back,
            frontCount = front,
            backCameraIdWithFlash = flashCamId,
            summary = "${ids.size} kamera (${back} Arka, ${front} Ön • ${details.joinToString(", ")} • $flashText)"
        )
    }.getOrElse { e ->
        CameraHardwareInfo(
            totalCameras = 0,
            backCount = 0,
            frontCount = 0,
            backCameraIdWithFlash = null,
            summary = "Kamera servisi okunamadı",
            error = e.message ?: "CameraManager erişim hatası"
        )
    }
}

private fun inspectConnectivity(context: Context): ConnectivityHardwareInfo {
    val pm = context.packageManager
    val (online, netLabel) = DeviceInfoProvider.readNetworkStatus(context)
    return ConnectivityHardwareInfo(
        hasWifi = pm.hasSystemFeature(PackageManager.FEATURE_WIFI),
        hasBluetooth = pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH),
        hasNfc = pm.hasSystemFeature(PackageManager.FEATURE_NFC),
        isOnline = online,
        networkLabel = netLabel
    )
}

@Composable
fun ImeiCameraConnectivityScreen(
    onBack: () -> Unit,
    onResultRecorded: (TestResult) -> Unit,
    onImeiStatusUpdated: (String) -> Unit,
    onNextInFlow: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var imeiInput by rememberSaveable { mutableStateOf("") }
    var imeiValidation by remember { mutableStateOf<ImeiValidationResult?>(null) }
    var offlineNotice by rememberSaveable { mutableStateOf<String?>(null) }

    var cameraInfo by remember { mutableStateOf<CameraHardwareInfo?>(null) }
    var connInfo by remember { mutableStateOf(inspectConnectivity(context)) }
    var flashTesting by remember { mutableStateOf(false) }
    var flashResultText by rememberSaveable { mutableStateOf<String?>(null) }
    var cameraVerified by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        cameraInfo = withContext(Dispatchers.IO) { inspectCameras(context) }
        connInfo = inspectConnectivity(context)
    }

    fun runImeiValidation() {
        val result = ImeiValidator.validate(imeiInput)
        imeiValidation = result
        offlineNotice = null
        val status = if (result.isValid) TestStatus.PASS else TestStatus.FAIL
        val shortStatus = if (result.isValid) {
            "Luhn Geçti (TAC ${result.tac})"
        } else {
            "Geçersiz IMEI"
        }
        onImeiStatusUpdated(shortStatus)
        onResultRecorded(
            TestResult(
                category = TestCategory.IMEI,
                testName = "IMEI Luhn Doğrulama (Offline)",
                status = status,
                measuredValue = result.message
            )
        )
    }

    fun openDialerUssd() {
        offlineNotice = null
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:*%2306%23"))
        runCatching { context.startActivity(intent) }.onFailure {
            offlineNotice = "Bu cihazda telefon arama uygulaması bulunamadı. Ayarlar > Telefon Hakkında bölümünden 15 haneli IMEI'yi kopyalayabilirsiniz."
        }
    }

    fun openBtkQuery() {
        connInfo = inspectConnectivity(context)
        if (!connInfo.isOnline) {
            offlineNotice = "İnternet bağlantısı yok (Offline mod). Luhn matematiksel doğrulaması tamamen çevrimdışı çalışır; BTK e-Devlet kayıt sorgusu için internet bağlantısı sağlandığında tekrar deneyin."
            return
        }
        offlineNotice = null
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.turkiye.gov.tr/imei-sorgulama"))
        runCatching { context.startActivity(intent) }.onFailure {
            offlineNotice = "Tarayıcı açılamadı — lütfen manuel olarak turkiye.gov.tr/imei-sorgulama adresini açın."
        }
    }

    fun runCameraAndFlashTest() {
        if (flashTesting) return
        scope.launch {
            flashTesting = true
            val t0 = System.currentTimeMillis()
            val cam = withContext(Dispatchers.IO) { inspectCameras(context) }
            cameraInfo = cam
            connInfo = inspectConnectivity(context)

            var flashMsg = "Flaş donanımı yok"
            var flashOk = false
            val camId = cam.backCameraIdWithFlash
            if (camId != null) {
                val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
                val pulse = runCatching {
                    cm.setTorchMode(camId, true)
                    delay(550)
                    cm.setTorchMode(camId, false)
                    true
                }.onFailure {
                    runCatching { cm.setTorchMode(camId, false) }
                }
                if (pulse.isSuccess) {
                    flashOk = true
                    flashMsg = "Arka Flaş 550 ms açılıp kapatıldı (OK)"
                } else {
                    flashMsg = "Flaş erişilemedi: ${pulse.exceptionOrNull()?.localizedMessage ?: "Donanım meşgul/desteklenmiyor"}"
                }
            }

            flashResultText = flashMsg
            cameraVerified = true

            val finalStatus = when {
                cam.error != null || cam.totalCameras == 0 -> TestStatus.FAIL
                cam.backCount > 0 && cam.frontCount > 0 && (flashOk || camId == null) -> TestStatus.PASS
                else -> TestStatus.WARN
            }
            val netSummary = "Wi-Fi:${if (connInfo.hasWifi) "Var" else "Yok"}, BT:${if (connInfo.hasBluetooth) "Var" else "Yok"}, NFC:${if (connInfo.hasNfc) "Var" else "Yok"} (${connInfo.networkLabel})"
            onResultRecorded(
                TestResult(
                    category = TestCategory.CAMERA,
                    testName = "Kamera, Flaş & Bağlantı Donanımı",
                    status = finalStatus,
                    measuredValue = "${cam.summary} • $flashMsg • $netSummary",
                    durationMs = System.currentTimeMillis() - t0
                )
            )
            flashTesting = false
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
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = TextPrimary)
                }
                Column {
                    Text("IMEI, Kamera & Bağlantı", color = TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text("Yerel Luhn kontrolü, BTK, Camera2/Flaş ve Wi-Fi/BT/NFC", color = TextMuted, fontSize = 12.sp)
                }
            }

            // ===== 1. IMEI DOGRULAMA KARTI =====
            Card(
                colors = CardDefaults.cardColors(containerColor = CardBg),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = AccentBlue)
                        Text("1. IMEI Luhn & BTK Kontrolü", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "Android 10+ güvenlik politikası gereği uygulamalar IMEI'yi otomatik okuyamaz. *#06# ile görünen 15 haneli IMEI'yi aşağıya girerek çevrimdışı Luhn kontrolü yapın.",
                        color = TextMuted,
                        fontSize = 11.5.sp
                    )

                    OutlinedTextField(
                        value = imeiInput,
                        onValueChange = { raw ->
                            if (raw.length <= 20) imeiInput = raw
                        },
                        label = { Text("15 Haneli IMEI Numarası", color = TextMuted) },
                        placeholder = { Text("Örn: 490154203237518", color = TextMuted.copy(alpha = 0.6f)) },
                        supportingText = {
                            val digits = imeiInput.count { it.isDigit() }
                            Text("$digits / 15 rakam", color = if (digits == 15) AccentGreen else TextMuted, fontSize = 11.sp)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = AccentBlue,
                            unfocusedBorderColor = CardBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { runImeiValidation() },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Luhn Doğrula (Offline)", color = NavyBg, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                        OutlinedButton(
                            onClick = { openDialerUssd() },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Dialpad, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("*#06#", color = AccentBlue, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                    }

                    OutlinedButton(
                        onClick = { openBtkQuery() },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (connInfo.isOnline) "BTK e-Devlet IMEI Sorgulama (Online)" else "BTK e-Devlet Sorgula (Çevrimdışı — Ağ Gerekir)",
                            color = if (connInfo.isOnline) AccentGreen else AccentAmber,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                    }

                    imeiValidation?.let { res ->
                        val c = if (res.isValid) AccentGreen else AccentRed
                        Surface(
                            color = c.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = res.message,
                                color = c,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    offlineNotice?.let { msg ->
                        Surface(
                            color = AccentAmber.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = msg,
                                color = AccentAmber,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            // ===== 2. KAMERA & FLAS KARTI =====
            Card(
                colors = CardDefaults.cardColors(containerColor = CardBg),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, tint = AccentBlue)
                        Text("2. Kamera & Flaş Donanımı (Camera2)", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    val cam = cameraInfo
                    Text(
                        text = cam?.summary ?: "Kamera modülleri taranıyor...",
                        color = if (cam?.error != null) AccentRed else TextPrimary,
                        fontSize = 12.5.sp
                    )
                    flashResultText?.let {
                        Text(it, color = AccentGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = { runCameraAndFlashTest() },
                        enabled = !flashTesting,
                        colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.FlashOn, contentDescription = null, tint = NavyBg, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (flashTesting) "Flaş & Kamera Test Ediliyor..." else if (cameraVerified) "Kamera & Flaş Testini Tekrarla" else "Kamera & Flaş Otomatik Test Et",
                            color = NavyBg,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // ===== 3. BAGLANTI DONANIMI KARTI =====
            Card(
                colors = CardDefaults.cardColors(containerColor = CardBg),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Wifi, contentDescription = null, tint = AccentBlue)
                        Text("3. Bağlantı & Ağ Donanımı (Offline Güvenli)", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    ConnRow("Aktif Ağ Durumu", connInfo.networkLabel, if (connInfo.isOnline) AccentGreen else AccentAmber)
                    ConnRow("Wi-Fi Donanımı", if (connInfo.hasWifi) "Destekleniyor ✓" else "Yok", if (connInfo.hasWifi) AccentGreen else AccentRed)
                    ConnRow("Bluetooth Donanımı", if (connInfo.hasBluetooth) "Destekleniyor ✓" else "Yok", if (connInfo.hasBluetooth) AccentGreen else AccentRed)
                    ConnRow("NFC Modülü", if (connInfo.hasNfc) "Destekleniyor ✓" else "Desteklenmiyor", if (connInfo.hasNfc) AccentGreen else TextMuted)
                }
            }

            if (onNextInFlow != null) {
                Button(
                    onClick = onNextInFlow,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Sonraki Adım: 0–100 Ekspertiz Raporu →", color = NavyBg, fontWeight = FontWeight.Bold)
                }
            } else {
                OutlinedButton(
                    onClick = onBack,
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
private fun ConnRow(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = TextMuted, fontSize = 12.5.sp)
        Text(value, color = valueColor, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
    }
}
