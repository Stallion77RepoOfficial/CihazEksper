package com.cihazeksper.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cihazeksper.app.data.model.DeviceSnapshot
import com.cihazeksper.app.ui.theme.*

@Composable
fun DashboardScreen(
    snapshot: DeviceSnapshot,
    completedTestCount: Int,
    savedHistoryCount: Int,
    onStartQuickFlow: () -> Unit,
    onOpenScreenTest: () -> Unit,
    onOpenBatteryTest: () -> Unit,
    onOpenAudioTest: () -> Unit,
    onOpenSensorTest: () -> Unit,
    onOpenReport: () -> Unit,
    onOpenHistory: () -> Unit
) {
    var infoBanner by remember {
        mutableStateOf("Hafta 3 Aktif: Ekran, Batarya/Şarj, Hoparlör/Mikrofon/Titreşim, Tüm Sensörler ve Offline SQLite Rapor çalışıyor.")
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
            // Ust Baslik + Offline Rozeti
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("CihazEksper", color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text("2. El Telefon Donanım Ekspertizi", color = TextMuted, fontSize = 12.sp)
                }
                Surface(
                    color = AccentGreen.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        text = "● OFFLINE HAZIR",
                        color = AccentGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Cihaz Ozet Karti
            Card(
                colors = CardDefaults.cardColors(containerColor = CardBg),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(snapshot.deviceModel, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(snapshot.androidVersion, color = TextMuted, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        InfoPill("RAM", snapshot.totalRamGb)
                        InfoPill("CPU", "${snapshot.cpuCores} Çek.")
                        InfoPill("Sensör", "${snapshot.sensorCount} Adet")
                        InfoPill("Pil", "%${snapshot.batteryLevelPct} • ${snapshot.batteryTempC}°C")
                    }
                }
            }

            // 2 Dk Hizli Ekspertiz Baslat
            Button(
                onClick = onStartQuickFlow,
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = NavyBg)
                Spacer(Modifier.width(8.dp))
                Text("2 DK HIZLI EKSPERTİZ BAŞLAT", color = NavyBg, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }

            // Aktif Hafta 3 Test Modulleri
            Text("Aktif Donanım Testleri (Hafta 3)", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModuleCard(
                    title = "Ekran & Dokunmatik",
                    subtitle = "Ölü piksel + Grid + Multi",
                    icon = Icons.Default.Smartphone,
                    active = true,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenScreenTest
                )
                ModuleCard(
                    title = "Batarya & Şarj",
                    subtitle = "Soket, Voltaj, Akım, °C",
                    icon = Icons.Default.BatteryChargingFull,
                    active = true,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenBatteryTest
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModuleCard(
                    title = "Hoparlör & Ses",
                    subtitle = "Stereo, Mikrofon, Titreşim",
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    active = true,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenAudioTest
                )
                ModuleCard(
                    title = "Tüm Sensörler",
                    subtitle = "İvme, Jiro, Pusula, Işık",
                    icon = Icons.Default.Sensors,
                    active = true,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenSensorTest
                )
            }

            // Rapor & Gecmis
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModuleCard(
                    title = "Ekspertiz Raporu",
                    subtitle = "$completedTestCount test sonucu hazır",
                    icon = Icons.Default.Assessment,
                    active = true,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenReport
                )
                ModuleCard(
                    title = "Geçmiş (Offline)",
                    subtitle = "$savedHistoryCount kayıtlı rapor",
                    icon = Icons.Default.History,
                    active = true,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenHistory
                )
            }

            // Hafta 4 Cekirdek Ozellik 2 Kartlari
            Text("Hafta 4 Modülleri (Çekirdek Özellik 2)", color = TextMuted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModuleCard(
                    title = "CPU / GPU / RAM",
                    subtitle = "Stres & Throttling (H4)",
                    icon = Icons.Default.Speed,
                    active = false,
                    modifier = Modifier.weight(1f),
                    onClick = { infoBanner = "CPU/GPU/RAM stres ve ısınma testi kılavuza göre Hafta 4'te (Çekirdek Özellik 2) eklenecek." }
                )
                ModuleCard(
                    title = "IMEI & Kamera",
                    subtitle = "Luhn + BTK + Flaş (H4)",
                    icon = Icons.Default.VerifiedUser,
                    active = false,
                    modifier = Modifier.weight(1f),
                    onClick = { infoBanner = "IMEI Luhn/BTK kontrolü ve Kamera/Bağlantı testleri Hafta 4'te eklenecek." }
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CardBg, RoundedCornerShape(10.dp))
                    .padding(12.dp)
            ) {
                Text(text = infoBanner, color = TextMuted, fontSize = 11.5.sp)
            }
        }
    }
}

@Composable
private fun InfoPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(text = label, color = TextMuted, fontSize = 11.sp)
        Text(text = value, color = TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ModuleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = CardBg),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.height(92.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                icon,
                contentDescription = title,
                tint = if (active) AccentBlue else TextMuted,
                modifier = Modifier.size(22.dp)
            )
            Column {
                Text(text = title, color = if (active) TextPrimary else TextMuted, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(text = subtitle, color = TextMuted, fontSize = 10.5.sp, maxLines = 1)
            }
        }
    }
}
