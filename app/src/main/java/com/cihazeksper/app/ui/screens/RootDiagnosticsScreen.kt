package com.cihazeksper.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cihazeksper.app.data.model.TestStatus
import com.cihazeksper.app.hardware.*
import com.cihazeksper.app.ui.components.*
import com.cihazeksper.app.ui.theme.LocalSemanticColors
import java.util.Locale

@Composable
fun RootDiagnosticsScreen(
    section: RootSection,
    bundle: FullRootAuditBundle,
    isRunning: Boolean,
    onRunSection: (RootSection) -> Unit,
    onProbeRoot: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
    var notice by remember { mutableStateOf<String?>(null) }
    val hasResult = bundle.statusOf(section) != null

    Scaffold(containerColor = cs.background) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DiagnosticTopBar(
                title = section.title,
                subtitle = if (bundle.status.isRootGranted) bundle.status.suVersion else null,
                onBack = onBack
            )

            notice?.let { msg ->
                FlatCard(borderColor = sem.pass.copy(alpha = 0.6f)) {
                    Text(msg, color = sem.pass, style = MaterialTheme.typography.bodySmall)
                }
            }

            if (!bundle.status.isRootGranted) {
                FlatCard(borderColor = sem.warn.copy(alpha = 0.7f)) {
                    Text("Root erişimi gerekli", color = sem.warn, style = MaterialTheme.typography.titleMedium)
                    Text(bundle.status.message, color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    Button(
                        onClick = onProbeRoot,
                        enabled = !isRunning,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Text(if (isRunning) "Denetleniyor" else "Root Erişimini Denetle")
                    }
                }
                return@Column
            }

            Button(
                onClick = { onRunSection(section) },
                enabled = !isRunning,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                if (isRunning) {
                    CircularProgressIndicator(
                        color = cs.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Okunuyor")
                } else {
                    Text(if (hasResult) "Testi Tekrarla" else "Testi Başlat")
                }
            }

            when (section) {
                RootSection.BATTERY -> BatteryRootCard(bundle.battery)
                RootSection.SECURITY -> SecurityRootCard(bundle.security)
                RootSection.STORAGE -> StorageRootCard(bundle.storage)
                RootSection.SOC_THERMAL -> SocThermalRootCard(bundle.socThermal)
                RootSection.MODEM_IMEI -> ModemImeiRootCard(
                    report = bundle.modemImei,
                    onCopyImei = { imei ->
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("IMEI", imei))
                        notice = "Kopyalandı: $imei"
                    },
                    onOpenBtk = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.turkiye.gov.tr/imei-sorgulama")))
                        }.onFailure { notice = "Tarayıcı açılamadı" }
                    }
                )
                RootSection.PARTS_LOG -> PartsLogRootCard(bundle.partsLog)
                RootSection.POWER_DRAIN -> PowerDrainRootCard(bundle.powerDrain)
                RootSection.MEMORY_CRASH -> MemoryCrashRootCard(bundle.memoryCrash)
                RootSection.RF_CHIPS -> RfChipsRootCard(bundle.rfChips)
                RootSection.CALIBRATION_MECH -> CalibrationMechRootCard(bundle.calibrationMech)
                RootSection.USB_LIQUID -> UsbLiquidRootCard(bundle.usbLiquid)
                RootSection.SYSTEM_SLOTS -> SystemSlotsRootCard(bundle.systemSlots)
                RootSection.CHARGER_PMIC -> ChargerPmicRootCard(bundle.chargerPmic)
                RootSection.DISPLAY_DEEP -> DisplayDeepRootCard(bundle.displayDeep)
                RootSection.CAMERA_ISP -> CameraIspRootCard(bundle.cameraIsp)
                RootSection.CELLULAR_DEEP -> CellularDeepRootCard(bundle.cellularDeep)
                RootSection.DRM_KEYSTORE -> DrmKeystoreRootCard(bundle.drmKeystore)
                RootSection.AUDIO_CODEC -> AudioCodecRootCard(bundle.audioCodec)
                RootSection.BATTERY_AUTH -> BatteryAuthRootCard(bundle.batteryAuth)
                RootSection.SILICON_NPU_TSP -> SiliconNpuTspRootCard(bundle.siliconNpuTsp)
            }
        }
    }
}

