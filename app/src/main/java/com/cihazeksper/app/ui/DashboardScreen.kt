package com.cihazeksper.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cihazeksper.app.data.model.DeviceSnapshot
import com.cihazeksper.app.data.model.TestCategory
import com.cihazeksper.app.data.model.TestStatus
import com.cihazeksper.app.ui.components.FlatCard
import com.cihazeksper.app.ui.components.SectionLabel
import com.cihazeksper.app.ui.components.statusColorClean
import com.cihazeksper.app.ui.theme.*
import java.util.Locale

@Composable
fun DashboardScreen(
    snapshot: DeviceSnapshot,
    categoryStatuses: Map<TestCategory, TestStatus>,
    completedTestCount: Int,
    savedHistoryCount: Int,
    errorMessage: String? = null,
    onDismissError: () -> Unit = {},
    onStartQuickFlow: () -> Unit,
    onResetSession: () -> Unit = {},
    onOpenHardwareInventory: () -> Unit,
    onOpenScreenTest: () -> Unit,
    onOpenBatteryTest: () -> Unit,
    onOpenAudioTest: () -> Unit,
    onOpenSensorTest: () -> Unit,
    onOpenStressTest: () -> Unit,
    onOpenStorageTest: () -> Unit,
    onOpenBiometricCameraTest: () -> Unit,
    onOpenConnectivityImeiTest: () -> Unit,
    onOpenReport: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenCompare: () -> Unit
) {
    val context = LocalContext.current
    val appVersion = remember(context) {
        runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            "v${info.versionName ?: "0.3.4"}"
        }.getOrDefault("v0.3.4")
    }
    val supportedHwCount = remember(snapshot.capabilities) {
        snapshot.capabilities.count { it.supported }
    }
    val totalHwCount = snapshot.capabilities.size

    fun combinedStatus(vararg cats: TestCategory): TestStatus? {
        val statuses = cats.mapNotNull { categoryStatuses[it] }
        if (statuses.isEmpty()) return null
        return when {
            TestStatus.FAIL in statuses -> TestStatus.FAIL
            TestStatus.WARN in statuses -> TestStatus.WARN
            TestStatus.PASS in statuses -> TestStatus.PASS
            else -> null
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
            // Ust baslik
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "CihazEksper",
                    color = TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.3).sp
                )
                Text(
                    text = appVersion,
                    color = TextMuted,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            errorMessage?.let { err ->
                FlatCard(borderColor = AccentRed) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(err, color = AccentRed, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        TextButton(onClick = onDismissError) {
                            Text("Kapat", color = TextPrimary, fontSize = 12.sp)
                        }
                    }
                }
            }

            // Cihaz ozet karti
            FlatCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(snapshot.deviceModel, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(snapshot.androidVersion, color = TextMuted, fontSize = 12.sp)
                    }
                    Text(
                        text = snapshot.networkLabel,
                        color = if (snapshot.hasInternet) AccentBlue else TextMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                HorizontalDivider(color = CardBorder)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SpecCell("RAM", snapshot.totalRamGb)
                    SpecCell("CPU", "${snapshot.cpuCores} Çek.")
                    SpecCell("Depolama", "${snapshot.storageFreeGb} boş")
                    SpecCell("Ekran", "${snapshot.refreshRateHz} Hz")
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SpecCell("Pil", "%${snapshot.batteryLevelPct}")
                    SpecCell("Sıcaklık", String.format(Locale.US, "%.1f C", snapshot.batteryTempC))
                    SpecCell("Sensör", "${snapshot.sensorCount}")
                    SpecCell("Donanım", "$supportedHwCount/$totalHwCount")
                }
            }

            // Donanim envanteri girisi
            Surface(
                onClick = onOpenHardwareInventory,
                color = CardBg,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Donanım Envanteri", color = TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                        Text(
                            "$supportedHwCount / $totalHwCount donanım bileşeni bu cihazda mevcut",
                            color = TextMuted,
                            fontSize = 11.5.sp
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Donanım Envanteri",
                        tint = TextMuted
                    )
                }
            }

            // Ana aksiyon
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onStartQuickFlow,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Tüm Testleri Başlat", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
                if (completedTestCount > 0) {
                    OutlinedButton(
                        onClick = onResetSession,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Sıfırla", color = TextPrimary, fontSize = 13.sp)
                    }
                }
            }

            SectionLabel("Donanım Testleri")

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModuleTile(
                    title = "Ekran",
                    subtitle = "Dokunmatik, çoklu, piksel",
                    icon = Icons.Default.Smartphone,
                    status = categoryStatuses[TestCategory.SCREEN],
                    modifier = Modifier.weight(1f),
                    onClick = onOpenScreenTest
                )
                ModuleTile(
                    title = "Batarya ve Şarj",
                    subtitle = "Kablo, kablosuz, voltaj",
                    icon = Icons.Default.BatteryChargingFull,
                    status = categoryStatuses[TestCategory.BATTERY],
                    modifier = Modifier.weight(1f),
                    onClick = onOpenBatteryTest
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModuleTile(
                    title = "Ses ve Titreşim",
                    subtitle = "Mikrofon, hoparlör, jack",
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    status = categoryStatuses[TestCategory.AUDIO],
                    modifier = Modifier.weight(1f),
                    onClick = onOpenAudioTest
                )
                ModuleTile(
                    title = "Sensörler",
                    subtitle = "İvme, jiro, yakınlık, ışık",
                    icon = Icons.Default.Sensors,
                    status = categoryStatuses[TestCategory.SENSOR],
                    modifier = Modifier.weight(1f),
                    onClick = onOpenSensorTest
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModuleTile(
                    title = "CPU / GPU / RAM",
                    subtitle = "3B sahne, FPS, termal",
                    icon = Icons.Default.Speed,
                    status = categoryStatuses[TestCategory.STRESS],
                    modifier = Modifier.weight(1f),
                    onClick = onOpenStressTest
                )
                ModuleTile(
                    title = "Depolama",
                    subtitle = "Yazma, okuma, 4K IOPS",
                    icon = Icons.Default.Storage,
                    status = categoryStatuses[TestCategory.STORAGE],
                    modifier = Modifier.weight(1f),
                    onClick = onOpenStorageTest
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModuleTile(
                    title = "Biyometrik ve Kamera",
                    subtitle = "Parmak izi, yüz, flaş, tuş",
                    icon = Icons.Default.Fingerprint,
                    status = combinedStatus(TestCategory.BIOMETRIC, TestCategory.CAMERA),
                    modifier = Modifier.weight(1f),
                    onClick = onOpenBiometricCameraTest
                )
                ModuleTile(
                    title = "Bağlantı ve IMEI",
                    subtitle = "Wi-Fi, NFC, GPS, Luhn",
                    icon = Icons.Default.Wifi,
                    status = combinedStatus(TestCategory.CONNECTIVITY, TestCategory.IMEI),
                    modifier = Modifier.weight(1f),
                    onClick = onOpenConnectivityImeiTest
                )
            }

            SectionLabel("Rapor ve Kayıtlar")

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModuleTile(
                    title = "Rapor",
                    subtitle = "$completedTestCount test sonucu",
                    icon = Icons.Default.Assessment,
                    status = null,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenReport
                )
                ModuleTile(
                    title = "Geçmiş",
                    subtitle = "$savedHistoryCount kayıtlı rapor",
                    icon = Icons.Default.History,
                    status = null,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenHistory
                )
            }

            Surface(
                onClick = onOpenCompare,
                color = CardBg,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.CompareArrows,
                            contentDescription = "Raporları Karşılaştır",
                            tint = AccentBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text("Geçmiş Raporları Karşılaştır", color = TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                            Text(
                                if (savedHistoryCount >= 2) "$savedHistoryCount kayıtlı raporu yan yana kıyasla"
                                else "Kıyaslama için en az 2 kayıtlı rapor gerekir",
                                color = TextMuted,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun SpecCell(label: String, value: String) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(label, color = TextMuted, fontSize = 10.5.sp)
        Text(value, color = TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun ModuleTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    status: TestStatus?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val border = if (status != null && status != TestStatus.PENDING) statusColorClean(status).copy(alpha = 0.65f) else CardBorder
    Surface(
        onClick = onClick,
        color = CardBg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, border),
        modifier = modifier.height(88.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = title, tint = AccentBlue, modifier = Modifier.size(19.dp))
                if (status != null && status != TestStatus.PENDING) {
                    Text(
                        text = status.label,
                        color = statusColorClean(status),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Column {
                Text(title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(subtitle, color = TextMuted, fontSize = 11.sp, maxLines = 1)
            }
        }
    }
}
