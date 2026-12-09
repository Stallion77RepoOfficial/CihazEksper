package com.cihazeksper.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

@Composable
fun ReportSummaryScreen(
    snapshot: DeviceSnapshot,
    sessionStartTempC: Float,
    imeiStatus: String,
    results: List<TestResult>,
    saved: Boolean,
    isSaving: Boolean,
    errorMessage: String?,
    userMessage: String?,
    onSaveOffline: () -> Unit,
    onOpenHistory: () -> Unit,
    onBack: () -> Unit
) {
    val score = remember(results) { calculateHealthScore(results) }
    val scoreColor = when {
        results.isEmpty() -> TextMuted
        score >= 80 -> AccentGreen
        score >= 55 -> AccentAmber
        else -> AccentRed
    }

    Scaffold(containerColor = NavyBg) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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

            userMessage?.let { msg ->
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
                            .size(74.dp)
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
    val formatter = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }

    Scaffold(containerColor = NavyBg) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DiagnosticTopBar(
                title = "Geçmiş",
                subtitle = "${inspections.size} kayıtlı rapor",
                onBack = onBack
            )

            errorMessage?.let { err ->
                FlatCard(borderColor = AccentRed) {
                    Text(err, color = AccentRed, fontSize = 12.sp)
                }
            }

            if (inspections.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Kayıtlı rapor bulunmuyor.", color = TextMuted, fontSize = 13.5.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(inspections, key = { it.inspection.id }) { item ->
                        val ins = item.inspection
                        FlatCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${ins.deviceModel} (${ins.healthScore}/100)",
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        "${formatter.format(Date(ins.createdAtEpochMs))}, ${item.results.size} test, Pil ${ins.batteryTempStartC} -> ${ins.batteryTempEndC} C",
                                        color = TextMuted,
                                        fontSize = 11.5.sp
                                    )
                                    Text("IMEI: ${ins.imeiStatus}", color = AccentBlue, fontSize = 11.sp)
                                }
                                IconButton(onClick = { onDelete(ins.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Sil", tint = AccentRed)
                                }
                            }
                            if (item.results.isNotEmpty()) {
                                HorizontalDivider(color = CardBorder)
                                item.results.take(8).forEach { r ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(r.testName, color = TextMuted, fontSize = 11.5.sp)
                                        StatusTag(r.status.label, statusColorClean(r.status))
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
