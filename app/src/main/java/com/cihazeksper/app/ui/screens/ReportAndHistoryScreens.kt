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
import com.cihazeksper.app.ui.theme.LocalSemanticColors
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
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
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
        results.isEmpty() -> cs.onSurfaceVariant
        score >= 80 -> sem.pass
        score >= 55 -> sem.warn
        else -> sem.fail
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
                localNotice = if (res.isSuccess) "PDF kaydedildi." else "PDF kaydedilemedi."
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
                localNotice = it.localizedMessage ?: "PDF oluşturulamadı"
            }
        }
    }

    qrPreviewCert?.let { cert ->
        AlertDialog(
            onDismissRequest = { qrPreviewCert = null },
            title = {
                Column {
                    Text(
                        text = if (branding.isCorporate) "Kurumsal QR Sertifika" else "QR Sertifika",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (branding.shopName.isNotBlank()) {
                        Text(branding.shopName.trim(), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                    Text(cert.verificationCode, color = cs.primary, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                }
            },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .background(Color.White, RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        Image(
                            bitmap = cert.qrBitmap.asImageBitmap(),
                            contentDescription = "Ekspertiz QR Kodu",
                            modifier = Modifier.size(210.dp)
                        )
                    }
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
                    Text("PDF Paylaş")
                }
            },
            dismissButton = {
                TextButton(onClick = { qrPreviewCert = null }) {
                    Text("Kapat")
                }
            }
        )
    }

    Scaffold(containerColor = cs.background) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DiagnosticTopBar(
                title = "Rapor",
                subtitle = "${snapshot.deviceModel} · ${results.size} test",
                onBack = onBack
            )

            errorMessage?.let { err ->
                FlatCard(borderColor = sem.fail.copy(alpha = 0.7f)) {
                    Text(err, color = sem.fail, style = MaterialTheme.typography.bodySmall)
                }
            }

            (localNotice ?: userMessage)?.let { msg ->
                FlatCard(borderColor = sem.pass.copy(alpha = 0.7f)) {
                    Text(msg, color = sem.pass, style = MaterialTheme.typography.bodySmall)
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
                                Text(valuation.conditionLabel, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                                val passCount = results.count { it.status == TestStatus.PASS }
                                val warnCount = results.count { it.status == TestStatus.WARN }
                                val failCount = results.count { it.status == TestStatus.FAIL }
                                Text("Geçti: $passCount   Uyarı: $warnCount   Kaldı: $failCount", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                Text(
                                    String.format(Locale.US, "Pil %.1f -> %.1f C · IMEI: %s", sessionStartTempC, snapshot.batteryTempC, imeiStatus),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (includeValuation) {
                    item {
                        FlatCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SectionLabel("Değer Tahmini")
                                Text(
                                    text = if (valuation.totalDeductionPct == 0) "Kesinti yok" else "-%${valuation.totalDeductionPct}",
                                    color = if (valuation.totalDeductionPct == 0) sem.pass else sem.warn,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }

                            Text(
                                text = "${DeviceValuationEngine.formatTry(valuation.estimatedMinTry)} – ${DeviceValuationEngine.formatTry(valuation.estimatedMaxTry)}",
                                color = cs.onSurface,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )

                            KeyValueRow(
                                if (valuation.isCustomReference) "Girilen Referans" else "Referans Fiyat",
                                DeviceValuationEngine.formatTry(valuation.baseReferenceTry),
                                mono = true
                            )

                            if (valuation.deductions.isNotEmpty()) {
                                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
                                valuation.deductions.forEach { d ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                            Text(d.category.displayName, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                                            Text(d.reason, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                        }
                                        Text(
                                            text = "-${DeviceValuationEngine.formatTry(d.deductionTry)} · -%${d.deductionPct}",
                                            color = sem.warn,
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
                                label = { Text("Temiz 2. El Fiyatı (TL)") },
                                placeholder = { Text("${valuation.baseReferenceTry}") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                if (valuation.modules.isNotEmpty()) {
                    item {
                        FlatCard {
                            SectionLabel("Modül Puanları")
                            valuation.modules.forEach { mod ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${mod.category.displayName} · %${mod.weight}", style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                                        Text(
                                            text = "${mod.score}/100",
                                            color = statusColorClean(mod.status),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { (mod.score / 100f).coerceIn(0f, 1f) },
                                        color = statusColorClean(mod.status),
                                        trackColor = cs.surfaceContainerHighest,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { if (it.length <= 240) onNotesChanged(it) },
                        label = { Text("Not") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (results.isEmpty()) {
                    item {
                        FlatCard {
                            Text("Henüz test sonucu yok.", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                } else {
                    item { SectionLabel("Sonuçlar (${results.size})") }
                    items(results) { res ->
                        FlatCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(res.testName, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                                    Text(res.measuredValue, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                }
                                Spacer(Modifier.width(8.dp))
                                StatusTag(res.status.label, statusColorClean(res.status))
                            }
                        }
                    }
                }
            }

            if (results.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            buildCertificateAsync { cert ->
                                scope.launch {
                                    val res = withContext(Dispatchers.IO) {
                                        PdfCertificateGenerator.sharePdf(context, cert, snapshot.deviceModel)
                                    }
                                    localNotice = if (res.isSuccess) "PDF hazır (${cert.verificationCode})." else "Paylaşım uygulaması bulunamadı."
                                }
                            }
                        },
                        enabled = !isPdfBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.35f)
                            .height(44.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (isPdfBusy) "Hazırlanıyor" else "PDF + QR", fontSize = 12.sp)
                    }

                    FilledTonalButton(
                        onClick = { buildCertificateAsync { cert -> qrPreviewCert = cert } },
                        enabled = !isPdfBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp)
                    ) {
                        Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("QR", fontSize = 12.sp)
                    }

                    FilledTonalButton(
                        onClick = {
                            buildCertificateAsync { cert ->
                                pendingPdfBytes = cert.pdfBytes
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                pdfSaveLauncher.launch("CihazEksper_${cert.verificationCode}_$stamp.pdf")
                            }
                        },
                        enabled = !isPdfBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("İndir", fontSize = 12.sp)
                    }

                    FilledTonalIconButton(
                        onClick = {
                            val ok = ReportExporter.copyToClipboard(context, reportText)
                            localNotice = if (ok) "Kopyalandı." else "Kopyalanamadı."
                        },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Kopyala", modifier = Modifier.size(18.dp))
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onSaveOffline,
                    enabled = results.isNotEmpty() && !saved && !isSaving,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Text(
                        when {
                            isSaving -> "Kaydediliyor"
                            saved -> "Kaydedildi"
                            else -> "Kaydet"
                        }
                    )
                }
                OutlinedButton(
                    onClick = onOpenHistory,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(46.dp)
                ) {
                    Text("Geçmiş")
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
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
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
            title = { Text("Raporu Sil") },
            text = { Text("${target.inspection.deviceModel} (${target.inspection.healthScore}/100) silinsin mi?") },
            confirmButton = {
                TextButton(onClick = {
                    selectedCompareIds = selectedCompareIds.filter { it != target.inspection.id }
                    onDelete(target.inspection.id)
                    pendingDelete = null
                }) {
                    Text("Sil", color = sem.fail)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Vazgeç")
                }
            }
        )
    }

    Scaffold(containerColor = cs.background) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DiagnosticTopBar(
                title = "Geçmiş",
                subtitle = "${filtered.size} / ${inspections.size} kayıt",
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
                            Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Karşılaştır")
                        }
                    }
                }
            )

            errorMessage?.let { err ->
                FlatCard(borderColor = sem.fail.copy(alpha = 0.7f)) {
                    Text(err, color = sem.fail, style = MaterialTheme.typography.bodySmall)
                }
            }

            localNotice?.let { msg ->
                FlatCard(borderColor = sem.pass.copy(alpha = 0.7f)) {
                    Text(msg, color = sem.pass, style = MaterialTheme.typography.bodySmall)
                }
            }

            if (inspections.isNotEmpty()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { if (it.length <= 60) searchQuery = it },
                    placeholder = { Text("Model, IMEI veya not ara") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OptionRow(
                    label = "Skor",
                    options = HistoryScoreFilter.entries.map { it.name to it.label },
                    selected = filterName,
                    onSelect = { filterName = it }
                )
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (inspections.isEmpty()) "Kayıtlı rapor yok." else "Eşleşen rapor yok.",
                        color = cs.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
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
                            ins.healthScore >= 80 -> sem.pass
                            ins.healthScore >= 55 -> sem.warn
                            else -> sem.fail
                        }

                        FlatCard(borderColor = if (isSelectedForCompare) cs.primary else null) {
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
                                        Text(ins.deviceModel, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                                        Text(
                                            text = "${ins.healthScore}/100",
                                            color = scoreCol,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                    Text(
                                        "${formatter.format(Date(ins.createdAtEpochMs))} · ${item.results.size} test · Pil ${ins.batteryTempStartC} -> ${ins.batteryTempEndC} C",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant
                                    )
                                    Text(
                                        DeviceValuationEngine.formatRangeCompact(valEst.estimatedMinTry, valEst.estimatedMaxTry),
                                        color = sem.pass,
                                        fontSize = 11.5.sp,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1
                                    )
                                    Text("IMEI: ${ins.imeiStatus}", color = cs.primary, style = MaterialTheme.typography.labelSmall)
                                    if (ins.notes.isNotBlank()) {
                                        Text(ins.notes, color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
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
                                                        localNotice = if (shared.isSuccess) "PDF paylaşıldı (${cert.verificationCode})." else "Paylaşım uygulaması bulunamadı."
                                                    }.onFailure {
                                                        localNotice = "PDF oluşturulamadı."
                                                    }
                                                }
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF Paylaş", tint = cs.primary, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = {
                                                val text = ReportExporter.formatSavedReportText(item)
                                                ReportExporter.shareText(context, text, "CihazEksper - ${ins.deviceModel}")
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = "Metin Paylaş", tint = cs.onSurfaceVariant, modifier = Modifier.size(17.dp))
                                        }
                                        IconButton(
                                            onClick = { pendingDelete = item },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Sil", tint = sem.fail, modifier = Modifier.size(18.dp))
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
                                            color = if (isSelectedForCompare) cs.primaryContainer else cs.surfaceContainerHigh,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, if (isSelectedForCompare) cs.primary else cs.outlineVariant.copy(alpha = 0.6f))
                                        ) {
                                            Text(
                                                text = when (compareIdx) {
                                                    0 -> "Cihaz A"
                                                    1 -> "Cihaz B"
                                                    else -> "Kıyasla"
                                                },
                                                color = if (isSelectedForCompare) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (item.results.isNotEmpty()) {
                                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
                                val visibleRows = if (isExpanded) item.results else item.results.take(4)
                                visibleRows.forEach { r ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(r.testName, color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                                            if (isExpanded) {
                                                Text(r.measuredValue, color = cs.onSurfaceVariant.copy(alpha = 0.8f), fontSize = 10.5.sp)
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
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isExpanded) "Daralt" else "Tümü (${item.results.size})")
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
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (selectedCompareIds.size == 2) "Seçilenleri Karşılaştır" else "1 rapor daha seçin")
                }
            }
        }
    }
}
