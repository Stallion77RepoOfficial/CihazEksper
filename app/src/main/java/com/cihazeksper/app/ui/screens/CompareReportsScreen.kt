package com.cihazeksper.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cihazeksper.app.data.export.ReportExporter
import com.cihazeksper.app.data.model.InspectionWithResults
import com.cihazeksper.app.data.model.TestCategory
import com.cihazeksper.app.data.model.TestResult
import com.cihazeksper.app.data.model.TestStatus
import com.cihazeksper.app.data.valuation.DeviceValuationEngine
import com.cihazeksper.app.data.valuation.DeviceValuationReport
import com.cihazeksper.app.ui.components.*
import com.cihazeksper.app.ui.theme.LocalSemanticColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private enum class CompareTestFilter(val label: String) {
    ALL("Tüm Testler"),
    DIFF_ONLY("Sadece Farklar")
}

private enum class CompareViewMode(val label: String) {
    SIDE_BY_SIDE("İkili Kıyaslama"),
    BATCH("Toplu Kıyaslama")
}

private enum class BatchSortBy(val label: String) {
    SCORE("Skor"),
    VALUE("Değer"),
    COOLEST("En Serin"),
    NEWEST("Tarih")
}

private data class BatchRow(
    val item: InspectionWithResults,
    val valuation: DeviceValuationReport,
    val deltaTempC: Float,
    val passCount: Int,
    val warnCount: Int,
    val failCount: Int
)