@Composable
private fun DiagnosisBanner(status: TestStatus, title: String, detail: String) {
    val accent = statusColorClean(status)
    val container = statusContainerColor(status)
    Surface(
        color = container.copy(alpha = 0.55f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(title, color = accent, style = MaterialTheme.typography.titleSmall)
            Text(detail, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun BatteryRootCard(report: RootBatteryReport?) {
    if (report == null) return
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("Pil Döngüsü ve Ömür", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("Şarj Döngüsü", report.cycleCount?.let { "$it" } ?: "-", mono = true)
        report.subCycleCount?.let { KeyValueRow("Alt Hücre Döngüsü", "$it", mono = true) }
        KeyValueRow(
            "SOH Kapasite",
            report.sohPct?.let { "%$it" } ?: "-",
            when {
                report.sohPct == null -> cs.onSurfaceVariant
                report.sohPct >= 85 -> sem.pass
                report.sohPct >= 75 -> sem.warn
                else -> sem.fail
            },
            mono = true
        )
        report.mainAsocPct?.let { KeyValueRow("Ana Hücre ASOC", "%$it", mono = true) }
        report.subAsocPct?.let { KeyValueRow("Alt Hücre ASOC", "%$it", mono = true) }
        if (report.cisdCapNomMah != null && report.designCapacityMah != null) {
            KeyValueRow("Nominal / Tasarım", "${report.cisdCapNomMah} / ${report.designCapacityMah} mAh", mono = true)
        } else if (report.fullCapacityMah != null || report.designCapacityMah != null) {
            KeyValueRow("Dolu / Tasarım", "${report.fullCapacityMah ?: "-"} / ${report.designCapacityMah ?: "-"} mAh", mono = true)
        }
        if (report.cisdCapMaxMah != null && report.cisdCapMinMah != null) {
            KeyValueRow("Ömür Kapasitesi", "${report.cisdCapMinMah} - ${report.cisdCapMaxMah} mAh", cs.onSurfaceVariant, mono = true)
        }
        report.voltageSagMv?.let { KeyValueRow("Voltaj Düşümü", "$it mV", if (it < 200) sem.pass else sem.warn, mono = true) }
        report.siopLevelPct?.let { KeyValueRow("SIOP Limiti", "%$it", mono = true) }
        report.extras.forEach { (k, v) -> KeyValueRow(k, v, mono = true) }
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        SectionLabel("Ömür Geçmişi")
        KeyValueRow("Kablo / Kablosuz", "${report.wirePlugCount} / ${report.wirelessPlugCount}", mono = true)
        report.lifetimeMaxBatTempC?.let {
            val minS = report.lifetimeMinBatTempC?.let { m -> String.format(Locale.US, "%.1f - ", m) } ?: ""
            KeyValueRow("Pil Sıcaklık Aralığı", "$minS${String.format(Locale.US, "%.1f C", it)}", if (it < 48f) sem.pass else sem.warn, mono = true)
        }
        report.lifetimeMaxChgTempC?.let { KeyValueRow("Şarj IC Tepe", String.format(Locale.US, "%.1f C", it), mono = true) }
        report.lifetimeMaxUsbTempC?.let { KeyValueRow("USB Port Tepe", String.format(Locale.US, "%.1f C", it), mono = true) }
        KeyValueRow("Şişme Kaydı", "${report.lifetimeSwellingCount}", if (report.lifetimeSwellingCount == 0) sem.pass else sem.fail, mono = true)
        KeyValueRow("USB Aşırı Isınma", "${report.lifetimeUsbOverheatCount}", if (report.lifetimeUsbOverheatCount == 0) sem.pass else sem.fail, mono = true)
        KeyValueRow("OVP Kaydı", "${report.lifetimeOvpCount}", if (report.lifetimeOvpCount == 0) sem.pass else sem.warn, mono = true)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("Şarj Protokolü", report.chargingProtocol, cs.primary)
        KeyValueRow("Şarj / Kablosuz IC", "${report.chargerIc} / ${report.wirelessIc}", cs.onSurfaceVariant, mono = true)
        report.usbTempC?.let { KeyValueRow("USB / Şarj IC Isısı", String.format(Locale.US, "%.1f / %.1f C", it, report.chargerTempC ?: 0f), mono = true) }
    }
}

@Composable
private fun SecurityRootCard(report: RootSecurityReport?) {
    if (report == null) return
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("Knox ve Bootloader", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("Verified Boot", report.verifiedBootState.uppercase(Locale.US), if (report.verifiedBootState.equals("green", true)) sem.pass else sem.warn, mono = true)
        KeyValueRow("Bootloader", report.bootloaderLocked, if (report.bootloaderLocked == "Kilitli") sem.pass else sem.warn)
        KeyValueRow("VBMeta", report.vbmetaState, mono = true)
        KeyValueRow("Knox", report.knoxWarrantyBit, if (report.knoxWarrantyBit == "0x1") sem.fail else sem.pass, mono = true)
        KeyValueRow("SELinux", report.selinuxMode, if (report.selinuxMode.equals("Enforcing", true)) sem.pass else sem.warn, mono = true)
        KeyValueRow("Root Sağlayıcı", report.suProvider, cs.primary, mono = true)
        KeyValueRow("Widevine DRM", report.widevineStatus)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("İlk Android API", report.firstApiLevel, mono = true)
        KeyValueRow("PCB Revizyon", report.pcbHardwareRev, mono = true)
        KeyValueRow("DRAM Kodu", report.dramChipInfo, mono = true)
        KeyValueRow("Güvenlik Yaması", report.securityPatch, mono = true)
        KeyValueRow("Build Tags", report.buildTags, mono = true)
        KeyValueRow("CSC Bölge", report.cscRegion, mono = true)
        KeyValueRow("Seri No", report.serialNo, mono = true)
        KeyValueRow("Bootloader Sürümü", report.bootloaderVersion, mono = true)
        KeyValueRow("Açılış Sayısı", report.bootCount, mono = true)
        KeyValueRow("Çalışma Süresi", report.uptimeText)
    }
}

@Composable
private fun StorageRootCard(report: RootStorageReport?) {
    if (report == null) return
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("UFS / NAND Ömrü", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("Teknoloji", if (report.specVersion != "-") report.specVersion else report.storageType, mono = true)
        KeyValueRow("Üretici / Model", report.vendorModel, mono = true)
        KeyValueRow("Firmware", report.firmwareRev, mono = true)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("NAND Aşınma A", report.lifeTimeA, sem.pass, mono = true)
        KeyValueRow("NAND Aşınma B", report.lifeTimeB, sem.pass, mono = true)
        KeyValueRow("Ömür Sonu EOL", report.eolStatus, if (report.eolStatus == "Normal") sem.pass else sem.warn)
        KeyValueRow(
            "SCSI Sayacı",
            "${report.ioErrorCount}",
            when {
                report.ioErrorCount >= 100 -> sem.fail
                report.ioErrorCount >= 20 -> sem.warn
                else -> sem.pass
            },
            mono = true
        )
        KeyValueRow("I/O Zaman Aşımı", "${report.ioTimeoutCount}", if (report.ioTimeoutCount < 2) sem.pass else sem.warn, mono = true)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("/data Dosya Sistemi", report.dataFsType, mono = true)
        if (report.dataUsageLine != "-") KeyValueRow("/data Kullanım", report.dataUsageLine, mono = true)
        KeyValueRow("I/O Zamanlayıcı", report.activeScheduler, cs.onSurfaceVariant, mono = true)
        KeyValueRow("Kuyruk Derinliği", report.queueDepth, cs.onSurfaceVariant, mono = true)
    }
}

@Composable
private fun SocThermalRootCard(report: RootSocThermalReport?) {
    if (report == null) return
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("SoC ve Termal Bölgeler", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("SoC Silikon", report.socSilicon, cs.primary, mono = true)
        if (report.socSerial != "-") KeyValueRow("Silikon Seri No", report.socSerial, cs.onSurfaceVariant, mono = true)
        KeyValueRow("GPU", report.gpuModel, mono = true)
        KeyValueRow("GPU Frekans", report.gpuCurMhz, cs.primary, mono = true)
        if (report.gpuMinMaxMhz != "-") KeyValueRow("GPU Min / Maks", report.gpuMinMaxMhz, mono = true)
        KeyValueRow("GPU Yükü", report.gpuBusyPct, mono = true)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        report.cpuPeakC?.let { KeyValueRow("CPU Tepe", String.format(Locale.US, "%.1f C", it), tempColor(it), mono = true) }
        report.gpuPeakC?.let { KeyValueRow("GPU Tepe", String.format(Locale.US, "%.1f C", it), tempColor(it), mono = true) }
        report.pmicPeakC?.let { KeyValueRow("PMIC", String.format(Locale.US, "%.1f C", it), tempColor(it), mono = true) }
        report.skinOrBatteryC?.let { KeyValueRow("Kasa / Pil", String.format(Locale.US, "%.1f C", it), tempColor(it), mono = true) }
        KeyValueRow("Aktif Kısma", if (report.activeMitigations.isEmpty()) "Yok" else "${report.activeMitigations.size} aktif", if (report.activeMitigations.isEmpty()) sem.pass else sem.warn)
        KeyValueRow("zRAM", report.zramSummary, mono = true)
        KeyValueRow("Çekirdek", report.kernelVersion, cs.onSurfaceVariant, mono = true)
    }

    if (report.activeMitigations.isNotEmpty()) {
        FlatCard(borderColor = sem.warn) {
            SectionLabel("Aktif Termal Kısma")
            report.activeMitigations.forEach { m ->
                KeyValueRow(m.name, "${m.curState} / ${m.maxState}", sem.warn, mono = true)
            }
        }
    }

    if (report.cpuClusters.isNotEmpty()) {
        FlatCard {
            SectionLabel("CPU Kümeleri")
            report.cpuClusters.forEach { c ->
                KeyValueRow("${c.label}, ${c.coreRange}", "${c.currentMhz}/${c.maxMhz} MHz, ${c.governor}", cs.primary, mono = true)
            }
        }
    }

    if (report.hottestZones.isNotEmpty()) {
        FlatCard {
            SectionLabel("En Sıcak 10 Bölge")
            report.hottestZones.forEach { z ->
                KeyValueRow(z.name, String.format(Locale.US, "%.1f C", z.tempC), tempColor(z.tempC), mono = true)
            }
        }
    }
}

@Composable
private fun ModemImeiRootCard(
    report: RootModemImeiReport?,
    onCopyImei: (String) -> Unit,
    onOpenBtk: () -> Unit
) {
    if (report == null) return
    val cs = MaterialTheme.colorScheme
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("IMEI 1/2 ve Modem", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))

        ImeiCopyRow("IMEI 1", report.imei1, report.imei1Valid, onCopyImei)
        if (report.imei2 != null) {
            ImeiCopyRow("IMEI 2", report.imei2, report.imei2Valid, onCopyImei)
        }

        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("Hücresel Ağ", report.radioTech, cs.primary)
        KeyValueRow("RF Sinyal", report.signalDetail, mono = true)
        KeyValueRow("Baz Bant", report.baseband, mono = true)
        KeyValueRow("SIM", report.simState, mono = true)
        KeyValueRow("Operatör", report.operatorAlpha)
        KeyValueRow("SKU", report.hardwareSku, mono = true)
        KeyValueRow("EFS", report.efsStatus)
        KeyValueRow("Wi-Fi MAC", report.wifiMac, mono = true)

        OutlinedButton(
            onClick = onOpenBtk,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
        ) {
            Text("BTK e-Devlet Sorgula")
        }
    }
}

@Composable
private fun ImeiCopyRow(
    label: String,
    imei: String?,
    valid: Boolean,
    onCopy: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            Text(
                text = imei ?: "Okunamadı",
                color = if (imei != null && valid) sem.pass else cs.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace
            )
            if (imei != null) {
                Text(
                    text = if (valid) "Luhn geçerli, TAC ${imei.take(8)}" else "Luhn geçersiz",
                    color = if (valid) sem.pass else sem.fail,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
        if (imei != null) {
            IconButton(onClick = { onCopy(imei) }) {
                Icon(Icons.Default.ContentCopy, contentDescription = "Kopyala", tint = cs.primary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun PartsLogRootCard(report: RootPartsLogReport?) {
    if (report == null) return
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("Panel, Kamera ve Log", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("Panel Tipi", report.panelType, mono = true)
        if (report.panelName != "-") KeyValueRow("Panel Modeli", report.panelName, mono = true)
        if (report.panelManufacture != "-") KeyValueRow("Üretim Tarihi", report.panelManufacture, mono = true)
        if (report.panelOctaId != "-") KeyValueRow("OCTA Kimliği", report.panelOctaId, mono = true)
        if (report.panelAging != "-") KeyValueRow("Panel Aşınma", report.panelAging, sem.pass)
        if (report.panelVrr != "-") KeyValueRow("VRR Aralığı", report.panelVrr, cs.primary, mono = true)
        KeyValueRow("Dokunmatik IC", report.touchControllers, mono = true)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        report.rearCameras.forEachIndexed { idx, cam -> KeyValueRow("Arka Kamera ${idx + 1}", cam, mono = true) }
        KeyValueRow("Ön Kamera", report.frontCamera, mono = true)
        KeyValueRow("Ses Kartı", report.audioCards, cs.onSurfaceVariant, mono = true)
    }

    FlatCard(borderColor = if (report.kernelErrorCount > 0) sem.warn else null) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionLabel("Çekirdek Hataları")
            Text(
                text = "${report.kernelErrorCount} kayıt",
                color = if (report.kernelErrorCount == 0) sem.pass else sem.warn,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace
            )
        }
        if (report.kernelErrorSamples.isEmpty()) {
            Text("Hata kaydı yok.", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        } else {
            report.kernelErrorSamples.forEach { line ->
                Text(line, color = sem.warn, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
            }
        }
    }
}

@Composable
private fun PowerDrainRootCard(report: RootPowerDrainReport?) {
    if (report == null) return
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("Güç ve Wakelock", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        report.currentNowMa?.let { KeyValueRow("Anlık Akım", "$it mA", cs.primary, mono = true) }
        report.currentAvgMa?.let { KeyValueRow("Ortalama Akım", "$it mA", mono = true) }
        report.powerWatts?.let { KeyValueRow("Anlık Güç", String.format(Locale.US, "%.2f W", it), mono = true) }
        if (report.ocvMv != null && report.vbatMv != null) {
            KeyValueRow("OCV / Yük Voltajı", "${report.ocvMv} / ${report.vbatMv} mV", mono = true)
        }
        report.voltageSagMv?.let { KeyValueRow("Voltaj Düşümü", "$it mV", if (it < 200) sem.pass else sem.warn, mono = true) }
        report.siopLevelPct?.let { KeyValueRow("SIOP Limiti", "%$it", mono = true) }
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("Doze", report.dozeState, mono = true)
        KeyValueRow("Güç Durumu", report.screenState, mono = true)
        KeyValueRow("Wakeup Kaynağı", "${report.wakeupSourceCount}", cs.onSurfaceVariant, mono = true)
        if (report.topWakeups.isNotEmpty()) {
            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
            SectionLabel("Aktif Wakelock")
            report.topWakeups.forEach { wl ->
                Text(wl, color = cs.onSurfaceVariant, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
            }
        }
    }
}

@Composable
private fun MemoryCrashRootCard(report: RootMemoryCrashReport?) {
    if (report == null) return
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("LPDDR ve Panic Log", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("DRAM Üretici", report.dramVendor, cs.primary)
        KeyValueRow("DRAM Kodu", report.dramInfo, mono = true)
        KeyValueRow("Boş / Toplam RAM", "${report.memAvailMb} / ${report.memTotalMb} MB", mono = true)
        KeyValueRow("Slab / Dirty", "${report.slabMb} / ${report.dirtyMb} MB", cs.onSurfaceVariant, mono = true)
        KeyValueRow("zRAM", report.zramSummary, mono = true)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        SectionLabel("Linux PSI")
        KeyValueRow("CPU", report.psiCpuAvg, mono = true)
        KeyValueRow("RAM", report.psiMemAvg, mono = true)
        KeyValueRow("Disk I/O", report.psiIoAvg, mono = true)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("Kernel Panic", "${report.pstorePanicCount}", if (report.pstorePanicCount == 0) sem.pass else sem.fail, mono = true)
        KeyValueRow("Tombstone", "${report.tombstoneCount}", cs.onSurfaceVariant, mono = true)
    }
}

@Composable
private fun RfChipsRootCard(report: RootRfChipsReport?) {
    if (report == null) return
    val cs = MaterialTheme.colorScheme
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("RF Çipler", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("Wi-Fi Arayüzü", report.wifiInterface, mono = true)
        KeyValueRow("Wi-Fi Bağlantı", report.wifiLinkDetail, cs.primary, mono = true)
        KeyValueRow("Wi-Fi Bantları", report.wifiStandards)
        KeyValueRow("Wi-Fi MAC", report.wifiMac, mono = true)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("Bluetooth", report.btStatus)
        KeyValueRow("BT Ses Profili", report.btAudioSupport, cs.onSurfaceVariant, mono = true)
        KeyValueRow("NFC", report.nfcChipStatus)
        KeyValueRow("GNSS", report.gnssProviderDetail)
    }
}

@Composable
private fun CalibrationMechRootCard(report: RootCalibrationMechReport?) {
    if (report == null) return
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("Konnektör ve Mekanik", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("Parmak İzi IC", report.fingerprintVendorModel, cs.primary, mono = true)
        KeyValueRow("Parmak İzi Tipi", report.fingerprintType)
        KeyValueRow("IC Sıfırlama", "${report.fingerprintResets}", if (report.fingerprintResets < 10) sem.pass else sem.warn, mono = true)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        report.connectorTotal?.let { total ->
            val disc = report.connectorDisconnected ?: 0
            KeyValueRow("İç Konnektörler", "$disc kopuk / $total hat", if (disc == 0) sem.pass else sem.fail, mono = true)
        }
        if (report.hingeFoldCount != "-") KeyValueRow("Katlama Sayacı", report.hingeFoldCount, cs.primary, mono = true)
        if (report.hingeFlipState != "-") KeyValueRow("Menteşe Durumu", report.hingeFlipState, mono = true)
        KeyValueRow("Kamera EEPROM", report.cameraCalSummary)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("Sensör Sürücüsü", "${report.sensorDriverCount}", mono = true)
        if (report.sensorDriversPreview != "-") {
            Text(report.sensorDriversPreview, color = cs.onSurfaceVariant, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
private fun UsbLiquidRootCard(report: RootUsbLiquidReport?) {
    if (report == null) return
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("USB-C ve Sıvı Algılama", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("Nem Sensörü", report.waterStatusText, if (report.waterDetected) sem.fail else sem.pass, mono = true)
        KeyValueRow("USB-C Denetleyici", report.ccicChip, cs.primary, mono = true)
        KeyValueRow("PD Sürümü", report.pdRevision, mono = true)
        KeyValueRow("Veri / Güç Rolü", "${report.dataRole} / ${report.powerRole}", mono = true)
        KeyValueRow("CC Pin", report.ccPinStatus, mono = true)
        KeyValueRow("Bağlantı Tipi", report.usbType, mono = true)
        report.usbVoltageMv?.let { KeyValueRow("USB Voltajı", "$it mV", mono = true) }
        report.usbMaxCurrentMa?.let { KeyValueRow("Maksimum Akım", "$it mA", mono = true) }
        KeyValueRow("OVP Kesme", report.ovpShutdownFlag, if (report.ovpShutdownFlag == "Normal") sem.pass else sem.fail)
    }
}

@Composable
private fun SystemSlotsRootCard(report: RootSystemSlotsReport?) {
    if (report == null) return
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("Sistem ve Modüller", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("Aktif Slot", report.activeSlot, cs.primary, mono = true)
        KeyValueRow("Şifreleme", "${report.cryptoState}, ${report.cryptoType}", mono = true)
        KeyValueRow("dm-verity", report.verityMode, if (report.verityMode == "enforcing") sem.pass else sem.warn, mono = true)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        SectionLabel("Hoparlör Amfisi")
        KeyValueRow("Aşırı Sıcaklık", "${report.ampTempOverCount}", if (report.ampTempOverCount == 0) sem.pass else sem.warn, mono = true)
        KeyValueRow("Aşırı Gezinme", "${report.ampExcursionOverCount}", if (report.ampExcursionOverCount == 0) sem.pass else sem.warn, mono = true)
        if (report.ampLiveTemp != "-") KeyValueRow("Amfi Sıcaklık", report.ampLiveTemp, mono = true)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("Root Modülleri", "${report.installedModules.size}", cs.primary, mono = true)
        if (report.installedModules.isNotEmpty()) {
            Text(
                text = report.installedModules.joinToString(", "),
                color = cs.onSurfaceVariant,
                fontSize = 11.5.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
private fun ChargerPmicRootCard(report: RootChargerPmicReport?) {
    if (report == null) return
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("Şarj Devresi ve PMIC", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("USB Girişi", if (report.usbOnline) "Bağlı (${report.usbType})" else "Bağlı değil", if (report.usbOnline) sem.pass else cs.onSurfaceVariant)
        KeyValueRow("USB PD / PPS", report.pdActive, cs.primary, mono = true)
        report.currentNowMa?.let { KeyValueRow("Anlık Akım", "$it mA", cs.primary, mono = true) }
        report.currentAvgMa?.let { KeyValueRow("Ortalama Akım", "$it mA", mono = true) }
        report.inputCurrentLimitMa?.let { KeyValueRow("Giriş Akım Limiti", "$it mA", mono = true) }
        report.constantChargeCurrentMa?.let { KeyValueRow("Sabit Şarj Akımı", "$it mA", mono = true) }
        report.maxVoltageMv?.let { KeyValueRow("Voltaj", "$it mV", mono = true) }
        report.maxCurrentMa?.let { KeyValueRow("Maks. Akım", "$it mA", mono = true) }
        if (report.chargerIcs != "-") KeyValueRow("Şarj IC'leri", report.chargerIcs, cs.onSurfaceVariant, mono = true)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("Kablosuz Bobin", if (report.wirelessOnline) "Aktif (${report.wirelessMode})" else report.wirelessMode, if (report.wirelessOnline) sem.pass else cs.onSurfaceVariant)
        report.wirelessVoltageMv?.let { KeyValueRow("Bobin Voltajı", "$it mV", mono = true) }
        report.wirelessCurrentMa?.let { KeyValueRow("Bobin Akımı", "$it mA", mono = true) }
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("Şarj Durumu", report.chargeStatus)
        if (report.batteryResistanceMohm != "-") KeyValueRow("İç Direnç", report.batteryResistanceMohm, mono = true)
        KeyValueRow("PMIC Durumu", report.miscEvent, if (report.miscEvent.startsWith("Normal")) sem.pass else sem.warn, mono = true)
    }
}

@Composable
private fun DisplayDeepRootCard(report: RootDisplayDeepReport?) {
    if (report == null) return
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("Ekran Kalibrasyonu ve HDR", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("Ekran Sayısı", "${report.displayCount}", mono = true)
        KeyValueRow("Aktif Mod", report.activeResolution, cs.primary, mono = true)
        KeyValueRow("Yenileme Modları", report.supportedRefreshRates, mono = true)
        KeyValueRow("HDR Desteği", report.hdrCapabilities)
        KeyValueRow("Geniş Renk Gamı", report.wideColorGamut)
        if (report.colorMode != "-") KeyValueRow("Renk Modu", report.colorMode)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("Arka Işık (Anlık/Maks)", report.backlightCurrentMax, mono = true)
        if (report.panelConnStatus != "-") KeyValueRow("Panel Konnektörü", report.panelConnStatus, if (report.panelConnStatus == "Bağlı") sem.pass else sem.fail)
        if (report.ddiChipId != "-") KeyValueRow("DDI Çip Kimliği", report.ddiChipId, cs.onSurfaceVariant, mono = true)
        if (report.secondaryPanelInfo != "-") KeyValueRow("Kapak / 2. Panel", report.secondaryPanelInfo, mono = true)
        if (report.hbmMode != "-") KeyValueRow("Yerel HBM", report.hbmMode, mono = true)
        if (report.aodState != "-") KeyValueRow("AOD / ALPM", report.aodState, mono = true)
        if (report.mdnieMode != "-") KeyValueRow("mDNIe", report.mdnieMode, mono = true)
    }
}

@Composable
private fun CameraIspRootCard(report: RootCameraIspReport?) {
    if (report == null) return
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("Kamera ISP, OIS ve Flaş", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("Kamera HAL", report.halService, cs.primary, mono = true)
        KeyValueRow("Mantıksal Kamera", "${report.cameraDeviceCount}", mono = true)
        if (report.physicalSensorIds != "-") KeyValueRow("Sensör ID'leri", report.physicalSensorIds, cs.onSurfaceVariant, mono = true)
        KeyValueRow("Açık Kamera", "${report.activeClients}", if (report.activeClients == 0) sem.pass else sem.warn, mono = true)
        if (report.concurrentSupport != "-") KeyValueRow("Eşzamanlı Çoklu Kamera", report.concurrentSupport)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("OIS Firmware", report.oisFirmware, cs.primary, mono = true)
        KeyValueRow("OIS Kontrolü", report.oisStatus, sem.pass, mono = true)
        KeyValueRow("OIS Sıfırlama", "${report.oisResets}", if (report.oisResets == 0) sem.pass else sem.warn, mono = true)
        if (report.rearCamFirmware != "-") KeyValueRow("Arka Kamera FW", report.rearCamFirmware, mono = true)
        if (report.rearModuleId != "-") KeyValueRow("Arka Modül ID", report.rearModuleId, cs.onSurfaceVariant, mono = true)
        if (report.rearCalCheck != "-") KeyValueRow("Fabrika Kalibrasyon", report.rearCalCheck, sem.pass)
        if (report.frontCamFirmware != "-") KeyValueRow("Ön Kamera FW", report.frontCamFirmware, mono = true)
        KeyValueRow("Flaş Sürücüsü", report.flashDriver, cs.onSurfaceVariant, mono = true)
    }
}

@Composable
private fun CellularDeepRootCard(report: RootCellularDeepReport?) {
    if (report == null) return
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("5G NR, VoLTE ve eSIM", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("Şebeke / 5G NR", report.nrState, cs.primary)
        if (report.cellBandwidth != "-") KeyValueRow("Taşıyıcı / Bant", report.cellBandwidth, sem.pass, mono = true)
        if (report.channelNumber != "-") KeyValueRow("Kanal (EARFCN)", report.channelNumber, mono = true)
        KeyValueRow("RSRP", report.rsrpDbm, mono = true)
        KeyValueRow("RSRQ", report.rsrqDb, mono = true)
        KeyValueRow("SINR", report.sinrDb, mono = true)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("VoLTE", report.volteStatus, if (report.volteStatus.startsWith("Aktif")) sem.pass else cs.onSurface)
        KeyValueRow("VoWiFi / RCS", report.vowifiStatus)
        KeyValueRow("SIM Yuvası", report.simSlotCount, mono = true)
        KeyValueRow("eSIM / eUICC", report.esimSupported, if (report.esimSupported.startsWith("Var")) sem.pass else cs.onSurfaceVariant)
        if (report.esimActiveProfiles != "-") KeyValueRow("Abonelikler", report.esimActiveProfiles, mono = true)
        if (report.operatorMccMnc != "-") KeyValueRow("MCC / MNC", report.operatorMccMnc, mono = true)
    }
}

@Composable
private fun DrmKeystoreRootCard(report: RootDrmKeystoreReport?) {
    if (report == null) return
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("DRM, Keybox ve TEE", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow(
            "Widevine Seviyesi",
            report.widevineLevel,
            when (report.widevineLevel) {
                "L1" -> sem.pass
                "L3" -> sem.warn
                else -> cs.onSurface
            },
            mono = true
        )
        if (report.hdcpMaxLevel != "-") KeyValueRow("HDCP Maks.", report.hdcpMaxLevel, sem.pass, mono = true)
        if (report.provisioningModel != "-") KeyValueRow("Sağlama Modeli", report.provisioningModel, cs.primary, mono = true)
        if (report.widevineVersion != "-") KeyValueRow("OEMCrypto", report.widevineVersion, mono = true)
        if (report.widevineSystemId != "-") KeyValueRow("System ID", report.widevineSystemId, mono = true)
        if (report.productionFused != "-") KeyValueRow("Üretim / Fuse", report.productionFused, mono = true)
        KeyValueRow("PlayReady DRM", report.playReadyStatus)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("Keystore / KeyMint", report.keymintVersion, cs.primary)
        KeyValueRow("StrongBox", report.strongBoxPresent, if (report.strongBoxPresent.startsWith("Var")) sem.pass else cs.onSurfaceVariant)
        KeyValueRow("TEE Sağlayıcı", report.teeProvider, mono = true)
        if (report.vbmetaDigest != "-") KeyValueRow("VBMeta Özeti", report.vbmetaDigest, cs.onSurfaceVariant, mono = true)
        KeyValueRow("OEM Kilit İzni", report.oemUnlockAllowed, if (report.oemUnlockAllowed == "Açık") sem.warn else sem.pass)
    }
}

@Composable
private fun AudioCodecRootCard(report: RootAudioCodecReport?) {
    if (report == null) return
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("Ses Codec, DAC ve Haptik", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("Örnekleme Hızı", report.primarySampleRate, cs.primary, mono = true)
        KeyValueRow("HAL Formatı", report.primaryFormat, mono = true)
        KeyValueRow("Spatial / Dolby", report.spatialDolbySupport, if (report.spatialDolbySupport != "Standart") sem.pass else cs.onSurface)
        KeyValueRow("BT A2DP Offload", report.btOffloadEnabled)
        KeyValueRow("Aktif BT Ses", report.btActiveCodec)
        KeyValueRow("BT Codec Desteği", report.btSupportedCodecs, cs.onSurfaceVariant)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("ALSA PCM Kanalı", "${report.alsaPcmCount}", mono = true)
        if (report.alsaPcmPreview != "-") {
            Text(report.alsaPcmPreview, color = cs.onSurfaceVariant, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
        }
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow("Haptik Sürücü", report.hapticDriver, mono = true)
        if (report.hapticCapabilities != "-") {
            Text(report.hapticCapabilities, color = cs.onSurfaceVariant, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
        }
        if (report.hapticResonantHz != "-") KeyValueRow("LRA Rezonans (f0)", report.hapticResonantHz, cs.primary, mono = true)
        if (report.hapticMotorType != "-") KeyValueRow("Motor Tipi", report.hapticMotorType, mono = true)
    }
}

@Composable
private fun BatteryAuthRootCard(report: RootBatteryAuthReport?) {
    if (report == null) return
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("Pil Orijinallik ve İlk Kullanım", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        KeyValueRow(
            "Ana Pil Kimliği",
            report.mainAuthentic,
            if (report.mainAuthentic == "Orijinal OEM") sem.pass else if (report.mainAuthentic == "-") cs.onSurfaceVariant else sem.fail
        )
        if (report.subAuthentic != "-") {
            KeyValueRow(
                "Alt Pil Kimliği",
                report.subAuthentic,
                if (report.subAuthentic == "Orijinal OEM") sem.pass else sem.fail
            )
        }
        if (report.authChipName != "-") KeyValueRow("Kimlik Çipi (IC)", report.authChipName, cs.primary, mono = true)
        if (report.firstUseDate != "-") KeyValueRow("İlk Kullanım Tarihi", report.firstUseDate, cs.primary, mono = true)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        if (report.mainBsohPct != "-") KeyValueRow("Ana Hücre BSOH", report.mainBsohPct, sem.pass, mono = true)
        if (report.subBsohPct != "-") KeyValueRow("Alt Hücre BSOH", report.subBsohPct, sem.pass, mono = true)
        if (report.mainAsocPct != "-") KeyValueRow("Ana Hücre ASOC", report.mainAsocPct, mono = true)
        if (report.subAsocPct != "-") KeyValueRow("Alt Hücre ASOC", report.subAsocPct, mono = true)
        if (report.dischargeLevel != "-") KeyValueRow("Deşarj Sayacı", report.dischargeLevel, mono = true)
        if (report.fullStatusUsage != "-") KeyValueRow("Tam Doluluk Kullanımı", report.fullStatusUsage, mono = true)
        if (report.mainQrCode != "-") {
            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
            KeyValueRow("Ana Hücre QR", report.mainQrCode, cs.onSurfaceVariant, mono = true)
        }
        if (report.subQrCode != "-") KeyValueRow("Alt Hücre QR", report.subQrCode, cs.onSurfaceVariant, mono = true)
    }
}

@Composable
private fun SiliconNpuTspRootCard(report: RootSiliconNpuTspReport?) {
    if (report == null) return
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("Silikon ECC, NPU ve TSP", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        if (report.socIdHwRev != "-") KeyValueRow("Silikon / PCB", report.socIdHwRev, cs.primary, mono = true)
        KeyValueRow("CPU L1/L2/L3 ECC (Düz.)", "${report.cacheEccCorrectable}", if (report.cacheEccCorrectable == 0) sem.pass else sem.warn, mono = true)
        KeyValueRow("CPU L1/L2/L3 ECC (Kritik)", "${report.cacheEccUncorrectable}", if (report.cacheEccUncorrectable == 0) sem.pass else sem.fail, mono = true)
        if (report.ddrVendorSize != "-") KeyValueRow("LPDDR Çip / Boyut", report.ddrVendorSize, mono = true)
        if (report.ddrCalibration != "-") KeyValueRow("DDR Kalibrasyon", report.ddrCalibration, cs.onSurfaceVariant, mono = true)
        if (report.npuClockCurMax != "-") KeyValueRow("NPU Saat (Anlık/Maks)", report.npuClockCurMax, cs.primary, mono = true)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        if (report.touchIcVendor != "-") KeyValueRow("Dokunmatik IC", report.touchIcVendor, mono = true)
        if (report.touchItoStatus != "-") KeyValueRow("ITO Hat Testi", report.touchItoStatus, if (report.touchItoStatus.startsWith("Normal")) sem.pass else sem.fail)
        KeyValueRow("Dokunmatik IC Sıfırlama", "${report.touchResetCount}", if (report.touchResetCount == 0) sem.pass else sem.warn, mono = true)
        if (report.touchWetNoiseEvents != "-") KeyValueRow("Islak / Gürültü Olayı", report.touchWetNoiseEvents, cs.onSurfaceVariant, mono = true)
        if (report.digitalHallCal != "-") KeyValueRow("Dijital Hall Kalibrasyon", report.digitalHallCal, mono = true)
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
        if (report.ufsChipSerial != "-") KeyValueRow("UFS Seri No", report.ufsChipSerial, cs.onSurfaceVariant, mono = true)
        if (report.ufsInitCount != "-") KeyValueRow("UFS Başlatma Sayısı", report.ufsInitCount, mono = true)
        if (report.ufsHealthHist != "-") KeyValueRow("UFS Hata Geçmişi", report.ufsHealthHist, sem.pass, mono = true)
        if (report.nfcHwCheck != "-") KeyValueRow("NFC Çip Yanıtı", report.nfcHwCheck, sem.pass)
    }
}

@Composable
private fun AuditCardHeader(title: String, status: TestStatus) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        StatusTag(status.label, statusColorClean(status))
    }
}

@Composable
private fun tempColor(tempC: Float): Color {
    val sem = LocalSemanticColors.current
    return when {
        tempC >= 75f -> sem.fail
        tempC >= 58f -> sem.warn
        else -> sem.pass
    }
}
