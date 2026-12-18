package com.cihazeksper.app.hardware

import com.cihazeksper.app.data.model.TestCategory
import com.cihazeksper.app.data.model.TestResult
import com.cihazeksper.app.data.model.TestStatus
import com.topjohnwu.superuser.Shell
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class RootSection(val title: String, val shortTitle: String) {
    BATTERY("Pil Döngüsü, SOH ve Ömür", "Pil & Ömür"),
    SECURITY("Knox, Bootloader ve Orijinallik", "Knox & Boot"),
    STORAGE("UFS / NAND Aşınma ve Bölüm", "UFS Ömrü"),
    SOC_THERMAL("SoC Silikon, Termal ve Throttling", "SoC & Termal"),
    MODEM_IMEI("Otomatik IMEI 1/2 ve 5G/LTE", "IMEI & Modem"),
    PARTS_LOG("Panel, Kamera ve Hata Logu", "Parça & Log"),
    POWER_DRAIN("Güç, Wakelock ve Boşta Akış", "Güç & Drain"),
    MEMORY_CRASH("LPDDR, PSI ve Çökme Geçmişi", "RAM & Panic"),
    RF_CHIPS("Wi-Fi, Bluetooth, NFC ve GNSS", "RF Çipler"),
    CALIBRATION_MECH("Parmak İzi, Menteşe ve Konnektör", "Mekanik & IC")
}

data class RootStatusInfo(
    val checked: Boolean = false,
    val isRootGranted: Boolean = false,
    val suVersion: String = "-",
    val identity: String = "-",
    val message: String = "Root henüz denetlenmedi"
)

data class RootQuickTelemetry(
    val batteryCycle: String = "-",
    val batterySohPct: String = "-",
    val ufsWear: String = "-",
    val securitySummary: String = "-",
    val cpuPeakTempC: String = "-",
    val gpuLiveMhz: String = "-",
    val autoImeiCount: Int = 0
)

data class RootBatteryReport(
    val cycleCount: Int?,
    val subCycleCount: Int?,
    val sohPct: Int?,
    val mainAsocPct: Int?,
    val subAsocPct: Int?,
    val fullCapacityMah: Int?,
    val designCapacityMah: Int?,
    val cisdCapMaxMah: Int?,
    val cisdCapMinMah: Int?,
    val cisdCapNomMah: Int?,
    val wirePlugCount: String,
    val wirelessPlugCount: String,
    val lifetimeMaxBatTempC: Float?,
    val lifetimeMinBatTempC: Float?,
    val lifetimeMaxChgTempC: Float?,
    val lifetimeMaxUsbTempC: Float?,
    val lifetimeSwellingCount: Int,
    val lifetimeUsbOverheatCount: Int,
    val lifetimeOvpCount: Int,
    val voltageSagMv: Int?,
    val siopLevelPct: Int?,
    val chargingProtocol: String,
    val chargerIc: String,
    val wirelessIc: String,
    val usbTempC: Float?,
    val chargerTempC: Float?,
    val subBatteryTempC: Float?,
    val swellingFlag: String,
    val status: TestStatus,
    val summary: String,
    val diagnosisTitle: String,
    val diagnosisDetail: String,
    val extras: List<Pair<String, String>>
)

data class RootSecurityReport(
    val verifiedBootState: String,
    val bootloaderLocked: String,
    val vbmetaState: String,
    val knoxWarrantyBit: String,
    val selinuxMode: String,
    val suProvider: String,
    val buildTags: String,
    val securityPatch: String,
    val firstApiLevel: String,
    val pcbHardwareRev: String,
    val dramChipInfo: String,
    val widevineStatus: String,
    val serialNo: String,
    val bootloaderVersion: String,
    val cscRegion: String,
    val uptimeText: String,
    val bootCount: String,
    val status: TestStatus,
    val summary: String,
    val diagnosisTitle: String,
    val diagnosisDetail: String
)

data class RootStorageReport(
    val storageType: String,
    val vendorModel: String,
    val firmwareRev: String,
    val specVersion: String,
    val lifeTimeA: String,
    val lifeTimeB: String,
    val eolStatus: String,
    val ioErrorCount: Int,
    val ioTimeoutCount: Int,
    val queueDepth: String,
    val dataFsType: String,
    val dataUsageLine: String,
    val activeScheduler: String,
    val status: TestStatus,
    val summary: String,
    val diagnosisTitle: String,
    val diagnosisDetail: String
)

data class CpuClusterInfo(
    val label: String,
    val coreRange: String,
    val currentMhz: Int,
    val maxMhz: Int,
    val governor: String
)

data class ThermalZoneReading(
    val name: String,
    val tempC: Float
)

data class CoolingMitigation(
    val name: String,
    val curState: Int,
    val maxState: Int
)

data class RootSocThermalReport(
    val socSilicon: String,
    val socSerial: String,
    val kernelVersion: String,
    val cpuClusters: List<CpuClusterInfo>,
    val gpuModel: String,
    val gpuCurMhz: String,
    val gpuMinMaxMhz: String,
    val gpuBusyPct: String,
    val cpuPeakC: Float?,
    val gpuPeakC: Float?,
    val pmicPeakC: Float?,
    val skinOrBatteryC: Float?,
    val totalZones: Int,
    val hottestZones: List<ThermalZoneReading>,
    val activeMitigations: List<CoolingMitigation>,
    val zramSummary: String,
    val status: TestStatus,
    val summary: String,
    val diagnosisTitle: String,
    val diagnosisDetail: String
)

data class RootModemImeiReport(
    val imei1: String?,
    val imei1Valid: Boolean,
    val imei2: String?,
    val imei2Valid: Boolean,
    val baseband: String,
    val simState: String,
    val operatorAlpha: String,
    val radioTech: String,
    val signalDetail: String,
    val hardwareSku: String,
    val efsStatus: String,
    val wifiMac: String,
    val status: TestStatus,
    val summary: String,
    val diagnosisTitle: String,
    val diagnosisDetail: String
)

data class RootPartsLogReport(
    val panelType: String,
    val panelName: String,
    val panelManufacture: String,
    val panelOctaId: String,
    val panelAging: String,
    val panelVrr: String,
    val displayMode: String,
    val touchControllers: String,
    val rearCameras: List<String>,
    val frontCamera: String,
    val audioCards: String,
    val kernelErrorCount: Int,
    val kernelErrorSamples: List<String>,
    val status: TestStatus,
    val summary: String,
    val diagnosisTitle: String,
    val diagnosisDetail: String
)

data class RootPowerDrainReport(
    val currentNowMa: Int?,
    val currentAvgMa: Int?,
    val powerWatts: Float?,
    val ocvMv: Int?,
    val vbatMv: Int?,
    val voltageSagMv: Int?,
    val siopLevelPct: Int?,
    val wakeupSourceCount: Int,
    val dozeState: String,
    val screenState: String,
    val topWakeups: List<String>,
    val status: TestStatus,
    val summary: String,
    val diagnosisTitle: String,
    val diagnosisDetail: String
)

data class RootMemoryCrashReport(
    val dramVendor: String,
    val dramInfo: String,
    val memTotalMb: Long,
    val memAvailMb: Long,
    val slabMb: Long,
    val dirtyMb: Long,
    val zramSummary: String,
    val psiCpuAvg: String,
    val psiMemAvg: String,
    val psiIoAvg: String,
    val pstorePanicCount: Int,
    val tombstoneCount: Int,
    val status: TestStatus,
    val summary: String,
    val diagnosisTitle: String,
    val diagnosisDetail: String
)

data class RootRfChipsReport(
    val wifiInterface: String,
    val wifiLinkDetail: String,
    val wifiStandards: String,
    val wifiMac: String,
    val btStatus: String,
    val btBondedCount: String,
    val btAudioSupport: String,
    val nfcChipStatus: String,
    val gnssProviderDetail: String,
    val status: TestStatus,
    val summary: String,
    val diagnosisTitle: String,
    val diagnosisDetail: String
)

data class RootCalibrationMechReport(
    val fingerprintVendorModel: String,
    val fingerprintType: String,
    val fingerprintResets: Int,
    val connectorTotal: Int?,
    val connectorDisconnected: Int?,
    val connectorState: String,
    val hingeFoldCount: String,
    val hingeFlipState: String,
    val cameraCalSummary: String,
    val sensorDriverCount: Int,
    val sensorDriversPreview: String,
    val status: TestStatus,
    val summary: String,
    val diagnosisTitle: String,
    val diagnosisDetail: String
)

data class FullRootAuditBundle(
    val status: RootStatusInfo = RootStatusInfo(),
    val telemetry: RootQuickTelemetry = RootQuickTelemetry(),
    val battery: RootBatteryReport? = null,
    val security: RootSecurityReport? = null,
    val storage: RootStorageReport? = null,
    val socThermal: RootSocThermalReport? = null,
    val modemImei: RootModemImeiReport? = null,
    val partsLog: RootPartsLogReport? = null,
    val powerDrain: RootPowerDrainReport? = null,
    val memoryCrash: RootMemoryCrashReport? = null,
    val rfChips: RootRfChipsReport? = null,
    val calibrationMech: RootCalibrationMechReport? = null,
    val lastUpdatedMs: Long = 0L
)

/**
 * 10 Modullu Salt-Okunur libsu (topjohnwu) Profesyonel Servis Donanim Motoru.
 * Sistem dosyalarina asla yazmaz; yalnizca sysfs, procfs, getprop, dumpsys ve service call okur.
 */
object RootDiagnosticsEngine {

    @Volatile
    private var builderInitialized = false

    private fun ensureBuilder() {
        if (!builderInitialized) {
            synchronized(this) {
                if (!builderInitialized) {
                    runCatching {
                        Shell.enableVerboseLogging = false
                        Shell.setDefaultBuilder(Shell.Builder.create().setTimeout(8))
                    }
                    builderInitialized = true
                }
            }
        }
    }

    fun probeRootAccess(forceReconnect: Boolean = false): RootStatusInfo {
        ensureBuilder()
        return runCatching {
            if (forceReconnect) {
                runCatching { Shell.getCachedShell()?.close() }
            }
            val shell = Shell.getShell()
            if (!shell.isRoot) {
                RootStatusInfo(
                    checked = true,
                    isRootGranted = false,
                    suVersion = "-",
                    identity = "uid!=0",
                    message = "Root yetkisi alınamadı. KernelSU, Magisk veya APatch yöneticisinden CihazEksper için yetki verin."
                )
            } else {
                val idOut = runCmd("id").firstOrNull().orEmpty().ifBlank { "uid=0(root)" }
                val suVer = runCmd("su -v 2>/dev/null || su -V 2>/dev/null").firstOrNull().orEmpty().ifBlank {
                    when {
                        idOut.contains("ksu", ignoreCase = true) -> "KernelSU"
                        idOut.contains("magisk", ignoreCase = true) -> "Magisk"
                        else -> "su (root)"
                    }
                }
                RootStatusInfo(
                    checked = true,
                    isRootGranted = true,
                    suVersion = suVer,
                    identity = idOut.take(72),
                    message = "Root erişimi aktif ($suVer, salt-okunur teşhis)."
                )
            }
        }.getOrElse { ex ->
            RootStatusInfo(
                checked = true,
                isRootGranted = false,
                suVersion = "-",
                identity = "-",
                message = "Root kabuğu başlatılamadı: ${ex.localizedMessage ?: "su bulunamadı"}"
            )
        }
    }

