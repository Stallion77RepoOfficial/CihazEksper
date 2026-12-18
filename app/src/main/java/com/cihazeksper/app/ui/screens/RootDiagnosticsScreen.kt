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

    // Ilk acilista root aktif ama henuz tarama yapilmadiysa otomatik tara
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

            // Tum 6 taramayi tek tikla yenile ve rapora yaz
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
                    Text("Derin Donanım Taranıyor...", color = NavyBg, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                } else {
                    Text("Tüm 6 Derin Taramayı Çalıştır ve Rapora Ekle", color = NavyBg, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                }
            }

            // 6 Bolum Sekmesi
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
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Aktif Bolum Icerigi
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
            }
        }
    }
}

@Composable
private fun BatteryRootCard(report: RootBatteryReport?) {
    if (report == null) {
        PendingAuditCard("Pil Döngüsü ve Gerçek SOH")
        return
    }
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("Pil Döngüsü ve Gerçek SOH", report.status)
        KeyValueRow("Özet", report.summary, statusColorClean(report.status))
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Şarj Döngüsü", report.cycleCount?.let { "$it döngü" } ?: "Okunamadı", mono = true)
        report.subCycleCount?.let {
            KeyValueRow("Alt Hücre Döngüsü", "$it döngü", mono = true)
        }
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
        if (report.fullCapacityMah != null || report.designCapacityMah != null) {
            KeyValueRow(
                "Dolu / Tasarım Kapasitesi",
                "${report.fullCapacityMah ?: "-"} / ${report.designCapacityMah ?: "-"} mAh",
                mono = true
            )
        }
        report.extras.forEach { (k, v) -> KeyValueRow(k, v, mono = true) }
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Şarj Protokolü", report.chargingProtocol, AccentBlue)
        KeyValueRow("Şarj Denetleyici IC", report.chargerIc, mono = true)
        KeyValueRow("Kablosuz Şarj IC", report.wirelessIc, mono = true)
        KeyValueRow("Kablo Bağlantı Sayacı", report.wirePlugCount, mono = true)
        report.usbTempC?.let { KeyValueRow("USB Port Sıcaklığı", String.format(Locale.US, "%.1f C", it), mono = true) }
        report.chargerTempC?.let { KeyValueRow("Şarj IC Sıcaklığı", String.format(Locale.US, "%.1f C", it), mono = true) }
        report.subBatteryTempC?.let { KeyValueRow("Alt Hücre Sıcaklığı", String.format(Locale.US, "%.1f C", it), mono = true) }
        KeyValueRow("Şişme / Termal Koruma", report.swellingFlag)
    }
}

@Composable
private fun SecurityRootCard(report: RootSecurityReport?) {
    if (report == null) {
        PendingAuditCard("Orijinallik, Knox ve Bootloader")
        return
    }
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("Orijinallik, Knox ve Bootloader", report.status)
        KeyValueRow("Özet", report.summary, statusColorClean(report.status))
        HorizontalDivider(color = CardBorder)
        KeyValueRow(
            "Verified Boot (AVB)",
            report.verifiedBootState.uppercase(Locale.US),
            if (report.verifiedBootState.equals("green", true)) AccentGreen else AccentAmber,
            mono = true
        )
        KeyValueRow(
            "Bootloader Kilidi",
            report.bootloaderLocked,
            if (report.bootloaderLocked.startsWith("Kilitli")) AccentGreen else AccentAmber
        )
        KeyValueRow("VBMeta Durumu", report.vbmetaState, mono = true)
        KeyValueRow(
            "Knox Garanti Biti",
            report.knoxWarrantyBit,
            if (report.knoxWarrantyBit.startsWith("0x1")) AccentRed else AccentGreen,
            mono = true
        )
        KeyValueRow(
            "SELinux Modu",
            report.selinuxMode,
            if (report.selinuxMode.equals("Enforcing", true)) AccentGreen else AccentAmber,
            mono = true
        )
        KeyValueRow("Root Sağlayıcı", report.suProvider, AccentBlue, mono = true)
        HorizontalDivider(color = CardBorder)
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
        PendingAuditCard("UFS / NAND Aşınma ve Çip")
        return
    }
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("UFS / NAND Aşınma ve Çip", report.status)
        KeyValueRow("Özet", report.summary, statusColorClean(report.status))
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Depolama Teknolojisi", "${report.storageType} (${report.specVersion})", mono = true)
        KeyValueRow("Üretici / Model", report.vendorModel, mono = true)
        KeyValueRow("Firmware Revizyonu", report.firmwareRev, mono = true)
        HorizontalDivider(color = CardBorder)
        KeyValueRow("NAND Aşınma A (Genel)", report.lifeTimeA, AccentGreen, mono = true)
        KeyValueRow("NAND Aşınma B (TLC/MLC)", report.lifeTimeB, AccentGreen, mono = true)
        KeyValueRow(
            "Ömür Sonu (EOL)",
            report.eolStatus,
            if (report.eolStatus.startsWith("Normal")) AccentGreen else AccentAmber
        )
        KeyValueRow(
            "Donanım I/O Hata",
            "${report.ioErrorCount}",
            if (report.ioErrorCount == 0) AccentGreen else AccentRed,
            mono = true
        )
        KeyValueRow(
            "I/O Zaman Aşımı",
            "${report.ioTimeoutCount}",
            if (report.ioTimeoutCount == 0) AccentGreen else AccentAmber,
            mono = true
        )
        HorizontalDivider(color = CardBorder)
        KeyValueRow("/data Dosya Sistemi", report.dataFsType, mono = true)
        KeyValueRow("I/O Zamanlayıcı", report.ioScheduler, TextMuted, mono = true)
    }
}

