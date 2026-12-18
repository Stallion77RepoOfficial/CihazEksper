package com.cihazeksper.app.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cihazeksper.app.data.model.TestCategory
import com.cihazeksper.app.data.model.TestResult
import com.cihazeksper.app.data.model.TestStatus
import com.cihazeksper.app.ui.components.*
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
    val formattedValue: String = "Veri bekleniyor",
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
            SensorSpec(Sensor.TYPE_ACCELEROMETER, "İvmeölçer", "m/s²", "Cihazı eğin veya sallayın"),
            SensorSpec(Sensor.TYPE_GYROSCOPE, "Jiroskop", "rad/s", "Cihazı sağa ve sola döndürün"),
            SensorSpec(Sensor.TYPE_MAGNETIC_FIELD, "Manyetometre", "µT", "Cihazın yönünü çevirin"),
            SensorSpec(Sensor.TYPE_PROXIMITY, "Yakınlık Sensörü", "cm", "Elinizi ekranın üst kısmına yaklaştırın"),
            SensorSpec(Sensor.TYPE_LIGHT, "Ortam Işığı", "lx", "Üst sensörü elinizle kapatıp açın"),
            SensorSpec(Sensor.TYPE_PRESSURE, "Barometre", "hPa", "Atmosfer basıncı okunuyor"),
            SensorSpec(Sensor.TYPE_ROTATION_VECTOR, "Dönüş Vektörü", "", "Cihazın açısını değiştirin"),
            SensorSpec(Sensor.TYPE_STEP_COUNTER, "Adım Sayar", "adım", "Sensör verisi okunuyor")
        )
    }

    val sensorManager = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val totalDeviceSensors = remember { sensorManager.getSensorList(Sensor.TYPE_ALL).size }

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
                val primary = findAllSensorsForType(spec.type).firstOrNull()
                this[spec.type] = LiveSensorReading(
                    spec = spec,
                    hardwareName = primary?.name,
                    maxRange = primary?.maximumRange ?: 5f,
                    available = primary != null,
                    formattedValue = if (primary != null) "Tepki bekleniyor" else "Yok"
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
                    Sensor.TYPE_GYROSCOPE -> (abs(v0) + abs(v1) + abs(v2)) >= 0.55f
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        val mag = sqrt(v0 * v0 + v1 * v1 + v2 * v2)
                        val delta = abs(v0 - first[0]) + abs(v1 - first[1]) + abs(v2 - first[2])
                        mag >= 10f && (delta >= 2.0f || newCount >= 18)
                    }
                    Sensor.TYPE_PROXIMITY -> {
                        val isNear = (v0 == 0f) || (v0 < maxRange * 0.85f)
                        val changed = abs(v0 - first[0]) > 0.01f
                        isNear || changed
                    }
                    Sensor.TYPE_LIGHT -> {
                        val range = newMax - newMin
                        range >= 4f || (first[0] > 0f && range >= first[0] * 0.18f)
                    }
                    Sensor.TYPE_PRESSURE -> v0 in 700f..1150f
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        val delta = abs(v0 - first[0]) + abs(v1 - first[1]) + abs(v2 - first[2])
                        delta >= 0.08f
                    }
                    Sensor.TYPE_STEP_COUNTER -> v0 >= 0f
                    else -> newCount >= 2
                }

                val text = when (type) {
                    Sensor.TYPE_PROXIMITY -> {
                        val nearTag = if (v0 < maxRange * 0.85f || v0 == 0f) "Yakın" else "Uzak"
                        String.format(Locale.US, "%.1f %s (%s)", v0, current.spec.unit, nearTag)
                    }
                    Sensor.TYPE_LIGHT, Sensor.TYPE_PRESSURE -> {
                        String.format(Locale.US, "%.1f %s", v0, current.spec.unit)
                    }
                    Sensor.TYPE_STEP_COUNTER -> {
                        String.format(Locale.US, "%.0f %s", v0, current.spec.unit)
                    }
                    else -> {
                        String.format(Locale.US, "X %.2f  Y %.2f  Z %.2f %s", v0, v1, v2, current.spec.unit).trim()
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

        specs.forEach { spec ->
            val sensors = findAllSensorsForType(spec.type)
            val delayMode = if (spec.type == Sensor.TYPE_PROXIMITY || spec.type == Sensor.TYPE_LIGHT || spec.type == Sensor.TYPE_STEP_COUNTER) {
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
                    measuredValue = r.formattedValue
                )
            )
        }
    }

    LaunchedEffect(allVerified) {
        if (allVerified && !allFinishedSent) {
            allFinishedSent = true
            commitResults()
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
            DiagnosticTopBar(
                title = "Sensörler",
                subtitle = "$verifiedCount / $availableCount doğrulandı",
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(specs) { spec ->
                    val r = readings[spec.type] ?: return@items
                    val border = when {
                        !r.available -> CardBorder
                        r.verified -> AccentGreen.copy(alpha = 0.7f)
                        else -> CardBorder
                    }
                    FlatCard(borderColor = border) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(r.spec.title, color = TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                            StatusTag(
                                label = when {
                                    !r.available -> "Yok"
                                    r.verified -> TestStatus.PASS.label
                                    else -> TestStatus.PENDING.label
                                },
                                color = when {
                                    !r.available -> TextMuted
                                    r.verified -> AccentGreen
                                    else -> TextMuted
                                }
                            )
                        }
                        if (r.hardwareName != null) {
                            Text(r.hardwareName, color = TextMuted, fontSize = 11.sp)
                        }
                        Text(
                            r.formattedValue,
                            color = if (r.verified) AccentGreen else AccentBlue,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        if (r.available && !r.verified) {
                            Text(r.spec.actionHint, color = TextMuted, fontSize = 11.5.sp)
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
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Text(
                        "Kalanları Kaldı İşaretle ($verifiedCount/$availableCount)",
                        color = AccentAmber,
                        fontSize = 12.5.sp
                    )
                }
            }
            if (onNextInFlow != null) {
                OutlinedButton(
                    onClick = onNextInFlow,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Text("Sonraki Test: CPU / GPU / RAM", color = TextPrimary, fontSize = 13.sp)
                }
            } else if (allVerified) {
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