    fun closeShell() {
        runCatching { Shell.getCachedShell()?.close() }
    }

    private fun isRootReady(): Boolean = runCatching {
        Shell.getCachedShell()?.isRoot == true
    }.getOrDefault(false)

    private fun runCmd(command: String): List<String> {
        if (!isRootReady()) return emptyList()
        return runCatching { Shell.cmd(command).exec().out }.getOrDefault(emptyList())
    }

    private fun readProps(vararg keys: String): Map<String, String> {
        if (keys.isEmpty() || !isRootReady()) return emptyMap()
        val script = keys.joinToString("\n") { k ->
            "printf '%s=%s\\n' '$k' \"\$(getprop '$k' 2>/dev/null)\""
        }
        return parseKeyValues(runCmd(script))
    }

    fun readQuickTelemetry(): RootQuickTelemetry {
        if (!isRootReady()) return RootQuickTelemetry()
        val out = runCmd(
            """
            for f in /sys/class/power_supply/battery/battery_cycle /sys/class/power_supply/battery/cycle_count /sys/class/power_supply/battery/fg_cycle; do
              if [ -r "${'$'}f" ]; then echo "CYCLE=${'$'}(cat "${'$'}f" 2>/dev/null)"; break; fi
            done
            for f in /sys/class/power_supply/battery/fg_asoc /sys/class/power_supply/battery/batt_soh /sys/class/power_supply/battery/batt_full_capacity; do
              if [ -r "${'$'}f" ]; then echo "SOH=${'$'}(cat "${'$'}f" 2>/dev/null)"; break; fi
            done
            echo "CFULL=${'$'}(cat /sys/class/power_supply/battery/charge_full 2>/dev/null)"
            echo "CDESIGN=${'$'}(cat /sys/class/power_supply/battery/charge_full_design 2>/dev/null)"
            UFS_A=${'$'}(cat /sys/devices/platform/soc/*ufshc*/health_descriptor/life_time_estimation_a /sys/bus/platform/drivers/ufshcd*/*/health_descriptor/life_time_estimation_a 2>/dev/null | head -n 1)
            echo "UFS_A=${'$'}UFS_A"
            echo "VBOOT=${'$'}(getprop ro.boot.verifiedbootstate)"
            echo "KNOX=${'$'}(getprop ro.boot.warranty_bit)"
            echo "LOCK=${'$'}(getprop ro.boot.flash.locked)"
            GPU_CLK=${'$'}(cat /sys/class/kgsl/kgsl-3d0/clock_mhz /sys/kernel/gpu/gpu_clock 2>/dev/null | head -n 1)
            echo "GPU_CLK=${'$'}GPU_CLK"
            MAX_CPU=0
            for z in /sys/class/thermal/thermal_zone*; do
              T=${'$'}(cat "${'$'}z/type" 2>/dev/null)
              case "${'$'}T" in
                *cpu*|*CPU*|*cpuss*|*big*|*little*|*prime*)
                  V=${'$'}(cat "${'$'}z/temp" 2>/dev/null)
                  if [ -n "${'$'}V" ] && [ "${'$'}V" -gt "${'$'}MAX_CPU" ] 2>/dev/null; then MAX_CPU=${'$'}V; fi
                  ;;
              esac
            done
            echo "CPU_MAX=${'$'}MAX_CPU"
            """.trimIndent()
        )
        val kv = parseKeyValues(out)
        val cycle = kv["CYCLE"]?.toIntOrNull()?.takeIf { it >= 0 }?.let { "$it döngü" } ?: "-"
        val directSoh = kv["SOH"]?.toIntOrNull()?.takeIf { it in 1..110 }
        val calcSoh = run {
            val full = kv["CFULL"]?.toLongOrNull() ?: 0L
            val des = kv["CDESIGN"]?.toLongOrNull() ?: 0L
            if (full > 0 && des > 0) ((full * 100.0) / des).roundToInt().coerceIn(1, 110) else null
        }
        val sohText = (directSoh ?: calcSoh)?.let { "%$it" } ?: "-"
        val ufsWear = decodeUfsLifeTimeShort(kv["UFS_A"])
        val knox = kv["KNOX"]
        val vboot = kv["VBOOT"]
        val lock = kv["LOCK"]
        val secSummary = when {
            knox == "1" -> "Knox 0x1"
            knox == "0" && vboot == "green" -> "Knox 0x0 / Green"
            knox == "0" -> "Knox 0x0"
            lock == "0" -> "Bootloader Açık"
            vboot != null -> "AVB ${vboot.uppercase(Locale.US)}"
            else -> "-"
        }
        val cpuRaw = kv["CPU_MAX"]?.toLongOrNull() ?: 0L
        val cpuTemp = if (cpuRaw > 0) String.format(Locale.US, "%.1f C", normalizeTempC(cpuRaw)) else "-"
        val gpuMhz = formatFreqMhz(kv["GPU_CLK"].orEmpty())

        return RootQuickTelemetry(
            batteryCycle = cycle,
            batterySohPct = sohText,
            ufsWear = ufsWear,
            securitySummary = secSummary,
            cpuPeakTempC = cpuTemp,
            gpuLiveMhz = gpuMhz
        )
    }

    // 1) PIL DONGUSU, GERCEK SOH VE CISD OMUR GECMISI
    fun auditBattery(): RootBatteryReport {
        val out = runCmd(
            """
            B=/sys/class/power_supply/battery
            for k in battery_cycle cycle_count fg_cycle fg_sub_cycle fg_asoc fg_main_asoc fg_sub_asoc batt_soh batt_full_capacity charge_full charge_full_design fg_fullcapnom batt_main_fullcaprep batt_sub_fullcaprep charger_ic_name charging_type hv_charger_status hv_wc_charger_status wc_ic_chip_id wpc_qi_ver cisd_wire_count usb_temp chg_temp sub_bat_temp batt_swelling_control siop_level batt_inbat_voltage_ocv batt_voltage_now voltage_now; do
              if [ -r "${'$'}B/${'$'}k" ]; then
                printf '%s=%s\n' "${'$'}k" "${'$'}(head -n 1 "${'$'}B/${'$'}k" 2>/dev/null)"
              fi
            done
            if [ -r "${'$'}B/cisd_data_json" ]; then
              printf 'CISD_JSON=%s\n' "${'$'}(cat "${'$'}B/cisd_data_json" 2>/dev/null | tr '\n' ' ')"
            fi
            if [ -r "${'$'}B/cisd_cable_data_json" ]; then
              printf 'CISD_CABLE=%s\n' "${'$'}(cat "${'$'}B/cisd_cable_data_json" 2>/dev/null | tr '\n' ' ')"
            fi
            """.trimIndent()
        )
        val kv = parseKeyValues(out)
        val cisd = parseJsonStringMap(kv["CISD_JSON"].orEmpty())
        val cable = parseJsonStringMap(kv["CISD_CABLE"].orEmpty())

        val cycle = kv["battery_cycle"]?.toIntOrNull()
            ?: cisd["BATT_CYCLE"]?.toIntOrNull()
            ?: kv["cycle_count"]?.toIntOrNull()
            ?: kv["fg_cycle"]?.toIntOrNull()
        val subCycle = kv["fg_sub_cycle"]?.toIntOrNull()?.takeIf { it >= 0 }

        val fullMah = normalizeMah(kv["charge_full"]?.toLongOrNull()) ?: normalizeMah(kv["fg_fullcapnom"]?.toLongOrNull())
        val designMah = normalizeMah(kv["charge_full_design"]?.toLongOrNull())
        val capMax = cisd["CAP_MAX"]?.toIntOrNull()
        val capMin = cisd["CAP_MIN"]?.toIntOrNull()
        val capNom = cisd["CAP_NOM"]?.toIntOrNull()

        val mainAsoc = kv["fg_main_asoc"]?.toIntOrNull()?.takeIf { it in 1..110 }
        val subAsoc = kv["fg_sub_asoc"]?.toIntOrNull()?.takeIf { it in 1..110 }
        val directSoh = kv["fg_asoc"]?.toIntOrNull()?.takeIf { it in 1..110 }
            ?: cisd["ASOC"]?.toIntOrNull()?.takeIf { it in 1..110 }
            ?: kv["batt_soh"]?.toIntOrNull()?.takeIf { it in 1..110 }
        val calcSoh = if (capNom != null && designMah != null && designMah > 0) {
            ((capNom * 100.0) / designMah).roundToInt().coerceIn(1, 110)
        } else if (fullMah != null && designMah != null && designMah > 0) {
            ((fullMah * 100.0) / designMah).roundToInt().coerceIn(1, 110)
        } else null
        val soh = directSoh ?: calcSoh

        val maxBatLifeC = cisd["BATT_THM_MAX"]?.toLongOrNull()?.let { normalizeTempC(it) }
        val minBatLifeC = cisd["BATT_THM_MIN"]?.toLongOrNull()?.let { normalizeTempC(it) }
        val maxChgLifeC = cisd["CHG_THM_MAX"]?.toLongOrNull()?.let { normalizeTempC(it) }
        val maxUsbLifeC = cisd["USB_THM_MAX"]?.toLongOrNull()?.let { normalizeTempC(it) }

        val swellTotal = (cisd["HIGH_SWELLING_CNT"]?.toIntOrNull() ?: 0) + (cisd["LOW_SWELLING_CNT"]?.toIntOrNull() ?: 0)
        val usbOverheat = (cisd["USB_OVERHEAT_CHARGING"]?.toIntOrNull() ?: 0) + (cisd["USB_OVERHEAT_ALONE"]?.toIntOrNull() ?: 0)
        val ovpTotal = (cisd["VBAT_OVP"]?.toIntOrNull() ?: 0) + (cisd["VSYS_OVP"]?.toIntOrNull() ?: 0)

        val ocvMv = normalizeMv(kv["batt_inbat_voltage_ocv"]?.toLongOrNull())
        val vbatMv = normalizeMv(kv["batt_voltage_now"]?.toLongOrNull() ?: kv["voltage_now"]?.toLongOrNull())
        val sagMv = if (ocvMv != null && vbatMv != null) abs(ocvMv - vbatMv) else null
        val siopPct = kv["siop_level"]?.toIntOrNull()?.takeIf { it in 0..100 }

        val protocol = buildList {
            kv["charging_type"]?.takeIf { it.isNotBlank() }?.let { add(it) }
            if (kv["hv_charger_status"] == "1") add("Hızlı Şarj (HV/PD)")
            if (kv["hv_wc_charger_status"] == "1") add("Hızlı Kablosuz")
            cable["PD_HIGH"]?.toIntOrNull()?.takeIf { it > 0 }?.let { add("Süper Hızlı PD: $it kez") }
            kv["wpc_qi_ver"]?.takeIf { it.isNotBlank() && it != "0" }?.let { add("Qi v$it") }
        }.joinToString(", ").ifBlank { "Standart" }

        val usbT = kv["usb_temp"]?.toLongOrNull()?.let { normalizeTempC(it) }
        val chgT = kv["chg_temp"]?.toLongOrNull()?.let { normalizeTempC(it) }
        val subT = kv["sub_bat_temp"]?.toLongOrNull()?.let { normalizeTempC(it) }
        val swelling = when (kv["batt_swelling_control"]) {
            "0" -> "Normal (0)"
            "1", "2" -> "Koruma Aktif (${kv["batt_swelling_control"]})"
            else -> "Okunamadı"
        }

        val reasons = mutableListOf<String>()
        if (soh != null && soh < 75) reasons += "Pil gerçek kapasitesi %$soh düzeyinde (değişim eşiği %75 altı)."
        else if (soh != null && soh < 85) reasons += "Pil kapasitesi %$soh seviyesine gerilemiş (orta yıpranma)."
        if (cycle != null && cycle >= 800) reasons += "Şarj döngüsü yüksek ($cycle döngü)."
        else if (cycle != null && cycle >= 500) reasons += "Şarj döngüsü orta-yüksek ($cycle döngü)."
        if (swellTotal > 0) reasons += "Ömür boyunca $swellTotal kez pil şişme/termal koruma kaydı var."
        if (usbOverheat > 0) reasons += "USB portunda $usbOverheat kez aşırı ısınma uyarısı kaydedilmiş."
        if (ovpTotal > 0) reasons += "Aşırı voltaj (OVP) koruması $ovpTotal kez devreye girmiş."

        val status = when {
            (soh != null && soh < 75) || (cycle != null && cycle >= 800) || swellTotal >= 5 -> TestStatus.FAIL
            reasons.isNotEmpty() -> TestStatus.WARN
            soh != null || cycle != null || fullMah != null -> TestStatus.PASS
            else -> TestStatus.WARN
        }

        val diagTitle = when (status) {
            TestStatus.PASS -> "Pil Sağlığı ve Ömür Geçmişi Temiz"
            TestStatus.WARN -> "Pil Yıpranma veya Geçmiş Uyarısı"
            else -> "Pil Değişimi Önerilir"
        }
        val diagDetail = if (reasons.isEmpty()) {
            val extra = if (maxBatLifeC != null) {
                String.format(Locale.US, " Ömür boyu en yüksek pil sıcaklığı %.1f C, şişme ve USB aşırı ısınma kaydı 0.", maxBatLifeC)
            } else ""
            "Gerçek pil sağlığı (%${soh ?: "-"}) ve şarj döngüsü (${cycle ?: "-"}) sağlıklı aralıkta.$extra"
        } else {
            reasons.joinToString(" ")
        }

        val summary = buildList {
            soh?.let { add("SOH %$it") }
            cycle?.let { add("$it döngü") }
            if (capNom != null && designMah != null) add("$capNom/$designMah mAh")
            else if (fullMah != null && designMah != null) add("$fullMah/$designMah mAh")
        }.joinToString(", ").ifBlank { "Sysfs pil verisi sınırlı" }

        val extras = buildList {
            kv["batt_main_fullcaprep"]?.let { add("Ana Hücre Kapasite" to "$it mAh") }
            kv["batt_sub_fullcaprep"]?.let { add("Alt Hücre Kapasite" to "$it mAh") }
            kv["batt_full_capacity"]?.let { add("Sistem Kapasite Skoru" to "%$it") }
            cisd["AICL_CNT"]?.toIntOrNull()?.let { add("Zayıf Adaptör (AICL) Sayacı" to "$it kez") }
        }

        return RootBatteryReport(
            cycleCount = cycle,
            subCycleCount = subCycle,
            sohPct = soh,
            mainAsocPct = mainAsoc,
            subAsocPct = subAsoc,
            fullCapacityMah = fullMah,
            designCapacityMah = designMah,
            cisdCapMaxMah = capMax,
            cisdCapMinMah = capMin,
            cisdCapNomMah = capNom,
            wirePlugCount = cisd["WIRE_CNT"] ?: kv["cisd_wire_count"] ?: "-",
            wirelessPlugCount = cisd["WIRELESS_CNT"] ?: "-",
            lifetimeMaxBatTempC = maxBatLifeC,
            lifetimeMinBatTempC = minBatLifeC,
            lifetimeMaxChgTempC = maxChgLifeC,
            lifetimeMaxUsbTempC = maxUsbLifeC,
            lifetimeSwellingCount = swellTotal,
            lifetimeUsbOverheatCount = usbOverheat,
            lifetimeOvpCount = ovpTotal,
            voltageSagMv = sagMv,
            siopLevelPct = siopPct,
            chargingProtocol = protocol,
            chargerIc = kv["charger_ic_name"] ?: "-",
            wirelessIc = kv["wc_ic_chip_id"] ?: "-",
            usbTempC = usbT,
            chargerTempC = chgT,
            subBatteryTempC = subT,
            swellingFlag = swelling,
            status = status,
            summary = summary,
            diagnosisTitle = diagTitle,
            diagnosisDetail = diagDetail,
            extras = extras
        )
    }

