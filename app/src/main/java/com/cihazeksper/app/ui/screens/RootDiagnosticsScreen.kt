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
import com.cihazeksper.app.ui.theme.*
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
    var notice by remember { mutableStateOf<String?>(null) }
    val hasResult = bundle.statusOf(section) != null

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
                title = section.title,
                subtitle = if (bundle.status.isRootGranted) bundle.status.suVersion else "Root gerekli",
                onBack = onBack
            )

            notice?.let { msg ->
                FlatCard(borderColor = AccentGreen) {
                    Text(msg, color = AccentGreen, fontSize = 12.sp)
                }
            }

            if (!bundle.status.isRootGranted) {
                FlatCard(borderColor = AccentAmber) {
                    Text("Root erişimi gerekli", color = AccentAmber, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                    Text(bundle.status.message, color = TextMuted, fontSize = 12.5.sp)
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = onProbeRoot,
                        enabled = !isRunning,
                        colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().height(42.dp)
                    ) {
                        Text(
                            if (isRunning) "Denetleniyor..." else "Root Erişimini Denetle",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
                return@Column
            }

            // Her Root testi diger rootsuz testler gibi kullanici istediginde tek tek baslatilir
            Button(
                onClick = { onRunSection(section) },
                enabled = !isRunning,
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().height(46.dp)
            ) {
                if (isRunning) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Okunuyor...", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                } else {
                    Text(
                        if (hasResult) "Testi Tekrarla" else "Testi Başlat",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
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
            }
        }
    }
}

@Composable
private fun DiagnosisBanner(status: TestStatus, title: String, detail: String) {
    val accent = statusColorClean(status)
    Surface(
        color = accent.copy(alpha = 0.11f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(title, color = accent, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            Text(detail, color = TextPrimary.copy(alpha = 0.9f), fontSize = 11.5.sp)
        }
    }
}

@Composable
private fun BatteryRootCard(report: RootBatteryReport?) {
    if (report == null) {
        PendingAuditCard("Pil Döngüsü ve Ömür")
        return
    }
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("Pil Döngüsü ve Ömür", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Şarj Döngüsü", report.cycleCount?.let { "$it" } ?: "-", mono = true)
        report.subCycleCount?.let { KeyValueRow("Alt Hücre Döngüsü", "$it", mono = true) }
        KeyValueRow(
            "SOH Kapasite",
            report.sohPct?.let { "%$it" } ?: "-",
            when {
                report.sohPct == null -> TextMuted
                report.sohPct >= 85 -> AccentGreen
                report.sohPct >= 75 -> AccentAmber
                else -> AccentRed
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
            KeyValueRow("Ömür Kapasitesi", "${report.cisdCapMinMah} - ${report.cisdCapMaxMah} mAh", TextMuted, mono = true)
        }
        report.voltageSagMv?.let { KeyValueRow("Voltaj Düşümü", "$it mV", if (it < 200) AccentGreen else AccentAmber, mono = true) }
        report.siopLevelPct?.let { KeyValueRow("SIOP Limiti", "%$it", mono = true) }
        report.extras.forEach { (k, v) -> KeyValueRow(k, v, mono = true) }
        HorizontalDivider(color = CardBorder)
        SectionLabel("Ömür Geçmişi")
        KeyValueRow("Kablo / Kablosuz", "${report.wirePlugCount} / ${report.wirelessPlugCount}", mono = true)
        report.lifetimeMaxBatTempC?.let {
            val minS = report.lifetimeMinBatTempC?.let { m -> String.format(Locale.US, "%.1f - ", m) } ?: ""
            KeyValueRow("Pil Sıcaklık Aralığı", "$minS${String.format(Locale.US, "%.1f C", it)}", if (it < 48f) AccentGreen else AccentAmber, mono = true)
        }
        report.lifetimeMaxChgTempC?.let { KeyValueRow("Şarj IC Tepe", String.format(Locale.US, "%.1f C", it), mono = true) }
        report.lifetimeMaxUsbTempC?.let { KeyValueRow("USB Port Tepe", String.format(Locale.US, "%.1f C", it), mono = true) }
        KeyValueRow("Şişme Kaydı", "${report.lifetimeSwellingCount}", if (report.lifetimeSwellingCount == 0) AccentGreen else AccentRed, mono = true)
        KeyValueRow("USB Aşırı Isınma", "${report.lifetimeUsbOverheatCount}", if (report.lifetimeUsbOverheatCount == 0) AccentGreen else AccentRed, mono = true)
        KeyValueRow("OVP Kaydı", "${report.lifetimeOvpCount}", if (report.lifetimeOvpCount == 0) AccentGreen else AccentAmber, mono = true)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Şarj Protokolü", report.chargingProtocol, AccentBlue)
        KeyValueRow("Şarj / Kablosuz IC", "${report.chargerIc} / ${report.wirelessIc}", TextMuted, mono = true)
        report.usbTempC?.let { KeyValueRow("USB / Şarj IC Isısı", String.format(Locale.US, "%.1f / %.1f C", it, report.chargerTempC ?: 0f), mono = true) }
    }
}

@Composable
private fun SecurityRootCard(report: RootSecurityReport?) {
    if (report == null) {
        PendingAuditCard("Knox ve Bootloader")
        return
    }
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("Knox ve Bootloader", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Verified Boot", report.verifiedBootState.uppercase(Locale.US), if (report.verifiedBootState.equals("green", true)) AccentGreen else AccentAmber, mono = true)
        KeyValueRow("Bootloader", report.bootloaderLocked, if (report.bootloaderLocked == "Kilitli") AccentGreen else AccentAmber)
        KeyValueRow("VBMeta", report.vbmetaState, mono = true)
        KeyValueRow("Knox", report.knoxWarrantyBit, if (report.knoxWarrantyBit == "0x1") AccentRed else AccentGreen, mono = true)
        KeyValueRow("SELinux", report.selinuxMode, if (report.selinuxMode.equals("Enforcing", true)) AccentGreen else AccentAmber, mono = true)
        KeyValueRow("Root Sağlayıcı", report.suProvider, AccentBlue, mono = true)
        KeyValueRow("Widevine DRM", report.widevineStatus)
        HorizontalDivider(color = CardBorder)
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
    if (report == null) {
        PendingAuditCard("UFS / NAND Ömrü")
        return
    }
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("UFS / NAND Ömrü", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Teknoloji", if (report.specVersion != "-") report.specVersion else report.storageType, mono = true)
        KeyValueRow("Üretici / Model", report.vendorModel, mono = true)
        KeyValueRow("Firmware", report.firmwareRev, mono = true)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("NAND Aşınma A", report.lifeTimeA, AccentGreen, mono = true)
        KeyValueRow("NAND Aşınma B", report.lifeTimeB, AccentGreen, mono = true)
        KeyValueRow("Ömür Sonu EOL", report.eolStatus, if (report.eolStatus == "Normal") AccentGreen else AccentAmber)
        KeyValueRow(
            "SCSI Sayacı",
            "${report.ioErrorCount}",
            when {
                report.ioErrorCount >= 100 -> AccentRed
                report.ioErrorCount >= 20 -> AccentAmber
                else -> AccentGreen
            },
            mono = true
        )
        KeyValueRow("I/O Zaman Aşımı", "${report.ioTimeoutCount}", if (report.ioTimeoutCount < 2) AccentGreen else AccentAmber, mono = true)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("/data Dosya Sistemi", report.dataFsType, mono = true)
        if (report.dataUsageLine != "-") KeyValueRow("/data Kullanım", report.dataUsageLine, mono = true)
        KeyValueRow("I/O Zamanlayıcı", report.activeScheduler, TextMuted, mono = true)
        KeyValueRow("Kuyruk Derinliği", report.queueDepth, TextMuted, mono = true)
    }
}

@Composable
private fun SocThermalRootCard(report: RootSocThermalReport?) {
    if (report == null) {
        PendingAuditCard("SoC ve Termal Bölgeler")
        return
    }
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("SoC ve Termal Bölgeler", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("SoC Silikon", report.socSilicon, AccentBlue, mono = true)
        if (report.socSerial != "-") KeyValueRow("Silikon Seri No", report.socSerial, TextMuted, mono = true)
        KeyValueRow("GPU", report.gpuModel, mono = true)
        KeyValueRow("GPU Frekans", report.gpuCurMhz, AccentBlue, mono = true)
        if (report.gpuMinMaxMhz != "-") KeyValueRow("GPU Min / Maks", report.gpuMinMaxMhz, mono = true)
        KeyValueRow("GPU Yükü", report.gpuBusyPct, mono = true)
        HorizontalDivider(color = CardBorder)
        report.cpuPeakC?.let { KeyValueRow("CPU Tepe", String.format(Locale.US, "%.1f C", it), tempColor(it), mono = true) }
        report.gpuPeakC?.let { KeyValueRow("GPU Tepe", String.format(Locale.US, "%.1f C", it), tempColor(it), mono = true) }
        report.pmicPeakC?.let { KeyValueRow("PMIC", String.format(Locale.US, "%.1f C", it), tempColor(it), mono = true) }
        report.skinOrBatteryC?.let { KeyValueRow("Kasa / Pil", String.format(Locale.US, "%.1f C", it), tempColor(it), mono = true) }
        KeyValueRow("Aktif Kısma", if (report.activeMitigations.isEmpty()) "Yok" else "${report.activeMitigations.size} aktif", if (report.activeMitigations.isEmpty()) AccentGreen else AccentAmber)
        KeyValueRow("zRAM", report.zramSummary, mono = true)
        KeyValueRow("Çekirdek", report.kernelVersion, TextMuted, mono = true)
    }

    if (report.activeMitigations.isNotEmpty()) {
        FlatCard(borderColor = AccentAmber) {
            SectionLabel("Aktif Termal Kısma")
            report.activeMitigations.forEach { m ->
                KeyValueRow(m.name, "${m.curState} / ${m.maxState}", AccentAmber, mono = true)
            }
        }
    }

    if (report.cpuClusters.isNotEmpty()) {
        FlatCard {
            SectionLabel("CPU Kümeleri")
            report.cpuClusters.forEach { c ->
                KeyValueRow("${c.label}, ${c.coreRange}", "${c.currentMhz}/${c.maxMhz} MHz, ${c.governor}", AccentBlue, mono = true)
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
    if (report == null) {
        PendingAuditCard("IMEI 1/2 ve Modem")
        return
    }
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("IMEI 1/2 ve Modem", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = CardBorder)

        ImeiCopyRow("IMEI 1", report.imei1, report.imei1Valid, onCopyImei)
        if (report.imei2 != null) {
            ImeiCopyRow("IMEI 2", report.imei2, report.imei2Valid, onCopyImei)
        }

        HorizontalDivider(color = CardBorder)
        KeyValueRow("Hücresel Ağ", report.radioTech, AccentBlue)
        KeyValueRow("RF Sinyal", report.signalDetail, mono = true)
        KeyValueRow("Baz Bant", report.baseband, mono = true)
        KeyValueRow("SIM", report.simState, mono = true)
        KeyValueRow("Operatör", report.operatorAlpha)
        KeyValueRow("SKU", report.hardwareSku, mono = true)
        KeyValueRow("EFS", report.efsStatus)
        KeyValueRow("Wi-Fi MAC", report.wifiMac, mono = true)

        Spacer(Modifier.height(4.dp))
        OutlinedButton(
            onClick = onOpenBtk,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth().height(40.dp)
        ) {
            Text("BTK e-Devlet Sorgula", color = AccentBlue, fontSize = 12.5.sp)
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
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, color = TextMuted, fontSize = 11.5.sp)
            Text(
                text = imei ?: "Okunamadı",
                color = if (imei != null && valid) AccentGreen else TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace
            )
            if (imei != null) {
                Text(
                    text = if (valid) "Luhn Geçerli, TAC ${imei.take(8)}" else "Luhn Geçersiz",
                    color = if (valid) AccentGreen else AccentRed,
                    fontSize = 11.sp
                )
            }
        }
        if (imei != null) {
            IconButton(onClick = { onCopy(imei) }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.ContentCopy, contentDescription = "Kopyala", tint = AccentBlue, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun PartsLogRootCard(report: RootPartsLogReport?) {
    if (report == null) {
        PendingAuditCard("Panel, Kamera ve Log")
        return
    }
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("Panel, Kamera ve Log", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Panel Tipi", report.panelType, mono = true)
        if (report.panelName != "-") KeyValueRow("Panel Modeli", report.panelName, mono = true)
        if (report.panelManufacture != "-") KeyValueRow("Üretim Tarihi", report.panelManufacture, mono = true)
        if (report.panelOctaId != "-") KeyValueRow("OCTA Kimliği", report.panelOctaId, mono = true)
        if (report.panelAging != "-") KeyValueRow("Panel Aşınma", report.panelAging, AccentGreen)
        if (report.panelVrr != "-") KeyValueRow("VRR Aralığı", report.panelVrr, AccentBlue, mono = true)
        KeyValueRow("Dokunmatik IC", report.touchControllers, mono = true)
        HorizontalDivider(color = CardBorder)
        if (report.rearCameras.isNotEmpty()) {
            report.rearCameras.forEachIndexed { idx, cam -> KeyValueRow("Arka Kamera ${idx + 1}", cam, mono = true) }
        }
        KeyValueRow("Ön Kamera", report.frontCamera, mono = true)
        KeyValueRow("Ses Kartı", report.audioCards, TextMuted, mono = true)
    }

    FlatCard(borderColor = if (report.kernelErrorCount > 0) AccentAmber else CardBorder) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionLabel("Çekirdek Donanım Hataları")
            Text(
                text = "${report.kernelErrorCount} kayıt",
                color = if (report.kernelErrorCount == 0) AccentGreen else AccentAmber,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace
            )
        }
        if (report.kernelErrorSamples.isEmpty()) {
            Text("Donanım hatası bulunmadı.", color = TextMuted, fontSize = 12.sp)
        } else {
            report.kernelErrorSamples.forEach { line ->
                Text(line, color = AccentAmber, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
            }
        }
    }
}

@Composable
private fun PowerDrainRootCard(report: RootPowerDrainReport?) {
    if (report == null) {
        PendingAuditCard("Güç ve Wakelock")
        return
    }
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("Güç ve Wakelock", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = CardBorder)
        report.currentNowMa?.let { KeyValueRow("Anlık Akım", "$it mA", AccentBlue, mono = true) }
        report.currentAvgMa?.let { KeyValueRow("Ortalama Akım", "$it mA", mono = true) }
        report.powerWatts?.let { KeyValueRow("Anlık Güç", String.format(Locale.US, "%.2f W", it), mono = true) }
        if (report.ocvMv != null && report.vbatMv != null) {
            KeyValueRow("OCV / Yük Voltajı", "${report.ocvMv} / ${report.vbatMv} mV", mono = true)
        }
        report.voltageSagMv?.let { KeyValueRow("Voltaj Düşümü", "$it mV", if (it < 200) AccentGreen else AccentAmber, mono = true) }
        report.siopLevelPct?.let { KeyValueRow("SIOP Limiti", "%$it", mono = true) }
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Doze Durumu", report.dozeState, mono = true)
        KeyValueRow("Güç Durumu", report.screenState, mono = true)
        KeyValueRow("Wakeup Kaynağı", "${report.wakeupSourceCount}", TextMuted, mono = true)
        if (report.topWakeups.isNotEmpty()) {
            HorizontalDivider(color = CardBorder)
            SectionLabel("Aktif Wakelock")
            report.topWakeups.forEach { wl ->
                Text(wl, color = TextMuted, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
            }
        }
    }
}

@Composable
private fun MemoryCrashRootCard(report: RootMemoryCrashReport?) {
    if (report == null) {
        PendingAuditCard("LPDDR ve Panic Log")
        return
    }
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("LPDDR ve Panic Log", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("DRAM Üretici", report.dramVendor, AccentBlue)
        KeyValueRow("DRAM Kodu", report.dramInfo, mono = true)
        KeyValueRow("Boş / Toplam RAM", "${report.memAvailMb} / ${report.memTotalMb} MB", mono = true)
        KeyValueRow("Slab / Dirty", "${report.slabMb} / ${report.dirtyMb} MB", TextMuted, mono = true)
        KeyValueRow("zRAM", report.zramSummary, mono = true)
        HorizontalDivider(color = CardBorder)
        SectionLabel("Linux PSI Baskı")
        KeyValueRow("CPU", report.psiCpuAvg, mono = true)
        KeyValueRow("RAM", report.psiMemAvg, mono = true)
        KeyValueRow("Disk I/O", report.psiIoAvg, mono = true)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Kernel Panic", "${report.pstorePanicCount}", if (report.pstorePanicCount == 0) AccentGreen else AccentRed, mono = true)
        KeyValueRow("Tombstone", "${report.tombstoneCount}", TextMuted, mono = true)
    }
}

@Composable
private fun RfChipsRootCard(report: RootRfChipsReport?) {
    if (report == null) {
        PendingAuditCard("RF Çipler")
        return
    }
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("RF Çipler", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Wi-Fi Arayüzü", report.wifiInterface, mono = true)
        KeyValueRow("Wi-Fi Bağlantı", report.wifiLinkDetail, AccentBlue, mono = true)
        KeyValueRow("Wi-Fi Bantları", report.wifiStandards)
        KeyValueRow("Wi-Fi MAC", report.wifiMac, mono = true)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Bluetooth", report.btStatus)
        KeyValueRow("BT Ses Profili", report.btAudioSupport, TextMuted, mono = true)
        KeyValueRow("NFC", report.nfcChipStatus)
        KeyValueRow("GNSS", report.gnssProviderDetail)
    }
}

@Composable
private fun CalibrationMechRootCard(report: RootCalibrationMechReport?) {
    if (report == null) {
        PendingAuditCard("Konnektör ve Mekanik")
        return
    }
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("Konnektör ve Mekanik", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Parmak İzi IC", report.fingerprintVendorModel, AccentBlue, mono = true)
        KeyValueRow("Parmak İzi Tipi", report.fingerprintType)
        KeyValueRow("IC Sıfırlama", "${report.fingerprintResets}", if (report.fingerprintResets < 10) AccentGreen else AccentAmber, mono = true)
        HorizontalDivider(color = CardBorder)
        report.connectorTotal?.let { total ->
            val disc = report.connectorDisconnected ?: 0
            KeyValueRow("İç Konnektörler", "$disc kopuk / $total hat", if (disc == 0) AccentGreen else AccentRed, mono = true)
        }
        if (report.hingeFoldCount != "-") KeyValueRow("Katlama Sayacı", report.hingeFoldCount, AccentBlue, mono = true)
        if (report.hingeFlipState != "-") KeyValueRow("Menteşe Durumu", report.hingeFlipState, mono = true)
        KeyValueRow("Kamera EEPROM", report.cameraCalSummary)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Sensör Sürücüsü", "${report.sensorDriverCount}", mono = true)
        if (report.sensorDriversPreview != "-") {
            Text(report.sensorDriversPreview, color = TextMuted, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
private fun UsbLiquidRootCard(report: RootUsbLiquidReport?) {
    if (report == null) {
        PendingAuditCard("USB-C ve Sıvı Algılama")
        return
    }
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("USB-C ve Sıvı Algılama", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Nem / Sıvı Sensörü", report.waterStatusText, if (report.waterDetected) AccentRed else AccentGreen, mono = true)
        KeyValueRow("USB-C Denetleyici", report.ccicChip, AccentBlue, mono = true)
        KeyValueRow("PD Sürümü", report.pdRevision, mono = true)
        KeyValueRow("Veri / Güç Rolü", "${report.dataRole} / ${report.powerRole}", mono = true)
        KeyValueRow("CC Pin", report.ccPinStatus, mono = true)
        KeyValueRow("Bağlantı Tipi", report.usbType, mono = true)
        report.usbVoltageMv?.let { KeyValueRow("USB Voltajı", "$it mV", mono = true) }
        report.usbMaxCurrentMa?.let { KeyValueRow("Maksimum Akım", "$it mA", mono = true) }
        KeyValueRow("OVP Kesme", report.ovpShutdownFlag, if (report.ovpShutdownFlag == "Normal") AccentGreen else AccentRed)
    }
}

@Composable
private fun SystemSlotsRootCard(report: RootSystemSlotsReport?) {
    if (report == null) {
        PendingAuditCard("Sistem ve Modüller")
        return
    }
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("Sistem ve Modüller", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Aktif Slot", report.activeSlot, AccentBlue, mono = true)
        KeyValueRow("Şifreleme", "${report.cryptoState}, ${report.cryptoType}", mono = true)
        KeyValueRow("dm-verity", report.verityMode, if (report.verityMode == "enforcing") AccentGreen else AccentAmber, mono = true)
        HorizontalDivider(color = CardBorder)
        SectionLabel("Hoparlör Amfisi")
        KeyValueRow("Aşırı Sıcaklık Sayacı", "${report.ampTempOverCount}", if (report.ampTempOverCount == 0) AccentGreen else AccentAmber, mono = true)
        KeyValueRow("Aşırı Gezinme Sayacı", "${report.ampExcursionOverCount}", if (report.ampExcursionOverCount == 0) AccentGreen else AccentAmber, mono = true)
        if (report.ampLiveTemp != "-") KeyValueRow("Amfi Sıcaklık", report.ampLiveTemp, mono = true)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Kurulu Root Modülü", "${report.installedModules.size}", AccentBlue, mono = true)
        if (report.installedModules.isNotEmpty()) {
            Text(
                text = report.installedModules.joinToString(", "),
                color = TextMuted,
                fontSize = 11.5.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
private fun AuditCardHeader(title: String, status: TestStatus) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
        StatusTag(status.label, statusColorClean(status))
    }
}

@Composable
private fun PendingAuditCard(title: String) {
    FlatCard {
        Text(title, color = TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
        Text("Testi başlatmak için yukarıdaki düğmeye dokunun.", color = TextMuted, fontSize = 12.5.sp)
    }
}

private fun tempColor(tempC: Float): Color = when {
    tempC >= 75f -> AccentRed
    tempC >= 58f -> AccentAmber
    else -> AccentGreen
}
