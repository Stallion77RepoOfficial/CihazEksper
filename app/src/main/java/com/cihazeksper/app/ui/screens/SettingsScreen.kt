package com.cihazeksper.app.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.pm.PackageInfoCompat
import com.cihazeksper.app.data.settings.AppSettings
import com.cihazeksper.app.data.settings.AppSettingsRepository
import com.cihazeksper.app.data.settings.OperationMode
import com.cihazeksper.app.hardware.RootStatusInfo
import com.cihazeksper.app.ui.components.DiagnosticTopBar
import com.cihazeksper.app.ui.components.FlatCard
import com.cihazeksper.app.ui.components.KeyValueRow
import com.cihazeksper.app.ui.components.OptionRow
import com.cihazeksper.app.ui.components.SectionLabel
import com.cihazeksper.app.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun SettingsScreen(
    settings: AppSettings,
    rootStatus: RootStatusInfo,
    isRootProbing: Boolean,
    onUpdateSettings: (AppSettings) -> Unit,
    onSelectMode: (OperationMode) -> Unit,
    onProbeRoot: () -> Unit,
    onOpenRootDiagnostics: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var logoNotice by remember { mutableStateOf<String?>(null) }

    val logoBitmap = remember(settings.shopLogoPath, settings.shopLogoVersion) {
        if (settings.shopLogoPath.isNotBlank() && File(settings.shopLogoPath).exists()) {
            runCatching { BitmapFactory.decodeFile(settings.shopLogoPath) }.getOrNull()
        } else {
            null
        }
    }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    AppSettingsRepository.importShopLogo(context, uri)
                }
                res.onSuccess { savedPath ->
                    onUpdateSettings(
                        settings.copy(
                            shopLogoPath = savedPath,
                            shopLogoVersion = System.currentTimeMillis()
                        )
                    )
                    logoNotice = "Dükkan logosu PDF sertifikasına eklendi."
                }.onFailure {
                    logoNotice = "Logo yüklenemedi: ${it.localizedMessage ?: "Desteklenmeyen görsel"}"
                }
            }
        }
    }

    val versionSummary = remember(context) {
        runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            val vName = info.versionName ?: "0.3.8"
            val vCode = PackageInfoCompat.getLongVersionCode(info)
            "v$vName, Kod $vCode"
        }.getOrDefault("v0.3.8, Kod 10")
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
                title = "Ayarlar",
                subtitle = "Çalışma modu, test ve karşılaştırma tercihleri",
                onBack = onBack
            )

            // 1) Calisma Modu (Standart vs Root / libsu)
            SectionLabel("Çalışma Modu")
            FlatCard(
                borderColor = if (settings.isRootMode) {
                    if (rootStatus.isRootGranted) AccentGreen else AccentAmber
                } else CardBorder
            ) {
                ModeOptionTile(
                    title = OperationMode.STANDARD.label,
                    subtitle = OperationMode.STANDARD.description,
                    selected = settings.operationMode == OperationMode.STANDARD,
                    accent = AccentBlue,
                    icon = Icons.Default.Shield,
                    onClick = { onSelectMode(OperationMode.STANDARD) }
                )

                ModeOptionTile(
                    title = OperationMode.ROOT_LIBSU.label,
                    subtitle = OperationMode.ROOT_LIBSU.description,
                    selected = settings.operationMode == OperationMode.ROOT_LIBSU,
                    accent = AccentGreen,
                    icon = Icons.Default.AdminPanelSettings,
                    onClick = { onSelectMode(OperationMode.ROOT_LIBSU) }
                )

                if (settings.isRootMode) {
                    HorizontalDivider(color = CardBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    isRootProbing -> "libsu bağlantısı deneniyor..."
                                    rootStatus.isRootGranted -> "Root Aktif (${rootStatus.suVersion})"
                                    else -> "Root Erişimi Onaylanmadı"
                                },
                                color = when {
                                    isRootProbing -> AccentBlue
                                    rootStatus.isRootGranted -> AccentGreen
                                    else -> AccentAmber
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = rootStatus.message,
                                color = TextMuted,
                                fontSize = 11.5.sp
                            )
                        }
                        if (isRootProbing) {
                            CircularProgressIndicator(
                                color = AccentBlue,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            IconButton(onClick = onProbeRoot, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Default.Refresh, contentDescription = "Yeniden Denetle", tint = AccentBlue)
                            }
                        }
                    }

                    if (rootStatus.isRootGranted) {
                        Button(
                            onClick = onOpenRootDiagnostics,
                            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().height(40.dp)
                        ) {
                            Text("Derin Servis Testlerini Aç", color = NavyBg, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    } else if (!isRootProbing) {
                        OutlinedButton(
                            onClick = onProbeRoot,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, AccentAmber),
                            modifier = Modifier.fillMaxWidth().height(40.dp)
                        ) {
                            Text("Root Erişimini Yeniden Denetle", color = AccentAmber, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            // 2) Karsilastirma Ayarlari
            SectionLabel("Karşılaştırma Ayarları")
            FlatCard {
                    SettingSwitchRow(
                        title = "Yalnızca farkları göster",
                        subtitle = "Karşılaştırmada sadece farklı testleri listeler",
                        checked = settings.compareDefaultDiffOnly,
                        onCheckedChange = {
                            onUpdateSettings(settings.copy(compareDefaultDiffOnly = it))
                        }
                    )
                    HorizontalDivider(color = CardBorder)
                    SettingSwitchRow(
                        title = "Değer farkını vurgula",
                        subtitle = "İki rapor arasındaki TL farkını gösterir",
                        checked = settings.compareShowPriceDelta,
                        onCheckedChange = {
                            onUpdateSettings(settings.copy(compareShowPriceDelta = it))
                        }
                    )
            }

            // 3) Donanim Test Ayarlari
            SectionLabel("Donanım Test Ayarları")
            FlatCard {
                OptionRow(
                    label = "Stres Termal Koruma Eşiği",
                    options = listOf(43f to "43 C", 45f to "45 C", 48f to "48 C"),
                    selected = settings.stressThermalLimitC,
                    onSelect = { onUpdateSettings(settings.copy(stressThermalLimitC = it)) }
                )
                HorizontalDivider(color = CardBorder)
                OptionRow(
                    label = "Varsayılan Stres Süresi",
                    options = listOf(15 to "15 sn", 30 to "30 sn", 60 to "60 sn"),
                    selected = settings.stressDefaultDurationSec,
                    onSelect = { onUpdateSettings(settings.copy(stressDefaultDurationSec = it)) }
                )
                HorizontalDivider(color = CardBorder)
                SettingSwitchRow(
                    title = "Ekran testinde otomatik tam parlaklık",
                    subtitle = "Ölü piksel ve dokunmatik ekran açıldığında parlaklığı %100 yapar",
                    checked = settings.screenAutoMaxBrightness,
                    onCheckedChange = {
                        onUpdateSettings(settings.copy(screenAutoMaxBrightness = it))
                    }
                )
            }

            // 4) Kurumsal Sertifika (Esnaf Pro)
            SectionLabel("Kurumsal Sertifika — Esnaf Pro")
            FlatCard(borderColor = if (settings.hasCorporateBranding) AccentBlue.copy(alpha = 0.65f) else CardBorder) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (logoBitmap != null) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White)
                                .padding(4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = logoBitmap.asImageBitmap(),
                                contentDescription = "Dükkan Logosu",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(SurfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Storefront,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (logoBitmap != null) "Dükkan Logosu Aktif" else "Dükkan Logosu",
                            color = TextPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "PDF sertifika başlığına ve QR kimliğine basılır.",
                            color = TextMuted,
                            fontSize = 11.5.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { logoPickerLauncher.launch("image/*") },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, AccentBlue),
                        modifier = Modifier.weight(1f).height(40.dp)
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (logoBitmap != null) "Logoyu Değiştir" else "Galeriden Logo Seç",
                            color = AccentBlue,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (logoBitmap != null) {
                        OutlinedButton(
                            onClick = {
                                AppSettingsRepository.removeShopLogo(context)
                                onUpdateSettings(settings.copy(shopLogoPath = "", shopLogoVersion = System.currentTimeMillis()))
                                logoNotice = "Dükkan logosu kaldırıldı."
                            },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, AccentRed.copy(alpha = 0.7f)),
                            modifier = Modifier.height(40.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Kaldır", tint = AccentRed, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                logoNotice?.let { msg ->
                    Text(msg, color = AccentGreen, fontSize = 11.5.sp)
                }

                HorizontalDivider(color = CardBorder)

                Text("Dükkan / Servis Adı", color = TextMuted, fontSize = 12.sp)
                OutlinedTextField(
                    value = settings.shopName,
                    onValueChange = { if (it.length <= 42) onUpdateSettings(settings.copy(shopName = it)) },
                    placeholder = { Text("Örn. Yıldız İletişim", color = TextMuted, fontSize = 12.5.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = AccentBlue,
                        unfocusedBorderColor = CardBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("İletişim / Adres", color = TextMuted, fontSize = 12.sp)
                OutlinedTextField(
                    value = settings.shopContact,
                    onValueChange = { if (it.length <= 48) onUpdateSettings(settings.copy(shopContact = it)) },
                    placeholder = { Text("Telefon veya ilçe", color = TextMuted, fontSize = 12.5.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = AccentBlue,
                        unfocusedBorderColor = CardBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Teknisyen İmzası", color = TextMuted, fontSize = 12.sp)
                OutlinedTextField(
                    value = settings.technicianTag,
                    onValueChange = { if (it.length <= 40) onUpdateSettings(settings.copy(technicianTag = it)) },
                    placeholder = { Text("Ad Soyad", color = TextMuted, fontSize = 12.5.sp) },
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

            // 5) Rapor ve Degerleme Ayarlari
            SectionLabel("Rapor ve Değerleme")
            FlatCard {
                SettingSwitchRow(
                    title = "Parça değer tahminini göster",
                    subtitle = "Rapor ekranında tahmini TL aralığı hesaplar",
                    checked = settings.reportIncludeValuation,
                    onCheckedChange = {
                        onUpdateSettings(settings.copy(reportIncludeValuation = it))
                    }
                )
            }

            // 5) En Altta Surum ve Uygulama Bilgisi
            SectionLabel("Uygulama Hakkında")
            FlatCard {
                KeyValueRow("Uygulama", "CihazEksper")
                KeyValueRow("Sürüm", versionSummary, AccentBlue, mono = true)
                KeyValueRow("Paket Kimliği", context.packageName, TextMuted, mono = true)
                KeyValueRow(
                    "Çalışma Modu",
                    if (settings.isRootMode && rootStatus.isRootGranted) "Root Aktif"
                    else settings.operationMode.shortLabel,
                    if (settings.isRootMode && rootStatus.isRootGranted) AccentGreen else TextPrimary
                )
                HorizontalDivider(color = CardBorder)
                Text(
                    text = "Tüm ölçümler cihaz içinde çevrimdışı işlenir.",
                    color = TextMuted,
                    fontSize = 11.5.sp
                )
            }
        }
    }
}

@Composable
private fun ModeOptionTile(
    title: String,
    subtitle: String,
    selected: Boolean,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) accent.copy(alpha = 0.12f) else SurfaceElevated,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (selected) accent else CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else TextMuted,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    color = TextMuted,
                    fontSize = 11.5.sp
                )
            }
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(selectedColor = accent, unselectedColor = TextMuted)
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = TextMuted, fontSize = 11.5.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = AccentBlue,
                uncheckedThumbColor = TextMuted,
                uncheckedTrackColor = SurfaceElevated,
                uncheckedBorderColor = CardBorder
            )
        )
    }
}