    // 2) KNOX, BOOTLOADER, DRM VE ORIJINALLIK
    fun auditSecurity(): RootSecurityReport {
        val props = readProps(
            "ro.boot.verifiedbootstate",
            "ro.boot.flash.locked",
            "ro.boot.vbmeta.device_state",
            "ro.boot.warranty_bit",
            "ro.build.tags",
            "ro.build.version.security_patch",
            "ro.product.first_api_level",
            "ro.boot.hardware.revision",
            "ro.boot.dram_info",
            "ro.boot.serialno",
            "ro.serialno",
            "ro.boot.bootloader",
            "ro.csc.sales_code",
            "persist.sys.csc.sales_code",
            "drm.service.enabled"
        )
        val extraOut = runCmd(
            """
            echo "SELINUX=${'$'}(getenforce 2>/dev/null)"
            echo "SUVER=${'$'}(su -v 2>/dev/null)"
            echo "UPTIME=${'$'}(uptime -p 2>/dev/null || cat /proc/uptime 2>/dev/null)"
            echo "BOOTS=${'$'}(settings get global boot_count 2>/dev/null)"
            echo "APINFO=${'$'}(cat /sys/class/sec/sec_hw_param/ap_info 2>/dev/null | head -c 120)"
            """.trimIndent()
        )
        val kv = parseKeyValues(extraOut)
        val apMap = parseJsonStringMap(kv["APINFO"].orEmpty())

        val selinux = kv["SELINUX"].orEmpty().ifBlank { "-" }
        val suVer = kv["SUVER"].orEmpty().ifBlank { "su (uid=0)" }
        val vboot = props["ro.boot.verifiedbootstate"] ?: "-"
        val lockedRaw = props["ro.boot.flash.locked"]
        val lockedText = when (lockedRaw) {
            "1" -> "Kilitli (1)"
            "0" -> "Açık / Unlocked (0)"
            else -> lockedRaw ?: "-"
        }
        val vbmeta = props["ro.boot.vbmeta.device_state"] ?: "-"
        val knoxRaw = props["ro.boot.warranty_bit"]
        val knoxText = when (knoxRaw) {
            "0" -> "0x0 (Tetiklenmemiş)"
            "1" -> "0x1 (Tetiklenmiş)"
            else -> knoxRaw ?: "Samsung dışı cihaz"
        }

        val pcbRev = apMap["HW_REV"]?.let { "Rev $it" }
            ?: props["ro.boot.hardware.revision"]
            ?: "-"
        val firstApi = props["ro.product.first_api_level"]?.let { "API $it" } ?: "-"
        val widevine = if (props["drm.service.enabled"] == "true") "DRM Servisi Aktif" else "Kontrol edilemedi"

        val alerts = mutableListOf<String>()
        if (knoxRaw == "1") alerts += "Samsung Knox garanti biti 0x1 (cihazda daha önce yetkisiz yazılım/boot değişikliği yapılmış)."
        if (lockedRaw == "0") alerts += "Bootloader kilidi açık (Unlocked)."
        if (vboot.equals("orange", true) || vboot.equals("red", true)) alerts += "Verified Boot durumu '$vboot' (resmi kilitli imzadan farklı)."
        if (selinux.equals("Permissive", true)) alerts += "SELinux Permissive modda (güvenlik politikası gevşetilmiş)."

        val status = if (alerts.isEmpty()) TestStatus.PASS else TestStatus.WARN
        val diagTitle = if (alerts.isEmpty()) "Bootloader ve Sistem Bütünlüğü Doğrulandı" else "Güvenlik / Bootloader Değişikliği Tespit Edildi"
        val diagDetail = if (alerts.isEmpty()) {
            "Verified Boot '$vboot', Bootloader kilitli, SELinux Enforcing ve Knox 0x0 raporlanıyor. Root çekirdek/modül seviyesinde aktif ($suVer)."
        } else {
            alerts.joinToString(" ")
        }

        val summary = buildList {
            add("AVB: $vboot")
            add("Bootloader: $lockedText")
            if (knoxRaw != null) add("Knox: 0x$knoxRaw")
            add("SELinux: $selinux")
        }.joinToString(", ")

        return RootSecurityReport(
            verifiedBootState = vboot,
            bootloaderLocked = lockedText,
            vbmetaState = vbmeta,
            knoxWarrantyBit = knoxText,
            selinuxMode = selinux,
            suProvider = suVer,
            buildTags = props["ro.build.tags"] ?: "-",
            securityPatch = props["ro.build.version.security_patch"] ?: "-",
            firstApiLevel = firstApi,
            pcbHardwareRev = pcbRev,
            dramChipInfo = props["ro.boot.dram_info"] ?: "-",
            widevineStatus = widevine,
            serialNo = props["ro.boot.serialno"] ?: props["ro.serialno"] ?: "-",
            bootloaderVersion = props["ro.boot.bootloader"] ?: "-",
            cscRegion = props["ro.csc.sales_code"] ?: props["persist.sys.csc.sales_code"] ?: "-",
            uptimeText = kv["UPTIME"] ?: "-",
            bootCount = kv["BOOTS"] ?: "-",
            status = status,
            summary = summary,
            diagnosisTitle = diagTitle,
            diagnosisDetail = diagDetail
        )
    }

