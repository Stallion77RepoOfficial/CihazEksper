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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cihazeksper.app.data.model.DeviceSnapshot
import com.cihazeksper.app.data.model.TestCategory
import com.cihazeksper.app.data.model.TestStatus
import com.cihazeksper.app.hardware.FullRootAuditBundle
import com.cihazeksper.app.hardware.RootSection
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
    isRootMode: Boolean,
    rootAudit: FullRootAuditBundle,
    isRootBusy: Boolean,
    errorMessage: String? = null,
    onDismissError: () -> Unit = {},
    onStartQuickFlow: () -> Unit,
    onResetSession: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenRootSection: (RootSection) -> Unit,
    onRunFullRootAudit: () -> Unit,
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
    val supportedHwCount = remember(snapshot.capabilities) {
        snapshot.capabilities.count { it.supported }
    }
    val totalHwCount = snapshot.capabilities.size
    val rootGranted = isRootMode && rootAudit.status.isRootGranted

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
            // Ust baslik + sag ustte Ayarlar simgesi (surum bilgisi Ayarlar en altta)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "CihazEksper",
                        color = TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.3).sp
                    )
                    if (isRootMode) {
                        Surface(
                            onClick = onOpenSettings,
                            color = if (rootGranted) AccentGreen.copy(alpha = 0.14f) else AccentAmber.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, if (rootGranted) AccentGreen.copy(alpha = 0.6f) else AccentAmber.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = if (rootGranted) "ROOT" else "ROOT YOK",
                                color = if (rootGranted) AccentGreen else AccentAmber,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Surface(
                    onClick = onOpenSettings,
                    color = CardBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (rootGranted) AccentGreen.copy(alpha = 0.55f) else CardBorder),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Ayarlar",
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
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

            // Cihaz ozet karti (Root modunda cekirdek telemetrisiyle zenginlesir)
            FlatCard(borderColor = if (rootGranted) AccentGreen.copy(alpha = 0.5f) else CardBorder) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(snapshot.deviceModel, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (rootGranted) "${snapshot.androidVersion}  |  ${rootAudit.status.suVersion}"
                            else snapshot.androidVersion,
                            color = TextMuted,
                            fontSize = 12.sp
                        )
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

                // Root modunda ek cekirdek telemetri satiri
                if (isRootMode) {
                    HorizontalDivider(color = CardBorder)
                    if (rootGranted) {
                        val t = rootAudit.telemetry
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            SpecCell("Döngü / SOH", "${t.batteryCycle.replace(" döngü", "")} / ${t.batterySohPct}", AccentGreen)
                            SpecCell("UFS Ömrü", t.ufsWear, AccentBlue)
                            SpecCell("Güvenlik", t.securitySummary, TextPrimary)
                            SpecCell("CPU Tepe", t.cpuPeakTempC, AccentAmber)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isRootBusy) "libsu bağlantısı kuruluyor..."
                                else "Root yetkisi bekleniyor (Ayarlar'dan denetleyin)",
                                color = AccentAmber,
                                fontSize = 11.5.sp,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onOpenSettings, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                                Text("Ayarlar", color = AccentBlue, fontSize = 11.5.sp)
                            }
                        }
                    }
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

            // Sadece Root (libsu) modu acikken ana menuye eklenen Derin Servis modulleri
            if (isRootMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionLabel("Derin Servis Testleri (Root / libsu)")
                    TextButton(
                        onClick = onRunFullRootAudit,
                        enabled = !isRootBusy,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Text(
                            if (isRootBusy) "Taranıyor..." else "Tümünü Tara",
                            color = AccentGreen,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                val t = rootAudit.telemetry
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModuleTile(
                        title = "Pil Döngüsü ve SOH",
                        subtitle = if (rootGranted && t.batterySohPct != "-") "${t.batteryCycle}, SOH ${t.batterySohPct}" else "Döngü, gerçek kapasite, IC",
                        icon = Icons.Default.BatterySaver,
                        iconTint = AccentGreen,
                        status = rootAudit.battery?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.BATTERY) }
                    )
                    ModuleTile(
                        title = "Knox ve Bootloader",
                        subtitle = if (rootGranted && t.securitySummary != "-") t.securitySummary else "AVB, kilit, SELinux, seri no",
                        icon = Icons.Default.VerifiedUser,
                        iconTint = AccentGreen,
                        status = rootAudit.security?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.SECURITY) }
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModuleTile(
                        title = "UFS / NAND Ömrü",
                        subtitle = if (rootGranted && t.ufsWear != "-") "Aşınma ${t.ufsWear}, EOL" else "Çip aşınma, EOL, I/O hata",
                        icon = Icons.Default.Memory,
                        iconTint = AccentGreen,
                        status = rootAudit.storage?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.STORAGE) }
                    )
                    ModuleTile(
                        title = "SoC ve Termal Zone",
                        subtitle = if (rootGranted && t.cpuPeakTempC != "-") "CPU ${t.cpuPeakTempC}, GPU ${t.gpuLiveMhz}" else "Termal bölgeler, MHz, GPU",
                        icon = Icons.Default.Thermostat,
                        iconTint = AccentGreen,
                        status = rootAudit.socThermal?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.SOC_THERMAL) }
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModuleTile(
                        title = "Oto IMEI 1/2 ve Modem",
                        subtitle = if (rootGranted && t.autoImeiCount > 0) "${t.autoImeiCount} IMEI okundu, baz bant" else "Otomatik IMEI, 5G/LTE, EFS",
                        icon = Icons.Default.SimCard,
                        iconTint = AccentGreen,
                        status = rootAudit.modemImei?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.MODEM_IMEI) }
                    )
                    ModuleTile(
                        title = "Parça Kimliği ve Log",
                        subtitle = if (rootAudit.partsLog != null) "Hata: ${rootAudit.partsLog.kernelErrorCount}, panel/kamera" else "Panel ID, kamera, dmesg",
                        icon = Icons.Default.DeveloperBoard,
                        iconTint = AccentGreen,
                        status = rootAudit.partsLog?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.PARTS_LOG) }
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModuleTile(
                        title = "Güç ve Wakelock",
                        subtitle = if (rootAudit.powerDrain?.voltageSagMv != null) "Düşüm ${rootAudit.powerDrain.voltageSagMv} mV, SIOP" else "Akım, iç direnç, boşta akış",
                        icon = Icons.Default.Bolt,
                        iconTint = AccentGreen,
                        status = rootAudit.powerDrain?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.POWER_DRAIN) }
                    )
                    ModuleTile(
                        title = "LPDDR ve Panic Log",
                        subtitle = if (rootAudit.memoryCrash != null) "Panic: ${rootAudit.memoryCrash.pstorePanicCount}, PSI" else "DRAM çip, PSI, pstore",
                        icon = Icons.Default.SdStorage,
                        iconTint = AccentGreen,
                        status = rootAudit.memoryCrash?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.MEMORY_CRASH) }
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModuleTile(
                        title = "RF Çip Teşhisi",
                        subtitle = if (rootAudit.rfChips != null) rootAudit.rfChips.wifiLinkDetail else "Wi-Fi 6E/7, BT, NFC, GNSS",
                        icon = Icons.Default.Router,
                        iconTint = AccentGreen,
                        status = rootAudit.rfChips?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.RF_CHIPS) }
                    )
                    ModuleTile(
                        title = "Konnektör ve Mekanik",
                        subtitle = if (rootAudit.calibrationMech?.connectorDisconnected != null) "Kopuk hat: ${rootAudit.calibrationMech.connectorDisconnected}, FP IC" else "B2B kablo, parmak izi, menteşe",
                        icon = Icons.Default.Build,
                        iconTint = AccentGreen,
                        status = rootAudit.calibrationMech?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.CALIBRATION_MECH) }
                    )
                }
            }

            SectionLabel(if (isRootMode) "Standart Donanım Testleri" else "Donanım Testleri")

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
                    subtitle = if (rootGranted) "Kablo, döngü, SOH %, voltaj" else "Kablo, kablosuz, voltaj",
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
                    subtitle = if (rootGranted) "3B sahne, MHz, termal zone" else "3B sahne, FPS, termal",
                    icon = Icons.Default.Speed,
                    status = categoryStatuses[TestCategory.STRESS],
                    modifier = Modifier.weight(1f),
                    onClick = onOpenStressTest
                )
                ModuleTile(
                    title = "Depolama",
                    subtitle = if (rootGranted) "Yazma, okuma, 4K, UFS ömrü" else "Yazma, okuma, 4K IOPS",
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
                    title = "Bağlantılar",
                    subtitle = "Wi-Fi, Bluetooth, NFC, GPS",
                    icon = Icons.Default.Wifi,
                    status = categoryStatuses[TestCategory.CONNECTIVITY],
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
private fun SpecCell(label: String, value: String, valueColor: Color = TextPrimary) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(label, color = TextMuted, fontSize = 10.5.sp)
        Text(value, color = valueColor, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, fontFamily = FontFamily.Monospace, maxLines = 1)
    }
}

@Composable
private fun ModuleTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    status: TestStatus?,
    modifier: Modifier = Modifier,
    iconTint: Color = AccentBlue,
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
                Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(19.dp))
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
