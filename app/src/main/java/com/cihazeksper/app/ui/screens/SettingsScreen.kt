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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.PackageInfoCompat
import com.cihazeksper.app.data.settings.AppSettings
import com.cihazeksper.app.data.settings.AppSettingsRepository
import com.cihazeksper.app.data.settings.OperationMode
import com.cihazeksper.app.data.settings.ThemeMode
import com.cihazeksper.app.hardware.RootStatusInfo
import com.cihazeksper.app.ui.components.DiagnosticTopBar
import com.cihazeksper.app.ui.components.FlatCard
import com.cihazeksper.app.ui.components.KeyValueRow
import com.cihazeksper.app.ui.components.OptionRow
import com.cihazeksper.app.ui.components.SectionLabel
import com.cihazeksper.app.ui.theme.LocalSemanticColors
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
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current

    var logoError by remember { mutableStateOf<String?>(null) }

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
                    logoError = null
                    onUpdateSettings(
                        settings.copy(
                            shopLogoPath = savedPath,
                            shopLogoVersion = System.currentTimeMillis()
                        )
                    )
                }.onFailure {
                    logoError = it.localizedMessage ?: "Logo yüklenemedi"
                }
            }
        }
    }

    val versionSummary = remember(context) {
        runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            val vName = info.versionName ?: "1.0.0"
            val vCode = PackageInfoCompat.getLongVersionCode(info)
            "v$vName, Kod $vCode"
        }.getOrDefault("v1.0.0, Kod 11")
    }

    Scaffold(containerColor = cs.background) { padding ->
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
                onBack = onBack
            )

            // 1) Gorunum (Acik / Koyu / Sistem)
            SectionLabel("Görünüm")
            FlatCard {
                OptionRow(
                    label = "Tema",
                    options = ThemeMode.entries.map { it to it.label },
                    selected = settings.themeMode,
                    onSelect = { onUpdateSettings(settings.copy(themeMode = it)) }
                )
            }

            // 2) Calisma Modu
            SectionLabel("Çalışma Modu")
            FlatCard(
                borderColor = if (settings.isRootMode) {
                    if (rootStatus.isRootGranted) sem.pass.copy(alpha = 0.65f) else sem.warn.copy(alpha = 0.65f)
                } else null
            ) {
                ModeOptionTile(
                    title = OperationMode.STANDARD.label,
                    subtitle = OperationMode.STANDARD.description,
                    selected = settings.operationMode == OperationMode.STANDARD,
                    accent = cs.primary,
                    icon = Icons.Default.Shield,
                    onClick = { onSelectMode(OperationMode.STANDARD) }
                )

                ModeOptionTile(
                    title = OperationMode.ROOT_LIBSU.label,
                    subtitle = OperationMode.ROOT_LIBSU.description,
                    selected = settings.operationMode == OperationMode.ROOT_LIBSU,
                    accent = sem.pass,
                    icon = Icons.Default.AdminPanelSettings,
                    onClick = { onSelectMode(OperationMode.ROOT_LIBSU) }
                )

                if (settings.isRootMode) {
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    isRootProbing -> "Root denetleniyor"
                                    rootStatus.isRootGranted -> "Root aktif: ${rootStatus.suVersion}"
                                    else -> "Root izni yok"
                                },
                                color = when {
                                    isRootProbing -> cs.primary
                                    rootStatus.isRootGranted -> sem.pass
                                    else -> sem.warn
                                },
                                style = MaterialTheme.typography.titleSmall
                            )
                            if (!rootStatus.isRootGranted && !isRootProbing) {
                                Text(
                                    text = rootStatus.message,
                                    color = cs.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        if (isRootProbing) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            IconButton(onClick = onProbeRoot) {
                                Icon(Icons.Default.Refresh, contentDescription = "Yeniden Denetle", tint = cs.primary)
                            }
                        }
                    }

                    if (rootStatus.isRootGranted) {
                        FilledTonalButton(
                            onClick = onOpenRootDiagnostics,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                        ) {
                            Text("Derin Servis Testlerini Aç", style = MaterialTheme.typography.labelLarge)
                        }
                    } else if (!isRootProbing) {
                        OutlinedButton(
                            onClick = onProbeRoot,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, sem.warn),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                        ) {
                            Text("Root Erişimini Denetle", color = sem.warn)
                        }
                    }
                }
            }

            // 3) Test Tercihleri
            SectionLabel("Test Tercihleri")
            FlatCard {
                OptionRow(
                    label = "Stres Termal Limiti",
                    options = listOf(43f to "43 C", 45f to "45 C", 48f to "48 C"),
                    selected = settings.stressThermalLimitC,
                    onSelect = { onUpdateSettings(settings.copy(stressThermalLimitC = it)) }
                )
                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
                OptionRow(
                    label = "Varsayılan Stres Süresi",
                    options = listOf(15 to "15 sn", 30 to "30 sn", 60 to "60 sn"),
                    selected = settings.stressDefaultDurationSec,
                    onSelect = { onUpdateSettings(settings.copy(stressDefaultDurationSec = it)) }
                )
                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
                SettingSwitchRow(
                    title = "Ekran testinde tam parlaklık",
                    checked = settings.screenAutoMaxBrightness,
                    onCheckedChange = { onUpdateSettings(settings.copy(screenAutoMaxBrightness = it)) }
                )
            }

            // 4) Karsilastirma ve Rapor
            SectionLabel("Karşılaştırma ve Rapor")
            FlatCard {
                SettingSwitchRow(
                    title = "Yalnızca farklı testleri göster",
                    checked = settings.compareDefaultDiffOnly,
                    onCheckedChange = { onUpdateSettings(settings.copy(compareDefaultDiffOnly = it)) }
                )
                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
                SettingSwitchRow(
                    title = "Fiyat farkını göster",
                    checked = settings.compareShowPriceDelta,
                    onCheckedChange = { onUpdateSettings(settings.copy(compareShowPriceDelta = it)) }
                )
                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
                SettingSwitchRow(
                    title = "Parça değer tahminini göster",
                    checked = settings.reportIncludeValuation,
                    onCheckedChange = { onUpdateSettings(settings.copy(reportIncludeValuation = it)) }
                )
            }

            // 5) Kurumsal Sertifika
            SectionLabel("Kurumsal Sertifika")
            FlatCard(borderColor = if (settings.hasCorporateBranding) cs.primary.copy(alpha = 0.5f) else null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (logoBitmap != null) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(10.dp))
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
                                .clip(RoundedCornerShape(10.dp))
                                .background(cs.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Storefront,
                                contentDescription = null,
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (logoBitmap != null) "Logo yüklü" else "Dükkan Logosu",
                            style = MaterialTheme.typography.titleSmall,
                            color = cs.onSurface
                        )
                        Text(
                            text = "PDF sertifika başlığında kullanılır",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { logoPickerLauncher.launch("image/*") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (logoBitmap != null) "Logoyu Değiştir" else "Logo Seç")
                    }
                    if (logoBitmap != null) {
                        OutlinedButton(
                            onClick = {
                                AppSettingsRepository.removeShopLogo(context)
                                onUpdateSettings(settings.copy(shopLogoPath = "", shopLogoVersion = System.currentTimeMillis()))
                                logoError = null
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, sem.fail.copy(alpha = 0.6f)),
                            modifier = Modifier.height(42.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Kaldır", tint = sem.fail, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                logoError?.let { err ->
                    Text(err, color = sem.fail, style = MaterialTheme.typography.bodySmall)
                }

                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))

                OutlinedTextField(
                    value = settings.shopName,
                    onValueChange = { if (it.length <= 42) onUpdateSettings(settings.copy(shopName = it)) },
                    label = { Text("Dükkan / Servis Adı") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = settings.shopContact,
                    onValueChange = { if (it.length <= 48) onUpdateSettings(settings.copy(shopContact = it)) },
                    label = { Text("İletişim / Adres") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = settings.technicianTag,
                    onValueChange = { if (it.length <= 40) onUpdateSettings(settings.copy(technicianTag = it)) },
                    label = { Text("Teknisyen") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 6) Hakkinda
            SectionLabel("Hakkında")
            FlatCard {
                KeyValueRow("Uygulama", "CihazEksper")
                KeyValueRow("Sürüm", versionSummary, cs.primary, mono = true)
                KeyValueRow("Paket", context.packageName, cs.onSurfaceVariant, mono = true)
                KeyValueRow(
                    "Mod",
                    if (settings.isRootMode && rootStatus.isRootGranted) "Root Aktif"
                    else settings.operationMode.shortLabel,
                    if (settings.isRootMode && rootStatus.isRootGranted) sem.pass else cs.onSurface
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
    icon: ImageVector,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        color = if (selected) accent.copy(alpha = 0.12f) else cs.surfaceContainer,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (selected) accent else cs.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else cs.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(selectedColor = accent)
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