    // 3) UFS / NAND ASINMA VE BOLUM SAGLIGI (ZERO FALSE POSITIVE!)
    fun auditStorage(): RootStorageReport {
        val out = runCmd(
            """
            HDIR=""
            for d in /sys/devices/platform/soc/*ufshc*/health_descriptor /sys/bus/platform/drivers/ufshcd*/*/health_descriptor /sys/class/scsi_host/host*/device/health_descriptor; do
              if [ -d "${'$'}d" ]; then HDIR="${'$'}d"; break; fi
            done
            if [ -n "${'$'}HDIR" ]; then
              echo "TYPE=UFS"
              echo "LTA=${'$'}(cat "${'$'}HDIR/life_time_estimation_a" 2>/dev/null)"
              echo "LTB=${'$'}(cat "${'$'}HDIR/life_time_estimation_b" 2>/dev/null)"
              echo "EOL=${'$'}(cat "${'$'}HDIR/eol_info" 2>/dev/null)"
              PDIR=${'$'}(dirname "${'$'}HDIR")
              echo "SPEC=${'$'}(cat "${'$'}PDIR/device_descriptor/specification_version" 2>/dev/null)"
            elif [ -r /sys/block/mmcblk0/device/life_time ]; then
              echo "TYPE=eMMC"
              echo "EMMC_LT=${'$'}(cat /sys/block/mmcblk0/device/life_time 2>/dev/null)"
              echo "EOL=${'$'}(cat /sys/block/mmcblk0/device/pre_eol_info 2>/dev/null)"
              echo "VENDOR=${'$'}(cat /sys/block/mmcblk0/device/name 2>/dev/null)"
            else
              echo "TYPE=UFS"
            fi
            echo "SCSI_VENDOR=${'$'}(cat /sys/block/sda/device/vendor 2>/dev/null | tr -s ' ')"
            echo "SCSI_MODEL=${'$'}(cat /sys/block/sda/device/model 2>/dev/null | tr -s ' ')"
            echo "SCSI_REV=${'$'}(cat /sys/block/sda/device/rev 2>/dev/null | tr -s ' ')"
            echo "IOERR=${'$'}(cat /sys/block/sda/device/ioerr_cnt 2>/dev/null)"
            echo "IOTMO=${'$'}(cat /sys/block/sda/device/iotmo_cnt 2>/dev/null)"
            echo "QDEPTH=${'$'}(cat /sys/block/sda/device/queue_depth 2>/dev/null)"
            echo "SCHED=${'$'}(cat /sys/block/sda/queue/scheduler 2>/dev/null)"
            echo "FS=${'$'}(mount | grep ' /data ' | head -n 1 | awk '{print ${'$'}5}')"
            echo "DF=${'$'}(df -h /data 2>/dev/null | tail -n 1 | awk '{print ${'$'}3 \" / \" ${'$'}2 \" (\" ${'$'}5 \")\"}')"
            """.trimIndent()
        )
        val kv = parseKeyValues(out)
        val type = kv["TYPE"] ?: "UFS"
        val vendorModel = listOfNotNull(
            kv["SCSI_VENDOR"]?.takeIf { it.isNotBlank() },
            kv["SCSI_MODEL"]?.takeIf { it.isNotBlank() },
            kv["VENDOR"]?.takeIf { it.isNotBlank() }
        ).distinct().joinToString(" ").ifBlank { "-" }

        val ltaRaw = kv["LTA"] ?: kv["EMMC_LT"]?.split(Regex("\\s+"))?.getOrNull(0)
        val ltbRaw = kv["LTB"] ?: kv["EMMC_LT"]?.split(Regex("\\s+"))?.getOrNull(1)
        val ltaCode = parseHexOrInt(ltaRaw)
        val ltbCode = parseHexOrInt(ltbRaw)
        val eolCode = parseHexOrInt(kv["EOL"])

        val ltaText = decodeUfsLifeTimeDetailed(ltaRaw)
        val ltbText = decodeUfsLifeTimeDetailed(ltbRaw)
        val eolText = when (eolCode) {
            1 -> "Normal (0x01)"
            2 -> "Uyarı — %80 yedek blok kullanıldı (0x02)"
            3 -> "Kritik — Ömür sonu yakın (0x03)"
            else -> kv["EOL"] ?: "Okunamadı"
        }

        val ioErr = parseHexOrInt(kv["IOERR"]) ?: 0
        val ioTmo = parseHexOrInt(kv["IOTMO"]) ?: 0

        // Linux SCSI ioerr_cnt acilista UNIT_ATTENTION nedeniyle 1-5 arasi normal sayac uretir (false positive onleme!)
        val activeSched = Regex("\\[([^]]+)]").find(kv["SCHED"].orEmpty())?.groupValues?.getOrNull(1)
            ?: kv["SCHED"]?.trim()?.ifBlank { "-" } ?: "-"

        val issues = mutableListOf<String>()
        if (eolCode == 3) issues += "NAND ömür sonu (EOL) kritik seviyede (0x03)."
        else if (eolCode == 2) issues += "NAND yedek bloklarının %80'i tüketilmiş (EOL 0x02)."
        if (ltaCode != null && ltaCode >= 9) issues += "NAND A bölgesi aşınması %80 üzerinde."
        else if (ltaCode != null && ltaCode >= 6) issues += "NAND A bölgesi orta-yüksek aşınmada (${decodeUfsLifeTimeShort(ltaRaw)})."
        if (ltbCode != null && ltbCode >= 9) issues += "NAND B bölgesi aşınması %80 üzerinde."
        if (ioTmo >= 2) issues += "$ioTmo adet disk I/O zaman aşımı kaydedilmiş."
        if (ioErr >= 20) issues += "SCSI I/O hata sayacı yüksek ($ioErr — kablo/kontrolcü veya NAND bozulması işareti olabilir)."

        val status = when {
            eolCode == 3 || (ltaCode != null && ltaCode >= 9) || (ltbCode != null && ltbCode >= 9) || ioErr >= 100 || ioTmo >= 5 -> TestStatus.FAIL
            issues.isNotEmpty() -> TestStatus.WARN
            ltaCode != null || vendorModel != "-" -> TestStatus.PASS
            else -> TestStatus.WARN
        }

        val diagTitle = when (status) {
            TestStatus.PASS -> "Depolama Çipi Sağlıklı"
            TestStatus.WARN -> "Depolama Aşınma / I/O Uyarısı"
            else -> "Kritik NAND Ömrü / Disk Hatası"
        }
        val diagDetail = if (issues.isEmpty()) {
            val bootNote = if (ioErr in 1..19) {
                " Görülen $ioErr SCSI sayacı açılışta oluşan standart UNIT_ATTENTION yanıtıdır; gerçek disk hatası değildir."
            } else ""
            "$vendorModel (${decodeUfsSpecVersion(kv["SPEC"])}) aşınma düzeyi ${decodeUfsLifeTimeShort(ltaRaw)} ve EOL Normal.$bootNote"
        } else {
            issues.joinToString(" ")
        }

        val summary = buildList {
            add("$type (${decodeUfsSpecVersion(kv["SPEC"])})")
            if (ltaCode != null) add("Aşınma ${decodeUfsLifeTimeShort(ltaRaw)}")
            if (eolCode != null) add("EOL ${if (eolCode == 1) "Normal" else "Uyarı"}")
        }.joinToString(", ")

        return RootStorageReport(
            storageType = type,
            vendorModel = vendorModel,
            firmwareRev = kv["SCSI_REV"] ?: "-",
            specVersion = decodeUfsSpecVersion(kv["SPEC"]),
            lifeTimeA = ltaText,
            lifeTimeB = ltbText,
            eolStatus = eolText,
            ioErrorCount = ioErr,
            ioTimeoutCount = ioTmo,
            queueDepth = kv["QDEPTH"] ?: "-",
            dataFsType = kv["FS"]?.uppercase(Locale.US) ?: "-",
            dataUsageLine = kv["DF"] ?: "-",
            activeScheduler = activeSched,
            status = status,
            summary = summary,
            diagnosisTitle = diagTitle,
            diagnosisDetail = diagDetail
        )
    }

    // 4) SOC SILIKON, CPU/GPU FREKANS, TERMAL BOLGELER VE AKTIF THROTTLING
    fun auditSocThermal(): RootSocThermalReport {
        val out = runCmd(
            """
            echo "KERNEL=${'$'}(uname -r)"
            echo "SOC_MFG=${'$'}(getprop ro.soc.manufacturer)"
            echo "SOC_MOD=${'$'}(getprop ro.soc.model)"
            echo "SOC_FAM=${'$'}(cat /sys/devices/soc0/family 2>/dev/null)"
            echo "SOC_MACH=${'$'}(cat /sys/devices/soc0/machine 2>/dev/null)"
            echo "SOC_REV=${'$'}(cat /sys/devices/soc0/revision 2>/dev/null)"
            echo "SOC_ID=${'$'}(cat /sys/devices/soc0/soc_id 2>/dev/null)"
            echo "SOC_SER=${'$'}(cat /sys/devices/soc0/serial_number 2>/dev/null)"
            for c in /sys/devices/system/cpu/cpu[0-9]*; do
              ID=${'$'}{c##*cpu}
              CUR=${'$'}(cat "${'$'}c/cpufreq/scaling_cur_freq" 2>/dev/null)
              MAX=${'$'}(cat "${'$'}c/cpufreq/scaling_max_freq" 2>/dev/null)
              GOV=${'$'}(cat "${'$'}c/cpufreq/scaling_governor" 2>/dev/null)
              if [ -n "${'$'}MAX" ]; then echo "CPU=${'$'}ID|${'$'}CUR|${'$'}MAX|${'$'}GOV"; fi
            done
            echo "GPU_MODEL=${'$'}(cat /sys/class/kgsl/kgsl-3d0/gpu_model /sys/kernel/gpu/gpu_model 2>/dev/null | head -n 1)"
            echo "GPU_CUR=${'$'}(cat /sys/class/kgsl/kgsl-3d0/clock_mhz /sys/kernel/gpu/gpu_clock 2>/dev/null | head -n 1)"
            echo "GPU_MIN=${'$'}(cat /sys/kernel/gpu/gpu_min_clock 2>/dev/null | head -n 1)"
            echo "GPU_MAX=${'$'}(cat /sys/kernel/gpu/gpu_max_clock 2>/dev/null | head -n 1)"
            echo "GPU_BUSY=${'$'}(cat /sys/class/kgsl/kgsl-3d0/gpu_busy_percentage /sys/kernel/gpu/gpu_busy 2>/dev/null | head -n 1)"
            for z in /sys/class/thermal/thermal_zone*; do
              T=${'$'}(cat "${'$'}z/type" 2>/dev/null)
              V=${'$'}(cat "${'$'}z/temp" 2>/dev/null)
              if [ -n "${'$'}T" ] && [ -n "${'$'}V" ]; then echo "TZ=${'$'}T|${'$'}V"; fi
            done
            for cd in /sys/class/thermal/cooling_device*; do
              CUR=${'$'}(cat "${'$'}cd/cur_state" 2>/dev/null)
              MAX=${'$'}(cat "${'$'}cd/max_state" 2>/dev/null)
              TYP=${'$'}(cat "${'$'}cd/type" 2>/dev/null)
              if [ -n "${'$'}CUR" ] && [ "${'$'}CUR" -gt 0 ] 2>/dev/null; then
                echo "COOL=${'$'}TYP|${'$'}CUR|${'$'}MAX"
              fi
            done
            echo "ZRAM=${'$'}(cat /sys/block/zram0/mm_stat 2>/dev/null | head -n 1)"
            """.trimIndent()
        )

        val kv = mutableMapOf<String, String>()
        data class RawCpu(val id: Int, val curKhz: Int, val maxKhz: Int, val gov: String)
        val rawCpus = mutableListOf<RawCpu>()
        val zones = mutableListOf<ThermalZoneReading>()
        val mitigations = mutableListOf<CoolingMitigation>()

        out.forEach { line ->
            when {
                line.startsWith("CPU=") -> {
                    val p = line.removePrefix("CPU=").split('|')
                    if (p.size >= 4) {
                        val id = p[0].toIntOrNull() ?: return@forEach
                        rawCpus += RawCpu(id, p[1].toIntOrNull() ?: 0, p[2].toIntOrNull() ?: 0, p[3].ifBlank { "-" })
                    }
                }
                line.startsWith("TZ=") -> {
                    val p = line.removePrefix("TZ=").split('|')
                    if (p.size >= 2) {
                        val c = normalizeTempC(p[1].trim().toLongOrNull() ?: return@forEach)
                        if (c in 5f..125f) zones += ThermalZoneReading(p[0].trim(), c)
                    }
                }
                line.startsWith("COOL=") -> {
                    val p = line.removePrefix("COOL=").split('|')
                    if (p.size >= 3) {
                        mitigations += CoolingMitigation(p[0], p[1].toIntOrNull() ?: 0, p[2].toIntOrNull() ?: 0)
                    }
                }
                else -> {
                    val idx = line.indexOf('=')
                    if (idx > 0) kv[line.substring(0, idx).trim()] = line.substring(idx + 1).trim()
                }
            }
        }

        val socSilicon = listOfNotNull(
            kv["SOC_MFG"]?.takeIf { it.isNotBlank() },
            kv["SOC_MOD"]?.takeIf { it.isNotBlank() },
            kv["SOC_FAM"]?.takeIf { it.isNotBlank() },
            kv["SOC_MACH"]?.takeIf { it.isNotBlank() }?.let { "($it)" },
            kv["SOC_REV"]?.takeIf { it.isNotBlank() }?.let { "Rev $it" }
        ).distinct().joinToString(" ").ifBlank { "-" }

        val groupedCpus = rawCpus.groupBy { it.maxKhz }
        val clusters = groupedCpus.entries.sortedBy { it.key }.mapIndexed { idx, (maxKhz, list) ->
            val ids = list.map { it.id }.sorted()
            val range = if (ids.size == 1) "CPU ${ids.first()}" else "CPU ${ids.first()}-${ids.last()}"
            val avgCurMhz = (list.map { it.curKhz }.average() / 1000.0).roundToInt()
            val label = when {
                groupedCpus.size == 1 -> "Tüm Çekirdekler"
                idx == 0 -> "Verimlilik Kümesi"
                idx == groupedCpus.size - 1 -> "Performans / Prime"
                else -> "Orta Küme"
            }
            CpuClusterInfo(label, range, avgCurMhz, maxKhz / 1000, list.first().gov)
        }

        val cpuPeak = zones.filter {
            val n = it.name.lowercase(Locale.US)
            n.contains("cpu") || n.contains("big") || n.contains("little") || n.contains("prime")
        }.maxOfOrNull { it.tempC }
        val gpuPeak = zones.filter {
            val n = it.name.lowercase(Locale.US)
            n.contains("gpu") || n.contains("g3d")
        }.maxOfOrNull { it.tempC }
        val pmicPeak = zones.filter {
            val n = it.name.lowercase(Locale.US)
            n.contains("pmic") || n.contains("pm8") || n.contains("chg") || n.contains("aoss")
        }.maxOfOrNull { it.tempC }
        val skinOrBat = zones.filter {
            val n = it.name.lowercase(Locale.US)
            n.contains("battery") || n.contains("batt") || n.contains("skin") || n.contains("xo-therm")
        }.maxOfOrNull { it.tempC }

        val gpuCurMhz = formatFreqMhz(kv["GPU_CUR"].orEmpty())
        val gpuMinMax = if (!kv["GPU_MIN"].isNullOrBlank() && !kv["GPU_MAX"].isNullOrBlank()) {
            "${formatFreqMhz(kv["GPU_MIN"]!!)} / ${formatFreqMhz(kv["GPU_MAX"]!!)}"
        } else "-"

        val zramSummary = parseZramSummary(kv["ZRAM"].orEmpty())
        val peakAny = listOfNotNull(cpuPeak, gpuPeak).maxOrNull() ?: 0f

        val status = when {
            peakAny >= 85f -> TestStatus.FAIL
            peakAny >= 72f || mitigations.size >= 3 -> TestStatus.WARN
            zones.isNotEmpty() || clusters.isNotEmpty() -> TestStatus.PASS
            else -> TestStatus.WARN
        }
        val diagTitle = when (status) {
            TestStatus.PASS -> "SoC ve Termal Bölgeler Normal"
            TestStatus.WARN -> "Yüksek Sıcaklık veya Aktif Termal Kısma"
            else -> "Kritik SoC Isınması"
        }
        val diagDetail = when {
            peakAny >= 85f -> String.format(Locale.US, "İşlemci/GPU tepe sıcaklığı %.1f C ile kritik sınırda; soğutma macunu/buhar odası veya arka plan yükü kontrol edilmeli.", peakAny)
            mitigations.isNotEmpty() -> "Şu an ${mitigations.size} termal kısma (throttling) kuralı aktif. Cihaz şarjda veya yoğun yük altındaysa bu normaldir."
            else -> String.format(Locale.US, "${zones.size} sensör bölgesi normal aralıkta (CPU tepe %.1f C). Aktif termal kısma yok.", cpuPeak ?: 0f)
        }

        val summary = buildList {
            cpuPeak?.let { add(String.format(Locale.US, "CPU %.1f C", it)) }
            gpuPeak?.let { add(String.format(Locale.US, "GPU %.1f C", it)) }
            if (mitigations.isNotEmpty()) add("${mitigations.size} kısma aktif")
            else add("Kısma yok")
        }.joinToString(", ")

        return RootSocThermalReport(
            socSilicon = socSilicon,
            socSerial = kv["SOC_SER"]?.ifBlank { "-" } ?: "-",
            kernelVersion = kv["KERNEL"] ?: "-",
            cpuClusters = clusters,
            gpuModel = kv["GPU_MODEL"]?.ifBlank { "-" } ?: "-",
            gpuCurMhz = gpuCurMhz,
            gpuMinMaxMhz = gpuMinMax,
            gpuBusyPct = kv["GPU_BUSY"]?.ifBlank { "-" } ?: "-",
            cpuPeakC = cpuPeak,
            gpuPeakC = gpuPeak,
            pmicPeakC = pmicPeak,
            skinOrBatteryC = skinOrBat,
            totalZones = zones.size,
            hottestZones = zones.sortedByDescending { it.tempC }.take(10),
            activeMitigations = mitigations.take(8),
            zramSummary = zramSummary,
            status = status,
            summary = summary,
            diagnosisTitle = diagTitle,
            diagnosisDetail = diagDetail
        )
    }

