package com.cihazeksper.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cihazeksper.app.data.export.CertificateBranding
import com.cihazeksper.app.data.export.GeneratedCertificate
import com.cihazeksper.app.data.export.PdfCertificateGenerator
import com.cihazeksper.app.data.export.ReportExporter
import com.cihazeksper.app.data.model.*
import com.cihazeksper.app.data.valuation.DeviceValuationEngine
import com.cihazeksper.app.ui.components.*
import com.cihazeksper.app.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun calculateHealthScore(results: List<TestResult>): Int {
    if (results.isEmpty()) return 0
    return DeviceValuationEngine.evaluate(
        snapshot = DeviceSnapshot(
            deviceModel = "",
            androidVersion = "",
            totalRamGb = "",
            cpuCores = 1,
            sensorCount = 0,
            batteryTempC = 0f
        ),
        results = results
    ).weightedScore
}

private enum class HistoryScoreFilter(val label: String) {
    ALL("Tümü"),
    GOOD("80+"),
    MID("55-79"),
    LOW("<55")
}

@Composable
fun ReportSummaryScreen(
    snapshot: DeviceSnapshot,
    sessionStartTempC: Float,
    imeiStatus: String,
    notes: String,
    results: List<TestResult>,
    saved: Boolean,
    isSaving: Boolean,
    includeValuation: Boolean = true,
    branding: CertificateBranding = CertificateBranding(),
    stressTelemetry: StressTelemetrySummary? = null,
    errorMessage: String?,
    userMessage: String?,
    onNotesChanged: (String) -> Unit,
    onSaveOffline: () -> Unit,
    onOpenHistory: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var customPriceInput by rememberSaveable { mutableStateOf("") }
    val parsedCustomPrice = remember(customPriceInput) {
        customPriceInput.filter { it.isDigit() }.toIntOrNull()?.takeIf { it >= 1000 }
    }

    val valuation = remember(snapshot, results, parsedCustomPrice) {
        DeviceValuationEngine.evaluate(snapshot, results, parsedCustomPrice)
    }

    val score = valuation.weightedScore
    val scoreColor = when {
        results.isEmpty() -> TextMuted
        score >= 80 -> AccentGreen
        score >= 55 -> AccentAmber
        else -> AccentRed
    }

    var localNotice by remember { mutableStateOf<String?>(null) }
    var isPdfBusy by remember { mutableStateOf(false) }
    var pendingPdfBytes by remember { mutableStateOf<ByteArray?>(null) }
    var qrPreviewCert by remember { mutableStateOf<GeneratedCertificate?>(null) }

    val effectiveNotes = remember(notes, branding) {
        val parts = mutableListOf<String>()
        branding.shopName.trim().takeIf { it.isNotEmpty() }?.let { parts += it }
        branding.technicianTag.trim().takeIf { it.isNotEmpty() }?.let { parts += "Teknisyen: $it" }
        notes.trim().takeIf { it.isNotEmpty() }?.let { parts += it }
        parts.joinToString(" | ")
    }

    val reportText = remember(snapshot, score, sessionStartTempC, imeiStatus, effectiveNotes, results) {
        ReportExporter.formatCurrentReportText(
            snapshot = snapshot,
            score = score,
            sessionStartTempC = sessionStartTempC,
            imeiStatus = imeiStatus,
            notes = effectiveNotes,
            results = results
        )
    }

    val pdfSaveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val bytes = pendingPdfBytes
        pendingPdfBytes = null
        if (uri != null && bytes != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    PdfCertificateGenerator.writePdfToUri(context, uri, bytes)
                }
                localNotice = if (res.isSuccess) "PDF güven belgesi cihaza kaydedildi." else "PDF kaydedilemedi."
            }
        }
    }

    fun buildCertificateAsync(onReady: (GeneratedCertificate) -> Unit) {
        if (results.isEmpty() || isPdfBusy) return
        scope.launch {
            isPdfBusy = true
            localNotice = null
            val certRes = withContext(Dispatchers.Default) {
                runCatching {
                    val input = PdfCertificateGenerator.fromCurrentSession(
                        snapshot = snapshot,
                        sessionStartTempC = sessionStartTempC,
                        imeiStatus = imeiStatus,
                        notes = effectiveNotes,
                        results = results,
                        valuation = valuation,
                        branding = branding,
                        stressTelemetry = stressTelemetry
                    )
                    PdfCertificateGenerator.generate(input)
                }
            }
            isPdfBusy = false
            certRes.onSuccess(onReady).onFailure {
                localNotice = "Belge oluşturulamadı: ${it.localizedMessage ?: "Bilinmeyen hata"}"
            }
        }
    }

    // QR Guven Belgesi Onizleme Diyalogu
    qrPreviewCert?.let { cert ->
        AlertDialog(
            onDismissRequest = { qrPreviewCert = null },
            containerColor = CardBg,
            title = {
                Column {
                    Text(
                        text = if (branding.isCorporate) "Kurumsal QR Sertifika" else "QR Güven Belgesi",
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (branding.shopName.isNotBlank()) {
                        Text(branding.shopName.trim(), color = TextMuted, fontSize = 12.sp)
                    }
                    Text(cert.verificationCode, color = AccentBlue, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                }
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .background(Color.White, RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Image(
                            bitmap = cert.qrBitmap.asImageBitmap(),
                            contentDescription = "Ekspertiz QR Kodu",
                            modifier = Modifier.size(210.dp)
                        )
                    }
                    Text(
                        "Alıcı veya satıcı kamera ile okuttuğunda skor, tahmini değer, IMEI ve doğrulama kodu görünür.",
                        color = TextMuted,
                        fontSize = 11.5.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val c = cert
                    qrPreviewCert = null
                    scope.launch {
                        val res = withContext(Dispatchers.IO) {
                            PdfCertificateGenerator.sharePdf(context, c, snapshot.deviceModel)
                        }
                        if (res.isFailure) localNotice = "PDF paylaşım uygulaması bulunamadı."
                    }
                }) {
                    Text("PDF Paylaş", color = AccentBlue, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { qrPreviewCert = null }) {
                    Text("Kapat", color = TextPrimary)
                }
            }
        )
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
                title = "Rapor",
                subtitle = "${snapshot.deviceModel}, ${results.size} sonuç",
                onBack = onBack
            )

            errorMessage?.let { err ->
                FlatCard(borderColor = AccentRed) {
                    Text(err, color = AccentRed, fontSize = 12.sp)
                }
            }

            (localNotice ?: userMessage)?.let { msg ->
                FlatCard(borderColor = AccentGreen) {
                    Text(msg, color = AccentGreen, fontSize = 12.sp)
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1) Genel Skor Karti
                item {
                    FlatCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .background(scoreColor.copy(alpha = 0.14f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (results.isEmpty()) "--" else "$score",
                                    color = scoreColor,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = valuation.conditionLabel,
                                    color = TextPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                val passCount = results.count { it.status == TestStatus.PASS }
                                val warnCount = results.count { it.status == TestStatus.WARN }
                                val failCount = results.count { it.status == TestStatus.FAIL }
                                Text("Geçti: $passCount   Uyarı: $warnCount   Kaldı: $failCount", color = TextMuted, fontSize = 12.sp)
                                Text(
                                    String.format(
                                        Locale.US,
                                        "Pil: %.1f -> %.1f C, IMEI: %s",
                                        sessionStartTempC, snapshot.batteryTempC, imeiStatus
                                    ),
                                    color = TextMuted,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                    }
                }

                // 2) Parca Bazli Deger Tahmini Karti
                if (includeValuation) {
                    item {
                        FlatCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SectionLabel("Parça Bazlı Değer Tahmini")
                                Text(
                                    text = if (valuation.totalDeductionPct == 0) "Kesinti yok" else "-%${valuation.totalDeductionPct}",
                                    color = if (valuation.totalDeductionPct == 0) AccentGreen else AccentAmber,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }

                            Text(
                                text = "${DeviceValuationEngine.formatTry(valuation.estimatedMinTry)} – ${DeviceValuationEngine.formatTry(valuation.estimatedMaxTry)}",
                                color = TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )

                            KeyValueRow(
                                if (valuation.isCustomReference) "Girilen Temiz 2. El Referansı" else "Donanım Sınıfı Referansı",
                                DeviceValuationEngine.formatTry(valuation.baseReferenceTry),
                                mono = true
                            )

                            if (valuation.deductions.isNotEmpty()) {
                                HorizontalDivider(color = CardBorder)
                                valuation.deductions.forEach { d ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                            Text(d.category.displayName, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                            Text(d.reason, color = TextMuted, fontSize = 11.sp)
                                        }
                                        Text(
                                            text = "-${DeviceValuationEngine.formatTry(d.deductionTry)} · -%${d.deductionPct}",
                                            color = AccentAmber,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = customPriceInput,
                                onValueChange = { raw ->
                                    val digits = raw.filter { it.isDigit() }
                                    if (digits.length <= 6) customPriceInput = digits
                                },
                                label = { Text("Temiz 2. El Piyasa Fiyatı, TL", color = TextMuted, fontSize = 11.5.sp) },
                                placeholder = {
                                    Text(
                                        "Otomatik: ${valuation.baseReferenceTry}",
                                        color = TextMuted.copy(alpha = 0.6f),
                                        fontSize = 12.sp
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    focusedBorderColor = AccentBlue,
                                    unfocusedBorderColor = CardBorder
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // 3) Modul Bazli Puan Kirilimi
                if (valuation.modules.isNotEmpty()) {
                    item {
                        FlatCard {
                            SectionLabel("Modül Bazlı Puan Kırılımı")
                            valuation.modules.forEach { mod ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "${mod.category.displayName} · %${mod.weight}",
                                            color = TextPrimary,
                                            fontSize = 12.5.sp
                                        )
                                        Text(
                                            "${mod.score}/100",
                                            color = statusColorClean(mod.status),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { (mod.score / 100f).coerceIn(0f, 1f) },
                                        color = statusColorClean(mod.status),
                                        trackColor = CardBorder,
                                        modifier = Modifier.fillMaxWidth().height(5.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 4) Ekspertiz Notu
                item {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { if (it.length <= 240) onNotesChanged(it) },
                        label = { Text("Ekspertiz Notu", color = TextMuted, fontSize = 12.sp) },
                        placeholder = { Text("Kasa durumu, pil değişimi, ekran koruyucu vb.", color = TextMuted.copy(alpha = 0.6f), fontSize = 12.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = AccentBlue,
                            unfocusedBorderColor = CardBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // 5) Detayli Test Sonuclari
                if (results.isEmpty()) {
                    item {
                        FlatCard {
                            Text("Rapor ve PDF güven belgesi için en az bir test çalıştırın.", color = TextMuted, fontSize = 13.sp)
                        }
                    }
                } else {
                    item { SectionLabel("Test Sonuçları (${results.size})") }
                    items(results) { res ->
                        FlatCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(res.testName, color = TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                                    Text(res.measuredValue, color = TextMuted, fontSize = 11.5.sp)
                                }
                                Spacer(Modifier.width(8.dp))
                                StatusTag(res.status.label, statusColorClean(res.status))
                            }
                        }
                    }
                }
            }

            // PDF + QR Guven Belgesi Satiri
            if (results.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            buildCertificateAsync { cert ->
                                scope.launch {
                                    val res = withContext(Dispatchers.IO) {
                                        PdfCertificateGenerator.sharePdf(context, cert, snapshot.deviceModel)
                                    }
                                    localNotice = if (res.isSuccess) {
                                        "PDF + QR güven belgesi hazır (${cert.verificationCode})."
                                    } else {
                                        "PDF paylaşım uygulaması bulunamadı."
                                    }
                                }
                            }
                        },
                        enabled = !isPdfBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1.35f).height(42.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (isPdfBusy) "Hazırlanıyor" else "PDF + QR", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = {
                            buildCertificateAsync { cert ->
                                qrPreviewCert = cert
                            }
                        },
                        enabled = !isPdfBusy,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.weight(1f).height(42.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp)
                    ) {
                        Icon(Icons.Default.QrCode2, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("QR", color = TextPrimary, fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            buildCertificateAsync { cert ->
                                pendingPdfBytes = cert.pdfBytes
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                pdfSaveLauncher.launch("CihazEksper_${cert.verificationCode}_$stamp.pdf")
                            }
                        },
                        enabled = !isPdfBusy,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.weight(1f).height(42.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("İndir", color = TextPrimary, fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            val ok = ReportExporter.copyToClipboard(context, reportText)
                            localNotice = if (ok) "Rapor panoya kopyalandı." else "Panoya kopyalanamadı."
                        },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.height(42.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Kopyala", tint = TextMuted, modifier = Modifier.size(16.dp))
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onSaveOffline,
                    enabled = results.isNotEmpty() && !saved && !isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Text(
                        when {
                            isSaving -> "Kaydediliyor"
                            saved -> "Kaydedildi"
                            else -> "Raporu Kaydet"
                        },
                        color = NavyBg,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
                OutlinedButton(
                    onClick = onOpenHistory,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.height(46.dp)
                ) {
                    Text("Geçmiş", color = TextPrimary, fontSize = 13.5.sp)
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(
    inspections: List<InspectionWithResults>,
    branding: CertificateBranding = CertificateBranding(),
    errorMessage: String? = null,
    onDelete: (Long) -> Unit,
    onCompare: (Long, Long) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val formatter = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterName by rememberSaveable { mutableStateOf(HistoryScoreFilter.ALL.name) }
    val activeFilter = remember(filterName) { HistoryScoreFilter.valueOf(filterName) }
    var expandedIds by remember { mutableStateOf(setOf<Long>()) }
    var selectedCompareIds by remember { mutableStateOf<List<Long>>(emptyList()) }
    var pendingDelete by remember { mutableStateOf<InspectionWithResults?>(null) }
    var localNotice by remember { mutableStateOf<String?>(null) }

    val filtered = remember(inspections, searchQuery, activeFilter) {
        val q = searchQuery.trim().lowercase(Locale.getDefault())
        inspections.filter { item ->
            val ins = item.inspection
            val scoreOk = when (activeFilter) {
                HistoryScoreFilter.ALL -> true
                HistoryScoreFilter.GOOD -> ins.healthScore >= 80
                HistoryScoreFilter.MID -> ins.healthScore in 55..79
                HistoryScoreFilter.LOW -> ins.healthScore < 55
            }
            val textOk = q.isEmpty() ||
                ins.deviceModel.lowercase(Locale.getDefault()).contains(q) ||
                ins.imeiStatus.lowercase(Locale.getDefault()).contains(q) ||
                ins.notes.lowercase(Locale.getDefault()).contains(q) ||
                item.results.any { it.testName.lowercase(Locale.getDefault()).contains(q) }
            scoreOk && textOk
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = CardBg,
            title = { Text("Raporu Sil", color = TextPrimary, fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    "${target.inspection.deviceModel} (${target.inspection.healthScore}/100) kaydı cihazdan kalıcı olarak silinsin mi?",
                    color = TextMuted,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    selectedCompareIds = selectedCompareIds.filter { it != target.inspection.id }
                    onDelete(target.inspection.id)
                    pendingDelete = null
                }) {
                    Text("Sil", color = AccentRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Vazgeç", color = TextPrimary)
                }
            }
        )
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
                title = "Geçmiş",
                subtitle = "${filtered.size} / ${inspections.size} kayıtlı rapor",
                onBack = onBack,
                trailing = {
                    if (inspections.size >= 2) {
                        TextButton(onClick = {
                            if (selectedCompareIds.size == 2) {
                                onCompare(selectedCompareIds[0], selectedCompareIds[1])
                            } else {
                                onCompare(inspections[0].inspection.id, inspections[1].inspection.id)
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Karşılaştır", color = AccentBlue, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            )

            errorMessage?.let { err ->
                FlatCard(borderColor = AccentRed) {
                    Text(err, color = AccentRed, fontSize = 12.sp)
                }
            }

            localNotice?.let { msg ->
                FlatCard(borderColor = AccentGreen) {
                    Text(msg, color = AccentGreen, fontSize = 12.sp)
                }
            }

            if (inspections.isNotEmpty()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { if (it.length <= 60) searchQuery = it },
                    placeholder = { Text("Model, IMEI veya not ara", color = TextMuted, fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = AccentBlue,
                        unfocusedBorderColor = CardBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OptionRow(
                    label = "Skor Filtresi",
                    options = HistoryScoreFilter.entries.map { it.name to it.label },
                    selected = filterName,
                    onSelect = { filterName = it }
                )
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        if (inspections.isEmpty()) "Kayıtlı rapor bulunmuyor." else "Filtreye uyan rapor bulunamadı.",
                        color = TextMuted,
                        fontSize = 13.5.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.inspection.id }) { item ->
                        val ins = item.inspection
                        val isExpanded = ins.id in expandedIds
                        val compareIdx = selectedCompareIds.indexOf(ins.id)
                        val isSelectedForCompare = compareIdx >= 0
                        val valEst = remember(item) { DeviceValuationEngine.evaluateSaved(item) }
                        val scoreCol = when {
                            ins.healthScore >= 80 -> AccentGreen
                            ins.healthScore >= 55 -> AccentAmber
                            else -> AccentRed
                        }

                        FlatCard(borderColor = if (isSelectedForCompare) AccentBlue else CardBorder) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            ins.deviceModel,
                                            color = TextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            "${ins.healthScore}/100",
                                            color = scoreCol,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                    Text(
                                        "${formatter.format(Date(ins.createdAtEpochMs))}, ${item.results.size} test, Pil ${ins.batteryTempStartC} -> ${ins.batteryTempEndC} C",
                                        color = TextMuted,
                                        fontSize = 11.5.sp
                                    )
                                    Text(
                                        "Değer: ${DeviceValuationEngine.formatRangeCompact(valEst.estimatedMinTry, valEst.estimatedMaxTry)}",
                                        color = AccentGreen,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1
                                    )
                                    Text("IMEI: ${ins.imeiStatus}", color = AccentBlue, fontSize = 11.sp)
                                    if (ins.notes.isNotBlank()) {
                                        Text("Not: ${ins.notes}", color = TextPrimary.copy(alpha = 0.85f), fontSize = 11.5.sp)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                scope.launch {
                                                    val certRes = withContext(Dispatchers.Default) {
                                                        runCatching {
                                                            val input = PdfCertificateGenerator.fromSavedInspection(item, valEst, branding)
                                                            PdfCertificateGenerator.generate(input)
                                                        }
                                                    }
                                                    certRes.onSuccess { cert ->
                                                        val shared = withContext(Dispatchers.IO) {
                                                            PdfCertificateGenerator.sharePdf(context, cert, ins.deviceModel)
                                                        }
                                                        localNotice = if (shared.isSuccess) {
                                                            "PDF + QR paylaşıldı (${cert.verificationCode})."
                                                        } else {
                                                            "Paylaşım uygulaması bulunamadı."
                                                        }
                                                    }.onFailure {
                                                        localNotice = "PDF oluşturulamadı."
                                                    }
                                                }
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF Paylaş", tint = AccentBlue, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = {
                                                val text = ReportExporter.formatSavedReportText(item)
                                                ReportExporter.shareText(context, text, "CihazEksper Raporu - ${ins.deviceModel}")
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = "Metin Paylaş", tint = TextMuted, modifier = Modifier.size(17.dp))
                                        }
                                        IconButton(
                                            onClick = { pendingDelete = item },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Sil", tint = AccentRed, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    if (inspections.size >= 2) {
                                        Surface(
                                            onClick = {
                                                selectedCompareIds = when {
                                                    ins.id in selectedCompareIds -> selectedCompareIds - ins.id
                                                    selectedCompareIds.size >= 2 -> listOf(selectedCompareIds.last(), ins.id)
                                                    else -> selectedCompareIds + ins.id
                                                }
                                            },
                                            color = if (isSelectedForCompare) AccentBlue else SurfaceElevated,
                                            shape = RoundedCornerShape(6.dp),
                                            border = BorderStroke(1.dp, if (isSelectedForCompare) AccentBlue else CardBorder)
                                        ) {
                                            Text(
                                                text = when (compareIdx) {
                                                    0 -> "Cihaz A"
                                                    1 -> "Cihaz B"
                                                    else -> "Kıyasla"
                                                },
                                                color = if (isSelectedForCompare) Color.White else TextMuted,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (item.results.isNotEmpty()) {
                                HorizontalDivider(color = CardBorder)
                                val visibleRows = if (isExpanded) item.results else item.results.take(4)
                                visibleRows.forEach { r ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(r.testName, color = TextMuted, fontSize = 11.5.sp)
                                            if (isExpanded) {
                                                Text(r.measuredValue, color = TextMuted.copy(alpha = 0.75f), fontSize = 10.5.sp)
                                            }
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        StatusTag(r.status.label, statusColorClean(r.status))
                                    }
                                }
                                if (item.results.size > 4) {
                                    TextButton(
                                        onClick = {
                                            expandedIds = if (isExpanded) expandedIds - ins.id else expandedIds + ins.id
                                        },
                                        contentPadding = PaddingValues(0.dp),
                                        modifier = Modifier.align(Alignment.End)
                                    ) {
                                        Icon(
                                            if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = null,
                                            tint = AccentBlue,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            if (isExpanded) "Daralt" else "Tümünü göster (${item.results.size})",
                                            color = AccentBlue,
                                            fontSize = 11.5.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (selectedCompareIds.isNotEmpty()) {
                Button(
                    onClick = {
                        if (selectedCompareIds.size == 2) {
                            onCompare(selectedCompareIds[0], selectedCompareIds[1])
                        }
                    },
                    enabled = selectedCompareIds.size == 2,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (selectedCompareIds.size == 2) "Seçilen 2 Raporu Karşılaştır" else "Karşılaştırmak için 1 rapor daha seçin",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp
                    )
                }
            }
        }
    }
}
