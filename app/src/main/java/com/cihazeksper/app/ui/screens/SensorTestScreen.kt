package com.cihazeksper.app.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Sensors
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
import kotlin.math.abs
import kotlin.math.sqrt

private data class SensorSpec(
    val type: Int,
    val title: String,
    val unit: String,
    val actionHint: String
)

private data class LiveSensorReading(
    val spec: SensorSpec,
    val hardwareName: String?,
    val maxRange: Float,
    val available: Boolean,
    val formattedValue: String = "Sensör bekleniyor...",
    val firstValues: List<Float>? = null,
    val minVal: Float = Float.MAX_VALUE,
    val maxVal: Float = -Float.MAX_VALUE,
    val sampleCount: Int = 0,
    val verified: Boolean = false
)

@Composable
fun SensorTestScreen(
    onBack: () -> Unit,
    onResultRecorded: (TestResult) -> Unit,
    onNextInFlow: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val specs = remember {
        listOf(
            SensorSpec(Sensor.TYPE_ACCELEROMETER, "İvmeölçer (Accelerometer)", "m/s²", "Yapılacak: Telefonu hafifçe eğin veya sallayın"),
            SensorSpec(Sensor.TYPE_GYROSCOPE, "Jiroskop (Gyroscope)", "rad/s", "Yapılacak: Telefonu sağa-sola döndürün"),
            SensorSpec(Sensor.TYPE_MAGNETIC_FIELD, "Manyetometre / Pusula", "µT", "Yapılacak: Telefonun baktığı yönü çevirin"),
            SensorSpec(Sensor.TYPE_PROXIMITY, "Yakınlık Sensörü (Proximity)", "cm", "Yapılacak: Elinizi üst ahizeye/ekran üstüne kapatıp çekin"),
            SensorSpec(Sensor.TYPE_LIGHT, "Ortam Işığı (Light)", "lx", "Yapılacak: Üst sensörü elinizle kapatıp açın"),
            SensorSpec(Sensor.TYPE_PRESSURE, "Barometre (Basınç)", "hPa", "Otomatik atmosfer basıncı okur")
        )
    }

    val sensorManager = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val totalDeviceSensors = remember { sensorManager.getSensorList(Sensor.TYPE_ALL).size }

    // Modern telefonlarda wake-up proximity dahil tum sensorleri bul
    fun findAllSensorsForType(type: Int): List<Sensor> {
        val list = linkedSetOf<Sensor>()
        sensorManager.getDefaultSensor(type, true)?.let { list.add(it) }
        sensorManager.getDefaultSensor(type, false)?.let { list.add(it) }
        list.addAll(sensorManager.getSensorList(type))
        return list.toList()
    }

    val readings = remember {
        mutableStateMapOf<Int, LiveSensorReading>().apply {
            specs.forEach { spec ->
                val found = findAllSensorsForType(spec.type)
                val primary = found.firstOrNull()
                this[spec.type] = LiveSensorReading(
                    spec = spec,
                    hardwareName = primary?.name,
                    maxRange = primary?.maximumRange ?: 5f,
                    available = primary != null,
                    formattedValue = if (primary != null) "Hareket / tepki bekleniyor..." else "Bu cihazda bulunmuyor"
                )
            }
        }
    }

    var allFinishedSent by remember { mutableStateOf(false) }

    DisposableEffect(sensorManager) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val type = event.sensor.type
                val current = readings[type] ?: return
                val vals = event.values
                val v0 = vals.getOrElse(0) { 0f }
                val v1 = vals.getOrElse(1) { 0f }
                val v2 = vals.getOrElse(2) { 0f }
                val first = current.firstValues ?: listOf(v0, v1, v2)
                val newMin = minOf(current.minVal, v0)
                val newMax = maxOf(current.maxVal, v0)
                val newCount = current.sampleCount + 1

                val maxRange = event.sensor.maximumRange.takeIf { it > 0f } ?: current.maxRange

                val isVerifiedNow = current.verified || when (type) {
                    Sensor.TYPE_ACCELEROMETER -> {
                        val delta = abs(v0 - first[0]) + abs(v1 - first[1]) + abs(v2 - first[2])
                        delta >= 1.3f
                    }
                    Sensor.TYPE_GYROSCOPE -> {
                        (abs(v0) + abs(v1) + abs(v2)) >= 0.55f
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        val mag = sqrt(v0 * v0 + v1 * v1 + v2 * v2)
                        val delta = abs(v0 - first[0]) + abs(v1 - first[1]) + abs(v2 - first[2])
                        mag >= 10f && (delta >= 2.0f || newCount >= 18)
                    }
                    Sensor.TYPE_PROXIMITY -> {
                        // Yaklasma (< maxRange) veya 0cm veya ilk degerden farkli herhangi bir degisim
                        val isNear = (v0 == 0f) || (v0 < maxRange * 0.85f)
                        val changed = abs(v0 - first[0]) > 0.01f
                        isNear || changed
                    }
                    Sensor.TYPE_LIGHT -> {
                        val range = newMax - newMin
                        range >= 4f || (first[0] > 0f && range >= first[0] * 0.18f)
                    }
                    Sensor.TYPE_PRESSURE -> {
                        v0 in 700f..1150f
                    }
                    else -> newCount >= 2
                }

                val text = when (type) {
                    Sensor.TYPE_PROXIMITY -> {
                        val nearTag = if (v0 < maxRange * 0.85f || v0 == 0f) "YAKIN ALGILANDI!" else "Uzak"
                        String.format(Locale.US, "%.1f %s (Maks: %.1f) — %s", v0, current.spec.unit, maxRange, nearTag)
                    }
                    Sensor.TYPE_LIGHT, Sensor.TYPE_PRESSURE -> {
                        String.format(Locale.US, "%.1f %s (Değişim: %.1f)", v0, current.spec.unit, newMax - newMin)
                    }
                    else -> {
                        String.format(Locale.US, "X: %.2f  Y: %.2f  Z: %.2f %s", v0, v1, v2, current.spec.unit)
                    }
                }

                readings[type] = current.copy(
                    maxRange = maxRange,
                    formattedValue = text,
                    firstValues = first,
                    minVal = newMin,
                    maxVal = newMax,
                    sampleCount = newCount,
                    verified = isVerifiedNow
                )
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        // Tum uygun sensorleri kaydet (Proximity icin SENSOR_DELAY_NORMAL + wake-up destekli!)
        specs.forEach { spec ->
            val sensors = findAllSensorsForType(spec.type)
            val delayMode = if (spec.type == Sensor.TYPE_PROXIMITY || spec.type == Sensor.TYPE_LIGHT) {
                SensorManager.SENSOR_DELAY_NORMAL
            } else {
                SensorManager.SENSOR_DELAY_UI
            }
            sensors.forEach { s ->
                sensorManager.registerListener(listener, s, delayMode)
            }
        }

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    val availableCount = readings.values.count { it.available }
    val verifiedCount = readings.values.count { it.available && it.verified }
    val allVerified = availableCount > 0 && verifiedCount == availableCount

    fun commitResults() {
        readings.values.filter { it.available }.forEach { r ->
            onResultRecorded(
                TestResult(
                    category = TestCategory.SENSOR,
                    testName = r.spec.title,
                    status = if (r.verified) TestStatus.PASS else TestStatus.FAIL,
                    measuredValue = if (r.verified) "Otomatik doğrulandı (${r.formattedValue})" else "Tepki algılanmadı (${r.formattedValue})"
                )
            )
        }
    }

    // Mevcut tum sensorler otomatik dogrulaninca otomatik kaydet ve rapora gec
    LaunchedEffect(allVerified) {
        if (allVerified && !allFinishedSent) {
            allFinishedSent = true
            commitResults()
            if (onNextInFlow != null) {
                delay(1200L)
                onNextInFlow()
            }
        }
    }

    Scaffold(containerColor = NavyBg) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = TextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Tüm Donanım Sensörleri", color = TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (allVerified) "✓ Tüm sensörler ($verifiedCount/$availableCount) otomatik doğrulandı!"
                        else "Otomatik doğrulama: $verifiedCount/$availableCount (Cihazda toplam $totalDeviceSensors sensör)",
                        color = if (allVerified) AccentGreen else TextMuted,
                        fontSize = 11.5.sp
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(specs) { spec ->
                    val r = readings[spec.type] ?: return@items
                    Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(12.dp)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(
                                        if (r.verified) Icons.Default.CheckCircle else Icons.Default.Sensors,
                                        contentDescription = null,
                                        tint = when {
                                            !r.available -> TextMuted
                                            r.verified -> AccentGreen
                                            else -> AccentBlue
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(r.spec.title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = when {
                                        !r.available -> "Donanım Yok"
                                        r.verified -> "✓ Otomatik Geçti"
                                        else -> "Bekleniyor..."
                                    },
                                    color = when {
                                        !r.available -> TextMuted
                                        r.verified -> AccentGreen
                                        else -> AccentAmber
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (r.hardwareName != null) {
                                Text(r.hardwareName, color = TextMuted, fontSize = 10.sp)
                            }
                            Text(r.formattedValue, color = if (r.verified) AccentGreen else AccentBlue, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            if (r.available && !r.verified) {
                                Text(r.spec.actionHint, color = AccentAmber, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }

            if (!allVerified) {
                OutlinedButton(
                    onClick = {
                        if (!allFinishedSent) {
                            allFinishedSent = true
                            commitResults()
                        }
                        if (onNextInFlow != null) onNextInFlow() else onBack()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Text(
                        "Tepki Vermeyenleri Sorunlu İşaretle & Devam Et ($verifiedCount/$availableCount)",
                        color = AccentAmber,
                        fontSize = 12.sp
                    )
                }
            } else if (onNextInFlow == null) {
                Button(
                    onClick = onBack,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text("Tamamlandı — Ana Sayfaya Dön", color = NavyBg, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
