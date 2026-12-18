package com.cihazeksper.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
    bundle: FullRootAuditBundle,
    initialSection: RootSection,
    isRunning: Boolean,
    onRunFullAudit: () -> Unit,
    onProbeRoot: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var activeSectionName by rememberSaveable(initialSection) { mutableStateOf(initialSection.name) }
    val activeSection = remember(activeSectionName) { RootSection.valueOf(activeSectionName) }
    var notice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(bundle.status.isRootGranted, bundle.lastUpdatedMs) {
        if (bundle.status.isRootGranted && bundle.lastUpdatedMs == 0L && !isRunning) {
            onRunFullAudit()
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
            DiagnosticTopBar(
                title = "Derin Servis (Root)",
                subtitle = if (bundle.status.isRootGranted) {
                    "libsu aktif: ${bundle.status.suVersion}"
                } else {
                    "Salt-okunur çekirdek ve donanım teşhisi"
                },
                onBack = onBack,
                trailing = {
                    if (bundle.status.isRootGranted && !isRunning) {
                        IconButton(onClick = onRunFullAudit) {
                            Icon(Icons.Default.Refresh, contentDescription = "Yenile", tint = AccentBlue)
                        }
                    }
                }
            )

            notice?.let { msg ->
                FlatCard(borderColor = AccentGreen) {
                    Text(msg, color = AccentGreen, fontSize = 12.sp)
                }
            }

            if (!bundle.status.isRootGranted) {
                FlatCard(borderColor = AccentAmber) {
                    Text("Root Erişimi Gerekli", color = AccentAmber, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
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
                            if (isRunning) "Denetleniyor..." else "Root Erişimini Tekrar Dene",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
                return@Column
            }

            Button(
                onClick = onRunFullAudit,
                enabled = !isRunning,
                colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().height(46.dp)
            ) {
                if (isRunning) {
                    CircularProgressIndicator(color = NavyBg, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("10 Derin Modül Taranıyor...", color = NavyBg, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                } else {
                    Text("Tüm 10 Derin Taramayı Çalıştır ve Rapora Ekle", color = NavyBg, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                }
            }

            // 10 Bolum Sekmesi
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RootSection.entries.forEach { sec ->
                    val selected = sec == activeSection
                    val secStatus = when (sec) {
                        RootSection.BATTERY -> bundle.battery?.status
                        RootSection.SECURITY -> bundle.security?.status
                        RootSection.STORAGE -> bundle.storage?.status
                        RootSection.SOC_THERMAL -> bundle.socThermal?.status
                        RootSection.MODEM_IMEI -> bundle.modemImei?.status
                        RootSection.PARTS_LOG -> bundle.partsLog?.status
                        RootSection.POWER_DRAIN -> bundle.powerDrain?.status
                        RootSection.MEMORY_CRASH -> bundle.memoryCrash?.status
                        RootSection.RF_CHIPS -> bundle.rfChips?.status
                        RootSection.CALIBRATION_MECH -> bundle.calibrationMech?.status
                    }
                    Surface(
                        onClick = { activeSectionName = sec.name },
                        color = if (selected) AccentBlue else CardBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            1.dp,
                            when {
                                selected -> AccentBlue
                                secStatus != null && secStatus != TestStatus.PENDING -> statusColorClean(secStatus).copy(alpha = 0.65f)
                                else -> CardBorder
                            }
                        )
                    ) {
                        Text(
                            text = sec.shortTitle,
                            color = if (selected) Color.White else TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            when (activeSection) {
                RootSection.BATTERY -> BatteryRootCard(bundle.battery)
                RootSection.SECURITY -> SecurityRootCard(bundle.security)
                RootSection.STORAGE -> StorageRootCard(bundle.storage)
                RootSection.SOC_THERMAL -> SocThermalRootCard(bundle.socThermal)
                RootSection.MODEM_IMEI -> ModemImeiRootCard(
                    report = bundle.modemImei,
                    onCopyImei = { imei ->
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("IMEI", imei))
                        notice = "IMEI panoya kopyalandı: $imei"
                    },
                    onOpenBtk = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.turkiye.gov.tr/imei-sorgulama")))
                        }.onFailure {
                            notice = "Tarayıcı açılamadı."
                        }
                    }
                )
                RootSection.PARTS_LOG -> PartsLogRootCard(bundle.partsLog)
                RootSection.POWER_DRAIN -> PowerDrainRootCard(bundle.powerDrain)
                RootSection.MEMORY_CRASH -> MemoryCrashRootCard(bundle.memoryCrash)
                RootSection.RF_CHIPS -> RfChipsRootCard(bundle.rfChips)
                RootSection.CALIBRATION_MECH -> CalibrationMechRootCard(bundle.calibrationMech)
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
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(title, color = accent, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            Text(detail, color = TextPrimary.copy(alpha = 0.9f), fontSize = 11.5.sp)
        }
    }
}

@Composable
private fun BatteryRootCard(report: RootBatteryReport?) {
    if (report == null) {
        PendingAuditCard("Pil Döngüsü, SOH ve Ömür")
        return
    }
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("Pil Döngüsü, SOH ve Ömür", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Şarj Döngüsü", report.cycleCount?.let { "$it döngü" } ?: "Okunamadı", mono = true)
        report.subCycleCount?.let { KeyValueRow("Alt Hücre Döngüsü", "$it döngü", mono = true) }
        KeyValueRow(
            "Gerçek Kapasite (SOH)",
            report.sohPct?.let { "%$it" } ?: "Okunamadı",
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
            KeyValueRow("Gerçek Nominal / Tasarım", "${report.cisdCapNomMah} / ${report.designCapacityMah} mAh", mono = true)
        } else if (report.fullCapacityMah != null || report.designCapacityMah != null) {
            KeyValueRow("Dolu / Tasarım Kapasitesi", "${report.fullCapacityMah ?: "-"} / ${report.designCapacityMah ?: "-"} mAh", mono = true)
        }
        if (report.cisdCapMaxMah != null && report.cisdCapMinMah != null) {
            KeyValueRow("Ömür Kapasite Aralığı", "${report.cisdCapMinMah} - ${report.cisdCapMaxMah} mAh", TextMuted, mono = true)
        }
        report.voltageSagMv?.let { KeyValueRow("OCV / Yük Voltaj Farkı", "$it mV", if (it < 200) AccentGreen else AccentAmber, mono = true) }
        report.siopLevelPct?.let { KeyValueRow("Termal Şarj Limiti (SIOP)", "%$it", mono = true) }
        report.extras.forEach { (k, v) -> KeyValueRow(k, v, mono = true) }
        HorizontalDivider(color = CardBorder)
        SectionLabel("Ömür Boyu Termal ve Koruma Geçmişi (CISD)")
        KeyValueRow("Kablo / Kablosuz Takma", "${report.wirePlugCount} / ${report.wirelessPlugCount}", mono = true)
        report.lifetimeMaxBatTempC?.let {
            val minS = report.lifetimeMinBatTempC?.let { m -> String.format(Locale.US, "%.1f - ", m) } ?: ""
            KeyValueRow("Pil Ömür Sıcaklık Aralığı", "$minS${String.format(Locale.US, "%.1f C", it)}", if (it < 48f) AccentGreen else AccentAmber, mono = true)
        }
        report.lifetimeMaxChgTempC?.let { KeyValueRow("Şarj IC Tepe Sıcaklığı", String.format(Locale.US, "%.1f C", it), mono = true) }
        report.lifetimeMaxUsbTempC?.let { KeyValueRow("USB Port Tepe Sıcaklığı", String.format(Locale.US, "%.1f C", it), mono = true) }
        KeyValueRow("Şişme Koruma Kaydı", "${report.lifetimeSwellingCount} kez", if (report.lifetimeSwellingCount == 0) AccentGreen else AccentRed, mono = true)
        KeyValueRow("USB Aşırı Isınma Kaydı", "${report.lifetimeUsbOverheatCount} kez", if (report.lifetimeUsbOverheatCount == 0) AccentGreen else AccentRed, mono = true)
        KeyValueRow("Aşırı Voltaj (OVP) Kaydı", "${report.lifetimeOvpCount} kez", if (report.lifetimeOvpCount == 0) AccentGreen else AccentAmber, mono = true)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Şarj Protokolü", report.chargingProtocol, AccentBlue)
        KeyValueRow("Şarj / Kablosuz IC", "${report.chargerIc} / ${report.wirelessIc}", TextMuted, mono = true)
        report.usbTempC?.let { KeyValueRow("Anlık USB / Şarj IC Isısı", String.format(Locale.US, "%.1f / %.1f C", it, report.chargerTempC ?: 0f), mono = true) }
    }
}

@Composable
private fun SecurityRootCard(report: RootSecurityReport?) {
    if (report == null) {
        PendingAuditCard("Knox, Bootloader ve Orijinallik")
        return
    }
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("Knox, Bootloader ve Orijinallik", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Verified Boot (AVB)", report.verifiedBootState.uppercase(Locale.US), if (report.verifiedBootState.equals("green", true)) AccentGreen else AccentAmber, mono = true)
        KeyValueRow("Bootloader Kilidi", report.bootloaderLocked, if (report.bootloaderLocked.startsWith("Kilitli")) AccentGreen else AccentAmber)
        KeyValueRow("VBMeta Durumu", report.vbmetaState, mono = true)
        KeyValueRow("Knox Garanti Biti", report.knoxWarrantyBit, if (report.knoxWarrantyBit.startsWith("0x1")) AccentRed else AccentGreen, mono = true)
        KeyValueRow("SELinux Modu", report.selinuxMode, if (report.selinuxMode.equals("Enforcing", true)) AccentGreen else AccentAmber, mono = true)
        KeyValueRow("Root Sağlayıcı", report.suProvider, AccentBlue, mono = true)
        KeyValueRow("DRM / Widevine", report.widevineStatus)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Fabrika Çıkış Android", report.firstApiLevel, mono = true)
        KeyValueRow("Anakart PCB Revizyonu", report.pcbHardwareRev, mono = true)
        KeyValueRow("DRAM Çip Bilgisi", report.dramChipInfo, mono = true)
        KeyValueRow("Güvenlik Yaması", report.securityPatch, mono = true)
        KeyValueRow("Build Tags", report.buildTags, mono = true)
        KeyValueRow("CSC / Bölge Kodu", report.cscRegion, mono = true)
        KeyValueRow("Donanım Seri No", report.serialNo, mono = true)
        KeyValueRow("Bootloader Sürümü", report.bootloaderVersion, mono = true)
        KeyValueRow("Açılış Sayısı", report.bootCount, mono = true)
        KeyValueRow("Çalışma Süresi", report.uptimeText)
    }
}

@Composable
private fun StorageRootCard(report: RootStorageReport?) {
    if (report == null) {
        PendingAuditCard("UFS / NAND Aşınma ve Bölüm")
        return
    }
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("UFS / NAND Aşınma ve Bölüm", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Depolama Teknolojisi", "${report.storageType} (${report.specVersion})", mono = true)
        KeyValueRow("Üretici / Model", report.vendorModel, mono = true)
        KeyValueRow("Firmware Revizyonu", report.firmwareRev, mono = true)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("NAND Aşınma A (Genel)", report.lifeTimeA, AccentGreen, mono = true)
        KeyValueRow("NAND Aşınma B (TLC/MLC)", report.lifeTimeB, AccentGreen, mono = true)
        KeyValueRow("Ömür Sonu (EOL)", report.eolStatus, if (report.eolStatus.startsWith("Normal")) AccentGreen else AccentAmber)
        KeyValueRow(
            "SCSI Olay Sayacı (ioerr)",
            if (report.ioErrorCount in 1..19) "${report.ioErrorCount} (Normal açılış)" else "${report.ioErrorCount}",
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
        KeyValueRow("/data Doluluk", report.dataUsageLine, mono = true)
        KeyValueRow("Aktif I/O Zamanlayıcı", report.activeScheduler, TextMuted, mono = true)
        KeyValueRow("Kuyruk Derinliği", report.queueDepth, TextMuted, mono = true)
    }
}

@Composable
private fun SocThermalRootCard(report: RootSocThermalReport?) {
    if (report == null) {
        PendingAuditCard("SoC Silikon, Termal ve Throttling")
        return
    }
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("SoC Silikon, Termal ve Throttling", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("SoC Silikon Kimliği", report.socSilicon, AccentBlue, mono = true)
        if (report.socSerial != "-") KeyValueRow("SoC Silikon Seri No", report.socSerial, TextMuted, mono = true)
        KeyValueRow("GPU Modeli", report.gpuModel, mono = true)
        KeyValueRow("GPU Anlık Frekans", report.gpuCurMhz, AccentBlue, mono = true)
        if (report.gpuMinMaxMhz != "-") KeyValueRow("GPU Min / Maks", report.gpuMinMaxMhz, mono = true)
        KeyValueRow("GPU Yükü", report.gpuBusyPct, mono = true)
        HorizontalDivider(color = CardBorder)
        report.cpuPeakC?.let { KeyValueRow("CPU Tepe Sıcaklık", String.format(Locale.US, "%.1f C", it), tempColor(it), mono = true) }
        report.gpuPeakC?.let { KeyValueRow("GPU Tepe Sıcaklık", String.format(Locale.US, "%.1f C", it), tempColor(it), mono = true) }
        report.pmicPeakC?.let { KeyValueRow("PMIC / Güç IC", String.format(Locale.US, "%.1f C", it), tempColor(it), mono = true) }
        report.skinOrBatteryC?.let { KeyValueRow("Kasa / Pil Sensörü", String.format(Locale.US, "%.1f C", it), tempColor(it), mono = true) }
        KeyValueRow("Aktif Termal Kısma", if (report.activeMitigations.isEmpty()) "Yok (Tam performans)" else "${report.activeMitigations.size} kural aktif", if (report.activeMitigations.isEmpty()) AccentGreen else AccentAmber)
        KeyValueRow("zRAM", report.zramSummary, mono = true)
        KeyValueRow("Çekirdek", report.kernelVersion, TextMuted, mono = true)
    }

    if (report.activeMitigations.isNotEmpty()) {
        FlatCard(borderColor = AccentAmber) {
            SectionLabel("Aktif Termal Kısma Kuralları")
            report.activeMitigations.forEach { m ->
                KeyValueRow(m.name, "Seviye ${m.curState} / ${m.maxState}", AccentAmber, mono = true)
            }
        }
    }

    if (report.cpuClusters.isNotEmpty()) {
        FlatCard {
            SectionLabel("CPU Kümeleri ve Frekanslar")
            report.cpuClusters.forEach { c ->
                KeyValueRow("${c.label} (${c.coreRange})", "${c.currentMhz} / ${c.maxMhz} MHz (${c.governor})", AccentBlue, mono = true)
            }
        }
    }

    if (report.hottestZones.isNotEmpty()) {
        FlatCard {
            SectionLabel("En Sıcak 10 Termal Bölge (Toplam ${report.totalZones})")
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
        PendingAuditCard("Otomatik IMEI 1/2 ve 5G/LTE")
        return
    }
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("Otomatik IMEI 1/2 ve 5G/LTE", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = CardBorder)

        ImeiCopyRow("IMEI 1 (Otomatik)", report.imei1, report.imei1Valid, onCopyImei)
        if (report.imei2 != null) {
            ImeiCopyRow("IMEI 2 (Çift SIM / eSIM)", report.imei2, report.imei2Valid, onCopyImei)
        }

        HorizontalDivider(color = CardBorder)
        KeyValueRow("Hücresel Ağ / Teknoloji", report.radioTech, AccentBlue)
        KeyValueRow("RF Sinyal Kalitesi", report.signalDetail, mono = true)
        KeyValueRow("Baz Bant (Modem)", report.baseband, mono = true)
        KeyValueRow("SIM Durumu", report.simState, mono = true)
        KeyValueRow("Operatör", report.operatorAlpha)
        KeyValueRow("Donanım SKU", report.hardwareSku, mono = true)
        KeyValueRow("EFS Bölümü", report.efsStatus)
        KeyValueRow("Wi-Fi Donanım MAC", report.wifiMac, mono = true)

        Spacer(Modifier.height(4.dp))
        OutlinedButton(
            onClick = onOpenBtk,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth().height(40.dp)
        ) {
            Text("BTK e-Devlet IMEI Sorgula", color = AccentBlue, fontSize = 12.5.sp)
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
                    text = if (valid) "Luhn Geçerli (TAC ${imei.take(8)})" else "Luhn Geçersiz",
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
        PendingAuditCard("Panel, Kamera ve Hata Logu")
        return
    }
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("Panel, Kamera ve Hata Logu", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Ekran Panel Tipi", report.panelType, mono = true)
        if (report.panelName != "-") KeyValueRow("Panel Modeli", report.panelName, mono = true)
        if (report.panelManufacture != "-") KeyValueRow("Panel Üretim Tarihi", report.panelManufacture, mono = true)
        if (report.panelOctaId != "-") KeyValueRow("OCTA Kimliği", report.panelOctaId, mono = true)
        if (report.panelAging != "-") KeyValueRow("Panel Yanık / Aşınma", report.panelAging, AccentGreen)
        if (report.panelVrr != "-") KeyValueRow("LTPO / VRR Aralığı", report.panelVrr, AccentBlue, mono = true)
        KeyValueRow("Dokunmatik IC", report.touchControllers, mono = true)
        HorizontalDivider(color = CardBorder)
        if (report.rearCameras.isNotEmpty()) {
            report.rearCameras.forEachIndexed { idx, cam ->
                KeyValueRow("Arka Kamera ${idx + 1}", cam, mono = true)
            }
        } else {
            KeyValueRow("Arka Kamera Sensörü", "Standart Camera2 arayüzü")
        }
        KeyValueRow("Ön Kamera Sensörü", report.frontCamera, mono = true)
        KeyValueRow("Ses Kartı (ALSA)", report.audioCards, TextMuted, mono = true)
    }

    FlatCard(borderColor = if (report.kernelErrorCount > 0) AccentAmber else CardBorder) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionLabel("Gerçek Çekirdek Donanım Hataları (dmesg)")
            Text(
                text = "${report.kernelErrorCount} kayıt",
                color = if (report.kernelErrorCount == 0) AccentGreen else AccentAmber,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace
            )
        }
        if (report.kernelErrorSamples.isEmpty()) {
            Text(
                text = "Gerçek I2C NACK, UFS abort, termal kapanma veya watchdog hatası tespit edilmedi (sıfır hatalı telemetri satırları otomatik elendi).",
                color = TextMuted,
                fontSize = 12.sp
            )
        } else {
            report.kernelErrorSamples.forEach { line ->
                Text(
                    text = line,
                    color = AccentAmber,
                    fontSize = 10.5.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
private fun PowerDrainRootCard(report: RootPowerDrainReport?) {
    if (report == null) {
        PendingAuditCard("Güç, Wakelock ve Boşta Akış")
        return
    }
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("Güç, Wakelock ve Boşta Akış", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = CardBorder)
        report.currentNowMa?.let { KeyValueRow("Anlık Akım", "$it mA", AccentBlue, mono = true) }
        report.currentAvgMa?.let { KeyValueRow("Ortalama Akım", "$it mA", mono = true) }
        report.powerWatts?.let { KeyValueRow("Anlık Güç", String.format(Locale.US, "%.2f W", it), mono = true) }
        if (report.ocvMv != null && report.vbatMv != null) {
            KeyValueRow("OCV / Yük Voltajı", "${report.ocvMv} / ${report.vbatMv} mV", mono = true)
        }
        report.voltageSagMv?.let { KeyValueRow("Voltaj Düşümü (İç Direnç)", "$it mV", if (it < 200) AccentGreen else AccentAmber, mono = true) }
        report.siopLevelPct?.let { KeyValueRow("SIOP Termal Güç Limiti", "%$it", mono = true) }
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Derin Uyku (Doze)", report.dozeState, mono = true)
        KeyValueRow("Ekran / Güç Durumu", report.screenState, mono = true)
        KeyValueRow("Çekirdek Wakeup Kaynağı", "${report.wakeupSourceCount} adet", TextMuted, mono = true)
        if (report.topWakeups.isNotEmpty()) {
            HorizontalDivider(color = CardBorder)
            SectionLabel("Aktif Wakelock Kayıtları")
            report.topWakeups.forEach { wl ->
                Text(wl, color = TextMuted, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
            }
        }
    }
}

@Composable
private fun MemoryCrashRootCard(report: RootMemoryCrashReport?) {
    if (report == null) {
        PendingAuditCard("LPDDR, PSI ve Çökme Geçmişi")
        return
    }
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("LPDDR, PSI ve Çökme Geçmişi", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("DRAM Üreticisi", report.dramVendor, AccentBlue)
        KeyValueRow("DRAM Çip Yapılandırması", report.dramInfo, mono = true)
        KeyValueRow("Kullanılabilir / Toplam RAM", "${report.memAvailMb} / ${report.memTotalMb} MB", mono = true)
        KeyValueRow("Kernel Slab / Dirty", "${report.slabMb} / ${report.dirtyMb} MB", TextMuted, mono = true)
        KeyValueRow("zRAM Sıkıştırma", report.zramSummary, mono = true)
        HorizontalDivider(color = CardBorder)
        SectionLabel("Çekirdek Baskı İstatistikleri (Linux PSI)")
        KeyValueRow("CPU Baskısı (Stall)", report.psiCpuAvg, mono = true)
        KeyValueRow("RAM Baskısı (Stall)", report.psiMemAvg, mono = true)
        KeyValueRow("Disk I/O Baskısı (Stall)", report.psiIoAvg, mono = true)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Kernel Panic (pstore)", "${report.pstorePanicCount} kayıt", if (report.pstorePanicCount == 0) AccentGreen else AccentRed, mono = true)
        KeyValueRow("Uygulama Tombstone Arşivi", "${report.tombstoneCount} kayıt (bilgi)", TextMuted, mono = true)
    }
}

@Composable
private fun RfChipsRootCard(report: RootRfChipsReport?) {
    if (report == null) {
        PendingAuditCard("Wi-Fi, Bluetooth, NFC ve GNSS")
        return
    }
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("Wi-Fi, Bluetooth, NFC ve GNSS", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Wi-Fi Arayüzü", report.wifiInterface, mono = true)
        KeyValueRow("Wi-Fi Bağlantı / RSSI", report.wifiLinkDetail, AccentBlue, mono = true)
        KeyValueRow("Wi-Fi Standartları", report.wifiStandards)
        KeyValueRow("Wi-Fi Donanım MAC", report.wifiMac, mono = true)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Bluetooth Durumu", report.btStatus)
        KeyValueRow("BT Ses / Profil", report.btAudioSupport, TextMuted, mono = true)
        KeyValueRow("NFC Denetleyici", report.nfcChipStatus)
        KeyValueRow("GNSS / GPS Alıcı", report.gnssProviderDetail)
    }
}

@Composable
private fun CalibrationMechRootCard(report: RootCalibrationMechReport?) {
    if (report == null) {
        PendingAuditCard("Parmak İzi, Menteşe ve Konnektör")
        return
    }
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("Parmak İzi, Menteşe ve Konnektör", report.status)
        DiagnosisBanner(report.status, report.diagnosisTitle, report.diagnosisDetail)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Parmak İzi Sensör IC", report.fingerprintVendorModel, AccentBlue, mono = true)
        KeyValueRow("Parmak İzi Tipi", report.fingerprintType)
        KeyValueRow("Sensör Sıfırlama Sayacı", "${report.fingerprintResets}", if (report.fingerprintResets < 10) AccentGreen else AccentAmber, mono = true)
        HorizontalDivider(color = CardBorder)
        report.connectorTotal?.let { total ->
            val disc = report.connectorDisconnected ?: 0
            KeyValueRow("İç Anakart Konnektörleri", "$disc kopuk / $total izlenen hat", if (disc == 0) AccentGreen else AccentRed, mono = true)
        }
        if (report.connectorState != "-") KeyValueRow("Konnektör Durum Kodu", report.connectorState, TextMuted, mono = true)
        if (report.hingeFoldCount != "-") KeyValueRow("Katlama / Hall Sayacı", report.hingeFoldCount, AccentBlue, mono = true)
        if (report.hingeFlipState != "-") KeyValueRow("Menteşe / Kapak Durumu", report.hingeFlipState, mono = true)
        KeyValueRow("Kamera EEPROM / Kalibrasyon", report.cameraCalSummary)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Çekirdek Sensör Sürücüsü", "${report.sensorDriverCount} adet", mono = true)
        if (report.sensorDriversPreview != "-") {
            Text(report.sensorDriversPreview, color = TextMuted, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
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
        Text("Veri okumak için yukarıdaki tarama düğmesine dokunun.", color = TextMuted, fontSize = 12.5.sp)
    }
}

private fun tempColor(tempC: Float): Color = when {
    tempC >= 75f -> AccentRed
    tempC >= 58f -> AccentAmber
    else -> AccentGreen
}