@Composable
private fun SocThermalRootCard(report: RootSocThermalReport?) {
    if (report == null) {
        PendingAuditCard("SoC, Termal Bölgeler ve GPU")
        return
    }
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("SoC, Termal Bölgeler ve GPU", report.status)
        KeyValueRow("Özet", report.summary, statusColorClean(report.status))
        HorizontalDivider(color = CardBorder)
        KeyValueRow("GPU Modeli", report.gpuModel, mono = true)
        KeyValueRow("GPU Anlık Frekans", report.gpuCurMhz, AccentBlue, mono = true)
        if (report.gpuMinMaxMhz != "-") {
            KeyValueRow("GPU Min / Maks", report.gpuMinMaxMhz, mono = true)
        }
        KeyValueRow("GPU Yükü", report.gpuBusyPct, mono = true)
        HorizontalDivider(color = CardBorder)
        report.cpuPeakC?.let { KeyValueRow("CPU Tepe Sıcaklık", String.format(Locale.US, "%.1f C", it), tempColor(it), mono = true) }
        report.gpuPeakC?.let { KeyValueRow("GPU Tepe Sıcaklık", String.format(Locale.US, "%.1f C", it), tempColor(it), mono = true) }
        report.pmicPeakC?.let { KeyValueRow("PMIC / Güç IC", String.format(Locale.US, "%.1f C", it), tempColor(it), mono = true) }
        report.skinOrBatteryC?.let { KeyValueRow("Kasa / Pil Sensörü", String.format(Locale.US, "%.1f C", it), tempColor(it), mono = true) }
        KeyValueRow("zRAM Bellek", report.zramSummary, mono = true)
        KeyValueRow("Çekirdek (Kernel)", report.kernelVersion, TextMuted, mono = true)
    }

    if (report.cpuClusters.isNotEmpty()) {
        FlatCard {
            SectionLabel("CPU Kümeleri ve Frekanslar")
            report.cpuClusters.forEach { c ->
                KeyValueRow(
                    "${c.label} (${c.coreRange})",
                    "${c.currentMhz} / ${c.maxMhz} MHz (${c.governor})",
                    AccentBlue,
                    mono = true
                )
            }
        }
    }

    if (report.hottestZones.isNotEmpty()) {
        FlatCard {
            SectionLabel("En Sıcak Termal Bölgeler (${report.totalZones} Bölge)")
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
        PendingAuditCard("Otomatik IMEI 1/2 ve Modem")
        return
    }
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("Otomatik IMEI 1/2 ve Modem", report.status)
        KeyValueRow("Özet", report.summary, statusColorClean(report.status))
        HorizontalDivider(color = CardBorder)

        ImeiCopyRow(
            label = "IMEI 1 (Otomatik)",
            imei = report.imei1,
            valid = report.imei1Valid,
            onCopy = onCopyImei
        )
        if (report.imei2 != null) {
            ImeiCopyRow(
                label = "IMEI 2 (Çift SIM / eSIM)",
                imei = report.imei2,
                valid = report.imei2Valid,
                onCopy = onCopyImei
            )
        }

        HorizontalDivider(color = CardBorder)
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
        PendingAuditCard("Parça Kimliği ve Donanım Logu")
        return
    }
    FlatCard(borderColor = statusColorClean(report.status)) {
        AuditCardHeader("Parça Kimliği ve Donanım Logu", report.status)
        KeyValueRow("Özet", report.summary, statusColorClean(report.status))
        HorizontalDivider(color = CardBorder)
        KeyValueRow("Ekran Panel Tipi", report.panelType, mono = true)
        if (report.panelName != "-") KeyValueRow("Panel Adı", report.panelName, mono = true)
        if (report.panelManufacture != "-") KeyValueRow("Panel Üretim Kodu", report.panelManufacture, mono = true)
        if (report.panelOctaId != "-") KeyValueRow("OCTA Kimliği", report.panelOctaId, mono = true)
        if (report.displayMode != "-") KeyValueRow("SurfaceFlinger", report.displayMode, TextMuted, mono = true)
        KeyValueRow("Dokunmatik IC", report.touchController, mono = true)
        HorizontalDivider(color = CardBorder)
        if (report.rearCameras.isNotEmpty()) {
            report.rearCameras.forEachIndexed { idx, cam ->
                KeyValueRow("Arka Kamera ${idx + 1}", cam, mono = true)
            }
        } else {
            KeyValueRow("Arka Kamera Sensörü", "Standart Camera2 arayüzü")
        }
        KeyValueRow("Ön Kamera Sensörü", report.frontCamera, mono = true)
        KeyValueRow("Ses Kartı (ALSA)", report.audioCards, mono = true)
    }

    FlatCard(borderColor = if (report.kernelErrorCount > 0) AccentAmber else CardBorder) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionLabel("Çekirdek Donanım Hata Logu (dmesg)")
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
                text = "I2C, UFS, termal kesme veya watchdog donanım hatası tespit edilmedi.",
                color = TextMuted,
                fontSize = 12.sp
            )
        } else {
            report.kernelErrorSamples.forEach { line ->
                Text(
                    text = line,
                    color = TextPrimary.copy(alpha = 0.85f),
                    fontSize = 10.5.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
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
