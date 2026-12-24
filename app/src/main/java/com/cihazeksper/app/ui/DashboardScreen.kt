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
import androidx.compose.ui.text.style.TextOverflow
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
import com.cihazeksper.app.ui.theme.LocalSemanticColors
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
    onOpenHardwareInventory: () -> Unit,
    onOpenScreenTest: () -> Unit,
    onOpenBatteryTest: () -> Unit,
    onOpenAudioTest: () -> Unit,
    onOpenSensorTest: () -> Unit,
    onOpenStressTest: () -> Unit,
    onOpenStorageTest: () -> Unit,
    onOpenBiometricCameraTest: () -> Unit,
    onOpenConnectivityTest: () -> Unit,
    onOpenReport: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenCompare: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current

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

    Scaffold(containerColor = cs.background) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                        style = MaterialTheme.typography.headlineSmall,
                        color = cs.onBackground
                    )
                    if (isRootMode) {
                        val badgeColor = if (rootGranted) sem.pass else sem.warn
                        Surface(
                            onClick = onOpenSettings,
                            color = badgeColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (rootGranted) "ROOT" else "ROOT YOK",
                                color = badgeColor,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                FilledTonalIconButton(
                    onClick = onOpenSettings,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = if (rootGranted) cs.primaryContainer else cs.surfaceContainerHigh,
                        contentColor = if (rootGranted) cs.onPrimaryContainer else cs.onSurface
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Ayarlar",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            errorMessage?.let { err ->
                FlatCard(
                    borderColor = sem.fail.copy(alpha = 0.6f),
                    backgroundColor = sem.failContainer.copy(alpha = 0.35f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(err, color = sem.fail, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        TextButton(onClick = onDismissError) {
                            Text("Kapat", color = cs.onSurface)
                        }
                    }
                }
            }

            FlatCard(
                borderColor = if (rootGranted) cs.primary.copy(alpha = 0.45f) else null
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = snapshot.deviceModel,
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface
                        )
                        Text(
                            text = if (rootGranted) "${snapshot.androidVersion} · ${rootAudit.status.suVersion}"
                            else snapshot.androidVersion,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = if (snapshot.hasInternet) cs.primaryContainer else cs.surfaceContainerHigh,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = snapshot.networkLabel,
                            color = if (snapshot.hasInternet) cs.onPrimaryContainer else cs.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))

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

                if (isRootMode) {
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
                    if (rootGranted) {
                        val t = rootAudit.telemetry
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            SpecCell("Döngü / SOH", "${t.batteryCycle.replace(" döngü", "")} / ${t.batterySohPct}", sem.pass)
                            SpecCell("UFS", t.ufsWear, cs.primary)
                            SpecCell("Güvenlik", t.securitySummary, cs.onSurface)
                            SpecCell("CPU Tepe", t.cpuPeakTempC, sem.warn)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isRootBusy) "Root bağlantısı kuruluyor" else "Root izni bekleniyor",
                                color = sem.warn,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = onOpenSettings,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Text("Ayarlar", color = cs.primary)
                            }
                        }
                    }
                }
            }

            Surface(
                onClick = onOpenHardwareInventory,
                color = cs.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.75f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Donanım Envanteri",
                            style = MaterialTheme.typography.titleSmall,
                            color = cs.onSurface
                        )
                        Text(
                            text = "$supportedHwCount / $totalHwCount bileşen algılandı",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = cs.onSurfaceVariant
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onStartQuickFlow,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Tüm Testleri Başlat", style = MaterialTheme.typography.labelLarge)
                }
                if (completedTestCount > 0 || rootAudit.hasAnyResult) {
                    FilledTonalButton(
                        onClick = onResetSession,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Sıfırla", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            if (isRootMode) {
                SectionLabel("Derin Servis Testleri (20)")

                val t = rootAudit.telemetry
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModuleTile(
                        title = "Pil Döngüsü ve Ömür",
                        subtitle = if (rootGranted && t.batterySohPct != "-") "${t.batteryCycle}, SOH ${t.batterySohPct}" else "Döngü, SOH, geçmiş",
                        icon = Icons.Default.BatterySaver,
                        iconTint = sem.pass,
                        status = rootAudit.battery?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.BATTERY) }
                    )
                    ModuleTile(
                        title = "Pil Orijinallik",
                        subtitle = "OEM çip, ilk kullanım, BSOH",
                        icon = Icons.Default.Verified,
                        iconTint = sem.pass,
                        status = rootAudit.batteryAuth?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.BATTERY_AUTH) }
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModuleTile(
                        title = "Şarj Devresi ve PMIC",
                        subtitle = "Akım, PD/PPS, şarj IC",
                        icon = Icons.Default.ElectricalServices,
                        iconTint = sem.pass,
                        status = rootAudit.chargerPmic?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.CHARGER_PMIC) }
                    )
                    ModuleTile(
                        title = "Silikon ECC ve NPU",
                        subtitle = "L1/L2/L3 ECC, NPU, TSP",
                        icon = Icons.Default.PrecisionManufacturing,
                        iconTint = sem.pass,
                        status = rootAudit.siliconNpuTsp?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.SILICON_NPU_TSP) }
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModuleTile(
                        title = "Knox ve Bootloader",
                        subtitle = if (rootGranted && t.securitySummary != "-") t.securitySummary else "AVB, kilit, SELinux",
                        icon = Icons.Default.VerifiedUser,
                        iconTint = sem.pass,
                        status = rootAudit.security?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.SECURITY) }
                    )
                    ModuleTile(
                        title = "DRM, Keybox ve TEE",
                        subtitle = "Widevine L1/L3, KeyMint",
                        icon = Icons.Default.Key,
                        iconTint = sem.pass,
                        status = rootAudit.drmKeystore?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.DRM_KEYSTORE) }
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModuleTile(
                        title = "UFS / NAND Ömrü",
                        subtitle = if (rootGranted && t.ufsWear != "-") "Aşınma ${t.ufsWear}" else "Çip aşınma, EOL, I/O",
                        icon = Icons.Default.Memory,
                        iconTint = sem.pass,
                        status = rootAudit.storage?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.STORAGE) }
                    )
                    ModuleTile(
                        title = "SoC ve Termal Bölgeler",
                        subtitle = if (rootGranted && t.cpuPeakTempC != "-") "CPU ${t.cpuPeakTempC}, GPU ${t.gpuLiveMhz}" else "Termal sensörler, MHz",
                        icon = Icons.Default.Thermostat,
                        iconTint = sem.pass,
                        status = rootAudit.socThermal?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.SOC_THERMAL) }
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModuleTile(
                        title = "IMEI 1/2 ve Modem",
                        subtitle = "IMEI, baz bant, EFS",
                        icon = Icons.Default.SimCard,
                        iconTint = sem.pass,
                        status = rootAudit.modemImei?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.MODEM_IMEI) }
                    )
                    ModuleTile(
                        title = "5G NR, VoLTE ve eSIM",
                        subtitle = "RSRP, SINR, IMS, eUICC",
                        icon = Icons.Default.CellTower,
                        iconTint = sem.pass,
                        status = rootAudit.cellularDeep?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.CELLULAR_DEEP) }
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModuleTile(
                        title = "Panel, Kamera ve Log",
                        subtitle = "Panel ID, sensörler, dmesg",
                        icon = Icons.Default.DeveloperBoard,
                        iconTint = sem.pass,
                        status = rootAudit.partsLog?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.PARTS_LOG) }
                    )
                    ModuleTile(
                        title = "Ekran Kalibrasyonu",
                        subtitle = "HDR10+, DCI-P3, LTPO",
                        icon = Icons.Default.DisplaySettings,
                        iconTint = sem.pass,
                        status = rootAudit.displayDeep?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.DISPLAY_DEEP) }
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModuleTile(
                        title = "Kamera ISP ve OIS",
                        subtitle = "HAL, OIS test, flaş sürücü",
                        icon = Icons.Default.CameraAlt,
                        iconTint = sem.pass,
                        status = rootAudit.cameraIsp?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.CAMERA_ISP) }
                    )
                    ModuleTile(
                        title = "Ses Codec ve Haptik",
                        subtitle = "DAC, ALSA, LDAC, LRA",
                        icon = Icons.Default.GraphicEq,
                        iconTint = sem.pass,
                        status = rootAudit.audioCodec?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.AUDIO_CODEC) }
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModuleTile(
                        title = "Güç ve Wakelock",
                        subtitle = "Akım, voltaj düşümü, Doze",
                        icon = Icons.Default.Bolt,
                        iconTint = sem.pass,
                        status = rootAudit.powerDrain?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.POWER_DRAIN) }
                    )
                    ModuleTile(
                        title = "LPDDR ve Panic Log",
                        subtitle = "DRAM, Linux PSI, pstore",
                        icon = Icons.Default.SdStorage,
                        iconTint = sem.pass,
                        status = rootAudit.memoryCrash?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.MEMORY_CRASH) }
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModuleTile(
                        title = "RF Çipler",
                        subtitle = "Wi-Fi 6E/7, BT, NFC, GNSS",
                        icon = Icons.Default.Router,
                        iconTint = sem.pass,
                        status = rootAudit.rfChips?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.RF_CHIPS) }
                    )
                    ModuleTile(
                        title = "Konnektör ve Mekanik",
                        subtitle = "İç hatlar, parmak izi, menteşe",
                        icon = Icons.Default.Build,
                        iconTint = sem.pass,
                        status = rootAudit.calibrationMech?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.CALIBRATION_MECH) }
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModuleTile(
                        title = "USB-C ve Sıvı Algılama",
                        subtitle = "Nem sensörü, PD, CC pin",
                        icon = Icons.Default.Usb,
                        iconTint = sem.pass,
                        status = rootAudit.usbLiquid?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.USB_LIQUID) }
                    )
                    ModuleTile(
                        title = "Sistem ve Modüller",
                        subtitle = "A/B slot, şifreleme, amfi",
                        icon = Icons.Default.Extension,
                        iconTint = sem.pass,
                        status = rootAudit.systemSlots?.status,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenRootSection(RootSection.SYSTEM_SLOTS) }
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
                    subtitle = if (rootGranted) "Kablo, döngü, SOH, voltaj" else "Kablo, kablosuz, voltaj",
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
                    title = "Bağlantılar",
                    subtitle = "Wi-Fi, Bluetooth, NFC, GPS",
                    icon = Icons.Default.Wifi,
                    status = categoryStatuses[TestCategory.CONNECTIVITY],
                    modifier = Modifier.weight(1f),
                    onClick = onOpenConnectivityTest
                )
            }

            SectionLabel("Rapor ve Kayıtlar")

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModuleTile(
                    title = "Rapor",
                    subtitle = "$completedTestCount sonuç",
                    icon = Icons.Default.Assessment,
                    status = null,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenReport
                )
                ModuleTile(
                    title = "Geçmiş",
                    subtitle = "$savedHistoryCount kayıt",
                    icon = Icons.Default.History,
                    status = null,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenHistory
                )
            }

            Surface(
                onClick = onOpenCompare,
                color = cs.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.75f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.CompareArrows,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Rapor Karşılaştırma",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface
                            )
                            Text(
                                text = if (savedHistoryCount >= 2) "$savedHistoryCount raporu kıyasla" else "En az 2 kayıtlı rapor gerekir",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = cs.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SpecCell(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = FontFamily.Monospace,
            maxLines = 1
        )
    }
}

@Composable
private fun ModuleTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    status: TestStatus?,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val statusColor = status?.takeIf { it != TestStatus.PENDING }?.let { statusColorClean(it) }
    val border = statusColor?.copy(alpha = 0.65f) ?: cs.outlineVariant.copy(alpha = 0.75f)

    Surface(
        onClick = onClick,
        color = cs.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, border),
        modifier = modifier.height(92.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(20.dp))
                if (status != null && status != TestStatus.PENDING && statusColor != null) {
                    Text(
                        text = status.label,
                        color = statusColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
