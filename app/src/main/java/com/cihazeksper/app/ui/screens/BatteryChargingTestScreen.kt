package com.cihazeksper.app.ui.screens

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Power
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
import kotlinx.coroutines.delay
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

private enum class SocketStep {
    INIT,
    WAIT_PLUG_IN,
    WAIT_UNPLUG,
    WAIT_REPLUG,
    COMPLETED
}

@Composable
fun BatteryChargingTestScreen(
    onBack: () -> Unit,
    onResultRecorded: (TestResult) -> Unit,
    onNextInFlow: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var state by remember { mutableStateOf(LiveBatteryState()) }
    var step by remember { mutableStateOf(SocketStep.INIT) }
    var startedPlugged by remember { mutableStateOf(false) }
    var detectedChargeType by remember { mutableStateOf("Kablo") }
    var finishedRecorded by remember { mutableStateOf(false) }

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
                if (isPluggedNow) detectedChargeType = pluggedText

                // Otomatik Tak -> Cikar (veya takili basladiysa Cikar -> Tak) durum makinesi
                when (step) {
                    SocketStep.INIT -> {
                        startedPlugged = isPluggedNow
                        step = if (isPluggedNow) SocketStep.WAIT_UNPLUG else SocketStep.WAIT_PLUG_IN
                    }
                    SocketStep.WAIT_PLUG_IN -> {
                        if (isPluggedNow) step = SocketStep.WAIT_UNPLUG
                    }
                    SocketStep.WAIT_UNPLUG -> {
                        if (!isPluggedNow) {
                            step = if (startedPlugged) SocketStep.WAIT_REPLUG else SocketStep.COMPLETED
                        }
                    }
                    SocketStep.WAIT_REPLUG -> {
                        if (isPluggedNow) step = SocketStep.COMPLETED
                    }
                    SocketStep.COMPLETED -> Unit
                }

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

    // Otomatik tamamlandiginda sonucu kaydet ve hizli akistaysa otomatik sonraki teste gec
    LaunchedEffect(step) {
        if (step == SocketStep.COMPLETED && !finishedRecorded) {
            finishedRecorded = true
            val autoStatus = when {
                !state.isHealthy -> TestStatus.FAIL
                tempWarning -> TestStatus.WARN
                else -> TestStatus.PASS
            }
            onResultRecorded(
                TestResult(
                    category = TestCategory.BATTERY,
                    testName = "Batarya & Şarj Soketi (Otomatik)",
                    status = autoStatus,
                    measuredValue = "Tak-Çıkar OK ($detectedChargeType) • %${state.levelPct} • ${state.tempC}°C • ${state.voltageMv}mV"
                )
            )
            if (onNextInFlow != null) {
                delay(1300L)
                onNextInFlow()
            }
        }
    }

    val instructionTitle = when (step) {
        SocketStep.INIT -> "Soket durumu okunuyor..."
        SocketStep.WAIT_PLUG_IN -> "ADIM 1/2: Şarj Kablosunu TAKIN"
        SocketStep.WAIT_UNPLUG -> if (startedPlugged) "ADIM 1/2: Şarj Kablosunu ÇIKARIN" else "ADIM 2/2: Şimdi Kabloyu ÇIKARIN"
        SocketStep.WAIT_REPLUG -> "ADIM 2/2: Şimdi Kabloyu Tekrar TAKIN"
        SocketStep.COMPLETED -> "✓ Şarj Soketi & Batarya Doğrulandı!"
    }
    val instructionSub = when (step) {
        SocketStep.WAIT_PLUG_IN -> "Şarj kablosunu sokete taktığınız anda sistem otomatik algılayacaktır."
        SocketStep.WAIT_UNPLUG -> if (startedPlugged) "Kablo takılı görünüyor; soketi test etmek için önce çıkarın." else "✓ Kablo algılandı ($detectedChargeType)! Şimdi çıkarıp temassızlığı doğrulayın."
        SocketStep.WAIT_REPLUG -> "✓ Çıkarma algılandı! Şimdi tekrar takarak şarj akışını doğrulayın."
        SocketStep.COMPLETED -> if (onNextInFlow != null) "Otomatik kaydedildi, sonraki teste geçiliyor..." else "Test otomatik olarak Geçti şeklinde kaydedildi."
        SocketStep.INIT -> ""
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
                    Text("Batarya & Şarj Soketi", color = TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text("Otomatik tak-çıkar doğrulama, voltaj ve sıcaklık", color = TextMuted, fontSize = 12.sp)
                }
            }

            // Otomatik Yonlendirme Karti
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (step == SocketStep.COMPLETED) AccentGreen.copy(alpha = 0.18f) else AccentBlue.copy(alpha = 0.16f)
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        if (step == SocketStep.COMPLETED) Icons.Default.CheckCircle else Icons.Default.Power,
                        contentDescription = null,
                        tint = if (step == SocketStep.COMPLETED) AccentGreen else AccentBlue,
                        modifier = Modifier.size(34.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            instructionTitle,
                            color = if (step == SocketStep.COMPLETED) AccentGreen else TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(instructionSub, color = TextMuted, fontSize = 12.sp)
                    }
                }
            }

            // Canli Batarya Olcumleri
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            Icons.Default.BatteryChargingFull,
                            contentDescription = null,
                            tint = if (state.isPlugged) AccentGreen else AccentBlue,
                            modifier = Modifier.size(30.dp)
                        )
                        Column {
                            Text("%${state.levelPct} — ${state.statusText}", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text("Bağlantı: ${state.pluggedText}", color = if (state.isPlugged) AccentGreen else TextMuted, fontSize = 13.sp)
                        }
                    }

                    HorizontalDivider(color = CardBorder)

                    MetricRow("Batarya Sağlığı", state.healthText, if (state.isHealthy) AccentGreen else AccentRed)
                    MetricRow("Pil Sıcaklığı", String.format(Locale.US, "%.1f °C", state.tempC), if (tempWarning) AccentRed else TextPrimary)
                    MetricRow("Voltaj", "${state.voltageMv} mV", TextPrimary)
                    MetricRow("Anlık Akım", "${state.currentMa} mA", AccentBlue)
                    MetricRow("Teknoloji", state.technology, TextMuted)
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            if (step != SocketStep.COMPLETED) {
                // Yalnizca donanim bozuksa / kablo yoksa kacis butonu
                OutlinedButton(
                    onClick = {
                        finishedRecorded = true
                        onResultRecorded(
                            TestResult(
                                category = TestCategory.BATTERY,
                                testName = "Batarya & Şarj Soketi (Otomatik)",
                                status = TestStatus.FAIL,
                                measuredValue = "Şarj soketi algılanamadı/atlandı (${state.tempC}°C, ${state.voltageMv}mV)"
                            )
                        )
                        if (onNextInFlow != null) onNextInFlow() else onBack()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Text("Soket Algılamıyor / Kablo Yok — Sorunlu İşaretle & Geç", color = AccentAmber, fontSize = 12.sp)
                }
            } else if (onNextInFlow == null) {
                Button(
                    onClick = onBack,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text("Ana Sayfaya Dön", color = NavyBg, fontWeight = FontWeight.Bold)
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