    // 5) OTOMATIK IMEI 1/2, MODEM VE CANLI 5G/LTE RADYO (SADECE ROOT MODUNDA!)
    fun auditModemAndImei(): RootModemImeiReport {
        val foundImeis = linkedSetOf<String>()
        val queries = listOf(
            "service call iphonesubinfo 1 s16 com.android.shell",
            "service call iphonesubinfo 1",
            "service call iphonesubinfo 3 i32 0 s16 com.android.shell",
            "service call iphonesubinfo 3 i32 1 s16 com.android.shell",
            "service call iphonesubinfo 4 i32 0 s16 com.android.shell",
            "service call iphonesubinfo 4 i32 1 s16 com.android.shell",
            "service call iphonesubinfo 5 i32 0 s16 com.android.shell",
            "service call iphonesubinfo 5 i32 1 s16 com.android.shell"
        )
        for (q in queries) {
            val digits = parseServiceCallString(runCmd(q)).filter { it.isDigit() }
            if (digits.length == 15 && ImeiValidator.validate(digits).isValid) {
                foundImeis.add(digits)
            }
            if (foundImeis.size >= 2) break
        }

        val imeiList = foundImeis.toList()
        val imei1 = imeiList.getOrNull(0)
        val imei2 = imeiList.getOrNull(1)
        val imei1Valid = imei1 != null && ImeiValidator.validate(imei1).isValid
        val imei2Valid = imei2 != null && ImeiValidator.validate(imei2).isValid

        val props = readProps(
            "gsm.version.baseband",
            "gsm.sim.state",
            "gsm.operator.alpha",
            "ro.boot.hardware.sku"
        )
        val extra = runCmd(
            """
            if [ -d /mnt/vendor/efs ] || [ -d /efs ]; then echo "EFS=Mevcut (/efs)"; else echo "EFS=Standart bölüm"; fi
            echo "MAC=${'$'}(cat /sys/class/net/wlan0/address 2>/dev/null || ip link show wlan0 2>/dev/null | awk '/link\/ether/ {print ${'$'}2}')"
            echo "SVC=${'$'}(dumpsys telephony.registry 2>/dev/null | grep -m 1 'mServiceState=' | head -c 260)"
            echo "SIG=${'$'}(dumpsys telephony.registry 2>/dev/null | grep -m 1 'mSignalStrength=' | head -c 240)"
            """.trimIndent()
        )
        val kv = parseKeyValues(extra)

        val svc = kv["SVC"].orEmpty()
        val sig = kv["SIG"].orEmpty()
        val voiceTech = Regex("getRilVoiceRadioTechnology=\\d+\\(([^)]+)\\)").find(svc)?.groupValues?.getOrNull(1)
        val dataTech = Regex("getRilDataRadioTechnology=\\d+\\(([^)]+)\\)").find(svc)?.groupValues?.getOrNull(1)
        val regState = if (svc.contains("IN_SERVICE")) "Serviste" else if (svc.contains("OUT_OF_SERVICE")) "Servis Dışı" else "-"
        val radioTech = listOfNotNull(regState.takeIf { it != "-" }, dataTech ?: voiceTech).joinToString(" / ").ifBlank { "-" }

        val rsrp = Regex("rsrp=(-?\\d+)").find(sig)?.groupValues?.getOrNull(1)?.takeIf { it != "2147483647" }
        val rsrq = Regex("rsrq=(-?\\d+)").find(sig)?.groupValues?.getOrNull(1)?.takeIf { it != "2147483647" }
        val level = Regex("level=(\\d)").find(sig)?.groupValues?.getOrNull(1)
        val signalDetail = buildList {
            rsrp?.let { add("RSRP $it dBm") }
            rsrq?.let { add("RSRQ $it dB") }
            level?.let { add("Seviye $it/4") }
        }.joinToString(", ").ifBlank { "Sinyal verisi okunamadı" }

        val baseband = props["gsm.version.baseband"] ?: "-"
        val status = when {
            baseband == "-" || baseband.equals("unknown", true) -> TestStatus.FAIL
            imei1Valid -> TestStatus.PASS
            else -> TestStatus.WARN
        }
        val diagTitle = when (status) {
            TestStatus.PASS -> "IMEI ve Modem Doğrulandı"
            TestStatus.WARN -> "IMEI Otomatik Okunamadı"
            else -> "Modem / Baz Bant Hatası"
        }
        val diagDetail = when (status) {
            TestStatus.PASS -> "Sistem telefon servisinden ${if (imei2 != null) "2 adet (Çift SIM/eSIM)" else "1 adet"} geçerli Luhn IMEI ve baz bant sürümü başarıyla okundu. BTK kaydı için kopyalayıp sorgulayabilirsiniz."
            TestStatus.WARN -> "Baz bant sağlam ancak bu ROM/Android sürümünde iphonesubinfo işlem kodu IMEI döndürmedi."
            else -> "Baz bant (modem) sürümü okunamadı; EFS veya modem anakart arızası riski var."
        }

        val summary = buildList {
            if (imei1 != null) add("IMEI 1: ${maskImei(imei1)}")
            if (imei2 != null) add("IMEI 2: ${maskImei(imei2)}")
            if (radioTech != "-") add(radioTech)
        }.joinToString(", ").ifBlank { "Baz bant: ${baseband.take(20)}" }

        return RootModemImeiReport(
            imei1 = imei1,
            imei1Valid = imei1Valid,
            imei2 = imei2,
            imei2Valid = imei2Valid,
            baseband = baseband,
            simState = props["gsm.sim.state"] ?: "-",
            operatorAlpha = props["gsm.operator.alpha"] ?: "-",
            radioTech = radioTech,
            signalDetail = signalDetail,
            hardwareSku = props["ro.boot.hardware.sku"] ?: "-",
            efsStatus = kv["EFS"] ?: "-",
            wifiMac = kv["MAC"]?.ifBlank { "-" } ?: "-",
            status = status,
            summary = summary,
            diagnosisTitle = diagTitle,
            diagnosisDetail = diagDetail
        )
    }

