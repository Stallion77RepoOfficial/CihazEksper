package com.cihazeksper.app.ui.screens

import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cihazeksper.app.data.model.DeviceSnapshot
import com.cihazeksper.app.ui.components.*
import com.cihazeksper.app.ui.theme.LocalSemanticColors

@Composable
fun HardwareInventoryScreen(
    snapshot: DeviceSnapshot,
    onRefresh: () -> Unit,
    onBack: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
    val grouped = remember(snapshot.capabilities) {
        snapshot.capabilities.groupBy { it.group }
    }
    val supportedCount = remember(snapshot.capabilities) {
        snapshot.capabilities.count { it.supported }
    }
    val primaryAbi = remember { Build.SUPPORTED_ABIS.firstOrNull() ?: "-" }

    Scaffold(containerColor = cs.background) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DiagnosticTopBar(
                title = "Donanım Envanteri",
                subtitle = "$supportedCount / ${snapshot.capabilities.size} bileşen",
                onBack = onBack,
                trailing = {
                    TextButton(onClick = onRefresh) {
                        Text("Yenile")
                    }
                }
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    FlatCard {
                        SectionLabel("Sistem")
                        KeyValueRow("Model", snapshot.deviceModel)
                        KeyValueRow("İşletim Sistemi", snapshot.androidVersion)
                        KeyValueRow("Donanım / Kart", "${Build.HARDWARE} / ${Build.BOARD}", mono = true)
                        KeyValueRow("Mimari", primaryAbi, mono = true)
                        KeyValueRow("RAM", snapshot.totalRamGb, mono = true)
                        KeyValueRow("Depolama", "${snapshot.storageFreeGb} boş / ${snapshot.storageTotalGb}", mono = true)
                        KeyValueRow("İşlemci", "${snapshot.cpuCores} çekirdek", mono = true)
                        KeyValueRow("Ekran", "${snapshot.refreshRateHz} Hz", mono = true)
                    }
                }

                grouped.forEach { (groupName, items) ->
                    item(key = groupName) {
                        FlatCard {
                            SectionLabel(groupName)
                            items.forEachIndexed { idx, cap ->
                                if (idx > 0) {
                                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.55f))
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cap.name, style = MaterialTheme.typography.bodyLarge, color = cs.onSurface)
                                        Text(cap.detail, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                    }
                                    Text(
                                        text = if (cap.supported) "Var" else "Yok",
                                        color = if (cap.supported) sem.pass else cs.onSurfaceVariant,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = FontFamily.Monospace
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
