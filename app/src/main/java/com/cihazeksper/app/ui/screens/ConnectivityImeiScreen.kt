package com.cihazeksper.app.ui.screens

import android.Manifest
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.nfc.NfcAdapter
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.telephony.TelephonyManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.cihazeksper.app.data.model.TestCategory
import com.cihazeksper.app.data.model.TestResult
import com.cihazeksper.app.data.model.TestStatus
import com.cihazeksper.app.hardware.DeviceInfoProvider
import com.cihazeksper.app.hardware.ImeiValidationResult
import com.cihazeksper.app.hardware.ImeiValidator
import com.cihazeksper.app.hardware.RootDiagnosticsEngine
import com.cihazeksper.app.ui.components.*
import com.cihazeksper.app.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private data class RadioSnapshot(
    val hasWifi: Boolean,
    val wifiState: String,
    val wifiBands: String,
    val hasCellular: Boolean,
    val simState: String,
    val operatorName: String,
    val hasBluetooth: Boolean,
    val btState: String,
    val hasNfc: Boolean,
    val nfcState: String,
    val hasGpsHw: Boolean,
    val isOnline: Boolean,
    val networkLabel: String
)

private fun probeRadios(context: Context): RadioSnapshot {
    val pm = context.packageManager

    val hasWifi = pm.hasSystemFeature(PackageManager.FEATURE_WIFI)
    val wm = runCatching { context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager }.getOrNull()
    val wifiState = when {
        !hasWifi -> "Yok"
        wm?.isWifiEnabled == true -> "Açık"
        else -> "Kapalı"
    }
    val bands = buildList {
        if (hasWifi) add("2.4 GHz")
        if (runCatching { wm?.is5GHzBandSupported == true }.getOrDefault(false)) add("5 GHz")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && runCatching { wm?.is6GHzBandSupported == true }.getOrDefault(false)) {
            add("6 GHz")
        }
    }.joinToString(" / ").ifBlank { "-" }

    val hasCellular = pm.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)
    val tm = runCatching { context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager }.getOrNull()
    val simState = when (runCatching { tm?.simState }.getOrNull()) {
        TelephonyManager.SIM_STATE_READY -> "Hazır"
        TelephonyManager.SIM_STATE_ABSENT -> "SIM takılı değil"
        TelephonyManager.SIM_STATE_PIN_REQUIRED -> "PIN kilitli"
        TelephonyManager.SIM_STATE_PUK_REQUIRED -> "PUK kilitli"
        TelephonyManager.SIM_STATE_NETWORK_LOCKED -> "Ağ kilitli"
        else -> if (hasCellular) "Bilinmiyor" else "Yok"
    }
    val operator = runCatching {
        tm?.networkOperatorName?.takeIf { it.isNotBlank() }
            ?: tm?.simOperatorName?.takeIf { it.isNotBlank() }
    }.getOrNull() ?: "-"

    val hasBt = pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH)
    val hasBle = pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)
    val bm = runCatching { context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager }.getOrNull()
    val btEnabled = runCatching { bm?.adapter?.isEnabled == true }.getOrDefault(false)
    val btState = when {
        !hasBt -> "Yok"
        btEnabled -> if (hasBle) "Açık (BLE)" else "Açık"
        else -> if (hasBle) "Kapalı (BLE)" else "Kapalı"
    }

    val nfcAdapter = runCatching { NfcAdapter.getDefaultAdapter(context) }.getOrNull()
    val hasNfc = pm.hasSystemFeature(PackageManager.FEATURE_NFC) || nfcAdapter != null
    val hasHce = pm.hasSystemFeature(PackageManager.FEATURE_NFC_HOST_CARD_EMULATION)
    val nfcState = when {
        !hasNfc -> "Yok"
        nfcAdapter?.isEnabled == true -> if (hasHce) "Açık (HCE)" else "Açık"
        else -> "Kapalı"
    }

    val hasGpsHw = pm.hasSystemFeature(PackageManager.FEATURE_LOCATION_GPS)
    val (online, netLabel) = DeviceInfoProvider.readNetworkStatus(context)

    return RadioSnapshot(
        hasWifi = hasWifi,
        wifiState = wifiState,
        wifiBands = bands,
        hasCellular = hasCellular,
        simState = simState,
        operatorName = operator,
        hasBluetooth = hasBt,
        btState = btState,
        hasNfc = hasNfc,
        nfcState = nfcState,
        hasGpsHw = hasGpsHw,
        isOnline = online,
        networkLabel = netLabel
    )
}