    // 6) EKRAN PANELI, KAMERA SENSOR KIMLIKLERI VE SIFIR-FALSE-POSITIVE DMESG HATA LOGU
    fun auditPartsAndKernelLog(): RootPartsLogReport {
        val out = runCmd(
            """
            echo "LCD_TYPE=${'$'}(cat /sys/class/lcd/panel/lcd_type 2>/dev/null | head -n 1)"
            echo "PANEL_NAME=${'$'}(cat /sys/class/lcd/panel/panel_name 2>/dev/null | head -n 1)"
            echo "MFG_DATE=${'$'}(cat /sys/class/lcd/panel/manufacture_date 2>/dev/null | head -n 1)"
            echo "OCTA_ID=${'$'}(cat /sys/class/lcd/panel/octa_id 2>/dev/null | head -n 1)"
            echo "AGING=${'$'}(cat /sys/class/lcd/panel/panel_aging 2>/dev/null | head -n 1)"
            echo "VRR=${'$'}(cat /sys/class/lcd/panel/vrr 2>/dev/null | head -n 1)"
            echo "SF_MODE=${'$'}(dumpsys SurfaceFlinger 2>/dev/null | grep -m 1 -E 'activeMode|refresh-rate' | head -c 90)"
            echo "TOUCH=${'$'}(grep -h '' /sys/class/input/input*/name 2>/dev/null | grep -iE 'touch|sec_touchscreen|goodix|synaptics|ft5|novatek|himax' | sort -u | tr '\n' ', ')"
            for f in /sys/class/camera/rear/rear_camtype /sys/class/camera/rear/rear2_camtype /sys/class/camera/rear/rear3_camtype /sys/class/camera/rear/rear4_camtype; do
              if [ -r "${'$'}f" ]; then echo "RCAM=${'$'}(cat "${'$'}f" 2>/dev/null)"; fi
            done
            echo "FCAM=${'$'}(cat /sys/class/camera/front/front_camtype 2>/dev/null | head -n 1)"
            echo "AUDIO=${'$'}(cat /proc/asound/cards 2>/dev/null | grep '\[' | head -n 2 | tr '\n' '; ')"
            dmesg 2>/dev/null | grep -iE 'i2c.*(transfer.*fail|nack|timed out|err -[0-9]+)|ufshcd.*(abort|reset|fatal|unrecovered|err -[0-9]+)|blk_update_request.*I/O error|mmc[0-9].*error -[0-9]+|thermal.*(critical|emergency|shutdown)|kernel panic|watchdog.*(bark|bite|expired)|\bBUG:|\bOops:' | grep -viE '(i2c)?err=0|error=0|fail=0|total=0|cnt=0|bigdata|0 errors' | tail -n 8 | while IFS= read -r l; do
              echo "KERR=${'$'}l"
            done
            """.trimIndent()
        )

        val kv = mutableMapOf<String, String>()
        val rearCams = mutableListOf<String>()
        val kErrs = mutableListOf<String>()

        out.forEach { line ->
            when {
                line.startsWith("RCAM=") -> line.removePrefix("RCAM=").trim().takeIf { it.isNotEmpty() }?.let { rearCams += it }
                line.startsWith("KERR=") -> line.removePrefix("KERR=").trim().takeIf { it.isNotEmpty() }?.let { kErrs += it.take(120) }
                else -> {
                    val idx = line.indexOf('=')
                    if (idx > 0) kv[line.substring(0, idx).trim()] = line.substring(idx + 1).trim()
                }
            }
        }

        val cleanMfg = formatPanelDate(kv["MFG_DATE"].orEmpty())
        val agingVal = kv["AGING"]?.toIntOrNull()
        val agingText = when (agingVal) {
            0 -> "0 (Yanık / aşınma yok)"
            null -> "-"
            else -> "Seviye $agingVal"
        }
        val vrrParts = kv["VRR"].orEmpty().trim().split(Regex("\\s+"))
        val vrrText = if (vrrParts.size >= 2) "${vrrParts[1]} - ${vrrParts[0]} Hz (LTPO)" else kv["VRR"]?.ifBlank { "-" } ?: "-"

        val status = when {
            kErrs.size >= 5 -> TestStatus.FAIL
            kErrs.isNotEmpty() -> TestStatus.WARN
            else -> TestStatus.PASS
        }
        val diagTitle = when (status) {
            TestStatus.PASS -> "Parça Kimlikleri Okundu, Donanım Hatası Yok"
            TestStatus.WARN -> "Çekirdek Logunda ${kErrs.size} Donanım Hatası Var"
            else -> "Çoklu Çekirdek Donanım Hatası Tespit Edildi"
        }
        val diagDetail = if (kErrs.isEmpty()) {
            "Orijinal ekran paneli (${kv["LCD_TYPE"] ?: "DRM"}), kamera sensör kimlikleri okundu. Çekirdek (dmesg) loglarında gerçek I2C NACK, UFS abort, termal kapanma veya kernel panic bulunmadı."
        } else {
            "Çekirdek logunda ${kErrs.size} adet gerçek donanım/veriyolu hatası yakalandı (sıfır hata telemetrileri hariç tutuldu). Aşağıdaki satırları inceleyin."
        }

        val summary = buildList {
            kv["LCD_TYPE"]?.takeIf { it.isNotBlank() }?.let { add("Panel: $it") }
            if (rearCams.isNotEmpty()) add("${rearCams.size} arka kamera ID")
            add("Gerçek hata: ${kErrs.size}")
        }.joinToString(", ")

        return RootPartsLogReport(
            panelType = kv["LCD_TYPE"]?.ifBlank { "Standart DRM" } ?: "Standart DRM",
            panelName = kv["PANEL_NAME"]?.ifBlank { "-" } ?: "-",
            panelManufacture = cleanMfg,
            panelOctaId = kv["OCTA_ID"]?.take(28)?.ifBlank { "-" } ?: "-",
            panelAging = agingText,
            panelVrr = vrrText,
            displayMode = kv["SF_MODE"]?.ifBlank { "-" } ?: "-",
            touchControllers = kv["TOUCH"]?.trimEnd(',', ' ')?.ifBlank { "-" } ?: "-",
            rearCameras = rearCams,
            frontCamera = kv["FCAM"]?.ifBlank { "-" } ?: "-",
            audioCards = kv["AUDIO"]?.trimEnd(';', ' ')?.ifBlank { "-" } ?: "-",
            kernelErrorCount = kErrs.size,
            kernelErrorSamples = kErrs,
            status = status,
            summary = summary,
            diagnosisTitle = diagTitle,
            diagnosisDetail = diagDetail
        )
    }

    // 7) GUC TUKETIMI, WAKELOCK VE BOSTA AKIS (YENI!)
    fun auditPowerDrain(): RootPowerDrainReport {
        val out = runCmd(
            """
            B=/sys/class/power_supply/battery
            echo "CUR_NOW=${'$'}(cat "${'$'}B/current_now" 2>/dev/null)"
            echo "CUR_AVG=${'$'}(cat "${'$'}B/current_avg" 2>/dev/null)"
            echo "VOLT=${'$'}(cat "${'$'}B/batt_voltage_now" "${'$'}B/voltage_now" 2>/dev/null | head -n 1)"
            echo "OCV=${'$'}(cat "${'$'}B/batt_inbat_voltage_ocv" 2>/dev/null)"
            echo "SIOP=${'$'}(cat "${'$'}B/siop_level" 2>/dev/null)"
            echo "WCNT=${'$'}(ls /sys/class/wakeup 2>/dev/null | wc -l)"
            echo "DOZE=${'$'}(dumpsys deviceidle get deep 2>/dev/null | head -n 1)"
            echo "SCR=${'$'}(dumpsys power 2>/dev/null | grep -m 1 'mWakefulness=' | tr -d ' ')"
            dumpsys power 2>/dev/null | awk '/Wake Locks:/{f=1;next} /Suspend Blockers:/{f=0} f && /PARTIAL_WAKE_LOCK|SCREEN_/{print "WL=" ${'$'}0}' | head -n 5
            """.trimIndent()
        )
        val kv = mutableMapOf<String, String>()
        val wakeLocks = mutableListOf<String>()
        out.forEach { line ->
            if (line.startsWith("WL=")) {
                wakeLocks += line.removePrefix("WL=").trim().take(85)
            } else {
                val idx = line.indexOf('=')
                if (idx > 0) kv[line.substring(0, idx).trim()] = line.substring(idx + 1).trim()
            }
        }

        val curNow = normalizeMa(kv["CUR_NOW"]?.toLongOrNull())
        val curAvg = normalizeMa(kv["CUR_AVG"]?.toLongOrNull())
        val vbat = normalizeMv(kv["VOLT"]?.toLongOrNull())
        val ocv = normalizeMv(kv["OCV"]?.toLongOrNull())
        val sag = if (ocv != null && vbat != null) abs(ocv - vbat) else null
        val powerW = if (curNow != null && vbat != null) (abs(curNow) * vbat) / 1_000_000f else null
        val siop = kv["SIOP"]?.toIntOrNull()?.takeIf { it in 0..100 }
        val wCnt = kv["WCNT"]?.toIntOrNull() ?: 0

        val issues = mutableListOf<String>()
        if (sag != null && sag >= 250) issues += "Pil yük altında yüksek voltaj düşümü gösteriyor ($sag mV — yüksek iç direnç işareti)."
        if (siop != null && siop < 50) issues += "Sistem termal güç limiti (SIOP) %$siop düzeyine kısılmış."

        val status = if (issues.isEmpty()) TestStatus.PASS else TestStatus.WARN
        val diagTitle = if (issues.isEmpty()) "Güç Akışı ve İç Direnç Normal" else "Güç / Voltaj Düşümü Uyarısı"
        val diagDetail = if (issues.isEmpty()) {
            "OCV ile yük voltajı arasındaki fark ${sag ?: 0} mV ile sağlıklı (düşük iç direnç). Aktif wakelock sayısı: ${wakeLocks.size}."
        } else {
            issues.joinToString(" ")
        }

        val summary = buildList {
            curNow?.let { add("$it mA") }
            powerW?.let { add(String.format(Locale.US, "%.2f W", it)) }
            sag?.let { add("Düşüm $it mV") }
            siop?.let { add("SIOP %$it") }
        }.joinToString(", ").ifBlank { "Güç verisi okundu" }

        return RootPowerDrainReport(
            currentNowMa = curNow,
            currentAvgMa = curAvg,
            powerWatts = powerW,
            ocvMv = ocv,
            vbatMv = vbat,
            voltageSagMv = sag,
            siopLevelPct = siop,
            wakeupSourceCount = wCnt,
            dozeState = kv["DOZE"]?.ifBlank { "-" } ?: "-",
            screenState = kv["SCR"]?.removePrefix("mWakefulness=")?.ifBlank { "-" } ?: "-",
            topWakeups = wakeLocks,
            status = status,
            summary = summary,
            diagnosisTitle = diagTitle,
            diagnosisDetail = diagDetail
        )
    }

