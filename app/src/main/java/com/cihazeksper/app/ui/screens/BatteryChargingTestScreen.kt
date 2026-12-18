package com.cihazeksper.app.ui.screens

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cihazeksper.app.data.model.TestCategory
import com.cihazeksper.app.data.model.TestResult
import com.cihazeksper.app.data.model.TestStatus
import com.cihazeksper.app.hardware.RootBatteryReport
import com.cihazeksper.app.ui.components.*
import com.cihazeksper.app.ui.theme.*
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs

private data class LiveBatteryState(
    val levelPct: Int = 0,
    val statusText: String = "Okunuyor",
    val pluggedText: String = "Takılı değil",
    val isWiredPlugged: Boolean = false,
    val isWirelessPlugged: Boolean = false,
    val healthText: String = "Bilinmiyor",
    val isHealthy: Boolean = true,
    val tempC: Float = 0f,
    val voltageMv: Int = 0,
    val currentMa: Int = 0,
    val chargeCounterMah: Int = 0,
    val technology: String = "-"
) {
    val isPlugged: Boolean get() = isWiredPlugged || isWirelessPlugged
    val powerWatts: Float get() = (voltageMv * abs(currentMa)) / 1_000_000f
}

private enum class SocketStep {
    INIT,
    WAIT_PLUG_IN,
    WAIT_UNPLUG,
    WAIT_REPLUG,
    COMPLETED
}

private enum class ChargeTestMode(val label: String) {
    WIRED("Kablolu Soket"),
    WIRELESS("Kablosuz Şarj")
}

