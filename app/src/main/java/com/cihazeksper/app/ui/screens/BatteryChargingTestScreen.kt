package com.cihazeksper.app.ui.screens

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cihazeksper.app.data.model.TestCategory
import com.cihazeksper.app.data.model.TestResult
import com.cihazeksper.app.data.model.TestStatus
import com.cihazeksper.app.ui.theme.*
import java.util.Locale

private data class LiveBatteryState(
    val levelPct: Int = 0,
    val statusText: String = "Okunuyor...",
    val pluggedText: String = "Takılı Değil",
    val isPlugged: Boolean = false,
    val healthText: String = "Bilinmiyor",
    val isHealthy: Boolean = true,
    val tempC: Float = 0f,
    val voltageMv: Int = 0,
    val currentMa: Int = 0,
    val technology: String = "-"
)

@Composable
fun BatteryChargingTestScreen(
    onBack: () -> Unit,
    onResultRecorded: (TestResult) -> Unit,
    onNextInFlow: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var state by remember { mutableStateOf(LiveBatteryState()) }
    var socketStateTransitions by remember { mutableStateOf(0) }
    var lastPluggedFlag by remember { mutableStateOf<Boolean?>(null) }
    var recordedStatus by remember { mutableStateOf(TestStatus.PENDING) }

    DisposableEffect(context) {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent == null) return
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 0

                val statusInt = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                val statusText = when (statusInt) {
                    BatteryManager.BATTERY_STATUS_CHARGING -> "Şarj Oluyor"
                    BatteryManager.BATTERY_STATUS_FULL -> "Tam Dolu"
                    BatteryManager.BATTERY_STATUS_DISCHARGING -> "Deşarj Oluyor"
                    BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Şarj Olmuyor"
                    else -> "Bilinmiyor"
                }

                val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
                val pluggedText = when (plugged) {
                    BatteryManager.BATTERY_PLUGGED_AC -> "AC Şarj Adaptörü"
                    BatteryManager.BATTERY_PLUGGED_USB -> "USB Bağlantısı"
                    BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Kablosuz Şarj"
                    else -> "Kablo Takılı Değil"
                }
                val isPluggedNow = plugged != 0
                if (lastPluggedFlag != null && lastPluggedFlag != isPluggedNow) {
                    socketStateTransitions += 1
                }
                lastPluggedFlag = isPluggedNow

                val healthInt = intent.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)
                val healthText = when (healthInt) {
                    BatteryManager.BATTERY_HEALTH_GOOD -> "İyi (Sağlıklı)"
                    BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Aşırı Isınmış!"
                    BatteryManager.BATTERY_HEALTH_DEAD -> "Ölü / Arızalı!"
                    BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Aşırı Voltaj!"
                    BatteryManager.BATTERY_HEALTH_COLD -> "Aşırı Soğuk"
                    else -> "Bilinmiyor"
                }
                val isHealthy = healthInt == BatteryManager.BATTERY_HEALTH_GOOD

                val tempC = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f
                val voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
                val tech = intent.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "-"
                val rawMicroAmps = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
                val currentMa = if (rawMicroAmps != Int.MIN_VALUE) rawMicroAmps / 1000 else 0

                state = LiveBatteryState(
                    levelPct = pct,
                    statusText = statusText,
                    pluggedText = pluggedText,
                    isPlugged = isPluggedNow,
                    healthText = healthText,
                    isHealthy = isHealthy,
                    tempC = tempC,
                    voltageMv = voltageMv,
                    currentMa = currentMa,
                    technology = tech
                )
            }
        }
        val sticky = context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        receiver.onReceive(context, sticky)
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    val tempWarning = state.tempC >= 42.0f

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
                    Text("Batarya & Şarj Soketi Testi", color = TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text("Canlı soket algılama, voltaj, akım ve sıcaklık", color = TextMuted, fontSize = 12.sp)
                }
            }

            // Canli Batarya Kartı
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            Icons.Default.BatteryChargingFull,
                            contentDescription = null,
                            tint = if (state.isPlugged) AccentGreen else AccentBlue,
                            modifier = Modifier.size(34.dp)
                        )
                        Column {
                            Text("%${state.levelPct} — ${state.statusText}", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("Soket: ${state.pluggedText}", color = if (state.isPlugged) AccentGreen else TextMuted, fontSize = 13.sp)
                        }
                    }

                    HorizontalDivider(color = CardBorder)

                    MetricRow("Batarya Sağlığı", state.healthText, if (state.isHealthy) AccentGreen else AccentRed)
                    MetricRow("Pil Sıcaklığı", String.format(Locale.US, "%.1f °C", state.tempC), if (tempWarning) AccentRed else TextPrimary)
                    MetricRow("Voltaj", "${state.voltageMv} mV", TextPrimary)
                    MetricRow("Anlık Akım", "${state.currentMa} mA", AccentBlue)
                    MetricRow("Pil Teknolojisi", state.technology, TextMuted)
                }
            }

            // Soket Tak-Cikar Dogrulama Karti
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Şarj Soketi Temassızlık Kontrolü", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (socketStateTransitions > 0)
                            "✓ Kablo tak-çıkar değişimi algılandı ($socketStateTransitions kez). Soket tepki veriyor."
                        else
                            "Şarj kablosunu sokete takıp hafifçe oynatarak bağlantının kopup kopmadığını kontrol edin.",
                        color = if (socketStateTransitions > 0) AccentGreen else TextMuted,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Text("Test Sonucunu Kaydet (Mevcut: ${recordedStatus.label})", color = TextMuted, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        val st = if (!state.isHealthy || tempWarning) TestStatus.WARN else TestStatus.PASS
                        recordedStatus = st
                        onResultRecorded(
                            TestResult(
                                category = TestCategory.BATTERY,
                                testName = "Batarya & Şarj Soketi",
                                status = st,
                                measuredValue = "%${state.levelPct}, ${state.tempC}°C, ${state.voltageMv}mV, ${state.pluggedText}"
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = NavyBg)
                    Spacer(Modifier.width(4.dp))
                    Text("Sağlam / Kaydet", color = NavyBg, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Button(
                    onClick = {
                        recordedStatus = TestStatus.FAIL
                        onResultRecorded(
                            TestResult(
                                category = TestCategory.BATTERY,
                                testName = "Batarya & Şarj Soketi",
                                status = TestStatus.FAIL,
                                measuredValue = "Soket/pil sorunu (${state.tempC}°C, ${state.pluggedText})"
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentRed),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = TextPrimary)
                    Spacer(Modifier.width(4.dp))
                    Text("Soket/Pil Sorunlu", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            if (onNextInFlow != null) {
                Button(
                    onClick = onNextInFlow,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text("Sonraki Adım: Hoparlör, Mikrofon & Titreşim →", color = NavyBg, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun MetricRow(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = TextMuted, fontSize = 13.sp)
        Text(value, color = valueColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}