@Composable
fun ConnectivityImeiScreen(
    isRootActive: Boolean = false,
    onBack: () -> Unit,
    onResultRecorded: (TestResult) -> Unit,
    onImeiStatusUpdated: (String) -> Unit,
    onNextInFlow: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var radio by remember { mutableStateOf(probeRadios(context)) }
    var radioStatus by rememberSaveable { mutableStateOf(TestStatus.PENDING.name) }

    var gpsTimeoutSec by rememberSaveable { mutableIntStateOf(20) }
    var hasLocPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    var gpsRunning by remember { mutableStateOf(false) }
    var gpsRemainingSec by remember { mutableIntStateOf(0) }
    var gpsStatus by rememberSaveable { mutableStateOf(TestStatus.PENDING.name) }
    var gpsDetail by rememberSaveable { mutableStateOf("Konum testi başlatılmadı") }
    var gpsListenerRef by remember { mutableStateOf<LocationListener?>(null) }
    var gpsTimerJob by remember { mutableStateOf<Job?>(null) }

    var imeiInput by rememberSaveable { mutableStateOf("") }
    var imeiValidation by remember { mutableStateOf<ImeiValidationResult?>(null) }
    var noticeText by rememberSaveable { mutableStateOf<String?>(null) }

    fun stopGpsSearch() {
        gpsTimerJob?.cancel()
        gpsTimerJob = null
        gpsListenerRef?.let { listener ->
            runCatching {
                val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                lm.removeUpdates(listener)
            }
        }
        gpsListenerRef = null
        gpsRunning = false
    }

    DisposableEffect(Unit) {
        onDispose { stopGpsSearch() }
    }

    fun startGpsFix() {
        stopGpsSearch()
        val lm = runCatching { context.getSystemService(Context.LOCATION_SERVICE) as LocationManager }.getOrNull()
        if (lm == null) {
            gpsStatus = TestStatus.FAIL.name
            gpsDetail = "Konum servisine erişilemedi"
            return
        }
        val gpsOn = runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)
        val netOn = runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)
        if (!gpsOn && !netOn) {
            gpsStatus = TestStatus.WARN.name
            gpsDetail = "Cihazda Konum servisi kapalı"
            onResultRecorded(
                TestResult(
                    category = TestCategory.CONNECTIVITY,
                    testName = "GPS ve Konum",
                    status = TestStatus.WARN,
                    measuredValue = "Konum servisi kapalı"
                )
            )
            return
        }

        gpsRunning = true
        gpsStatus = TestStatus.PENDING.name
        gpsRemainingSec = gpsTimeoutSec
        gpsDetail = "Uydu ve konum sinyali bekleniyor"

        fun handleLocation(loc: Location) {
            stopGpsSearch()
            gpsStatus = TestStatus.PASS.name
            val providerName = if (loc.provider == LocationManager.GPS_PROVIDER) "GPS" else "Ağ"
            val summary = String.format(
                Locale.US,
                "%.5f, %.5f (+/- %.0f m, %s)",
                loc.latitude, loc.longitude, loc.accuracy, providerName
            )
            gpsDetail = summary
            onResultRecorded(
                TestResult(
                    category = TestCategory.CONNECTIVITY,
                    testName = "GPS ve Konum",
                    status = TestStatus.PASS,
                    measuredValue = summary
                )
            )
        }

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                handleLocation(location)
            }
            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
            override fun onProviderEnabled(provider: String) = Unit
            override fun onProviderDisabled(provider: String) = Unit
        }
        gpsListenerRef = listener

        try {
            if (gpsOn) {
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 500L, 0f, listener, Looper.getMainLooper())
            }
            if (netOn) {
                lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 500L, 0f, listener, Looper.getMainLooper())
            }
        } catch (_: SecurityException) {
            stopGpsSearch()
            gpsStatus = TestStatus.WARN.name
            gpsDetail = "Konum izni gerekli"
            return
        }

        gpsTimerJob = scope.launch {
            for (sec in gpsTimeoutSec downTo 1) {
                gpsRemainingSec = sec
                delay(1000L)
            }
            val lastLoc = runCatching {
                listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
                    .mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
                    .maxByOrNull { it.time }
            }.getOrNull()

            if (lastLoc != null && (System.currentTimeMillis() - lastLoc.time) < 10 * 60_000L) {
                handleLocation(lastLoc)
            } else {
                stopGpsSearch()
                gpsStatus = TestStatus.WARN.name
                gpsDetail = "$gpsTimeoutSec sn içinde uydu kilidi alınamadı (kapalı ortam olabilir)"
                onResultRecorded(
                    TestResult(
                        category = TestCategory.CONNECTIVITY,
                        testName = "GPS ve Konum",
                        status = TestStatus.WARN,
                        measuredValue = gpsDetail
                    )
                )
            }
        }
    }

    val locPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocPermission = granted
        if (granted) {
            startGpsFix()
        } else {
            gpsStatus = TestStatus.WARN.name
            gpsDetail = "Konum izni reddedildi"
            onResultRecorded(
                TestResult(
                    category = TestCategory.CONNECTIVITY,
                    testName = "GPS ve Konum",
                    status = TestStatus.WARN,
                    measuredValue = "İzin reddedildi"
                )
            )
        }
    }

    fun verifyRadios() {
        val r = probeRadios(context)
        radio = r
        val st = if (r.hasWifi && r.hasBluetooth) TestStatus.PASS else TestStatus.WARN
        radioStatus = st.name
        val summary = "Wi-Fi ${r.wifiState}, BT ${r.btState}, NFC ${r.nfcState}, SIM ${r.simState}"
        onResultRecorded(
            TestResult(
                category = TestCategory.CONNECTIVITY,
                testName = "Kablosuz ve Ağ Donanımı",
                status = st,
                measuredValue = summary
            )
        )
    }

    fun validateImei() {
        val res = ImeiValidator.validate(imeiInput)
        imeiValidation = res
        noticeText = null
        val st = if (res.isValid) TestStatus.PASS else TestStatus.FAIL
        onImeiStatusUpdated(if (res.isValid) "Geçerli (TAC ${res.tac})" else "Geçersiz")
        onResultRecorded(
            TestResult(
                category = TestCategory.IMEI,
                testName = "IMEI Luhn Kontrolü",
                status = st,
                measuredValue = res.message
            )
        )
    }

    val radioSt = TestStatus.valueOf(radioStatus)
    val gpsSt = TestStatus.valueOf(gpsStatus)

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
                title = "Bağlantı, Konum ve IMEI",
                subtitle = "Wi-Fi, Hücresel, Bluetooth, NFC, GPS ve IMEI doğrulama",
                onBack = { stopGpsSearch(); onBack() }
            )

            FlatCard(borderColor = if (radioSt != TestStatus.PENDING) statusColorClean(radioSt) else CardBorder) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Kablosuz ve Hücresel Ağ", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    StatusTag(radioSt.label, statusColorClean(radioSt))
                }
                KeyValueRow("Aktif Ağ", radio.networkLabel, if (radio.isOnline) AccentGreen else TextMuted)
                KeyValueRow("Wi-Fi", "${radio.wifiState} (${radio.wifiBands})", if (radio.hasWifi) TextPrimary else TextMuted)
                KeyValueRow("Hücresel / SIM", "${radio.simState} (${radio.operatorName})", if (radio.hasCellular) TextPrimary else TextMuted)
                KeyValueRow("Bluetooth", radio.btState, if (radio.hasBluetooth) TextPrimary else TextMuted)
                KeyValueRow("NFC", radio.nfcState, if (radio.hasNfc) TextPrimary else TextMuted)

                Button(
                    onClick = { verifyRadios() },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().height(42.dp)
                ) {
                    Text("Bağlantı Donanımlarını Doğrula", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }

            FlatCard(borderColor = if (gpsSt != TestStatus.PENDING) statusColorClean(gpsSt) else CardBorder) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("GPS / GNSS Konum Alıcısı", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    StatusTag(
                        label = if (!radio.hasGpsHw) "Yok" else gpsSt.label,
                        color = if (!radio.hasGpsHw) TextMuted else statusColorClean(gpsSt)
                    )
                }
                OptionRow(
                    label = "Bekleme Süresi",
                    options = listOf(10 to "10 sn", 20 to "20 sn", 30 to "30 sn"),
                    selected = gpsTimeoutSec,
                    enabled = !gpsRunning,
                    onSelect = { gpsTimeoutSec = it }
                )
                Text(
                    text = if (gpsRunning) "$gpsDetail ($gpsRemainingSec sn)" else gpsDetail,
                    color = if (gpsSt == TestStatus.PASS) AccentGreen else TextMuted,
                    fontSize = 12.sp,
                    fontFamily = if (gpsSt == TestStatus.PASS) FontFamily.Monospace else FontFamily.Default
                )
                Button(
                    onClick = {
                        if (gpsRunning) {
                            stopGpsSearch()
                            gpsDetail = "Durduruldu"
                        } else if (!hasLocPermission) {
                            locPermLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        } else {
                            startGpsFix()
                        }
                    },
                    enabled = radio.hasGpsHw,
                    colors = ButtonDefaults.buttonColors(containerColor = if (gpsRunning) AccentRed else AccentBlue),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().height(42.dp)
                ) {
                    Text(
                        if (gpsRunning) "Aramayı Durdur" else "Konum Alıcısını Test Et",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
            }

            val imeiSt = when {
                imeiValidation == null -> TestStatus.PENDING
                imeiValidation!!.isValid -> TestStatus.PASS
                else -> TestStatus.FAIL
            }
            FlatCard(borderColor = if (imeiSt != TestStatus.PENDING) statusColorClean(imeiSt) else CardBorder) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("IMEI Luhn Doğrulama", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    StatusTag(imeiSt.label, statusColorClean(imeiSt))
                }
                Text("Telefon tuş takımında *#06# yazarak gördüğünüz 15 haneli IMEI numarasını girin.", color = TextMuted, fontSize = 12.sp)

                OutlinedTextField(
                    value = imeiInput,
                    onValueChange = { if (it.length <= 20) imeiInput = it },
                    label = { Text("IMEI (15 hane)", color = TextMuted) },
                    supportingText = {
                        val digits = imeiInput.count { it.isDigit() }
                        Text("$digits / 15", color = if (digits == 15) AccentGreen else TextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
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

                if (isRootActive) {
                    var rootImeiBusy by remember { mutableStateOf(false) }
                    Button(
                        onClick = {
                            if (rootImeiBusy) return@Button
                            rootImeiBusy = true
                            noticeText = null
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    RootDiagnosticsEngine.auditModemAndImei()
                                }
                                rootImeiBusy = false
                                if (res.imei1 != null) {
                                    imeiInput = res.imei1
                                    val v = ImeiValidator.validate(res.imei1)
                                    imeiValidation = v
                                    val extra = if (res.imei2 != null) " | IMEI 2: ${res.imei2}" else ""
                                    val st = if (v.isValid) "Root Oto: Geçerli (TAC ${res.imei1.take(8)})" else "Root Oto: Geçersiz"
                                    onImeiStatusUpdated(st)
                                    onResultRecorded(
                                        TestResult(
                                            category = TestCategory.IMEI,
                                            testName = "IMEI Luhn Doğrulama",
                                            status = if (v.isValid) TestStatus.PASS else TestStatus.FAIL,
                                            measuredValue = "IMEI 1: ${res.imei1.take(8)}...$extra"
                                        )
                                    )
                                    if (res.imei2 != null) {
                                        noticeText = "Root ile 2 IMEI okundu. IMEI 2: ${res.imei2}"
                                    }
                                } else {
                                    noticeText = "Root servisinden IMEI okunamadı; *#06# ile elle girebilirsiniz."
                                }
                            }
                        },
                        enabled = !rootImeiBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().height(40.dp)
                    ) {
                        Text(
                            if (rootImeiBusy) "Root ile IMEI Okunuyor..." else "IMEI 1/2 Otomatik Oku (Root)",
                            color = NavyBg,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { validateImei() },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).height(42.dp)
                    ) {
                        Text("Doğrula", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            noticeText = null
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:*%2306%23")))
                            }.onFailure {
                                noticeText = "Arama uygulaması bulunamadı."
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.height(42.dp)
                    ) {
                        Text("*#06#", color = TextPrimary, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                    }
                }

                OutlinedButton(
                    onClick = {
                        radio = probeRadios(context)
                        if (!radio.isOnline) {
                            noticeText = "BTK sorgusu için internet bağlantısı gerekir. Luhn kontrolü internetsiz çalışır."
                        } else {
                            noticeText = null
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.turkiye.gov.tr/imei-sorgulama")))
                            }.onFailure {
                                noticeText = "Tarayıcı açılamadı."
                            }
                        }
                    },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth().height(40.dp)
                ) {
                    Text(
                        if (radio.isOnline) "BTK e-Devlet Sorgula" else "BTK e-Devlet (İnternet Gerekir)",
                        color = if (radio.isOnline) AccentBlue else TextMuted,
                        fontSize = 12.5.sp
                    )
                }

                imeiValidation?.let { res ->
                    Text(
                        res.message,
                        color = if (res.isValid) AccentGreen else AccentRed,
                        fontSize = 12.sp
                    )
                }
                noticeText?.let { msg ->
                    Text(msg, color = AccentAmber, fontSize = 12.sp)
                }
            }

            if (onNextInFlow != null) {
                Button(
                    onClick = { stopGpsSearch(); onNextInFlow() },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text("Raporu Görüntüle", color = NavyBg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
            }
        }
    }
}
