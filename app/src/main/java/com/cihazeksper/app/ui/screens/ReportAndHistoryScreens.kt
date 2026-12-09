package com.cihazeksper.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cihazeksper.app.data.model.*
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = TextPrimary)
                }
                Column {
                    Text("Ekspertiz Raporu (Offline)", color = TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text("${snapshot.deviceModel} • ${results.size} test kaydı", color = TextMuted, fontSize = 12.sp)
                }
            }

            errorMessage?.let { err ->
                Surface(color = AccentRed.copy(alpha = 0.15f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(err, color = AccentRed, fontSize = 12.sp, modifier = Modifier.padding(10.dp))
                }
            }

            userMessage?.let { msg ->
                Surface(color = AccentGreen.copy(alpha = 0.15f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(msg, color = AccentGreen, fontSize = 12.sp, modifier = Modifier.padding(10.dp))
                }
            }

            // 0-100 Saglik Skoru Karti
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .background(scoreColor.copy(alpha = 0.16f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (results.isEmpty()) "--" else "$score/100",
                            color = scoreColor,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = when {
                                results.isEmpty() -> "Henüz Test Yapılmadı"
                                score >= 85 -> "Cihaz Durumu: Çok İyi"
                                score >= 65 -> "Cihaz Durumu: Orta / Dikkat"
                                else -> "Cihaz Durumu: Riskli / Sorunlu"
                            },
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        val passCount = results.count { it.status == TestStatus.PASS }
                        val warnCount = results.count { it.status == TestStatus.WARN }
                        val failCount = results.count { it.status == TestStatus.FAIL }
                        Text("Geçti: $passCount  •  Uyarı: $warnCount  •  Sorunlu: $failCount", color = TextMuted, fontSize = 12.sp)
                        val tempDelta = snapshot.batteryTempC - sessionStartTempC
                        Text(
                            String.format(
                                Locale.US,
                                "Pil Isısı: %.1f→%.1f°C (%+.1f°C)  •  IMEI: %s",
                                sessionStartTempC, snapshot.batteryTempC, tempDelta, imeiStatus
                            ),
                            color = TextMuted,
                            fontSize = 10.8.sp
                        )
                    }
                }
            }

            if (results.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Rapor oluşturmak için önce en az 1 test çalıştırın.", color = TextMuted, fontSize = 13.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(results) { res ->
                        Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(res.testName, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text(res.measuredValue, color = TextMuted, fontSize = 11.sp)
                                }
                                Text(
                                    text = res.status.label,
                                    color = statusColor(res.status),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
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
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, tint = NavyBg)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        when {
                            isSaving -> "Kaydediliyor..."
                            saved -> "SQLite'a Kaydedildi ✓"
                            else -> "Offline Kaydet"
                        },
                        color = NavyBg,
                        fontWeight = FontWeight.Bold
                    )
                }
                OutlinedButton(
                    onClick = onOpenHistory,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Geçmiş", color = AccentBlue, fontWeight = FontWeight.Bold)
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = TextPrimary)
                }
                Column {
                    Text("Geçmiş Raporlar (Offline SQLite)", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Cihazda kayıtlı ${inspections.size} ekspertiz raporu", color = TextMuted, fontSize = 12.sp)
                }
            }

            errorMessage?.let { err ->
                Surface(color = AccentRed.copy(alpha = 0.15f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(err, color = AccentRed, fontSize = 12.sp, modifier = Modifier.padding(10.dp))
                }
            }

            if (inspections.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Henüz kaydedilmiş bir ekspertiz raporu yok.", color = TextMuted, fontSize = 14.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(inspections, key = { it.inspection.id }) { item ->
                        val ins = item.inspection
                        Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(12.dp)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${ins.deviceModel} — ${ins.healthScore}/100", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${formatter.format(Date(ins.createdAtEpochMs))} • ${item.results.size} test • Pil ${ins.batteryTempStartC}→${ins.batteryTempEndC}°C",
                                            color = TextMuted,
                                            fontSize = 11.sp
                                        )
                                        Text("IMEI: ${ins.imeiStatus}", color = AccentBlue, fontSize = 10.5.sp)
                                    }
                                    IconButton(onClick = { onDelete(ins.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Sil", tint = AccentRed)
                                    }
                                }
                                item.results.take(6).forEach { r ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("• ${r.testName}", color = TextMuted, fontSize = 11.sp)
                                        Text(r.status.label, color = statusColor(r.status), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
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