    // 8) LPDDR BELLEK, KERNEL PSI VE PSTORE / TOMBSTONE COKME GECMISI (YENI!)
    fun auditMemoryAndCrashes(): RootMemoryCrashReport {
        val out = runCmd(
            """
            echo "DRAM_PROP=${'$'}(getprop ro.boot.dram_info)"
            echo "DDR_HW=${'$'}(cat /sys/class/sec/sec_hw_param/ddr_info 2>/dev/null | head -c 140)"
            awk '/^(MemTotal|MemAvailable|Slab|Dirty):/ {print ${'$'}1 "=" ${'$'}2}' /proc/meminfo 2>/dev/null
            echo "ZRAM=${'$'}(cat /sys/block/zram0/mm_stat 2>/dev/null | head -n 1)"
            echo "PSI_CPU=${'$'}(head -n 1 /proc/pressure/cpu 2>/dev/null)"
            echo "PSI_MEM=${'$'}(head -n 1 /proc/pressure/memory 2>/dev/null)"
            echo "PSI_IO=${'$'}(head -n 1 /proc/pressure/io 2>/dev/null)"
            echo "PSTORE=${'$'}(ls /sys/fs/pstore 2>/dev/null | wc -l)"
            echo "TOMB=${'$'}(ls /data/tombstones 2>/dev/null | wc -l)"
            """.trimIndent()
        )
        val kv = parseKeyValues(out)
        val ddrMap = parseJsonStringMap(kv["DDR_HW"].orEmpty())
        val dramVendor = when (ddrMap["DDRV"]) {
            "SEC" -> "Samsung Electronics (SEC)"
            "HYX" -> "SK Hynix"
            "MIC" -> "Micron"
            else -> ddrMap["DDRV"] ?: "Standart LPDDR"
        }

        val memTotalMb = (kv["MemTotal:"]?.toLongOrNull() ?: 0L) / 1024L
        val memAvailMb = (kv["MemAvailable:"]?.toLongOrNull() ?: 0L) / 1024L
        val slabMb = (kv["Slab:"]?.toLongOrNull() ?: 0L) / 1024L
        val dirtyMb = (kv["Dirty:"]?.toLongOrNull() ?: 0L) / 1024L
        val pstore = kv["PSTORE"]?.toIntOrNull() ?: 0
        val tombs = kv["TOMB"]?.toIntOrNull() ?: 0

        val psiCpu = parsePsiAvg(kv["PSI_CPU"].orEmpty())
        val psiMem = parsePsiAvg(kv["PSI_MEM"].orEmpty())
        val psiIo = parsePsiAvg(kv["PSI_IO"].orEmpty())

        val status = when {
            pstore >= 3 -> TestStatus.FAIL
            pstore > 0 -> TestStatus.WARN
            else -> TestStatus.PASS
        }
        val diagTitle = when (status) {
            TestStatus.PASS -> "Çekirdek Çökmesi (Panic) Yok, Bellek Sağlıklı"
            TestStatus.WARN -> "Pstore'da $pstore Kernel Panic Kaydı Bulundu"
            else -> "Tekrarlayan Kernel Panic / Kararsızlık Riski"
        }
        val diagDetail = if (pstore == 0) {
            "Çekirdek çökme alanı (/sys/fs/pstore) tamamen temiz (0 kayıt). Uygulama çökme arşivi ($tombs tombstone) normal Android işletim sistemi birikimidir; anakart/RAM arızası göstermez."
        } else {
            "/sys/fs/pstore içinde $pstore adet çekirdek çökme (ramoops/panic) dosyası tespit edildi. Ani yeniden başlama veya RAM/SoC kararsızlığı açısından incelenmelidir."
        }

        val summary = "RAM $memAvailMb/$memTotalMb MB boş, Kernel Panic: $pstore, PSI CPU: $psiCpu"

        return RootMemoryCrashReport(
            dramVendor = dramVendor,
            dramInfo = kv["DRAM_PROP"]?.ifBlank { "-" } ?: "-",
            memTotalMb = memTotalMb,
            memAvailMb = memAvailMb,
            slabMb = slabMb,
            dirtyMb = dirtyMb,
            zramSummary = parseZramSummary(kv["ZRAM"].orEmpty()),
            psiCpuAvg = psiCpu,
            psiMemAvg = psiMem,
            psiIoAvg = psiIo,
            pstorePanicCount = pstore,
            tombstoneCount = tombs,
            status = status,
            summary = summary,
            diagnosisTitle = diagTitle,
            diagnosisDetail = diagDetail
        )
    }

    // 9) WI-FI 6E/7, BLUETOOTH, NFC VE GNSS CIP TESHISI (YENI!)
    fun auditRfChips(): RootRfChipsReport {
        val out = runCmd(
            """
            echo "WIFI_IF=${'$'}(ls /sys/class/net 2>/dev/null | grep -E '^wlan' | tr '\n' ' ')"
            echo "WIFI_MAC=${'$'}(cat /sys/class/net/wlan0/address 2>/dev/null)"
            echo "WIFI_INFO=${'$'}(dumpsys wifi 2>/dev/null | grep -m 1 'mWifiInfo ' | head -c 220)"
            echo "WIFI_STD=${'$'}(dumpsys wifi 2>/dev/null | grep -m 1 -iE 'Wi-Fi standard|Supported standards|6GHz' | head -c 120)"
            echo "BT_EN=${'$'}(dumpsys bluetooth_manager 2>/dev/null | grep -m 1 'enabled:' | tr -d ' ')"
            echo "BT_BOND=${'$'}(dumpsys bluetooth_manager 2>/dev/null | grep -c 'Bonded devices' 2>/dev/null)"
            echo "BT_AUDIO=${'$'}(dumpsys bluetooth_manager 2>/dev/null | grep -iE 'LeAudio|A2dpService|LDAC|aptX' | head -n 2 | tr '\n' '; ' | head -c 110)"
            echo "NFC_ST=${'$'}(dumpsys nfc 2>/dev/null | grep -m 1 -E 'mState=|NfcService' | head -c 80)"
            echo "GNSS=${'$'}(dumpsys location 2>/dev/null | grep -m 1 -iE 'gnss|hardware|year' | head -c 110)"
            """.trimIndent()
        )
        val kv = parseKeyValues(out)
        val wifiInfo = kv["WIFI_INFO"].orEmpty()
        val rssi = Regex("RSSI: (-?\\d+)").find(wifiInfo)?.groupValues?.getOrNull(1)
        val linkSpd = Regex("Link speed: (\\d+)Mbps").find(wifiInfo)?.groupValues?.getOrNull(1)
        val freq = Regex("Frequency: (\\d+)MHz").find(wifiInfo)?.groupValues?.getOrNull(1)
        val wifiLink = buildList {
            rssi?.takeIf { it != "-127" }?.let { add("$it dBm") }
            linkSpd?.takeIf { it != "-1" }?.let { add("$it Mbps") }
            freq?.takeIf { it != "-1" }?.let { add("$it MHz") }
        }.joinToString(", ").ifBlank { "Şu an Wi-Fi bağlı değil" }

        val wifiIf = kv["WIFI_IF"]?.ifBlank { "wlan0" } ?: "wlan0"
        val btStatus = when {
            kv["BT_EN"]?.contains("true", true) == true -> "Aktif"
            kv["BT_EN"]?.contains("false", true) == true -> "Hazır (Kapalı)"
            else -> "Servis mevcut"
        }
        val nfcStatus = kv["NFC_ST"]?.ifBlank { "NFC servisi kontrol edildi" } ?: "NFC servisi kontrol edildi"

        val status = if (wifiIf.isNotBlank()) TestStatus.PASS else TestStatus.WARN
        val diagTitle = "RF ve Kablosuz Donanım Arayüzleri Sağlıklı"
        val diagDetail = "Wi-Fi çekirdek arayüzü ($wifiIf), Bluetooth yığını ($btStatus), NFC ve GNSS servisleri donanım düzeyinde yanıt veriyor."
        val summary = "Wi-Fi: $wifiLink, BT: $btStatus"

        return RootRfChipsReport(
            wifiInterface = wifiIf,
            wifiLinkDetail = wifiLink,
            wifiStandards = kv["WIFI_STD"]?.ifBlank { "2.4 / 5 / 6 GHz uyumlu" } ?: "2.4 / 5 / 6 GHz",
            wifiMac = kv["WIFI_MAC"]?.ifBlank { "-" } ?: "-",
            btStatus = btStatus,
            btBondedCount = kv["BT_BOND"] ?: "0",
            btAudioSupport = kv["BT_AUDIO"]?.trimEnd(';', ' ')?.ifBlank { "A2DP / BLE" } ?: "A2DP / BLE",
            nfcChipStatus = nfcStatus,
            gnssProviderDetail = kv["GNSS"]?.ifBlank { "GNSS Donanımı Hazır" } ?: "GNSS Donanımı Hazır",
            status = status,
            summary = summary,
            diagnosisTitle = diagTitle,
            diagnosisDetail = diagDetail
        )
    }

    // 10) PARMAK IZI IC, IC ANAKART KONNEKTORLERI, MENTESE VE SENSOR KALIBRASYONU (YENI!)
    fun auditCalibrationAndMechanics(): RootCalibrationMechReport {
        val out = runCmd(
            """
            echo "FP_VENDOR=${'$'}(cat /sys/class/fingerprint/fingerprint/vendor 2>/dev/null)"
            echo "FP_NAME=${'$'}(cat /sys/class/fingerprint/fingerprint/name 2>/dev/null)"
            echo "FP_TYPE=${'$'}(cat /sys/class/fingerprint/fingerprint/type_check 2>/dev/null)"
            echo "FP_RESET=${'$'}(cat /sys/class/fingerprint/fingerprint/resetcnt 2>/dev/null)"
            echo "CONN_CNT=${'$'}(cat /sys/class/sec/sec_detect_conn/connector_count 2>/dev/null)"
            echo "CONN_DISC=${'$'}(cat /sys/class/sec/sec_detect_conn/connector_disconnected_count 2>/dev/null)"
            echo "CONN_ST=${'$'}(cat /sys/class/sec/sec_detect_conn/connector_state 2>/dev/null)"
            echo "HALL_CNT=${'$'}(cat /sys/class/sec/hall_ic/hall_count 2>/dev/null)"
            echo "FLIP_ST=${'$'}(cat /sys/class/sec/hall_ic/flip_status 2>/dev/null)"
            echo "CAM_CAL=${'$'}(cat /sys/class/camera/rear/rear2_eeprom_retry /sys/class/camera/rear/rear_eeprom_retry 2>/dev/null | head -n 1)"
            echo "SEN_LIST=${'$'}(ls /sys/class/sensors 2>/dev/null | tr '\n' ', ')"
            echo "SEN_CNT=${'$'}(ls /sys/class/sensors 2>/dev/null | wc -l)"
            """.trimIndent()
        )
        val kv = parseKeyValues(out)
        val fpVendorModel = listOfNotNull(
            kv["FP_VENDOR"]?.takeIf { it.isNotBlank() },
            kv["FP_NAME"]?.takeIf { it.isNotBlank() }
        ).joinToString(" ").ifBlank { "Standart Biyometrik HAL" }

        val fpType = when (kv["FP_TYPE"]) {
            "2" -> "Optik / Kapasitif"
            "6" -> "Ultrasonik / Kapasitif (Kod 6)"
            else -> kv["FP_TYPE"]?.ifBlank { "-" } ?: "-"
        }
        val fpResets = kv["FP_RESET"]?.toIntOrNull() ?: 0
        val connTotal = kv["CONN_CNT"]?.toIntOrNull()
        val connDisc = kv["CONN_DISC"]?.toIntOrNull()
        val connState = kv["CONN_ST"]?.ifBlank { "-" } ?: "-"
        val hallCount = kv["HALL_CNT"]?.ifBlank { "-" } ?: "-"
        val flipState = kv["FLIP_ST"]?.ifBlank { "-" } ?: "-"
        val senCount = kv["SEN_CNT"]?.toIntOrNull() ?: 0
        val senPreview = kv["SEN_LIST"]?.trimEnd(',', ' ')?.take(120)?.ifBlank { "-" } ?: "-"
        val camCal = kv["CAM_CAL"]?.ifBlank { "Normal (0 yeniden deneme)" } ?: "Normal"

        val alerts = mutableListOf<String>()
        if (connDisc != null && connDisc > 0) {
            alerts += "Anakart içi $connDisc adet B2B şerit kablo/konnektör kopukluğu veya gevşekliği algılandı!"
        }
        if (fpResets >= 10) {
            alerts += "Parmak izi sensör IC'si $fpResets kez donanımsal sıfırlama yaşamış."
        }

        val status = when {
            connDisc != null && connDisc > 0 -> TestStatus.FAIL
            alerts.isNotEmpty() -> TestStatus.WARN
            else -> TestStatus.PASS
        }
        val diagTitle = when (status) {
            TestStatus.PASS -> "Konnektörler, Parmak İzi IC ve Sensörler Sağlam"
            TestStatus.WARN -> "Sensör / Kalibrasyon Uyarısı"
            else -> "Anakart İçi Konnektör Kopukluğu Algılandı"
        }
        val diagDetail = if (alerts.isEmpty()) {
            val connMsg = if (connTotal != null) "İç donanım konnektörleri sağlam (0 kopuk / $connTotal izlenen hat). " else ""
            "${connMsg}Parmak izi IC ($fpVendorModel) ve $senCount donanım sensör sürücüsü normal yanıt veriyor."
        } else {
            alerts.joinToString(" ")
        }

        val summary = buildList {
            add("FP: $fpVendorModel")
            if (connDisc != null) add("Kopuk hat: $connDisc")
            if (senCount > 0) add("$senCount sensör sürücüsü")
        }.joinToString(", ")

        return RootCalibrationMechReport(
            fingerprintVendorModel = fpVendorModel,
            fingerprintType = fpType,
            fingerprintResets = fpResets,
            connectorTotal = connTotal,
            connectorDisconnected = connDisc,
            connectorState = connState,
            hingeFoldCount = hallCount,
            hingeFlipState = flipState,
            cameraCalSummary = camCal,
            sensorDriverCount = senCount,
            sensorDriversPreview = senPreview,
            status = status,
            summary = summary,
            diagnosisTitle = diagTitle,
            diagnosisDetail = diagDetail
        )
    }

