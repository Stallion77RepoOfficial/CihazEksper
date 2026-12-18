package com.cihazeksper.app.ui.screens

import android.Manifest
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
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
import com.cihazeksper.app.hardware.DeviceInfoProvider
import com.cihazeksper.app.ui.components.*
import com.cihazeksper.app.ui.theme.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
    onBack: () -> Unit,
    onResultRecorded: (TestResult) -> Unit,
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
    var gpsElapsed by remember { mutableIntStateOf(0) }
    var gpsDetail by remember { mutableStateOf("Konum testi bekleniyor") }
    var gpsStatus by rememberSaveable { mutableStateOf(TestStatus.PENDING.name) }
    var gpsJob by remember { mutableStateOf<Job?>(null) }
    var activeLocListener by remember { mutableStateOf<LocationListener?>(null) }

    fun stopGpsSearch() {
        gpsJob?.cancel()
        gpsJob = null
        activeLocListener?.let { l ->
            runCatching {
                val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                lm.removeUpdates(l)
            }
        }
        activeLocListener = null
        gpsRunning = false
    }

    DisposableEffect(Unit) {
        onDispose { stopGpsSearch() }
    }

    fun startGpsFix() {
        if (!radio.hasGpsHw) {
            gpsStatus = TestStatus.WARN.name
            gpsDetail = "GPS donanımı bulunamadı"
            onResultRecorded(
                TestResult(
                    category = TestCategory.CONNECTIVITY,
                    testName = "Konum (GPS)",
                    status = TestStatus.WARN,
                    measuredValue = "GPS alıcısı yok"
                )
            )
            return
        }
        stopGpsSearch()
        val lm = runCatching { context.getSystemService(Context.LOCATION_SERVICE) as LocationManager }.getOrNull()
        val gpsEnabled = runCatching { lm?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true }.getOrDefault(false)
        val netEnabled = runCatching { lm?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true }.getOrDefault(false)

        if (lm == null || (!gpsEnabled && !netEnabled)) {
            gpsStatus = TestStatus.WARN.name
            gpsDetail = "Konum servisleri kapalı; ayarlardan açın"
            onResultRecorded(
                TestResult(
                    category = TestCategory.CONNECTIVITY,
                    testName = "Konum (GPS)",
                    status = TestStatus.WARN,
                    measuredValue = "Konum servisleri kapalı"
                )
            )
            return
        }

        gpsRunning = true
        gpsElapsed = 0
        gpsDetail = "Uydu ve konum sinyali aranıyor..."
        val t0 = System.currentTimeMillis()

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                val sec = ((System.currentTimeMillis() - t0) / 1000.0)
                val info = String.format(
                    Locale.US,
                    "Kilitlendi (%.1f sn, ±%.0f m, %s)",
                    sec, location.accuracy, location.provider ?: "GPS"
                )
                gpsDetail = info
                gpsStatus = TestStatus.PASS.name
                onResultRecorded(
                    TestResult(
                        category = TestCategory.CONNECTIVITY,
                        testName = "Konum (GPS)",
                        status = TestStatus.PASS,
                        measuredValue = info
                    )
                )
                stopGpsSearch()
            }

            @Deprecated("Deprecated in Android API")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }
        activeLocListener = listener

        runCatching {
            if (gpsEnabled) {
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 500L, 0f, listener, Looper.getMainLooper())
            }
            if (netEnabled) {
                lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 500L, 0f, listener, Looper.getMainLooper())
            }
        }.onFailure {
            gpsStatus = TestStatus.WARN.name
            gpsDetail = "Konum dinleyici başlatılamadı"
            stopGpsSearch()
            return
        }

        gpsJob = scope.launch {
            while (gpsElapsed < gpsTimeoutSec && gpsRunning) {
                delay(1000L)
                gpsElapsed++
            }
            if (gpsRunning) {
                val last = runCatching {
                    lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                        ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                }.getOrNull()
                if (last != null) {
                    val info = String.format(Locale.US, "Son konum mevcut (±%.0f m, kapalı alan)", last.accuracy)
                    gpsDetail = info
                    gpsStatus = TestStatus.WARN.name
                    onResultRecorded(
                        TestResult(
                            category = TestCategory.CONNECTIVITY,
                            testName = "Konum (GPS)",
                            status = TestStatus.WARN,
                            measuredValue = info
                        )
                    )
                } else {
                    gpsDetail = "Süre doldu ($gpsTimeoutSec sn), açık alanda tekrar deneyin"
                    gpsStatus = TestStatus.WARN.name
                    onResultRecorded(
                        TestResult(
                            category = TestCategory.CONNECTIVITY,
                            testName = "Konum (GPS)",
                            status = TestStatus.WARN,
                            measuredValue = "Uydu kilidi alınamadı ($gpsTimeoutSec sn)"
                        )
                    )
                }
                stopGpsSearch()
            }
        }
    }

    val locPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms.values.any { it }
        hasLocPermission = granted
        if (granted) {
            startGpsFix()
        } else {
            gpsStatus = TestStatus.WARN.name
            gpsDetail = "Konum izni reddedildi"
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
            DiagnosticTopBar(
                title = "Bağlantılar",
                subtitle = "Wi-Fi, hücresel, Bluetooth, NFC ve GPS",
                onBack = {
                    stopGpsSearch()
                    onBack()
                }
            )

            // 1) Kablosuz Donanimlar
            val rSt = TestStatus.valueOf(radioStatus)
            FlatCard(borderColor = if (rSt != TestStatus.PENDING) statusColorClean(rSt) else CardBorder) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Kablosuz ve Ağ Donanımı", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    StatusTag(rSt.label, statusColorClean(rSt))
                }
                KeyValueRow("Aktif Ağ", radio.networkLabel, if (radio.isOnline) AccentBlue else TextMuted)
                KeyValueRow("Wi-Fi", radio.wifiState, if (radio.hasWifi) TextPrimary else TextMuted)
                if (radio.hasWifi) KeyValueRow("Wi-Fi Bantları", radio.wifiBands, mono = true)
                KeyValueRow("Hücresel / SIM", radio.simState, if (radio.hasCellular) TextPrimary else TextMuted)
                if (radio.operatorName != "-") KeyValueRow("Operatör", radio.operatorName)
                KeyValueRow("Bluetooth", radio.btState, if (radio.hasBluetooth) TextPrimary else TextMuted)
                KeyValueRow("NFC", radio.nfcState, if (radio.hasNfc) TextPrimary else TextMuted)

                Button(
                    onClick = {
                        radio = probeRadios(context)
                        val st = if (radio.hasWifi || radio.hasCellular || radio.hasBluetooth) TestStatus.PASS else TestStatus.WARN
                        radioStatus = st.name
                        onResultRecorded(
                            TestResult(
                                category = TestCategory.CONNECTIVITY,
                                testName = "Kablosuz ve Ağ Donanımı",
                                status = st,
                                measuredValue = "Wi-Fi ${radio.wifiState}, BT ${radio.btState}, NFC ${radio.nfcState}, SIM ${radio.simState}"
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().height(42.dp)
                ) {
                    Text("Bağlantı Donanımlarını Doğrula", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }

            // 2) GPS / Konum
            val gSt = TestStatus.valueOf(gpsStatus)
            FlatCard(borderColor = if (gSt != TestStatus.PENDING) statusColorClean(gSt) else CardBorder) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Konum (GPS / GNSS)", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    StatusTag(if (!radio.hasGpsHw) "Yok" else gSt.label, if (!radio.hasGpsHw) TextMuted else statusColorClean(gSt))
                }
                OptionRow(
                    label = "Zaman Aşımı",
                    options = listOf(10 to "10 sn", 20 to "20 sn", 30 to "30 sn"),
                    selected = gpsTimeoutSec,
                    enabled = !gpsRunning,
                    onSelect = { gpsTimeoutSec = it }
                )
                Text(
                    text = if (gpsRunning) "$gpsDetail ($gpsElapsed / $gpsTimeoutSec sn)" else gpsDetail,
                    color = if (gSt == TestStatus.PASS) AccentGreen else TextMuted,
                    fontSize = 12.sp
                )
                Button(
                    onClick = {
                        if (gpsRunning) {
                            stopGpsSearch()
                            gpsDetail = "Kullanıcı tarafından durduruldu"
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