@Composable
fun BatteryChargingTestScreen(
    rootBattery: RootBatteryReport? = null,
    onBack: () -> Unit,
    onResultRecorded: (TestResult) -> Unit,
    onNextInFlow: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var modeName by rememberSaveable { mutableStateOf(ChargeTestMode.WIRED.name) }
    val mode = remember(modeName) { ChargeTestMode.valueOf(modeName) }

    var state by remember { mutableStateOf(LiveBatteryState()) }
    var stepName by rememberSaveable { mutableStateOf(SocketStep.INIT.name) }
    val step = remember(stepName) { SocketStep.valueOf(stepName) }
    var startedPlugged by rememberSaveable { mutableStateOf(false) }
    var detectedChargeType by rememberSaveable { mutableStateOf("Kablo") }
    var wiredRecorded by rememberSaveable { mutableStateOf(false) }
    var wirelessPassed by rememberSaveable { mutableStateOf(false) }
    var tempHistory by remember { mutableStateOf<List<Float>>(emptyList()) }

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
                    BatteryManager.BATTERY_STATUS_CHARGING -> "Şarj oluyor"
                    BatteryManager.BATTERY_STATUS_FULL -> "Dolu"
                    BatteryManager.BATTERY_STATUS_DISCHARGING -> "Deşarj"
                    BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Şarj olmuyor"
                    else -> "Bilinmiyor"
                }

                val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
                val isWireless = plugged == BatteryManager.BATTERY_PLUGGED_WIRELESS
                val isWired = plugged == BatteryManager.BATTERY_PLUGGED_AC || plugged == BatteryManager.BATTERY_PLUGGED_USB
                val pluggedText = when (plugged) {
                    BatteryManager.BATTERY_PLUGGED_AC -> "AC Adaptör"
                    BatteryManager.BATTERY_PLUGGED_USB -> "USB"
                    BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Kablosuz"
                    else -> "Takılı değil"
                }
                val isPluggedNow = isWired || isWireless
                if (isPluggedNow) detectedChargeType = pluggedText

                when (SocketStep.valueOf(stepName)) {
                    SocketStep.INIT -> {
                        startedPlugged = isWired
                        stepName = if (isWired) SocketStep.WAIT_UNPLUG.name else SocketStep.WAIT_PLUG_IN.name
                    }
                    SocketStep.WAIT_PLUG_IN -> if (isWired) stepName = SocketStep.WAIT_UNPLUG.name
                    SocketStep.WAIT_UNPLUG -> if (!isWired) {
                        stepName = if (startedPlugged) SocketStep.WAIT_REPLUG.name else SocketStep.COMPLETED.name
                    }
                    SocketStep.WAIT_REPLUG -> if (isWired) stepName = SocketStep.COMPLETED.name
                    SocketStep.COMPLETED -> Unit
                }

                if (isWireless && !wirelessPassed) {
                    wirelessPassed = true
                    onResultRecorded(
                        TestResult(
                            category = TestCategory.BATTERY,
                            testName = "Kablosuz Şarj",
                            status = TestStatus.PASS,
                            measuredValue = String.format(
                                Locale.US,
                                "Kablosuz şarj algılandı (%d mV, %.1f C)",
                                intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0),
                                intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f
                            )
                        )
                    )
                }

                val healthInt = intent.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)
                val healthText = when (healthInt) {
                    BatteryManager.BATTERY_HEALTH_GOOD -> "İyi"
                    BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Aşırı ısınma"
                    BatteryManager.BATTERY_HEALTH_DEAD -> "Arızalı"
                    BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Aşırı voltaj"
                    BatteryManager.BATTERY_HEALTH_COLD -> "Aşırı soğuk"
                    else -> "Bilinmiyor"
                }
                val isHealthy = healthInt == BatteryManager.BATTERY_HEALTH_GOOD

                val tempC = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f
                val voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
                val tech = intent.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "-"
                val rawMicroAmps = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
                val currentMa = if (rawMicroAmps != Int.MIN_VALUE) rawMicroAmps / 1000 else 0
                val rawChargeUah = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
                val chargeMah = if (rawChargeUah > 0 && rawChargeUah != Int.MIN_VALUE) rawChargeUah / 1000 else 0

                if (tempC > 0f) {
                    tempHistory = (tempHistory + tempC).takeLast(24)
                }

                state = LiveBatteryState(
                    levelPct = pct,
                    statusText = statusText,
                    pluggedText = pluggedText,
                    isWiredPlugged = isWired,
                    isWirelessPlugged = isWireless,
                    healthText = healthText,
                    isHealthy = isHealthy,
                    tempC = tempC,
                    voltageMv = voltageMv,
                    currentMa = currentMa,
                    chargeCounterMah = chargeMah,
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

    LaunchedEffect(stepName) {
        if (step == SocketStep.COMPLETED && !wiredRecorded) {
            wiredRecorded = true
            val autoStatus = when {
                !state.isHealthy -> TestStatus.FAIL
                tempWarning -> TestStatus.WARN
                else -> TestStatus.PASS
            }
            onResultRecorded(
                TestResult(
                    category = TestCategory.BATTERY,
                    testName = "Batarya ve Şarj Soketi",
                    status = autoStatus,
                    measuredValue = String.format(
                        Locale.US,
                        "%s, %%%d, %.1f C, %d mV",
                        detectedChargeType, state.levelPct, state.tempC, state.voltageMv
                    )
                )
            )
        }
    }

    val wiredStatus = if (step == SocketStep.COMPLETED) {
        if (!state.isHealthy) TestStatus.FAIL else if (tempWarning) TestStatus.WARN else TestStatus.PASS
    } else TestStatus.PENDING

    val stepInstruction = when (step) {
        SocketStep.INIT -> "Soket durumu okunuyor"
        SocketStep.WAIT_PLUG_IN -> "Adım 1/2: Şarj kablosunu takın"
        SocketStep.WAIT_UNPLUG -> if (startedPlugged) "Adım 1/2: Şarj kablosunu çıkarın" else "Adım 2/2: Şarj kablosunu çıkarın"
        SocketStep.WAIT_REPLUG -> "Adım 2/2: Şarj kablosunu tekrar takın"
        SocketStep.COMPLETED -> "Şarj soketi doğrulandı"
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
                title = "Batarya ve Şarj",
                subtitle = "Kablolu soket, kablosuz şarj, voltaj ve sıcaklık",
                onBack = onBack
            )

            OptionRow(
                label = "Test Modu",
                options = ChargeTestMode.entries.map { it.name to it.label },
                selected = modeName,
                onSelect = { modeName = it }
            )

            if (mode == ChargeTestMode.WIRED) {
                FlatCard(borderColor = if (wiredStatus != TestStatus.PENDING) statusColorClean(wiredStatus) else AccentBlue) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stepInstruction, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        StatusTag(wiredStatus.label, statusColorClean(wiredStatus))
                    }
                    if (step != SocketStep.COMPLETED) {
                        Text(
                            "Kablo takılıp çıkarıldığında durum kendiliğinden güncellenir.",
                            color = TextMuted,
                            fontSize = 12.sp
                        )
                    }
                }
            } else {
                val wlStatus = if (wirelessPassed) TestStatus.PASS else TestStatus.PENDING
                FlatCard(borderColor = if (wirelessPassed) AccentGreen else AccentBlue) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Kablosuz Şarj Pedi", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        StatusTag(wlStatus.label, statusColorClean(wlStatus))
                    }
                    Text(
                        if (wirelessPassed) "Kablosuz şarj bağlantısı algılandı."
                        else "Cihazı kablosuz şarj pedinin üzerine yerleştirin. Cihaz desteklemiyorsa alttan kapatabilirsiniz.",
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                }
            }

            FlatCard {
                SectionLabel("Canlı Ölçümler")
                KeyValueRow("Seviye ve Durum", "%${state.levelPct} (${state.statusText})", mono = true)
                KeyValueRow("Bağlantı", state.pluggedText, if (state.isPlugged) AccentGreen else TextMuted)
                KeyValueRow("Sağlık", state.healthText, if (state.isHealthy) AccentGreen else AccentRed)
                KeyValueRow(
                    "Sıcaklık",
                    String.format(Locale.US, "%.1f C", state.tempC),
                    if (tempWarning) AccentRed else TextPrimary,
                    mono = true
                )
                KeyValueRow("Voltaj", "${state.voltageMv} mV", mono = true)
                KeyValueRow("Anlık Akım", "${state.currentMa} mA", AccentBlue, mono = true)
                KeyValueRow("Tahmini Güç", String.format(Locale.US, "%.2f W", state.powerWatts), mono = true)
                if (state.chargeCounterMah > 0) {
                    KeyValueRow("Mevcut Yük", "${state.chargeCounterMah} mAh", mono = true)
                }
                KeyValueRow("Teknoloji", state.technology, TextMuted)
            }

            if (rootBattery != null) {
                FlatCard(borderColor = AccentGreen.copy(alpha = 0.6f)) {
                    SectionLabel("Root Pil Telemetrisi")
                    rootBattery.cycleCount?.let { KeyValueRow("Şarj Döngüsü", "$it döngü", AccentGreen, mono = true) }
                    rootBattery.sohPct?.let { KeyValueRow("Gerçek Kapasite (SOH)", "%$it", AccentGreen, mono = true) }
                    if (rootBattery.fullCapacityMah != null && rootBattery.designCapacityMah != null) {
                        KeyValueRow("Dolu / Tasarım", "${rootBattery.fullCapacityMah} / ${rootBattery.designCapacityMah} mAh", mono = true)
                    }
                    KeyValueRow("Şarj Protokolü", rootBattery.chargingProtocol, AccentBlue)
                }
            }

            if (tempHistory.size >= 2) {
                FlatCard {
                    SectionLabel("Canlı Sıcaklık Eğrisi")
                    val minT = (tempHistory.minOrNull() ?: 20f) - 1.5f
                    val maxT = (tempHistory.maxOrNull() ?: 40f) + 1.5f
                    val span = (maxT - minT).coerceAtLeast(3f)
                    Canvas(modifier = Modifier.fillMaxWidth().height(54.dp)) {
                        val stepX = size.width / (tempHistory.size - 1).coerceAtLeast(1)
                        val path = Path()
                        tempHistory.forEachIndexed { idx, t ->
                            val x = idx * stepX
                            val norm = ((t - minT) / span).coerceIn(0f, 1f)
                            val y = size.height - norm * size.height
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(
                            path = path,
                            color = if (tempWarning) AccentRed else AccentBlue,
                            style = Stroke(width = 3f, cap = StrokeCap.Round)
                        )
                        val lastT = tempHistory.last()
                        val lastY = size.height - (((lastT - minT) / span).coerceIn(0f, 1f) * size.height)
                        drawCircle(
                            color = if (tempWarning) AccentRed else AccentGreen,
                            radius = 5f,
                            center = Offset(size.width, lastY)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            if (step != SocketStep.COMPLETED) {
                OutlinedButton(
                    onClick = {
                        wiredRecorded = true
                        onResultRecorded(
                            TestResult(
                                category = TestCategory.BATTERY,
                                testName = "Batarya ve Şarj Soketi",
                                status = TestStatus.FAIL,
                                measuredValue = String.format(Locale.US, "Soket doğrulanamadı, %.1f C, %d mV", state.tempC, state.voltageMv)
                            )
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Text("Soket Algılanmıyor", color = AccentAmber, fontSize = 13.sp)
                }
            }
            if (onNextInFlow != null) {
                OutlinedButton(
                    onClick = onNextInFlow,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Text("Sonraki Test: Ses ve Titreşim", color = TextPrimary, fontSize = 13.sp)
                }
            } else if (step == SocketStep.COMPLETED) {
                Button(
                    onClick = onBack,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text("Ana Sayfaya Dön", color = NavyBg, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
