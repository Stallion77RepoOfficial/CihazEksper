package com.cihazeksper.app.hardware

import com.cihazeksper.app.data.model.TestCategory
import com.cihazeksper.app.data.model.TestResult
import com.cihazeksper.app.data.model.TestStatus
import com.topjohnwu.superuser.Shell
import java.util.Locale
import kotlin.math.roundToInt

enum class RootSection(val title: String, val shortTitle: String) {
    BATTERY("Pil Döngüsü ve Gerçek SOH", "Pil & SOH"),
    SECURITY("Orijinallik, Knox ve Bootloader", "Knox & Boot"),
    STORAGE("UFS / NAND Aşınma ve Çip", "UFS Ömrü"),
    SOC_THERMAL("SoC, Termal Bölgeler ve GPU", "SoC & Termal"),
    MODEM_IMEI("Otomatik IMEI 1/2 ve Modem", "IMEI & Modem"),
    PARTS_LOG("Parça Kimliği ve Donanım Logu", "Parça & Log")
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
    val chargingProtocol: String,
    val chargerIc: String,
    val wirelessIc: String,
    val wirePlugCount: String,
    val usbTempC: Float?,
    val chargerTempC: Float?,
    val subBatteryTempC: Float?,
    val swellingFlag: String,
    val status: TestStatus,
    val summary: String,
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
    val serialNo: String,
    val bootloaderVersion: String,
    val cscRegion: String,
    val uptimeText: String,
    val bootCount: String,
    val status: TestStatus,
    val summary: String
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
    val dataFsType: String,
    val dataUsageLine: String,
    val ioScheduler: String,
    val status: TestStatus,
    val summary: String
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

data class RootSocThermalReport(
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
    val zramSummary: String,
    val status: TestStatus,
    val summary: String
)

data class RootModemImeiReport(
    val imei1: String?,
    val imei1Valid: Boolean,
    val imei2: String?,
    val imei2Valid: Boolean,
    val baseband: String,
    val simState: String,
    val operatorAlpha: String,
    val hardwareSku: String,
    val efsStatus: String,
    val wifiMac: String,
    val status: TestStatus,
    val summary: String
)

data class RootPartsLogReport(
    val panelType: String,
    val panelName: String,
    val panelManufacture: String,
    val panelOctaId: String,
    val displayMode: String,
    val touchController: String,
    val rearCameras: List<String>,
    val frontCamera: String,
    val audioCards: String,
    val kernelErrorCount: Int,
    val kernelErrorSamples: List<String>,
    val status: TestStatus,
    val summary: String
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
    val lastUpdatedMs: Long = 0L
)

/**
 * Salt-okunur libsu (topjohnwu) Root Derin Donanım Teşhis Motoru.
 * Hiçbir sistem dosyasına yazmaz; yalnızca sysfs, procfs, getprop, dumpsys ve service call okur.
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
                        Shell.setDefaultBuilder(
                            Shell.Builder.create()
                                .setTimeout(8)
                        )
                    }
                    builderInitialized = true
                }
            }
        }
    }

    /**
     * Kullanıcı yalnızca Root modunu açtığında veya yeniden denetle dediğinde çağrılır.
     * Standart modda asla su isteği tetiklenmez.
     */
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
        return runCatching {
            Shell.cmd(command).exec().out
        }.getOrDefault(emptyList())
    }

    private fun readFirstLine(vararg paths: String): String? {
        if (paths.isEmpty() || !isRootReady()) return null
        val script = paths.joinToString("; ") { p ->
            "if [ -r '$p' ]; then head -n 1 '$p' 2>/dev/null; exit 0; fi"
        }
        return runCmd(script).firstOrNull()?.trim()?.takeIf { it.isNotBlank() }
    }

    private fun readProps(vararg keys: String): Map<String, String> {
        if (keys.isEmpty() || !isRootReady()) return emptyMap()
        val script = keys.joinToString("\n") { k ->
            "printf '%s=%s\\n' '$k' \"\$(getprop '$k' 2>/dev/null)\""
        }
        val map = mutableMapOf<String, String>()
        runCmd(script).forEach { line ->
            val idx = line.indexOf('=')
            if (idx > 0) {
                val k = line.substring(0, idx).trim()
                val v = line.substring(idx + 1).trim()
                if (v.isNotEmpty()) map[k] = v
            }
        }
        return map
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
        val cpuTemp = if (cpuRaw > 0) {
            val c = normalizeTempC(cpuRaw)
            String.format(Locale.US, "%.1f C", c)
        } else "-"

        val gpuRaw = kv["GPU_CLK"]?.toLongOrNull()
        val gpuMhz = when {
            gpuRaw == null || gpuRaw <= 0L -> "-"
            gpuRaw > 100_000L -> "${gpuRaw / 1000L} MHz"
            else -> "$gpuRaw MHz"
        }

        return RootQuickTelemetry(
            batteryCycle = cycle,
            batterySohPct = sohText,
            ufsWear = ufsWear,
            securitySummary = secSummary,
            cpuPeakTempC = cpuTemp,
            gpuLiveMhz = gpuMhz
        )
    }

    fun auditBattery(): RootBatteryReport {
        val out = runCmd(
            """
            B=/sys/class/power_supply/battery
            for k in battery_cycle cycle_count fg_cycle fg_sub_cycle fg_asoc fg_main_asoc fg_sub_asoc batt_soh batt_full_capacity charge_full charge_full_design fg_fullcapnom batt_main_fullcaprep batt_sub_fullcaprep charger_ic_name charging_type batt_charging_source hv_charger_status hv_wc_charger_status wc_ic_chip_id wpc_qi_ver cisd_wire_count usb_temp chg_temp sub_bat_temp batt_swelling_control voltage_max_design technology; do
              if [ -r "${'$'}B/${'$'}k" ]; then
                printf '%s=%s\n' "${'$'}k" "${'$'}(head -n 1 "${'$'}B/${'$'}k" 2>/dev/null)"
              fi
            done
            """.trimIndent()
        )
        val kv = parseKeyValues(out)

        val cycle = kv["battery_cycle"]?.toIntOrNull()
            ?: kv["cycle_count"]?.toIntOrNull()
            ?: kv["fg_cycle"]?.toIntOrNull()
        val subCycle = kv["fg_sub_cycle"]?.toIntOrNull()?.takeIf { it >= 0 }

        val fullRaw = kv["charge_full"]?.toLongOrNull()
        val designRaw = kv["charge_full_design"]?.toLongOrNull()
        val fullMah = normalizeMah(fullRaw) ?: normalizeMah(kv["fg_fullcapnom"]?.toLongOrNull())
        val designMah = normalizeMah(designRaw)

        val mainAsoc = kv["fg_main_asoc"]?.toIntOrNull()?.takeIf { it in 1..110 }
        val subAsoc = kv["fg_sub_asoc"]?.toIntOrNull()?.takeIf { it in 1..110 }
        val directSoh = kv["fg_asoc"]?.toIntOrNull()?.takeIf { it in 1..110 }
            ?: kv["batt_soh"]?.toIntOrNull()?.takeIf { it in 1..110 }
            ?: kv["batt_full_capacity"]?.toIntOrNull()?.takeIf { it in 1..110 }
        val calcSoh = if (fullMah != null && designMah != null && designMah > 0) {
            ((fullMah * 100.0) / designMah).roundToInt().coerceIn(1, 110)
        } else null
        val soh = directSoh ?: calcSoh

        val hvStatus = kv["hv_charger_status"]
        val chargeType = kv["charging_type"]
        val protocol = buildList {
            if (!chargeType.isNullOrBlank()) add(chargeType)
            if (hvStatus == "1") add("Hızlı Şarj (HV/PD)")
            if (kv["hv_wc_charger_status"] == "1") add("Hızlı Kablosuz")
            kv["wpc_qi_ver"]?.takeIf { it.isNotBlank() && it != "0" }?.let { add("Qi v$it") }
        }.joinToString(", ").ifBlank { "Standart" }

        val usbT = kv["usb_temp"]?.toLongOrNull()?.let { normalizeTempC(it) }
        val chgT = kv["chg_temp"]?.toLongOrNull()?.let { normalizeTempC(it) }
        val subT = kv["sub_bat_temp"]?.toLongOrNull()?.let { normalizeTempC(it) }
        val swelling = when (kv["batt_swelling_control"]) {
            "0" -> "Normal (Şişme uyarısı yok)"
            "1", "2" -> "Uyarı (Termal/Şişme koruması aktif)"
            else -> kv["batt_swelling_control"] ?: "Okunamadı"
        }

        val status = when {
            (soh != null && soh < 75) || (cycle != null && cycle >= 800) || kv["batt_swelling_control"] in listOf("1", "2") -> TestStatus.FAIL
            (soh != null && soh < 85) || (cycle != null && cycle >= 500) -> TestStatus.WARN
            soh != null || cycle != null || fullMah != null -> TestStatus.PASS
            else -> TestStatus.WARN
        }

        val summary = buildList {
            soh?.let { add("SOH %$it") }
            cycle?.let { add("$it döngü") }
            if (fullMah != null && designMah != null) add("$fullMah/$designMah mAh")
        }.joinToString(", ").ifBlank { "Sysfs pil verisi sınırlı" }

        val extras = buildList {
            kv["batt_main_fullcaprep"]?.let { add("Ana Hücre Kapasite" to "$it mAh") }
            kv["batt_sub_fullcaprep"]?.let { add("Alt Hücre Kapasite" to "$it mAh") }
            kv["batt_full_capacity"]?.let { add("Samsung Kapasite Skoru" to "%$it") }
        }

        return RootBatteryReport(
            cycleCount = cycle,
            subCycleCount = subCycle,
            sohPct = soh,
            mainAsocPct = mainAsoc,
            subAsocPct = subAsoc,
            fullCapacityMah = fullMah,
            designCapacityMah = designMah,
            chargingProtocol = protocol,
            chargerIc = kv["charger_ic_name"] ?: "-",
            wirelessIc = kv["wc_ic_chip_id"] ?: "-",
            wirePlugCount = kv["cisd_wire_count"] ?: "-",
            usbTempC = usbT,
            chargerTempC = chgT,
            subBatteryTempC = subT,
            swellingFlag = swelling,
            status = status,
            summary = summary,
            extras = extras
        )
    }

    fun auditSecurity(): RootSecurityReport {
        val props = readProps(
            "ro.boot.verifiedbootstate",
            "ro.boot.flash.locked",
            "ro.boot.vbmeta.device_state",
            "ro.boot.warranty_bit",
            "ro.boot.em.status",
            "ro.build.tags",
            "ro.build.version.security_patch",
            "ro.boot.serialno",
            "ro.serialno",
            "ro.boot.bootloader",
            "ro.csc.sales_code",
            "persist.sys.csc.sales_code"
        )
        val selinux = runCmd("getenforce 2>/dev/null").firstOrNull().orEmpty().ifBlank { "-" }
        val suVer = runCmd("su -v 2>/dev/null").firstOrNull().orEmpty().ifBlank { "su (uid=0)" }
        val uptime = runCmd("uptime -p 2>/dev/null || cat /proc/uptime 2>/dev/null").firstOrNull().orEmpty().ifBlank { "-" }
        val bootCount = runCmd("settings get global boot_count 2>/dev/null").firstOrNull().orEmpty().ifBlank { "-" }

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
            "1" -> "0x1 (Tetiklenmiş / Garanti Dışı)"
            else -> knoxRaw ?: "Yok (Samsung dışı)"
        }

        val tampered = knoxRaw == "1" || lockedRaw == "0" || vboot.equals("orange", true) || vboot.equals("red", true) || vbmeta.equals("unlocked", true)
        val status = when {
            knoxRaw == "1" || vboot.equals("red", true) -> TestStatus.WARN
            tampered || selinux.equals("Permissive", true) -> TestStatus.WARN
            else -> TestStatus.PASS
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
            serialNo = props["ro.boot.serialno"] ?: props["ro.serialno"] ?: "-",
            bootloaderVersion = props["ro.boot.bootloader"] ?: "-",
            cscRegion = props["ro.csc.sales_code"] ?: props["persist.sys.csc.sales_code"] ?: "-",
            uptimeText = uptime,
            bootCount = bootCount,
            status = status,
            summary = summary
        )
    }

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
              echo "TYPE=UFS/Bilinmiyor"
            fi
            echo "SCSI_VENDOR=${'$'}(cat /sys/block/sda/device/vendor 2>/dev/null | tr -s ' ')"
            echo "SCSI_MODEL=${'$'}(cat /sys/block/sda/device/model 2>/dev/null | tr -s ' ')"
            echo "SCSI_REV=${'$'}(cat /sys/block/sda/device/rev 2>/dev/null | tr -s ' ')"
            echo "IOERR=${'$'}(cat /sys/block/sda/device/ioerr_cnt 2>/dev/null)"
            echo "IOTMO=${'$'}(cat /sys/block/sda/device/iotmo_cnt 2>/dev/null)"
            echo "SCHED=${'$'}(cat /sys/block/sda/queue/scheduler 2>/dev/null)"
            echo "FS=${'$'}(mount | grep ' /data ' | head -n 1 | awk '{print ${'$'}5}')"
            echo "DF=${'$'}(df -h /data 2>/dev/null | tail -n 1)"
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
            2 -> "Uyarı — %80 blok tüketildi (0x02)"
            3 -> "Kritik — Ömür sonu yakın (0x03)"
            else -> kv["EOL"] ?: "Okunamadı"
        }

        val ioErr = parseHexOrInt(kv["IOERR"]) ?: 0
        val ioTmo = parseHexOrInt(kv["IOTMO"]) ?: 0

        val status = when {
            eolCode == 3 || (ltaCode != null && ltaCode >= 9) || (ltbCode != null && ltbCode >= 9) || ioErr > 50 -> TestStatus.FAIL
            eolCode == 2 || (ltaCode != null && ltaCode >= 6) || (ltbCode != null && ltbCode >= 6) || ioErr > 0 || ioTmo > 0 -> TestStatus.WARN
            ltaCode != null || vendorModel != "-" -> TestStatus.PASS
            else -> TestStatus.WARN
        }

        val summary = buildList {
            add("$type ($vendorModel)")
            if (ltaCode != null) add("Aşınma A: ${decodeUfsLifeTimeShort(ltaRaw)}")
            if (eolCode != null) add("EOL: ${if (eolCode == 1) "Normal" else "Uyarı"}")
            if (ioErr > 0) add("IO Hata: $ioErr")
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
            dataFsType = kv["FS"]?.uppercase(Locale.US) ?: "-",
            dataUsageLine = kv["DF"] ?: "-",
            ioScheduler = kv["SCHED"] ?: "-",
            status = status,
            summary = summary
        )
    }

    fun auditSocThermal(): RootSocThermalReport {
        val out = runCmd(
            """
            echo "KERNEL=${'$'}(uname -r)"
            for c in /sys/devices/system/cpu/cpu[0-9]*; do
              ID=${'$'}{c##*cpu}
              CUR=${'$'}(cat "${'$'}c/cpufreq/scaling_cur_freq" 2>/dev/null)
              MAX=${'$'}(cat "${'$'}c/cpufreq/scaling_max_freq" 2>/dev/null)
              GOV=${'$'}(cat "${'$'}c/cpufreq/scaling_governor" 2>/dev/null)
              if [ -n "${'$'}MAX" ]; then
                echo "CPU=${'$'}ID|${'$'}CUR|${'$'}MAX|${'$'}GOV"
              fi
            done
            echo "GPU_MODEL=${'$'}(cat /sys/class/kgsl/kgsl-3d0/gpu_model /sys/kernel/gpu/gpu_model 2>/dev/null | head -n 1)"
            echo "GPU_CUR=${'$'}(cat /sys/class/kgsl/kgsl-3d0/clock_mhz /sys/kernel/gpu/gpu_clock 2>/dev/null | head -n 1)"
            echo "GPU_MIN=${'$'}(cat /sys/kernel/gpu/gpu_min_clock 2>/dev/null | head -n 1)"
            echo "GPU_MAX=${'$'}(cat /sys/kernel/gpu/gpu_max_clock 2>/dev/null | head -n 1)"
            echo "GPU_BUSY=${'$'}(cat /sys/class/kgsl/kgsl-3d0/gpu_busy_percentage /sys/kernel/gpu/gpu_busy 2>/dev/null | head -n 1)"
            for z in /sys/class/thermal/thermal_zone*; do
              T=${'$'}(cat "${'$'}z/type" 2>/dev/null)
              V=${'$'}(cat "${'$'}z/temp" 2>/dev/null)
              if [ -n "${'$'}T" ] && [ -n "${'$'}V" ]; then
                echo "TZ=${'$'}T|${'$'}V"
              fi
            done
            echo "ZRAM=${'$'}(cat /sys/block/zram0/mm_stat 2>/dev/null | head -n 1)"
            """.trimIndent()
        )

        var kernel = "-"
        var gpuModel = "-"
        var gpuCurRaw = ""
        var gpuMinRaw = ""
        var gpuMaxRaw = ""
        var gpuBusy = "-"
        var zramRaw = ""

        data class RawCpu(val id: Int, val curKhz: Int, val maxKhz: Int, val gov: String)
        val rawCpus = mutableListOf<RawCpu>()
        val zones = mutableListOf<ThermalZoneReading>()

        out.forEach { line ->
            when {
                line.startsWith("KERNEL=") -> kernel = line.removePrefix("KERNEL=").trim()
                line.startsWith("GPU_MODEL=") -> gpuModel = line.removePrefix("GPU_MODEL=").trim().ifBlank { "-" }
                line.startsWith("GPU_CUR=") -> gpuCurRaw = line.removePrefix("GPU_CUR=").trim()
                line.startsWith("GPU_MIN=") -> gpuMinRaw = line.removePrefix("GPU_MIN=").trim()
                line.startsWith("GPU_MAX=") -> gpuMaxRaw = line.removePrefix("GPU_MAX=").trim()
                line.startsWith("GPU_BUSY=") -> gpuBusy = line.removePrefix("GPU_BUSY=").trim().ifBlank { "-" }
                line.startsWith("ZRAM=") -> zramRaw = line.removePrefix("ZRAM=").trim()
                line.startsWith("CPU=") -> {
                    val p = line.removePrefix("CPU=").split('|')
                    if (p.size >= 4) {
                        val id = p[0].toIntOrNull() ?: return@forEach
                        val cur = p[1].toIntOrNull() ?: 0
                        val max = p[2].toIntOrNull() ?: 0
                        rawCpus += RawCpu(id, cur, max, p[3].ifBlank { "-" })
                    }
                }
                line.startsWith("TZ=") -> {
                    val p = line.removePrefix("TZ=").split('|')
                    if (p.size >= 2) {
                        val rawT = p[1].trim().toLongOrNull() ?: return@forEach
                        val c = normalizeTempC(rawT)
                        if (c in 5f..125f) {
                            zones += ThermalZoneReading(p[0].trim(), c)
                        }
                    }
                }
            }
        }

        // Cekirdekleri max frekansa gore kumele (Little / Big / Prime)
        val clusters = rawCpus
            .groupBy { it.maxKhz }
            .entries
            .sortedBy { it.key }
            .mapIndexed { idx, (maxKhz, list) ->
                val ids = list.map { it.id }.sorted()
                val range = if (ids.size == 1) "CPU ${ids.first()}" else "CPU ${ids.first()}-${ids.last()}"
                val avgCurMhz = (list.map { it.curKhz }.average() / 1000.0).roundToInt()
                val maxMhz = maxKhz / 1000
                val label = when {
                    rawCpus.groupBy { it.maxKhz }.size == 1 -> "Tüm Çekirdekler"
                    idx == 0 -> "Verimlilik Kümesi"
                    idx == rawCpus.groupBy { it.maxKhz }.size - 1 -> "Performans / Prime"
                    else -> "Orta Küme"
                }
                CpuClusterInfo(label, range, avgCurMhz, maxMhz, list.first().gov)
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
            n.contains("pmic") || n.contains("pm8") || n.contains("chg") || n.contains("quiet") || n.contains("aoss")
        }.maxOfOrNull { it.tempC }

        val skinOrBat = zones.filter {
            val n = it.name.lowercase(Locale.US)
            n.contains("battery") || n.contains("batt") || n.contains("skin") || n.contains("xo-therm")
        }.maxOfOrNull { it.tempC }

        val hottest = zones.sortedByDescending { it.tempC }.take(8)

        val gpuCurMhz = formatFreqMhz(gpuCurRaw)
        val gpuMinMax = if (gpuMinRaw.isNotBlank() && gpuMaxRaw.isNotBlank()) {
            "${formatFreqMhz(gpuMinRaw)} / ${formatFreqMhz(gpuMaxRaw)}"
        } else "-"

        val zramSummary = run {
            val parts = zramRaw.trim().split(Regex("\\s+"))
            val origBytes = parts.getOrNull(0)?.toLongOrNull()
            val compBytes = parts.getOrNull(1)?.toLongOrNull()
            if (origBytes != null && compBytes != null && origBytes > 0) {
                "${origBytes / (1024 * 1024)} MB -> ${compBytes / (1024 * 1024)} MB sıkıştırılmış"
            } else "-"
        }

        val peakAny = listOfNotNull(cpuPeak, gpuPeak).maxOrNull() ?: 0f
        val status = when {
            peakAny >= 85f -> TestStatus.FAIL
            peakAny >= 70f -> TestStatus.WARN
            zones.isNotEmpty() || clusters.isNotEmpty() -> TestStatus.PASS
            else -> TestStatus.WARN
        }

        val summary = buildList {
            cpuPeak?.let { add(String.format(Locale.US, "CPU Tepe %.1f C", it)) }
            gpuPeak?.let { add(String.format(Locale.US, "GPU %.1f C", it)) }
            if (gpuCurMhz != "-") add("GPU $gpuCurMhz")
            add("${zones.size} termal bölge")
        }.joinToString(", ")

        return RootSocThermalReport(
            kernelVersion = kernel,
            cpuClusters = clusters,
            gpuModel = gpuModel,
            gpuCurMhz = gpuCurMhz,
            gpuMinMaxMhz = gpuMinMax,
            gpuBusyPct = gpuBusy,
            cpuPeakC = cpuPeak,
            gpuPeakC = gpuPeak,
            pmicPeakC = pmicPeak,
            skinOrBatteryC = skinOrBat,
            totalZones = zones.size,
            hottestZones = hottest,
            zramSummary = zramSummary,
            status = status,
            summary = summary
        )
    }

    fun auditModemAndImei(): RootModemImeiReport {
        // Android 10-17 arasinda iphonesubinfo islem kodlari (1=getDeviceId, 3/4/5=getImeiForSubscriber slot 0/1)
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
            val parsed = parseServiceCallString(runCmd(q))
            val digits = parsed.filter { it.isDigit() }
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
            "ro.boot.hardware.sku",
            "ro.ril.oem.imei",
            "persist.radio.imei"
        )
        val efsCheck = runCmd("if [ -d /mnt/vendor/efs ] || [ -d /efs ]; then echo OK; else echo YOK; fi")
            .firstOrNull().orEmpty().let { if (it == "OK") "Mevcut (/efs)" else "Standart bölüm" }
        val wifiMac = runCmd("cat /sys/class/net/wlan0/address 2>/dev/null || ip link show wlan0 2>/dev/null | awk '/link\\/ether/ {print ${'$'}2}'")
            .firstOrNull()?.trim().orEmpty().ifBlank { "-" }

        val baseband = props["gsm.version.baseband"] ?: "-"
        val status = when {
            baseband == "-" || baseband.equals("unknown", true) -> TestStatus.FAIL
            imei1Valid -> TestStatus.PASS
            else -> TestStatus.WARN
        }

        val summary = buildList {
            if (imei1 != null) add("IMEI 1: ${maskOrKeep(imei1)} (${if (imei1Valid) "Luhn OK" else "Geçersiz"})")
            if (imei2 != null) add("IMEI 2: ${maskOrKeep(imei2)}")
            if (imei1 == null) add("IMEI servisi yanıt vermedi")
            if (baseband != "-") add("Modem: ${baseband.take(22)}")
        }.joinToString(", ")

        return RootModemImeiReport(
            imei1 = imei1,
            imei1Valid = imei1Valid,
            imei2 = imei2,
            imei2Valid = imei2Valid,
            baseband = baseband,
            simState = props["gsm.sim.state"] ?: "-",
            operatorAlpha = props["gsm.operator.alpha"] ?: "-",
            hardwareSku = props["ro.boot.hardware.sku"] ?: "-",
            efsStatus = efsCheck,
            wifiMac = wifiMac,
            status = status,
            summary = summary
        )
    }

    fun auditPartsAndKernelLog(): RootPartsLogReport {
        val out = runCmd(
            """
            echo "LCD_TYPE=${'$'}(cat /sys/class/lcd/panel/lcd_type 2>/dev/null | head -n 1)"
            echo "PANEL_NAME=${'$'}(cat /sys/class/lcd/panel/panel_name 2>/dev/null | head -n 1)"
            echo "MFG_DATE=${'$'}(cat /sys/class/lcd/panel/manufacture_date 2>/dev/null | head -n 1)"
            echo "OCTA_ID=${'$'}(cat /sys/class/lcd/panel/octa_id 2>/dev/null | head -n 1)"
            echo "SF_MODE=${'$'}(dumpsys SurfaceFlinger 2>/dev/null | grep -m 1 -E 'activeMode|refresh-rate|Display [0-9]' | head -c 90)"
            echo "TOUCH=${'$'}(grep -h '' /sys/class/input/input*/name 2>/dev/null | grep -iE 'touch|ts|sec_touchscreen|goodix|synaptics|ft5|novatek|himax' | head -n 1)"
            for f in /sys/class/camera/rear/rear_camtype /sys/class/camera/rear/rear2_camtype /sys/class/camera/rear/rear3_camtype /sys/class/camera/rear/rear4_camtype; do
              if [ -r "${'$'}f" ]; then echo "RCAM=${'$'}(cat "${'$'}f" 2>/dev/null)"; fi
            done
            echo "FCAM=${'$'}(cat /sys/class/camera/front/front_camtype 2>/dev/null | head -n 1)"
            echo "AUDIO=${'$'}(cat /proc/asound/cards 2>/dev/null | grep '\[' | head -n 2 | tr '\n' '; ')"
            dmesg 2>/dev/null | grep -iE 'i2c.*(err|fail|timeout)|ufs.*(err|abort|reset)|mmc.*err|thermal.*(crit|shutdown)|kernel panic|watchdog.*bark' | tail -n 8 | while IFS= read -r l; do
              echo "KERR=${'$'}l"
            done
            """.trimIndent()
        )

        val kv = mutableMapOf<String, String>()
        val rearCams = mutableListOf<String>()
        val kErrs = mutableListOf<String>()

        out.forEach { line ->
            when {
                line.startsWith("RCAM=") -> {
                    val v = line.removePrefix("RCAM=").trim()
                    if (v.isNotEmpty()) rearCams += v
                }
                line.startsWith("KERR=") -> {
                    val v = line.removePrefix("KERR=").trim()
                    if (v.isNotEmpty()) kErrs += v.take(110)
                }
                else -> {
                    val idx = line.indexOf('=')
                    if (idx > 0) {
                        val k = line.substring(0, idx).trim()
                        val v = line.substring(idx + 1).trim()
                        if (v.isNotEmpty()) kv[k] = v
                    }
                }
            }
        }

        val status = when {
            kErrs.size >= 6 -> TestStatus.WARN
            else -> TestStatus.PASS
        }

        val summary = buildList {
            kv["LCD_TYPE"]?.let { add("Panel: ${it.take(24)}") }
            if (rearCams.isNotEmpty()) add("${rearCams.size} arka sensör kimliği")
            add("Çekirdek donanım hatası: ${kErrs.size}")
        }.joinToString(", ")

        return RootPartsLogReport(
            panelType = kv["LCD_TYPE"] ?: "Standart DRM",
            panelName = kv["PANEL_NAME"] ?: "-",
            panelManufacture = kv["MFG_DATE"] ?: "-",
            panelOctaId = kv["OCTA_ID"]?.take(28) ?: "-",
            displayMode = kv["SF_MODE"] ?: "-",
            touchController = kv["TOUCH"] ?: "-",
            rearCameras = rearCams,
            frontCamera = kv["FCAM"] ?: "-",
            audioCards = kv["AUDIO"]?.trimEnd(';', ' ') ?: "-",
            kernelErrorCount = kErrs.size,
            kernelErrorSamples = kErrs,
            status = status,
            summary = summary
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
            lastUpdatedMs = System.currentTimeMillis()
        )
    }

    fun toTestResults(bundle: FullRootAuditBundle): List<TestResult> {
        val out = mutableListOf<TestResult>()
        bundle.battery?.let {
            out += TestResult(
                category = TestCategory.BATTERY,
                testName = "Derin Pil Sağlığı (Root)",
                status = it.status,
                measuredValue = it.summary
            )
        }
        bundle.security?.let {
            out += TestResult(
                category = TestCategory.ROOT_AUDIT,
                testName = "Bootloader, Knox ve Orijinallik",
                status = it.status,
                measuredValue = it.summary
            )
        }
        bundle.storage?.let {
            out += TestResult(
                category = TestCategory.STORAGE,
                testName = "UFS / Depolama Ömrü (Root)",
                status = it.status,
                measuredValue = it.summary
            )
        }
        bundle.socThermal?.let {
            out += TestResult(
                category = TestCategory.STRESS,
                testName = "SoC ve Termal Bölgeler (Root)",
                status = it.status,
                measuredValue = it.summary
            )
        }
        bundle.modemImei?.let {
            out += TestResult(
                category = TestCategory.IMEI,
                testName = "Otomatik IMEI ve Modem (Root)",
                status = it.status,
                measuredValue = it.summary
            )
        }
        bundle.partsLog?.let {
            out += TestResult(
                category = TestCategory.ROOT_AUDIT,
                testName = "Parça Kimliği ve Donanım Logu",
                status = it.status,
                measuredValue = it.summary
            )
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

    private fun normalizeTempC(raw: Long): Float = when {
        raw > 1000L -> raw / 1000f
        raw > 150L -> raw / 10f
        else -> raw.toFloat()
    }

    private fun normalizeMah(raw: Long?): Int? {
        if (raw == null || raw <= 0L) return null
        return when {
            raw > 100_000L -> (raw / 1000L).toInt()
            else -> raw.toInt()
        }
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
        return if (s.startsWith("0x")) {
            s.removePrefix("0x").toIntOrNull(16)
        } else {
            s.toIntOrNull() ?: s.toIntOrNull(16)
        }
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

    /**
     * `service call iphonesubinfo` ciktisindaki tirnak ici ASCII karakterleri birlestirip
     * UTF-16LE nokta dolgularini temizler.
     */
    private fun parseServiceCallString(lines: List<String>): String {
        val sb = StringBuilder()
        val regex = Regex("'([^']*)'")
        for (line in lines) {
            regex.findAll(line).forEach { m ->
                sb.append(m.groupValues[1])
            }
        }
        return sb.toString().replace(".", "").trim()
    }

    private fun maskOrKeep(imei: String): String {
        return if (imei.length == 15) "${imei.take(6)}...${imei.takeLast(4)}" else imei
    }
}
