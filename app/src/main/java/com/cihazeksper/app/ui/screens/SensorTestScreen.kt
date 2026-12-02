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
import java.util.Locale

private data class SensorSpec(
    val type: Int,
    val title: String,
    val unit: String,
    val hint: String
)

private data class LiveSensorReading(
    val spec: SensorSpec,
    val hardwareName: String?,
    val available: Boolean,
    val formattedValue: String = "Veri bekleniyor...",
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
            SensorSpec(Sensor.TYPE_ACCELEROMETER, "İvmeölçer (Accelerometer)", "m/s²", "Telefonu hafifçe eğin veya sallayın"),
            SensorSpec(Sensor.TYPE_GYROSCOPE, "Jiroskop (Gyroscope)", "rad/s", "Telefonu kendi ekseninde döndürün"),
            SensorSpec(Sensor.TYPE_MAGNETIC_FIELD, "Manyetometre / Pusula", "µT", "Yönü çevirerek manyetik alanı test edin"),
            SensorSpec(Sensor.TYPE_PROXIMITY, "Yakınlık Sensörü (Proximity)", "cm", "Elinizi üst ahizeye yaklaştırıp çekin"),
            SensorSpec(Sensor.TYPE_LIGHT, "Ortam Işığı (Light)", "lx", "Sensörü elinizle kapatıp ışığa tutun"),
            SensorSpec(Sensor.TYPE_PRESSURE, "Barometre (Basınç)", "hPa", "Varsa ortam atmosfer basıncını okur")
        )
    }

    val sensorManager = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val totalDeviceSensors = remember { sensorManager.getSensorList(Sensor.TYPE_ALL).size }

    val readings = remember {
        mutableStateMapOf<Int, LiveSensorReading>().apply {
            specs.forEach { spec ->
                val hw = sensorManager.getDefaultSensor(spec.type)
                this[spec.type] = LiveSensorReading(
                    spec = spec,
                    hardwareName = hw?.name,
                    available = hw != null,
                    formattedValue = if (hw != null) "Dinleniyor..." else "Bu cihazda bulunmuyor"
                )
            }
        }
    }

    var savedSummary by remember { mutableStateOf(false) }

    // Kisisel kisit: SensorManager canli okuma + DisposableEffect ile sızıntı onleme
    DisposableEffect(sensorManager) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val type = event.sensor.type
                val current = readings[type] ?: return
                val text = when (event.values.size) {
                    1 -> String.format(Locale.US, "%.2f %s", event.values[0], current.spec.unit)
                    else -> String.format(
                        Locale.US,
                        "X: %.2f  Y: %.2f  Z: %.2f %s",
                        event.values[0],
                        event.values.getOrElse(1) { 0f },
                        event.values.getOrElse(2) { 0f },
                        current.spec.unit
                    )
                }
                val newCount = current.sampleCount + 1
                readings[type] = current.copy(
                    formattedValue = text,
                    sampleCount = newCount,
                    verified = newCount >= 2
                )
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        specs.forEach { spec ->
            sensorManager.getDefaultSensor(spec.type)?.let { sensor ->
                sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            }
        }

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    val availableCount = readings.values.count { it.available }
    val verifiedCount = readings.values.count { it.available && it.verified }

    fun saveSensorResults() {
        readings.values.filter { it.available }.forEach { r ->
            onResultRecorded(
                TestResult(
                    category = TestCategory.SENSOR,
                    testName = r.spec.title,
                    status = if (r.verified) TestStatus.PASS else TestStatus.WARN,
                    measuredValue = "${r.formattedValue} (${r.sampleCount} örnek)"
                )
            )
        }
        savedSummary = true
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
                    Text("Kişisel Kısıt: Canlı SensorManager ($verifiedCount/$availableCount doğrulandı • Toplam $totalDeviceSensors sensör)", color = TextMuted, fontSize = 11.sp)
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
                                        !r.available -> "Yok"
                                        r.verified -> "✓ Geçti"
                                        else -> "Bekliyor"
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
                            Text(r.formattedValue, color = AccentBlue, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Text(r.spec.hint, color = TextMuted, fontSize = 10.sp)
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { saveSensorResults() },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Text(
                        if (savedSummary) "✓ Sensör Sonuçları Kaydedildi" else "Sensör Sonuçlarını Kaydet",
                        color = NavyBg,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            if (onNextInFlow != null) {
                Button(
                    onClick = {
                        if (!savedSummary) saveSensorResults()
                        onNextInFlow()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text("Sonraki Adım: Ekspertiz Raporu & Skor →", color = NavyBg, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