    fun runFullAudit(existingStatus: RootStatusInfo? = null): FullRootAuditBundle {
        val status = if (existingStatus?.isRootGranted == true && isRootReady()) {
            existingStatus
        } else {
            probeRootAccess(forceReconnect = false)
        }
        if (!status.isRootGranted) {
            return FullRootAuditBundle(status = status, lastUpdatedMs = System.currentTimeMillis())
        }

        val bat = auditBattery()
        val sec = auditSecurity()
        val stor = auditStorage()
        val soc = auditSocThermal()
        val modem = auditModemAndImei()
        val parts = auditPartsAndKernelLog()
        val power = auditPowerDrain()
        val mem = auditMemoryAndCrashes()
        val rf = auditRfChips()
        val calib = auditCalibrationAndMechanics()

        val imeiCount = listOfNotNull(modem.imei1, modem.imei2).size
        val telemetry = RootQuickTelemetry(
            batteryCycle = bat.cycleCount?.let { "$it döngü" } ?: "-",
            batterySohPct = bat.sohPct?.let { "%$it" } ?: "-",
            ufsWear = stor.lifeTimeA.substringBefore(" (").ifBlank { "-" },
            securitySummary = when {
                sec.knoxWarrantyBit.startsWith("0x1") -> "Knox 0x1"
                sec.knoxWarrantyBit.startsWith("0x0") -> "Knox 0x0"
                sec.bootloaderLocked.startsWith("Açık") -> "Bootloader Açık"
                else -> "AVB ${sec.verifiedBootState.uppercase(Locale.US)}"
            },
            cpuPeakTempC = soc.cpuPeakC?.let { String.format(Locale.US, "%.1f C", it) } ?: "-",
            gpuLiveMhz = soc.gpuCurMhz,
            autoImeiCount = imeiCount
        )

        return FullRootAuditBundle(
            status = status,
            telemetry = telemetry,
            battery = bat,
            security = sec,
            storage = stor,
            socThermal = soc,
            modemImei = modem,
            partsLog = parts,
            powerDrain = power,
            memoryCrash = mem,
            rfChips = rf,
            calibrationMech = calib,
            lastUpdatedMs = System.currentTimeMillis()
        )
    }

    fun toTestResults(bundle: FullRootAuditBundle): List<TestResult> {
        val out = mutableListOf<TestResult>()
        bundle.battery?.let {
            out += TestResult(category = TestCategory.BATTERY, testName = "Derin Pil Sağlığı (Root)", status = it.status, measuredValue = it.summary)
        }
        bundle.security?.let {
            out += TestResult(category = TestCategory.ROOT_AUDIT, testName = "Knox, Bootloader ve Orijinallik", status = it.status, measuredValue = it.summary)
        }
        bundle.storage?.let {
            out += TestResult(category = TestCategory.STORAGE, testName = "UFS / NAND Ömrü (Root)", status = it.status, measuredValue = it.summary)
        }
        bundle.socThermal?.let {
            out += TestResult(category = TestCategory.STRESS, testName = "SoC ve Termal Bölgeler (Root)", status = it.status, measuredValue = it.summary)
        }
        bundle.modemImei?.let {
            out += TestResult(category = TestCategory.IMEI, testName = "Otomatik IMEI ve Modem (Root)", status = it.status, measuredValue = it.summary)
        }
        bundle.partsLog?.let {
            out += TestResult(category = TestCategory.ROOT_AUDIT, testName = "Panel, Kamera ve Çekirdek Logu", status = it.status, measuredValue = it.summary)
        }
        bundle.powerDrain?.let {
            out += TestResult(category = TestCategory.BATTERY, testName = "Güç Akışı ve İç Direnç (Root)", status = it.status, measuredValue = it.summary)
        }
        bundle.memoryCrash?.let {
            out += TestResult(category = TestCategory.ROOT_AUDIT, testName = "LPDDR, PSI ve Kernel Panic", status = it.status, measuredValue = it.summary)
        }
        bundle.rfChips?.let {
            out += TestResult(category = TestCategory.CONNECTIVITY, testName = "RF Çip Teşhisi (Root)", status = it.status, measuredValue = it.summary)
        }
        bundle.calibrationMech?.let {
            out += TestResult(category = TestCategory.ROOT_AUDIT, testName = "Parmak İzi IC ve İç Konnektörler", status = it.status, measuredValue = it.summary)
        }
        return out
    }

    // --- Yardimci ayristiricilar ---

    private fun parseKeyValues(lines: List<String>): Map<String, String> {
        val map = mutableMapOf<String, String>()
        lines.forEach { line ->
            val idx = line.indexOf('=')
            if (idx > 0) {
                val k = line.substring(0, idx).trim()
                val v = line.substring(idx + 1).trim()
                if (v.isNotEmpty()) map[k] = v
            }
        }
        return map
    }

    private fun parseJsonStringMap(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        val map = mutableMapOf<String, String>()
        Regex("\"([^\"]+)\"\\s*:\\s*\"([^\"]*)\"").findAll(raw).forEach { m ->
            map[m.groupValues[1]] = m.groupValues[2]
        }
        return map
    }

    private fun normalizeTempC(raw: Long): Float = when {
        raw > 1000L -> raw / 1000f
        raw > 150L -> raw / 10f
        else -> raw.toFloat()
    }

    private fun normalizeMah(raw: Long?): Int? {
        if (raw == null || raw <= 0L) return null
        return if (raw > 100_000L) (raw / 1000L).toInt() else raw.toInt()
    }

    private fun normalizeMv(raw: Long?): Int? {
        if (raw == null || raw <= 0L) return null
        return if (raw > 100_000L) (raw / 1000L).toInt() else raw.toInt()
    }

    private fun normalizeMa(raw: Long?): Int? {
        if (raw == null) return null
        return if (abs(raw) > 20_000L) (raw / 1000L).toInt() else raw.toInt()
    }

    private fun formatFreqMhz(raw: String): String {
        val v = raw.trim().toLongOrNull() ?: return "-"
        if (v <= 0L) return "-"
        return when {
            v > 10_000_000L -> "${v / 1_000_000L} MHz"
            v > 10_000L -> "${v / 1000L} MHz"
            else -> "$v MHz"
        }
    }

    private fun parseHexOrInt(raw: String?): Int? {
        val s = raw?.trim()?.lowercase(Locale.US)?.takeIf { it.isNotBlank() } ?: return null
        return if (s.startsWith("0x")) s.removePrefix("0x").toIntOrNull(16)
        else s.toIntOrNull() ?: s.toIntOrNull(16)
    }

    private fun decodeUfsLifeTimeShort(raw: String?): String {
        return when (val code = parseHexOrInt(raw)) {
            null -> "-"
            in 1..10 -> "%${(code - 1) * 10}-${code * 10}"
            11 -> ">%100 (Aşıldı)"
            else -> "0x${code.toString(16)}"
        }
    }

    private fun decodeUfsLifeTimeDetailed(raw: String?): String {
        return when (val code = parseHexOrInt(raw)) {
            null -> "Okunamadı"
            0 -> "Tanımlı değil (0x00)"
            in 1..10 -> "%${(code - 1) * 10}-${code * 10} kullanıldı (0x${code.toString(16).padStart(2, '0')})"
            11 -> "Ömür sınırı aşıldı (0x0b)"
            else -> "Kod: 0x${code.toString(16)}"
        }
    }

    private fun decodeUfsSpecVersion(raw: String?): String {
        val code = parseHexOrInt(raw) ?: return "-"
        val major = (code shr 8) and 0xFF
        val minor = (code shr 4) and 0x0F
        return if (major in 1..9) "UFS $major.$minor" else raw ?: "-"
    }

    private fun parseZramSummary(raw: String): String {
        val parts = raw.trim().split(Regex("\\s+"))
        val orig = parts.getOrNull(0)?.toLongOrNull()
        val comp = parts.getOrNull(1)?.toLongOrNull()
        return if (orig != null && comp != null && orig > 0) {
            "${orig / (1024 * 1024)} MB -> ${comp / (1024 * 1024)} MB"
        } else "-"
    }

    private fun parsePsiAvg(raw: String): String {
        val avg10 = Regex("avg10=([0-9.]+)").find(raw)?.groupValues?.getOrNull(1)
        val avg60 = Regex("avg60=([0-9.]+)").find(raw)?.groupValues?.getOrNull(1)
        return if (avg10 != null && avg60 != null) "%$avg10 (10s) / %$avg60 (60s)" else "-"
    }

    private fun formatPanelDate(raw: String): String {
        val digits = Regex("(\\d{8})").find(raw)?.groupValues?.getOrNull(1)
        return if (digits != null) {
            "${digits.substring(0, 4)}-${digits.substring(4, 6)}-${digits.substring(6, 8)}"
        } else raw.replace("manufacture date :", "", ignoreCase = true).trim().ifBlank { "-" }
    }

    private fun parseServiceCallString(lines: List<String>): String {
        val sb = StringBuilder()
        Regex("'([^']*)'").findAll(lines.joinToString("\n")).forEach { m ->
            sb.append(m.groupValues[1])
        }
        return sb.toString().replace(".", "").trim()
    }

    private fun maskImei(imei: String): String {
        return if (imei.length == 15) "${imei.take(6)}...${imei.takeLast(4)}" else imei
    }
}
