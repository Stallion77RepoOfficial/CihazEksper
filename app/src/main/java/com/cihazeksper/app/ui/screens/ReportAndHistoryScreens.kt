package com.cihazeksper.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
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
import com.cihazeksper.app.data.export.ReportExporter
import com.cihazeksper.app.data.model.*
import com.cihazeksper.app.ui.components.*
import com.cihazeksper.app.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun calculateHealthScore(results: List<TestResult>): Int {
    if (results.isEmpty()) return 0
    val totalWeight = results.size * 100
    val earned = results.sumOf {
        when (it.status) {
            TestStatus.PASS -> 100
            TestStatus.WARN -> 60
            TestStatus.FAIL -> 0
            TestStatus.PENDING -> 0
        }
    }
    return ((earned * 100) / totalWeight).coerceIn(0, 100)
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
    errorMessage: String?,
    userMessage: String?,
    onNotesChanged: (String) -> Unit,
    onSaveOffline: () -> Unit,
    onOpenHistory: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val score = remember(results) { calculateHealthScore(results) }
    val scoreColor = when {
        results.isEmpty() -> TextMuted
        score >= 80 -> AccentGreen
        score >= 55 -> AccentAmber
        else -> AccentRed
    }

    var localNotice by remember { mutableStateOf<String?>(null) }

    val reportText = remember(snapshot, score, sessionStartTempC, imeiStatus, notes, results) {
        ReportExporter.formatCurrentReportText(
            snapshot = snapshot,
            score = score,
            sessionStartTempC = sessionStartTempC,
            imeiStatus = imeiStatus,
            notes = notes,
            results = results
        )
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            val res = ReportExporter.writeToUri(context, uri, reportText)
            localNotice = if (res.isSuccess) "Rapor TXT dosyası olarak kaydedildi." else "Dosya kaydedilemedi."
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
                            text = when {
                                results.isEmpty() -> "Test sonucu yok"
                                score >= 85 -> "Sağlıklı"
                                score >= 65 -> "Kontrol gerektirir"
                                else -> "Riskli"
                            },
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

            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 240) onNotesChanged(it) },
                label = { Text("Ekspertiz Notu (isteğe bağlı)", color = TextMuted, fontSize = 12.sp) },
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

            if (results.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Rapor için en az bir test çalıştırın.", color = TextMuted, fontSize = 13.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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

            // Paylasim & Disa Aktarma Satiri
            if (results.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val ok = ReportExporter.shareText(
                                context,
                                reportText,
                                "CihazEksper Raporu - ${snapshot.deviceModel}"
                            )
                            if (!ok) localNotice = "Paylaşım uygulaması bulunamadı."
                        },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.weight(1f).height(40.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Paylaş", color = TextPrimary, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            val ok = ReportExporter.copyToClipboard(context, reportText)
                            localNotice = if (ok) "Rapor panoya kopyalandı." else "Panoya kopyalanamadı."
                        },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.weight(1f).height(40.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Kopyala", color = TextPrimary, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                            exportLauncher.launch("CihazEksper_$stamp.txt")
                        },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.weight(1f).height(40.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("TXT", color = TextPrimary, fontSize = 12.sp)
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
    errorMessage: String? = null,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val formatter = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterName by rememberSaveable { mutableStateOf(HistoryScoreFilter.ALL.name) }
    val activeFilter = remember(filterName) { HistoryScoreFilter.valueOf(filterName) }
    var expandedIds by remember { mutableStateOf(setOf<Long>()) }
    var pendingDelete by remember { mutableStateOf<InspectionWithResults?>(null) }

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
                onBack = onBack
            )

            errorMessage?.let { err ->
                FlatCard(borderColor = AccentRed) {
                    Text(err, color = AccentRed, fontSize = 12.sp)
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
                        val scoreCol = when {
                            ins.healthScore >= 80 -> AccentGreen
                            ins.healthScore >= 55 -> AccentAmber
                            else -> AccentRed
                        }

                        FlatCard {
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
                                    Text("IMEI: ${ins.imeiStatus}", color = AccentBlue, fontSize = 11.sp)
                                    if (ins.notes.isNotBlank()) {
                                        Text("Not: ${ins.notes}", color = TextPrimary.copy(alpha = 0.85f), fontSize = 11.5.sp)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            val text = ReportExporter.formatSavedReportText(item)
                                            ReportExporter.shareText(context, text, "CihazEksper Raporu - ${ins.deviceModel}")
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = "Paylaş", tint = AccentBlue, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { pendingDelete = item },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Sil", tint = AccentRed, modifier = Modifier.size(18.dp))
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
        }
    }
}