@Composable
fun CompareReportsScreen(
    inspections: List<InspectionWithResults>,
    initialFirstId: Long?,
    initialSecondId: Long?,
    defaultDiffOnly: Boolean = false,
    showPriceDelta: Boolean = true,
    shopName: String = "",
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
    val formatter = remember { SimpleDateFormat("dd.MM.yy HH:mm", Locale.getDefault()) }

    if (inspections.size < 2) {
        Scaffold(containerColor = cs.background) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DiagnosticTopBar(
                    title = "Karşılaştırma",
                    subtitle = "${inspections.size} kayıtlı rapor",
                    onBack = onBack
                )
                FlatCard {
                    Text("En az 2 kayıtlı rapor gerekiyor.", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                }
            }
        }
        return
    }

    val defaultFirst = remember(inspections, initialFirstId) {
        inspections.firstOrNull { it.inspection.id == initialFirstId }?.inspection?.id
            ?: inspections[0].inspection.id
    }
    val defaultSecond = remember(inspections, initialSecondId, defaultFirst) {
        inspections.firstOrNull { it.inspection.id == initialSecondId && it.inspection.id != defaultFirst }?.inspection?.id
            ?: inspections.firstOrNull { it.inspection.id != defaultFirst }?.inspection?.id
            ?: inspections[1].inspection.id
    }

    var firstId by rememberSaveable(defaultFirst) { mutableLongStateOf(defaultFirst) }
    var secondId by rememberSaveable(defaultSecond) { mutableLongStateOf(defaultSecond) }
    var viewModeName by rememberSaveable { mutableStateOf(CompareViewMode.SIDE_BY_SIDE.name) }
    val viewMode = remember(viewModeName) { CompareViewMode.valueOf(viewModeName) }
    var batchSortName by rememberSaveable { mutableStateOf(BatchSortBy.SCORE.name) }
    val batchSort = remember(batchSortName) { BatchSortBy.valueOf(batchSortName) }
    var testFilterName by rememberSaveable(defaultDiffOnly) {
        mutableStateOf(if (defaultDiffOnly) CompareTestFilter.DIFF_ONLY.name else CompareTestFilter.ALL.name)
    }
    val testFilter = remember(testFilterName) { CompareTestFilter.valueOf(testFilterName) }

    val batchRows = remember(inspections, batchSort) {
        val mapped = inspections.map { item ->
            BatchRow(
                item = item,
                valuation = DeviceValuationEngine.evaluateSaved(item),
                deltaTempC = item.inspection.batteryTempEndC - item.inspection.batteryTempStartC,
                passCount = item.results.count { it.status == TestStatus.PASS },
                warnCount = item.results.count { it.status == TestStatus.WARN },
                failCount = item.results.count { it.status == TestStatus.FAIL }
            )
        }
        when (batchSort) {
            BatchSortBy.SCORE -> mapped.sortedWith(compareByDescending<BatchRow> { it.item.inspection.healthScore }.thenBy { it.failCount })
            BatchSortBy.VALUE -> mapped.sortedByDescending { it.valuation.estimatedMidTry }
            BatchSortBy.COOLEST -> mapped.sortedBy { it.deltaTempC }
            BatchSortBy.NEWEST -> mapped.sortedByDescending { it.item.inspection.createdAtEpochMs }
        }
    }

    val reportA = remember(inspections, firstId) {
        inspections.firstOrNull { it.inspection.id == firstId } ?: inspections[0]
    }
    val reportB = remember(inspections, secondId, reportA) {
        inspections.firstOrNull { it.inspection.id == secondId }
            ?: inspections.firstOrNull { it.inspection.id != reportA.inspection.id }
            ?: inspections[1]
    }

    val valA = remember(reportA) { DeviceValuationEngine.evaluateSaved(reportA) }
    val valB = remember(reportB) { DeviceValuationEngine.evaluateSaved(reportB) }

    val scoreA = reportA.inspection.healthScore
    val scoreB = reportB.inspection.healthScore
    val deltaTempA = reportA.inspection.batteryTempEndC - reportA.inspection.batteryTempStartC
    val deltaTempB = reportB.inspection.batteryTempEndC - reportB.inspection.batteryTempStartC

    val passA = remember(reportA) { reportA.results.count { it.status == TestStatus.PASS } }
    val warnA = remember(reportA) { reportA.results.count { it.status == TestStatus.WARN } }
    val failA = remember(reportA) { reportA.results.count { it.status == TestStatus.FAIL } }

    val passB = remember(reportB) { reportB.results.count { it.status == TestStatus.PASS } }
    val warnB = remember(reportB) { reportB.results.count { it.status == TestStatus.WARN } }
    val failB = remember(reportB) { reportB.results.count { it.status == TestStatus.FAIL } }

    val verdictText = remember(scoreA, scoreB, failA, failB, deltaTempA, deltaTempB, reportA, reportB) {
        val diff = scoreA - scoreB
        when {
            diff > 0 -> "Cihaz A (${reportA.inspection.deviceModel}) $diff puan önde ($failA vs $failB kalan)."
            diff < 0 -> "Cihaz B (${reportB.inspection.deviceModel}) ${abs(diff)} puan önde ($failB vs $failA kalan)."
            failA != failB -> if (failA < failB) {
                "Skor eşit ($scoreA/100); Cihaz A daha az kalan teste sahip ($failA vs $failB)."
            } else {
                "Skor eşit ($scoreA/100); Cihaz B daha az kalan teste sahip ($failB vs $failA)."
            }
            else -> {
                val cooler = if (deltaTempA <= deltaTempB) "Cihaz A" else "Cihaz B"
                "Skor eşit ($scoreA/100); $cooler daha serin çalıştı."
            }
        }
    }

    val modMapA = remember(valA) { valA.modules.associateBy { it.category } }
    val modMapB = remember(valB) { valB.modules.associateBy { it.category } }
    val activeCategories = remember(modMapA, modMapB) {
        TestCategory.entries.filter { it in modMapA || it in modMapB }
    }

    val resMapA = remember(reportA) { reportA.results.associateBy { it.testName } }
    val resMapB = remember(reportB) { reportB.results.associateBy { it.testName } }
    val allTestNames = remember(reportA, reportB) {
        val ordered = LinkedHashSet<String>()
        reportA.results.forEach { ordered.add(it.testName) }
        reportB.results.forEach { ordered.add(it.testName) }
        ordered.toList()
    }
    val visibleTestNames = remember(allTestNames, resMapA, resMapB, testFilter) {
        if (testFilter == CompareTestFilter.ALL) {
            allTestNames
        } else {
            allTestNames.filter { name ->
                val a = resMapA[name]
                val b = resMapB[name]
                a?.status != b?.status || a?.measuredValue != b?.measuredValue
            }
        }
    }

    Scaffold(containerColor = cs.background) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                DiagnosticTopBar(
                    title = "Karşılaştırma",
                    subtitle = if (viewMode == CompareViewMode.BATCH) "${inspections.size} cihaz" else null,
                    onBack = onBack,
                    trailing = {
                        if (viewMode == CompareViewMode.SIDE_BY_SIDE) {
                            IconButton(
                                onClick = {
                                    val oldA = firstId
                                    firstId = secondId
                                    secondId = oldA
                                }
                            ) {
                                Icon(Icons.Default.SwapHoriz, contentDescription = "Yer Değiştir", tint = cs.primary)
                            }
                        }
                    }
                )
            }

            item {
                Surface(
                    color = cs.surfaceContainerHigh,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CompareViewMode.entries.forEach { mode ->
                            val selected = mode == viewMode
                            val label = if (mode == CompareViewMode.BATCH) "${mode.label} (${inspections.size})" else mode.label
                            Surface(
                                onClick = { viewModeName = mode.name },
                                color = if (selected) cs.primaryContainer else Color.Transparent,
                                shape = RoundedCornerShape(9.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (viewMode == CompareViewMode.BATCH) {
                item {
                    val avgScore = batchRows.map { it.item.inspection.healthScore }.average().toInt()
                    val totalMin = batchRows.sumOf { it.valuation.estimatedMinTry }
                    val totalMax = batchRows.sumOf { it.valuation.estimatedMaxTry }
                    val leader = batchRows.first()

                    FlatCard(borderColor = cs.primary.copy(alpha = 0.55f)) {
                        SectionLabel("Toplu Özet")
                        KeyValueRow("Cihaz Sayısı", "${batchRows.size}", cs.primary, mono = true)
                        KeyValueRow("Ortalama Skor", "$avgScore/100", scoreColor(avgScore), mono = true)
                        KeyValueRow("Öne Çıkan", "${leader.item.inspection.deviceModel} · ${leader.item.inspection.healthScore}/100", sem.pass)
                        KeyValueRow("Toplam Değer", DeviceValuationEngine.formatRangeCompact(totalMin, totalMax), cs.onSurface, mono = true)
                        FilledTonalButton(
                            onClick = {
                                val header = shopName.trim().ifBlank { "CihazEksper" }
                                val summaryText = buildString {
                                    appendLine("$header — Toplu Kıyaslama (${batchRows.size} cihaz)")
                                    appendLine("Ortalama Skor: $avgScore/100 | Toplam Değer: ${DeviceValuationEngine.formatRangeCompact(totalMin, totalMax)}")
                                    appendLine()
                                    batchRows.forEachIndexed { idx, row ->
                                        val ins = row.item.inspection
                                        val price = DeviceValuationEngine.formatRangeCompact(row.valuation.estimatedMinTry, row.valuation.estimatedMaxTry)
                                        appendLine(
                                            String.format(
                                                Locale.US,
                                                "#%d %s | %d/100 (%s) | %s | %dG/%dU/%dK | Pil %+.1f C | %s",
                                                idx + 1,
                                                ins.deviceModel,
                                                ins.healthScore,
                                                row.valuation.conditionLabel,
                                                price,
                                                row.passCount,
                                                row.warnCount,
                                                row.failCount,
                                                row.deltaTempC,
                                                formatter.format(Date(ins.createdAtEpochMs))
                                            )
                                        )
                                    }
                                }.trim()
                                ReportExporter.shareText(context, summaryText, "$header Toplu Kıyaslama")
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Özeti Paylaş")
                        }
                    }
                }

                item {
                    OptionRow(
                        label = "Sıralama",
                        options = BatchSortBy.entries.map { it.name to it.label },
                        selected = batchSortName,
                        onSelect = { batchSortName = it }
                    )
                }

                itemsIndexed(batchRows, key = { _, row -> row.item.inspection.id }) { idx, row ->
                    val ins = row.item.inspection
                    val scCol = scoreColor(ins.healthScore)
                    val leaderId = batchRows.first().item.inspection.id
                    val fallbackSecondId = batchRows.getOrNull(1)?.item?.inspection?.id ?: leaderId

                    FlatCard(borderColor = if (idx == 0) sem.pass.copy(alpha = 0.65f) else null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    color = if (idx == 0) sem.passContainer else cs.surfaceContainerHigh,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "#${idx + 1}",
                                        color = if (idx == 0) sem.pass else cs.onSurfaceVariant,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ins.deviceModel,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${formatter.format(Date(ins.createdAtEpochMs))} · ${row.item.results.size} test",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = "${ins.healthScore}/100",
                                color = scCol,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
                        KeyValueRow("Değer", DeviceValuationEngine.formatRangeCompact(row.valuation.estimatedMinTry, row.valuation.estimatedMaxTry), sem.pass, mono = true)
                        KeyValueRow("G / U / K", "${row.passCount} / ${row.warnCount} / ${row.failCount}", if (row.failCount == 0) sem.pass else sem.fail, mono = true)
                        KeyValueRow("Pil Artışı", String.format(Locale.US, "%+.1f C", row.deltaTempC), if (row.deltaTempC <= 5f) sem.pass else sem.warn, mono = true)
                        if (ins.notes.isNotBlank()) KeyValueRow("Not", ins.notes, cs.onSurfaceVariant)

                        OutlinedButton(
                            onClick = {
                                if (ins.id == leaderId) {
                                    firstId = leaderId
                                    secondId = fallbackSecondId
                                } else {
                                    firstId = leaderId
                                    secondId = ins.id
                                }
                                viewModeName = CompareViewMode.SIDE_BY_SIDE.name
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                        ) {
                            Text(if (idx == 0) "#2 ile Kıyasla" else "#1 ile Kıyasla", fontSize = 12.sp)
                        }
                    }
                }
            } else {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ReportPickerCard(
                            slotLabel = "CİHAZ A",
                            accent = cs.primary,
                            selected = reportA,
                            all = inspections,
                            formatter = formatter,
                            onSelect = { firstId = it },
                            modifier = Modifier.weight(1f)
                        )
                        ReportPickerCard(
                            slotLabel = "CİHAZ B",
                            accent = sem.pass,
                            selected = reportB,
                            all = inspections,
                            formatter = formatter,
                            onSelect = { secondId = it },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    val borderCol = when {
                        scoreA > scoreB -> cs.primary.copy(alpha = 0.65f)
                        scoreB > scoreA -> sem.pass.copy(alpha = 0.65f)
                        else -> null
                    }
                    FlatCard(borderColor = borderCol) {
                        Text(verdictText, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                    }
                }

                item {
                    SectionLabel("Genel Metrikler")
                    Spacer(Modifier.height(6.dp))
                    FlatCard {
                        CompareHeaderRow(label = "Metrik", left = "Cihaz A", right = "Cihaz B")
                        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))

                        CompareMetricRow(
                            label = "Skor",
                            leftValue = "$scoreA/100" + if (scoreA > scoreB) " (+${scoreA - scoreB})" else "",
                            rightValue = "$scoreB/100" + if (scoreB > scoreA) " (+${scoreB - scoreA})" else "",
                            leftColor = scoreColor(scoreA),
                            rightColor = scoreColor(scoreB),
                            mono = true
                        )
                        CompareMetricRow(
                            label = "Durum",
                            leftValue = valA.conditionLabel,
                            rightValue = valB.conditionLabel,
                            leftColor = scoreColor(scoreA),
                            rightColor = scoreColor(scoreB)
                        )
                        val priceDiff = valA.estimatedMidTry - valB.estimatedMidTry
                        val leftPrice = DeviceValuationEngine.formatRangeCompact(valA.estimatedMinTry, valA.estimatedMaxTry) +
                            if (showPriceDelta && priceDiff > 0) " (+${DeviceValuationEngine.formatTry(priceDiff)})" else ""
                        val rightPrice = DeviceValuationEngine.formatRangeCompact(valB.estimatedMinTry, valB.estimatedMaxTry) +
                            if (showPriceDelta && priceDiff < 0) " (+${DeviceValuationEngine.formatTry(abs(priceDiff))})" else ""
                        CompareMetricRow(
                            label = "Değer",
                            leftValue = leftPrice,
                            rightValue = rightPrice,
                            leftColor = if (valA.estimatedMidTry >= valB.estimatedMidTry) sem.pass else cs.onSurface,
                            rightColor = if (valB.estimatedMidTry >= valA.estimatedMidTry) sem.pass else cs.onSurface,
                            mono = true
                        )
                        CompareMetricRow(
                            label = "G / U / K",
                            leftValue = "$passA / $warnA / $failA",
                            rightValue = "$passB / $warnB / $failB",
                            leftColor = if (failA == 0) sem.pass else sem.fail,
                            rightColor = if (failB == 0) sem.pass else sem.fail,
                            mono = true
                        )
                        CompareMetricRow(
                            label = "Pil Artışı",
                            leftValue = String.format(Locale.US, "%+.1f C", deltaTempA),
                            rightValue = String.format(Locale.US, "%+.1f C", deltaTempB),
                            leftColor = if (deltaTempA <= deltaTempB) sem.pass else sem.warn,
                            rightColor = if (deltaTempB <= deltaTempA) sem.pass else sem.warn,
                            mono = true
                        )
                        CompareMetricRow(label = "IMEI", leftValue = reportA.inspection.imeiStatus, rightValue = reportB.inspection.imeiStatus)
                        CompareMetricRow(label = "Android", leftValue = reportA.inspection.androidVersion, rightValue = reportB.inspection.androidVersion)
                        CompareMetricRow(
                            label = "Tarih",
                            leftValue = formatter.format(Date(reportA.inspection.createdAtEpochMs)),
                            rightValue = formatter.format(Date(reportB.inspection.createdAtEpochMs)),
                            mono = true
                        )
                        if (reportA.inspection.notes.isNotBlank() || reportB.inspection.notes.isNotBlank()) {
                            CompareMetricRow(
                                label = "Not",
                                leftValue = reportA.inspection.notes.ifBlank { "-" },
                                rightValue = reportB.inspection.notes.ifBlank { "-" }
                            )
                        }
                    }
                }

                if (activeCategories.isNotEmpty()) {
                    item {
                        SectionLabel("Modül Puanları")
                        Spacer(Modifier.height(6.dp))
                        FlatCard {
                            activeCategories.forEachIndexed { idx, cat ->
                                val mA = modMapA[cat]
                                val mB = modMapB[cat]
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(cat.displayName, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface, modifier = Modifier.weight(1f))
                                        Text(
                                            text = if (mA != null) "A: ${mA.score}" else "A: -",
                                            color = if (mA != null) statusColorClean(mA.status) else cs.onSurfaceVariant,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            text = if (mB != null) "B: ${mB.score}" else "B: -",
                                            color = if (mB != null) statusColorClean(mB.status) else cs.onSurfaceVariant,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        MiniScoreBar(
                                            score = mA?.score,
                                            barColor = if (mA != null) statusColorClean(mA.status) else cs.outlineVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        MiniScoreBar(
                                            score = mB?.score,
                                            barColor = if (mB != null) statusColorClean(mB.status) else cs.outlineVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                if (idx < activeCategories.lastIndex) {
                                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                }

                item {
                    SectionLabel("Testler (${visibleTestNames.size})")
                    Spacer(Modifier.height(6.dp))
                    OptionRow(
                        label = "Filtre",
                        options = CompareTestFilter.entries.map { it.name to it.label },
                        selected = testFilterName,
                        onSelect = { testFilterName = it }
                    )
                }

                if (visibleTestNames.isEmpty()) {
                    item {
                        FlatCard {
                            Text("Tüm test sonuçları aynı.", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                } else {
                    items(visibleTestNames, key = { it }) { testName ->
                        val a: TestResult? = resMapA[testName]
                        val b: TestResult? = resMapB[testName]
                        val differs = a?.status != b?.status
                        FlatCard(borderColor = if (differs) sem.warn.copy(alpha = 0.7f) else null) {
                            Text(testName, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                TestSideCell(slot = "Cihaz A", result = a, modifier = Modifier.weight(1f))
                                TestSideCell(slot = "Cihaz B", result = b, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportPickerCard(
    slotLabel: String,
    accent: Color,
    selected: InspectionWithResults,
    all: List<InspectionWithResults>,
    formatter: SimpleDateFormat,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            onClick = { expanded = true },
            color = cs.surfaceContainerLow,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(slotLabel, color = accent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
                Text(
                    text = selected.inspection.deviceModel,
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${selected.inspection.healthScore}/100 · ${formatter.format(Date(selected.inspection.createdAtEpochMs))}",
                    color = cs.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            all.forEach { item ->
                val ins = item.inspection
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(
                                "${ins.deviceModel} (${ins.healthScore}/100)",
                                fontWeight = if (ins.id == selected.inspection.id) FontWeight.Bold else FontWeight.Normal
                            )
                            Text(
                                "${formatter.format(Date(ins.createdAtEpochMs))} · ${item.results.size} test",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    },
                    onClick = {
                        onSelect(ins.id)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun CompareHeaderRow(label: String, left: String, right: String) {
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(label, color = cs.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Text(left, color = cs.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
        Text(right, color = sem.pass, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun CompareMetricRow(
    label: String,
    leftValue: String,
    rightValue: String,
    leftColor: Color = MaterialTheme.colorScheme.onSurface,
    rightColor: Color = MaterialTheme.colorScheme.onSurface,
    mono: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.5.sp,
            modifier = Modifier
                .weight(0.95f)
                .padding(end = 6.dp)
        )
        Text(
            text = leftValue,
            color = leftColor,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1.05f)
                .padding(end = 6.dp)
        )
        Text(
            text = rightValue,
            color = rightColor,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1.05f)
        )
    }
}

@Composable
private fun MiniScoreBar(score: Int?, barColor: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(5.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(3.dp))
    ) {
        if (score != null && score > 0) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth((score / 100f).coerceIn(0f, 1f))
                    .background(barColor, RoundedCornerShape(3.dp))
            )
        }
    }
}

@Composable
private fun TestSideCell(slot: String, result: TestResult?, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Surface(
        color = cs.surfaceContainerHigh,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(slot, color = cs.onSurfaceVariant, fontSize = 10.sp)
                Text(
                    text = result?.status?.label ?: "Yok",
                    color = if (result != null) statusColorClean(result.status) else cs.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = result?.measuredValue ?: "Test edilmedi",
                color = if (result != null) cs.onSurface else cs.onSurfaceVariant,
                fontSize = 11.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun scoreColor(score: Int): Color {
    val sem = LocalSemanticColors.current
    return when {
        score >= 80 -> sem.pass
        score >= 55 -> sem.warn
        else -> sem.fail
    }
}
