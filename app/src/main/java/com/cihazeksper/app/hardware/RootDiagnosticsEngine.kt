package com.cihazeksper.app.hardware

import com.cihazeksper.app.data.model.TestCategory
import com.cihazeksper.app.data.model.TestResult
import com.cihazeksper.app.data.model.TestStatus
import com.topjohnwu.superuser.Shell
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class RootSection(val title: String) {
    BATTERY("Pil Döngüsü ve Ömür"),
    SECURITY("Knox ve Bootloader"),
    STORAGE("UFS / NAND Ömrü"),
    SOC_THERMAL("SoC ve Termal Bölgeler"),
    MODEM_IMEI("IMEI 1/2 ve Modem"),
    PARTS_LOG("Panel, Kamera ve Log"),
    POWER_DRAIN("Güç ve Wakelock"),
    MEMORY_CRASH("LPDDR ve Panic Log"),
    RF_CHIPS("RF Çipler"),
    CALIBRATION_MECH("Konnektör ve Mekanik"),
    USB_LIQUID("USB-C ve Sıvı Algılama"),
    SYSTEM_SLOTS("Sistem ve Modüller"),
    CHARGER_PMIC("Şarj Devresi ve PMIC"),
    DISPLAY_DEEP("Ekran Kalibrasyonu ve HDR"),
    CAMERA_ISP("Kamera ISP, OIS ve Flaş"),
    CELLULAR_DEEP("5G NR, VoLTE ve eSIM"),
    DRM_KEYSTORE("DRM, Keybox ve TEE"),
    AUDIO_CODEC("Ses Codec, DAC ve Haptik")
}

data class RootStatusInfo(
    val checked: Boolean = false,
    val isRootGranted: Boolean = false,
    val suVersion: String = "-",
    val identity: String = "-",
    val message: String = "Root denetlenmedi"
)

data class RootQuickTelemetry(
    val batteryCycle: String = "-",
    val batterySohPct: String = "-",
    val ufsWear: String = "-",
    val securitySummary: String = "-",
    val cpuPeakTempC: String = "-",
    val gpuLiveMhz: String = "-"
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

data class RootUsbLiquidReport(
    val waterDetected: Boolean,
    val waterStatusText: String,
    val ccicChip: String,
    val pdRevision: String,
    val dataRole: String,
    val powerRole: String,
    val ccPinStatus: String,
    val usbType: String,
    val usbVoltageMv: Int?,
    val usbMaxCurrentMa: Int?,
    val ovpShutdownFlag: String,
    val status: TestStatus,
    val summary: String,
    val diagnosisTitle: String,
    val diagnosisDetail: String
)

data class RootSystemSlotsReport(
    val activeSlot: String,
    val cryptoState: String,
    val cryptoType: String,
    val verityMode: String,
    val installedModules: List<String>,
    val ampTempOverCount: Int,
    val ampExcursionOverCount: Int,
    val ampLiveTemp: String,
    val status: TestStatus,
    val summary: String,
    val diagnosisTitle: String,
    val diagnosisDetail: String
)

data class RootChargerPmicReport(
    val usbOnline: Boolean,
    val usbType: String,
    val pdActive: String,
    val inputCurrentLimitMa: Int?,
    val maxVoltageMv: Int?,
    val maxCurrentMa: Int?,
    val constantChargeCurrentMa: Int?,
    val wirelessOnline: Boolean,
    val wirelessVoltageMv: Int?,
    val wirelessCurrentMa: Int?,
    val wirelessMode: String,
    val batteryResistanceMohm: String,
    val chargeStatus: String,
    val miscEvent: String,
    val status: TestStatus,
    val summary: String,
    val diagnosisTitle: String,
    val diagnosisDetail: String
)

data class RootDisplayDeepReport(
    val displayCount: Int,
    val activeResolution: String,
    val supportedRefreshRates: String,
    val hdrCapabilities: String,
    val wideColorGamut: String,
    val backlightCurrentMax: String,
    val hbmMode: String,
    val colorMode: String,
    val aodState: String,
    val mdnieMode: String,
    val status: TestStatus,
    val summary: String,
    val diagnosisTitle: String,
    val diagnosisDetail: String
)

data class RootCameraIspReport(
    val halService: String,
    val cameraDeviceCount: Int,
    val activeClients: Int,
    val oisFirmware: String,
    val oisStatus: String,
    val rearCamFirmware: String,
    val frontCamFirmware: String,
    val flashDriver: String,
    val concurrentSupport: String,
    val status: TestStatus,
    val summary: String,
    val diagnosisTitle: String,
    val diagnosisDetail: String
)

data class RootCellularDeepReport(
    val nrState: String,
    val rsrpDbm: String,
    val rsrqDb: String,
    val sinrDb: String,
    val cellBandwidth: String,
    val volteStatus: String,
    val vowifiStatus: String,
    val simSlotCount: String,
    val esimSupported: String,
    val esimActiveProfiles: String,
    val operatorMccMnc: String,
    val status: TestStatus,
    val summary: String,
    val diagnosisTitle: String,
    val diagnosisDetail: String
)

data class RootDrmKeystoreReport(
    val widevineLevel: String,
    val widevineVersion: String,
    val widevineSystemId: String,
    val playReadyStatus: String,
    val keymintVersion: String,
    val strongBoxPresent: String,
    val teeProvider: String,
    val vbmetaDigest: String,
    val oemUnlockAllowed: String,
    val status: TestStatus,
    val summary: String,
    val diagnosisTitle: String,
    val diagnosisDetail: String
)

data class RootAudioCodecReport(
    val primarySampleRate: String,
    val primaryFormat: String,
    val spatialDolbySupport: String,
    val btActiveCodec: String,
    val btSupportedCodecs: String,
    val alsaPcmCount: Int,
    val alsaPcmPreview: String,
    val hapticDriver: String,
    val hapticResonantHz: String,
    val hapticMotorType: String,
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
    val usbLiquid: RootUsbLiquidReport? = null,
    val systemSlots: RootSystemSlotsReport? = null,
    val chargerPmic: RootChargerPmicReport? = null,
    val displayDeep: RootDisplayDeepReport? = null,
    val cameraIsp: RootCameraIspReport? = null,
    val cellularDeep: RootCellularDeepReport? = null,
    val drmKeystore: RootDrmKeystoreReport? = null,
    val audioCodec: RootAudioCodecReport? = null
) {
    val hasAnyResult: Boolean
        get() = battery != null || security != null || storage != null || socThermal != null ||
            modemImei != null || partsLog != null || powerDrain != null || memoryCrash != null ||
            rfChips != null || calibrationMech != null || usbLiquid != null || systemSlots != null ||
            chargerPmic != null || displayDeep != null || cameraIsp != null || cellularDeep != null ||
            drmKeystore != null || audioCodec != null

    fun clearResults(): FullRootAuditBundle = copy(
        battery = null,
        security = null,
        storage = null,
        socThermal = null,
        modemImei = null,
        partsLog = null,
        powerDrain = null,
        memoryCrash = null,
        rfChips = null,
        calibrationMech = null,
        usbLiquid = null,
        systemSlots = null,
        chargerPmic = null,
        displayDeep = null,
        cameraIsp = null,
        cellularDeep = null,
        drmKeystore = null,
        audioCodec = null
    )

    fun statusOf(section: RootSection): TestStatus? = when (section) {
        RootSection.BATTERY -> battery?.status
        RootSection.SECURITY -> security?.status
        RootSection.STORAGE -> storage?.status
        RootSection.SOC_THERMAL -> socThermal?.status
        RootSection.MODEM_IMEI -> modemImei?.status
        RootSection.PARTS_LOG -> partsLog?.status
        RootSection.POWER_DRAIN -> powerDrain?.status
        RootSection.MEMORY_CRASH -> memoryCrash?.status
        RootSection.RF_CHIPS -> rfChips?.status
        RootSection.CALIBRATION_MECH -> calibrationMech?.status
        RootSection.USB_LIQUID -> usbLiquid?.status
        RootSection.SYSTEM_SLOTS -> systemSlots?.status
        RootSection.CHARGER_PMIC -> chargerPmic?.status
        RootSection.DISPLAY_DEEP -> displayDeep?.status
        RootSection.CAMERA_ISP -> cameraIsp?.status
        RootSection.CELLULAR_DEEP -> cellularDeep?.status
        RootSection.DRM_KEYSTORE -> drmKeystore?.status
        RootSection.AUDIO_CODEC -> audioCodec?.status
    }
}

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
                    message = "Root yetkisi verilmedi. KernelSU, Magisk veya APatch içinden izin verin."
                )
            } else {
                val idOut = runCmd("id").firstOrNull().orEmpty().ifBlank { "uid=0" }
                val suVer = runCmd("su -v 2>/dev/null || su -V 2>/dev/null").firstOrNull().orEmpty().ifBlank {
                    when {
                        idOut.contains("ksu", ignoreCase = true) -> "KernelSU"
                        idOut.contains("magisk", ignoreCase = true) -> "Magisk"
                        else -> "su"
                    }
                }
                RootStatusInfo(
                    checked = true,
                    isRootGranted = true,
                    suVersion = suVer,
                    identity = idOut.take(72),
                    message = "Root aktif: $suVer"
                )
            }
        }.getOrElse { ex ->
            RootStatusInfo(
                checked = true,
                isRootGranted = false,
                suVersion = "-",
                identity = "-",
                message = "Root başlatılamadı: ${ex.localizedMessage ?: "su bulunamadı"}"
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
            knox == "0" && vboot == "green" -> "Knox 0x0"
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

    fun runSingleSection(
        section: RootSection,
        current: FullRootAuditBundle
    ): Pair<FullRootAuditBundle, TestResult?> {
        val status = if (current.status.isRootGranted && isRootReady()) {
            current.status
        } else {
            probeRootAccess(forceReconnect = false)
        }
        if (!status.isRootGranted) {
            return current.copy(status = status) to null
        }
        val base = current.copy(status = status)

        return when (section) {
            RootSection.BATTERY -> {
                val r = auditBattery()
                base.copy(battery = r) to TestResult(category = TestCategory.BATTERY, testName = section.title, status = r.status, measuredValue = r.summary)
            }
            RootSection.SECURITY -> {
                val r = auditSecurity()
                base.copy(security = r) to TestResult(category = TestCategory.ROOT_AUDIT, testName = section.title, status = r.status, measuredValue = r.summary)
            }
            RootSection.STORAGE -> {
                val r = auditStorage()
                base.copy(storage = r) to TestResult(category = TestCategory.STORAGE, testName = section.title, status = r.status, measuredValue = r.summary)
            }
            RootSection.SOC_THERMAL -> {
                val r = auditSocThermal()
                base.copy(socThermal = r) to TestResult(category = TestCategory.STRESS, testName = section.title, status = r.status, measuredValue = r.summary)
            }
            RootSection.MODEM_IMEI -> {
                val r = auditModemAndImei()
                base.copy(modemImei = r) to TestResult(category = TestCategory.IMEI, testName = section.title, status = r.status, measuredValue = r.summary)
            }
            RootSection.PARTS_LOG -> {
                val r = auditPartsAndKernelLog()
                base.copy(partsLog = r) to TestResult(category = TestCategory.ROOT_AUDIT, testName = section.title, status = r.status, measuredValue = r.summary)
            }
            RootSection.POWER_DRAIN -> {
                val r = auditPowerDrain()
                base.copy(powerDrain = r) to TestResult(category = TestCategory.BATTERY, testName = section.title, status = r.status, measuredValue = r.summary)
            }
            RootSection.MEMORY_CRASH -> {
                val r = auditMemoryAndCrashes()
                base.copy(memoryCrash = r) to TestResult(category = TestCategory.ROOT_AUDIT, testName = section.title, status = r.status, measuredValue = r.summary)
            }
            RootSection.RF_CHIPS -> {
                val r = auditRfChips()
                base.copy(rfChips = r) to TestResult(category = TestCategory.CONNECTIVITY, testName = section.title, status = r.status, measuredValue = r.summary)
            }
            RootSection.CALIBRATION_MECH -> {
                val r = auditCalibrationAndMechanics()
                base.copy(calibrationMech = r) to TestResult(category = TestCategory.ROOT_AUDIT, testName = section.title, status = r.status, measuredValue = r.summary)
            }
            RootSection.USB_LIQUID -> {
                val r = auditUsbLiquid()
                base.copy(usbLiquid = r) to TestResult(category = TestCategory.BATTERY, testName = section.title, status = r.status, measuredValue = r.summary)
            }
            RootSection.SYSTEM_SLOTS -> {
                val r = auditSystemSlots()
                base.copy(systemSlots = r) to TestResult(category = TestCategory.ROOT_AUDIT, testName = section.title, status = r.status, measuredValue = r.summary)
            }
            RootSection.CHARGER_PMIC -> {
                val r = auditChargerPmic()
                base.copy(chargerPmic = r) to TestResult(category = TestCategory.BATTERY, testName = section.title, status = r.status, measuredValue = r.summary)
            }
            RootSection.DISPLAY_DEEP -> {
                val r = auditDisplayDeep()
                base.copy(displayDeep = r) to TestResult(category = TestCategory.SCREEN, testName = section.title, status = r.status, measuredValue = r.summary)
            }
            RootSection.CAMERA_ISP -> {
                val r = auditCameraIsp()
                base.copy(cameraIsp = r) to TestResult(category = TestCategory.CAMERA, testName = section.title, status = r.status, measuredValue = r.summary)
            }
            RootSection.CELLULAR_DEEP -> {
                val r = auditCellularDeep()
                base.copy(cellularDeep = r) to TestResult(category = TestCategory.CONNECTIVITY, testName = section.title, status = r.status, measuredValue = r.summary)
            }
            RootSection.DRM_KEYSTORE -> {
                val r = auditDrmKeystore()
                base.copy(drmKeystore = r) to TestResult(category = TestCategory.ROOT_AUDIT, testName = section.title, status = r.status, measuredValue = r.summary)
            }
            RootSection.AUDIO_CODEC -> {
                val r = auditAudioCodec()
                base.copy(audioCodec = r) to TestResult(category = TestCategory.AUDIO, testName = section.title, status = r.status, measuredValue = r.summary)
            }
        }
    }

    // 1) PIL DONGUSU VE OMUR
    fun auditBattery(): RootBatteryReport {
        val out = runCmd(
            """
            B=/sys/class/power_supply/battery
            for k in battery_cycle cycle_count fg_cycle fg_sub_cycle fg_asoc fg_main_asoc fg_sub_asoc batt_soh batt_full_capacity charge_full charge_full_design fg_fullcapnom batt_main_fullcaprep batt_sub_fullcaprep charger_ic_name charging_type hv_charger_status hv_wc_charger_status wc_ic_chip_id wpc_qi_ver cisd_wire_count usb_temp chg_temp siop_level batt_inbat_voltage_ocv batt_voltage_now voltage_now; do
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
            if (kv["hv_charger_status"] == "1") add("Hızlı Şarj")
            if (kv["hv_wc_charger_status"] == "1") add("Hızlı Kablosuz")
            cable["PD_HIGH"]?.toIntOrNull()?.takeIf { it > 0 }?.let { add("PD: $it kez") }
            kv["wpc_qi_ver"]?.takeIf { it.isNotBlank() && it != "0" }?.let { add("Qi v$it") }
        }.joinToString(", ").ifBlank { "Standart" }

        val usbT = kv["usb_temp"]?.toLongOrNull()?.let { normalizeTempC(it) }
        val chgT = kv["chg_temp"]?.toLongOrNull()?.let { normalizeTempC(it) }

        val reasons = mutableListOf<String>()
        if (soh != null && soh < 75) reasons += "Pil kapasitesi %$soh düzeyinde."
        else if (soh != null && soh < 85) reasons += "Pil kapasitesi %$soh düzeyine gerilemiş."
        if (cycle != null && cycle >= 800) reasons += "Şarj döngüsü yüksek: $cycle."
        else if (cycle != null && cycle >= 500) reasons += "Şarj döngüsü orta-yüksek: $cycle."
        if (swellTotal > 0) reasons += "$swellTotal şişme koruma kaydı var."
        if (usbOverheat > 0) reasons += "USB aşırı ısınma: $usbOverheat kez."
        if (ovpTotal > 0) reasons += "OVP koruması: $ovpTotal kez."

        val status = when {
            (soh != null && soh < 75) || (cycle != null && cycle >= 800) || swellTotal >= 5 -> TestStatus.FAIL
            reasons.isNotEmpty() -> TestStatus.WARN
            soh != null || cycle != null || fullMah != null -> TestStatus.PASS
            else -> TestStatus.WARN
        }

        val diagTitle = when (status) {
            TestStatus.PASS -> "Pil sağlıklı"
            TestStatus.WARN -> "Pil uyarısı"
            else -> "Pil değişimi gerekir"
        }
        val diagDetail = if (reasons.isEmpty()) {
            val maxStr = maxBatLifeC?.let { String.format(Locale.US, " Tepe sıcaklık %.1f C, şişme kaydı yok.", it) }.orEmpty()
            "Kapasite %${soh ?: "-"}, döngü ${cycle ?: "-"}.$maxStr"
        } else {
            reasons.joinToString(" ")
        }

        val summary = buildList {
            soh?.let { add("SOH %$it") }
            cycle?.let { add("$it döngü") }
            if (capNom != null && designMah != null) add("$capNom/$designMah mAh")
        }.joinToString(", ").ifBlank { "Pil verisi sınırlı" }

        val extras = buildList {
            kv["batt_main_fullcaprep"]?.let { add("Ana Hücre" to "$it mAh") }
            kv["batt_sub_fullcaprep"]?.let { add("Alt Hücre" to "$it mAh") }
            kv["batt_full_capacity"]?.let { add("Kapasite Skoru" to "%$it") }
            cisd["AICL_CNT"]?.toIntOrNull()?.let { add("AICL Sayacı" to "$it kez") }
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
            status = status,
            summary = summary,
            diagnosisTitle = diagTitle,
            diagnosisDetail = diagDetail,
            extras = extras
        )
    }

    // 2) KNOX VE BOOTLOADER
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
        val suVer = kv["SUVER"].orEmpty().ifBlank { "su" }
        val vboot = props["ro.boot.verifiedbootstate"] ?: "-"
        val lockedRaw = props["ro.boot.flash.locked"]
        val lockedText = when (lockedRaw) {
            "1" -> "Kilitli"
            "0" -> "Açık"
            else -> lockedRaw ?: "-"
        }
        val vbmeta = props["ro.boot.vbmeta.device_state"] ?: "-"
        val knoxRaw = props["ro.boot.warranty_bit"]
        val knoxText = when (knoxRaw) {
            "0" -> "0x0"
            "1" -> "0x1"
            else -> knoxRaw ?: "Yok"
        }

        val pcbRev = apMap["HW_REV"]?.let { "Rev $it" } ?: props["ro.boot.hardware.revision"] ?: "-"
        val firstApi = props["ro.product.first_api_level"]?.let { "API $it" } ?: "-"
        val widevine = if (props["drm.service.enabled"] == "true") "Aktif" else "-"

        val alerts = mutableListOf<String>()
        if (knoxRaw == "1") alerts += "Knox 0x1 tetiklenmiş."
        if (lockedRaw == "0") alerts += "Bootloader kilidi açık."
        if (vboot.equals("orange", true) || vboot.equals("red", true)) alerts += "Verified Boot: $vboot."
        if (selinux.equals("Permissive", true)) alerts += "SELinux Permissive."

        val status = if (alerts.isEmpty()) TestStatus.PASS else TestStatus.WARN
        val diagTitle = if (alerts.isEmpty()) "Bütünlük normal" else "Bootloader / Knox değişikliği"
        val diagDetail = if (alerts.isEmpty()) {
            "AVB $vboot, bootloader kilitli, SELinux $selinux, Knox $knoxText."
        } else {
            alerts.joinToString(" ")
        }

        val summary = buildList {
            add("AVB $vboot")
            add("Bootloader $lockedText")
            if (knoxRaw != null) add("Knox 0x$knoxRaw")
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

    // 3) UFS / NAND OMRU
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
            echo "DF=${'$'}(df -h /data 2>/dev/null | tail -n 1 | awk '{print ${'$'}3 \" / \" ${'$'}2 \" \" ${'$'}5}')"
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

        val ltaText = decodeUfsLifeTimeShort(ltaRaw)
        val ltbText = decodeUfsLifeTimeShort(ltbRaw)
        val eolText = when (eolCode) {
            1 -> "Normal"
            2 -> "Uyarı, %80 blok dolu"
            3 -> "Kritik"
            else -> kv["EOL"] ?: "-"
        }

        val ioErr = parseHexOrInt(kv["IOERR"]) ?: 0
        val ioTmo = parseHexOrInt(kv["IOTMO"]) ?: 0
        val activeSched = Regex("\\[([^]]+)]").find(kv["SCHED"].orEmpty())?.groupValues?.getOrNull(1)
            ?: kv["SCHED"]?.trim()?.ifBlank { "-" } ?: "-"

        val issues = mutableListOf<String>()
        if (eolCode == 3) issues += "EOL kritik."
        else if (eolCode == 2) issues += "Yedek blokların %80'i dolmuş."
        if (ltaCode != null && ltaCode >= 9) issues += "NAND A aşınması %80 üstü."
        else if (ltaCode != null && ltaCode >= 6) issues += "NAND A aşınması $ltaText."
        if (ltbCode != null && ltbCode >= 9) issues += "NAND B aşınması %80 üstü."
        if (ioTmo >= 2) issues += "$ioTmo I/O zaman aşımı."
        if (ioErr >= 20) issues += "Yüksek SCSI hata sayacı: $ioErr."

        val status = when {
            eolCode == 3 || (ltaCode != null && ltaCode >= 9) || (ltbCode != null && ltbCode >= 9) || ioErr >= 100 || ioTmo >= 5 -> TestStatus.FAIL
            issues.isNotEmpty() -> TestStatus.WARN
            ltaCode != null || vendorModel != "-" -> TestStatus.PASS
            else -> TestStatus.WARN
        }

        val diagTitle = when (status) {
            TestStatus.PASS -> "Depolama çipi sağlıklı"
            TestStatus.WARN -> "Depolama uyarısı"
            else -> "Kritik NAND hatası"
        }
        val diagDetail = if (issues.isEmpty()) {
            "$vendorModel, aşınma $ltaText, EOL $eolText."
        } else {
            issues.joinToString(" ")
        }

        val specStr = decodeUfsSpecVersion(kv["SPEC"])
        val summary = buildList {
            add(if (specStr != "-") specStr else type)
            if (ltaCode != null) add("Aşınma $ltaText")
            if (eolCode != null) add("EOL $eolText")
        }.joinToString(", ")

        return RootStorageReport(
            storageType = type,
            vendorModel = vendorModel,
            firmwareRev = kv["SCSI_REV"] ?: "-",
            specVersion = specStr,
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

    // 4) SOC VE TERMAL BOLGELER
    fun auditSocThermal(): RootSocThermalReport {
        val out = runCmd(
            """
            echo "KERNEL=${'$'}(uname -r)"
            echo "SOC_MFG=${'$'}(getprop ro.soc.manufacturer)"
            echo "SOC_MOD=${'$'}(getprop ro.soc.model)"
            echo "SOC_FAM=${'$'}(cat /sys/devices/soc0/family 2>/dev/null)"
            echo "SOC_MACH=${'$'}(cat /sys/devices/soc0/machine 2>/dev/null)"
            echo "SOC_REV=${'$'}(cat /sys/devices/soc0/revision 2>/dev/null)"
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
            kv["SOC_MACH"]?.takeIf { it.isNotBlank() },
            kv["SOC_REV"]?.takeIf { it.isNotBlank() }?.let { "Rev $it" }
        ).distinct().joinToString(" ").ifBlank { "-" }

        val groupedCpus = rawCpus.groupBy { it.maxKhz }
        val clusters = groupedCpus.entries.sortedBy { it.key }.mapIndexed { idx, (maxKhz, list) ->
            val ids = list.map { it.id }.sorted()
            val range = if (ids.size == 1) "CPU ${ids.first()}" else "CPU ${ids.first()}-${ids.last()}"
            val avgCurMhz = (list.map { it.curKhz }.average() / 1000.0).roundToInt()
            val label = when {
                groupedCpus.size == 1 -> "Çekirdekler"
                idx == 0 -> "Verimlilik"
                idx == groupedCpus.size - 1 -> "Performans"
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

        val peakAny = listOfNotNull(cpuPeak, gpuPeak).maxOrNull() ?: 0f
        val status = when {
            peakAny >= 85f -> TestStatus.FAIL
            peakAny >= 72f || mitigations.size >= 3 -> TestStatus.WARN
            zones.isNotEmpty() || clusters.isNotEmpty() -> TestStatus.PASS
            else -> TestStatus.WARN
        }
        val diagTitle = when (status) {
            TestStatus.PASS -> "Sıcaklık ve frekans normal"
            TestStatus.WARN -> "Yüksek sıcaklık veya kısma"
            else -> "Kritik SoC ısınması"
        }
        val diagDetail = when {
            peakAny >= 85f -> String.format(Locale.US, "Tepe sıcaklık %.1f C, termal sınır aşıldı.", peakAny)
            mitigations.isNotEmpty() -> "${mitigations.size} termal kısma kuralı aktif."
            else -> String.format(Locale.US, "${zones.size} sensör normal, CPU tepe %.1f C, aktif kısma yok.", cpuPeak ?: 0f)
        }

        val summary = buildList {
            cpuPeak?.let { add(String.format(Locale.US, "CPU %.1f C", it)) }
            gpuPeak?.let { add(String.format(Locale.US, "GPU %.1f C", it)) }
            if (mitigations.isNotEmpty()) add("${mitigations.size} kısma") else add("Kısma yok")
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
            zramSummary = parseZramSummary(kv["ZRAM"].orEmpty()),
            status = status,
            summary = summary,
            diagnosisTitle = diagTitle,
            diagnosisDetail = diagDetail
        )
    }

    // 5) IMEI 1/2 VE MODEM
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

        val props = readProps("gsm.version.baseband", "gsm.sim.state", "gsm.operator.alpha", "ro.boot.hardware.sku")
        val extra = runCmd(
            """
            if [ -d /mnt/vendor/efs ] || [ -d /efs ]; then echo "EFS=Mevcut"; else echo "EFS=Standart"; fi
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
        val radioTech = listOfNotNull(regState.takeIf { it != "-" }, dataTech ?: voiceTech).joinToString(", ").ifBlank { "-" }

        val rsrp = Regex("rsrp=(-?\\d+)").find(sig)?.groupValues?.getOrNull(1)?.takeIf { it != "2147483647" }
        val rsrq = Regex("rsrq=(-?\\d+)").find(sig)?.groupValues?.getOrNull(1)?.takeIf { it != "2147483647" }
        val level = Regex("level=(\\d)").find(sig)?.groupValues?.getOrNull(1)
        val signalDetail = buildList {
            rsrp?.let { add("RSRP $it dBm") }
            rsrq?.let { add("RSRQ $it dB") }
            level?.let { add("Seviye $it/4") }
        }.joinToString(", ").ifBlank { "-" }

        val baseband = props["gsm.version.baseband"] ?: "-"
        val status = when {
            baseband == "-" || baseband.equals("unknown", true) -> TestStatus.FAIL
            imei1Valid -> TestStatus.PASS
            else -> TestStatus.WARN
        }
        val diagTitle = when (status) {
            TestStatus.PASS -> "IMEI ve modem doğrulandı"
            TestStatus.WARN -> "IMEI okunamadı"
            else -> "Baz bant hatası"
        }
        val diagDetail = when (status) {
            TestStatus.PASS -> "${if (imei2 != null) "2 IMEI" else "1 IMEI"} Luhn doğrulamasından geçti, baz bant aktif."
            TestStatus.WARN -> "Baz bant sağlam, iphonesubinfo IMEI döndürmedi."
            else -> "Baz bant sürümü okunamadı."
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

    // 6) PANEL, KAMERA VE HATA LOGU
    fun auditPartsAndKernelLog(): RootPartsLogReport {
        val out = runCmd(
            """
            echo "LCD_TYPE=${'$'}(cat /sys/class/lcd/panel/lcd_type 2>/dev/null | head -n 1)"
            echo "PANEL_NAME=${'$'}(cat /sys/class/lcd/panel/panel_name 2>/dev/null | head -n 1)"
            echo "MFG_DATE=${'$'}(cat /sys/class/lcd/panel/manufacture_date 2>/dev/null | head -n 1)"
            echo "OCTA_ID=${'$'}(cat /sys/class/lcd/panel/octa_id 2>/dev/null | head -n 1)"
            echo "AGING=${'$'}(cat /sys/class/lcd/panel/panel_aging 2>/dev/null | head -n 1)"
            echo "VRR=${'$'}(cat /sys/class/lcd/panel/vrr 2>/dev/null | head -n 1)"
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
            0 -> "0, yanık yok"
            null -> "-"
            else -> "Seviye $agingVal"
        }
        val vrrParts = kv["VRR"].orEmpty().trim().split(Regex("\\s+"))
        val vrrText = if (vrrParts.size >= 2) "${vrrParts[1]} - ${vrrParts[0]} Hz" else kv["VRR"]?.ifBlank { "-" } ?: "-"

        val status = when {
            kErrs.size >= 5 -> TestStatus.FAIL
            kErrs.isNotEmpty() -> TestStatus.WARN
            else -> TestStatus.PASS
        }
        val diagTitle = when (status) {
            TestStatus.PASS -> "Donanım hatası yok"
            TestStatus.WARN -> "${kErrs.size} çekirdek hatası"
            else -> "Çoklu donanım hatası"
        }
        val diagDetail = if (kErrs.isEmpty()) {
            "Panel ve kamera kimlikleri okundu, çekirdekte I2C/UFS/termal hata kaydı yok."
        } else {
            "Çekirdek logunda ${kErrs.size} donanım hatası yakalandı."
        }

        val summary = buildList {
            kv["LCD_TYPE"]?.takeIf { it.isNotBlank() }?.let { add(it) }
            if (rearCams.isNotEmpty()) add("${rearCams.size} arka kamera")
            add("${kErrs.size} hata")
        }.joinToString(", ")

        return RootPartsLogReport(
            panelType = kv["LCD_TYPE"]?.ifBlank { "DRM" } ?: "DRM",
            panelName = kv["PANEL_NAME"]?.ifBlank { "-" } ?: "-",
            panelManufacture = cleanMfg,
            panelOctaId = kv["OCTA_ID"]?.take(28)?.ifBlank { "-" } ?: "-",
            panelAging = agingText,
            panelVrr = vrrText,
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

    // 7) GUC VE WAKELOCK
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
            if (line.startsWith("WL=")) wakeLocks += line.removePrefix("WL=").trim().take(85)
            else {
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
        if (sag != null && sag >= 250) issues += "Yüksek voltaj düşümü: $sag mV."
        if (siop != null && siop < 50) issues += "SIOP güç limiti %$siop."

        val status = if (issues.isEmpty()) TestStatus.PASS else TestStatus.WARN
        val diagTitle = if (issues.isEmpty()) "Güç akışı normal" else "Güç uyarısı"
        val diagDetail = if (issues.isEmpty()) {
            "OCV/yük farkı ${sag ?: 0} mV, aktif wakelock ${wakeLocks.size}."
        } else {
            issues.joinToString(" ")
        }

        val summary = buildList {
            curNow?.let { add("$it mA") }
            powerW?.let { add(String.format(Locale.US, "%.2f W", it)) }
            sag?.let { add("Düşüm $it mV") }
        }.joinToString(", ").ifBlank { "Güç okundu" }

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

    // 8) LPDDR VE PANIC LOG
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
            "SEC" -> "Samsung"
            "HYX" -> "SK Hynix"
            "MIC" -> "Micron"
            else -> ddrMap["DDRV"] ?: "LPDDR"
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
            TestStatus.PASS -> "Kernel panic yok"
            TestStatus.WARN -> "$pstore kernel panic kaydı"
            else -> "Tekrarlayan kernel panic"
        }
        val diagDetail = if (pstore == 0) {
            "pstore temiz, çekirdek çökmesi yok. Kullanılabilir RAM: $memAvailMb MB."
        } else {
            "pstore içinde $pstore çekirdek çökme kaydı bulundu."
        }

        val summary = "$memAvailMb/$memTotalMb MB boş, Panic $pstore"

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

    // 9) RF CIPLER
    fun auditRfChips(): RootRfChipsReport {
        val out = runCmd(
            """
            echo "WIFI_IF=${'$'}(ls /sys/class/net 2>/dev/null | grep -E '^wlan' | tr '\n' ' ')"
            echo "WIFI_MAC=${'$'}(cat /sys/class/net/wlan0/address 2>/dev/null)"
            echo "WIFI_INFO=${'$'}(dumpsys wifi 2>/dev/null | grep -m 1 'mWifiInfo ' | head -c 220)"
            echo "WIFI_STD=${'$'}(dumpsys wifi 2>/dev/null | grep -m 1 -iE 'Wi-Fi standard|Supported standards|6GHz' | head -c 120)"
            echo "BT_EN=${'$'}(dumpsys bluetooth_manager 2>/dev/null | grep -m 1 'enabled:' | tr -d ' ')"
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
        }.joinToString(", ").ifBlank { "Bağlı değil" }

        val wifiIf = kv["WIFI_IF"]?.trim()?.ifBlank { "-" } ?: "-"
        val btStatus = when {
            kv["BT_EN"]?.contains("true", true) == true -> "Aktif"
            kv["BT_EN"]?.contains("false", true) == true -> "Kapalı"
            else -> "Yok"
        }

        val hasAnyRf = wifiIf != "-" || kv["BT_EN"] != null || kv["NFC_ST"] != null
        val status = if (wifiIf != "-") TestStatus.PASS else if (hasAnyRf) TestStatus.WARN else TestStatus.FAIL
        return RootRfChipsReport(
            wifiInterface = wifiIf,
            wifiLinkDetail = wifiLink,
            wifiStandards = kv["WIFI_STD"]?.ifBlank { "2.4 / 5 / 6 GHz" } ?: "2.4 / 5 / 6 GHz",
            wifiMac = kv["WIFI_MAC"]?.ifBlank { "-" } ?: "-",
            btStatus = btStatus,
            btAudioSupport = kv["BT_AUDIO"]?.trimEnd(';', ' ')?.ifBlank { "A2DP / BLE" } ?: "A2DP / BLE",
            nfcChipStatus = kv["NFC_ST"]?.ifBlank { "-" } ?: "-",
            gnssProviderDetail = kv["GNSS"]?.ifBlank { "-" } ?: "-",
            status = status,
            summary = "Wi-Fi $wifiLink, BT $btStatus",
            diagnosisTitle = if (status == TestStatus.PASS) "RF arayüzleri aktif" else "Wi-Fi arayüzü bulunamadı",
            diagnosisDetail = if (status == TestStatus.PASS) {
                "Wi-Fi $wifiIf, Bluetooth $btStatus."
            } else {
                "wlan arayüzü tespit edilemedi, RF sürücüsünü kontrol edin."
            }
        )
    }

    // 10) KONNEKTOR VE MEKANIK
    fun auditCalibrationAndMechanics(): RootCalibrationMechReport {
        val out = runCmd(
            """
            echo "FP_VENDOR=${'$'}(cat /sys/class/fingerprint/fingerprint/vendor 2>/dev/null)"
            echo "FP_NAME=${'$'}(cat /sys/class/fingerprint/fingerprint/name 2>/dev/null)"
            echo "FP_TYPE=${'$'}(cat /sys/class/fingerprint/fingerprint/type_check 2>/dev/null)"
            echo "FP_RESET=${'$'}(cat /sys/class/fingerprint/fingerprint/resetcnt 2>/dev/null)"
            echo "CONN_CNT=${'$'}(cat /sys/class/sec/sec_detect_conn/connector_count 2>/dev/null)"
            echo "CONN_DISC=${'$'}(cat /sys/class/sec/sec_detect_conn/connector_disconnected_count 2>/dev/null)"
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
        ).joinToString(" ").ifBlank { "Standart HAL" }

        val fpType = when (kv["FP_TYPE"]) {
            "2" -> "Optik / Kapasitif"
            "6" -> "Ultrasonik / Kapasitif"
            else -> kv["FP_TYPE"]?.ifBlank { "-" } ?: "-"
        }
        val fpResets = kv["FP_RESET"]?.toIntOrNull() ?: 0
        val connTotal = kv["CONN_CNT"]?.toIntOrNull()
        val connDisc = kv["CONN_DISC"]?.toIntOrNull()
        val hallRaw = kv["HALL_CNT"].orEmpty()
        val hallClean = Regex("\"FCNT\"\\s*:\\s*\"(\\d+)\"").find(hallRaw)?.groupValues?.getOrNull(1)
            ?: hallRaw.ifBlank { "-" }
        val flipState = when (kv["FLIP_ST"]) {
            "0" -> "Açık"
            "1" -> "Kapalı"
            else -> kv["FLIP_ST"]?.ifBlank { "-" } ?: "-"
        }
        val senCount = kv["SEN_CNT"]?.toIntOrNull() ?: 0
        val senPreview = kv["SEN_LIST"]?.trimEnd(',', ' ')?.take(120)?.ifBlank { "-" } ?: "-"
        val camCal = kv["CAM_CAL"]?.ifBlank { "Normal" } ?: "Normal"

        val alerts = mutableListOf<String>()
        if (connDisc != null && connDisc > 0) alerts += "$connDisc iç konnektör kopuk."
        if (fpResets >= 10) alerts += "Parmak izi IC $fpResets kez sıfırlanmış."

        val status = when {
            connDisc != null && connDisc > 0 -> TestStatus.FAIL
            alerts.isNotEmpty() -> TestStatus.WARN
            else -> TestStatus.PASS
        }
        val diagTitle = when (status) {
            TestStatus.PASS -> "Konnektör ve sensörler sağlam"
            TestStatus.WARN -> "Sensör uyarısı"
            else -> "Konnektör kopukluğu"
        }
        val diagDetail = if (alerts.isEmpty()) {
            val connMsg = if (connTotal != null) "$connTotal iç hat sağlam. " else ""
            "${connMsg}Parmak izi $fpVendorModel, $senCount sensör sürücüsü aktif."
        } else {
            alerts.joinToString(" ")
        }

        val summary = buildList {
            add(fpVendorModel)
            if (connDisc != null) add("Kopuk: $connDisc")
            if (senCount > 0) add("$senCount sürücü")
        }.joinToString(", ")

        return RootCalibrationMechReport(
            fingerprintVendorModel = fpVendorModel,
            fingerprintType = fpType,
            fingerprintResets = fpResets,
            connectorTotal = connTotal,
            connectorDisconnected = connDisc,
            hingeFoldCount = hallClean,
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

    // 11) USB-C, PD VE SIVI ALGILAMA (YENI!)
    fun auditUsbLiquid(): RootUsbLiquidReport {
        val out = runCmd(
            """
            echo "WATER=${'$'}(cat /sys/class/sec/ccic/water 2>/dev/null)"
            echo "CHIP=${'$'}(cat /sys/class/sec/ccic/chip_name 2>/dev/null)"
            echo "CCPIN=${'$'}(cat /sys/class/sec/ccic/cc_pin_status 2>/dev/null)"
            echo "OVP=${'$'}(cat /sys/class/sec/ccic/ovp_ic_shutdown 2>/dev/null)"
            echo "DROLE=${'$'}(cat /sys/class/typec/port0/data_role 2>/dev/null)"
            echo "PROLE=${'$'}(cat /sys/class/typec/port0/power_role 2>/dev/null)"
            echo "PDREV=${'$'}(cat /sys/class/typec/port0/usb_power_delivery_revision 2>/dev/null)"
            echo "UTYPE=${'$'}(cat /sys/class/power_supply/usb/type 2>/dev/null)"
            echo "UVOLT=${'$'}(cat /sys/class/power_supply/usb/voltage_now 2>/dev/null)"
            echo "UCURMAX=${'$'}(cat /sys/class/power_supply/usb/current_max 2>/dev/null)"
            """.trimIndent()
        )
        val kv = parseKeyValues(out)
        val waterDetected = kv["WATER"] == "1"
        val waterText = when (kv["WATER"]) {
            "0" -> "Kuru"
            "1" -> "Sıvı algılandı"
            else -> "Sensör yok"
        }
        val dRole = Regex("\\[([^]]+)]").find(kv["DROLE"].orEmpty())?.groupValues?.getOrNull(1) ?: kv["DROLE"] ?: "-"
        val pRole = Regex("\\[([^]]+)]").find(kv["PROLE"].orEmpty())?.groupValues?.getOrNull(1) ?: kv["PROLE"] ?: "-"
        val pdRev = kv["PDREV"]?.takeIf { it.isNotBlank() }?.let { "USB PD $it" } ?: "-"
        val ccPin = when (kv["CCPIN"]) {
            "0" -> "Bağlı değil"
            "1" -> "CC1 aktif"
            "2" -> "CC2 aktif"
            else -> kv["CCPIN"]?.ifBlank { "-" } ?: "-"
        }
        val ovpFlag = when (kv["OVP"]) {
            "0" -> "Normal"
            "1" -> "Kesme tetiklendi"
            else -> "-"
        }
        val uVolt = normalizeMv(kv["UVOLT"]?.toLongOrNull())
        val uCurMax = normalizeMa(kv["UCURMAX"]?.toLongOrNull())

        val status = when {
            waterDetected || kv["OVP"] == "1" -> TestStatus.FAIL
            else -> TestStatus.PASS
        }
        val diagTitle = when {
            waterDetected -> "USB-C portunda sıvı algılandı"
            kv["OVP"] == "1" -> "OVP koruma kesmesi aktif"
            else -> "USB-C portu sağlam"
        }
        val diagDetail = when {
            waterDetected -> "Nem sensörü sıvı algıladı. Şarj etmeyin ve portu kurutun."
            kv["OVP"] == "1" -> "Aşırı voltaj koruması tetiklenmiş."
            else -> buildList {
                add("Nem: $waterText")
                if (pdRev != "-") add(pdRev)
                if (ovpFlag != "-") add("OVP $ovpFlag")
            }.joinToString(", ") + "."
        }

        return RootUsbLiquidReport(
            waterDetected = waterDetected,
            waterStatusText = waterText,
            ccicChip = kv["CHIP"]?.ifBlank { "-" } ?: "-",
            pdRevision = pdRev,
            dataRole = dRole,
            powerRole = pRole,
            ccPinStatus = ccPin,
            usbType = kv["UTYPE"]?.ifBlank { "-" } ?: "-",
            usbVoltageMv = uVolt,
            usbMaxCurrentMa = uCurMax,
            ovpShutdownFlag = ovpFlag,
            status = status,
            summary = if (pdRev != "-") "Nem: $waterText, $pdRev" else "Nem: $waterText",
            diagnosisTitle = diagTitle,
            diagnosisDetail = diagDetail
        )
    }

    // 12) SISTEM BOLUMLERI, SIFRELEME, MODULLER VE HOPARLOR AMFISI (YENI!)
    fun auditSystemSlots(): RootSystemSlotsReport {
        val out = runCmd(
            """
            echo "SLOT=${'$'}(getprop ro.boot.slot_suffix)"
            echo "CRYPTO=${'$'}(getprop ro.crypto.state)"
            echo "CTYPE=${'$'}(getprop ro.crypto.type)"
            echo "VERITY=${'$'}(getprop ro.boot.veritymode)"
            for m in /data/adb/modules/*; do
              if [ -d "${'$'}m" ]; then echo "MOD=${'$'}(basename "${'$'}m")"; fi
            done
            echo "AT0=${'$'}(cat /sys/class/audio/amp/temperature_overcount_0 2>/dev/null)"
            echo "AT1=${'$'}(cat /sys/class/audio/amp/temperature_overcount_1 2>/dev/null)"
            echo "AE0=${'$'}(cat /sys/class/audio/amp/excursion_overcount_0 2>/dev/null)"
            echo "AE1=${'$'}(cat /sys/class/audio/amp/excursion_overcount_1 2>/dev/null)"
            echo "AC0=${'$'}(cat /sys/class/audio/amp/curr_temperature_0 2>/dev/null)"
            echo "AC1=${'$'}(cat /sys/class/audio/amp/curr_temperature_1 2>/dev/null)"
            """.trimIndent()
        )
        val kv = mutableMapOf<String, String>()
        val mods = mutableListOf<String>()
        out.forEach { line ->
            if (line.startsWith("MOD=")) {
                line.removePrefix("MOD=").trim().takeIf { it.isNotEmpty() && it != "*" }?.let { mods += it }
            } else {
                val idx = line.indexOf('=')
                if (idx > 0) kv[line.substring(0, idx).trim()] = line.substring(idx + 1).trim()
            }
        }

        val slot = kv["SLOT"]?.ifBlank { "A-only" } ?: "A-only"
        val crypto = kv["CRYPTO"]?.ifBlank { "-" } ?: "-"
        val cType = kv["CTYPE"]?.ifBlank { "-" } ?: "-"
        val verity = kv["VERITY"]?.ifBlank { "-" } ?: "-"

        val ampTempOver = (kv["AT0"]?.toIntOrNull() ?: 0) + (kv["AT1"]?.toIntOrNull() ?: 0)
        val ampExcOver = (kv["AE0"]?.toIntOrNull() ?: 0) + (kv["AE1"]?.toIntOrNull() ?: 0)
        val ac0 = kv["AC0"]?.toIntOrNull()
        val ac1 = kv["AC1"]?.toIntOrNull()
        val ampLive = if (ac0 != null || ac1 != null) "${ac0 ?: 0} C / ${ac1 ?: 0} C" else "-"

        val issues = mutableListOf<String>()
        if (crypto != "encrypted" && crypto != "-") issues += "Depolama şifrelemesi kapalı."
        if (verity != "enforcing" && verity != "-") issues += "dm-verity: $verity."
        if (ampTempOver > 0 || ampExcOver > 0) issues += "Hoparlör amfisinde aşırı yük kaydı var."

        val status = if (issues.isEmpty()) TestStatus.PASS else TestStatus.WARN
        val diagTitle = if (issues.isEmpty()) "Sistem bütünlüğü normal" else "Sistem / amfi uyarısı"
        val diagDetail = if (issues.isEmpty()) {
            "Slot $slot, şifreleme $crypto, dm-verity $verity, ${mods.size} root modülü kurulu."
        } else {
            issues.joinToString(" ")
        }

        return RootSystemSlotsReport(
            activeSlot = slot,
            cryptoState = crypto,
            cryptoType = cType,
            verityMode = verity,
            installedModules = mods,
            ampTempOverCount = ampTempOver,
            ampExcursionOverCount = ampExcOver,
            ampLiveTemp = ampLive,
            status = status,
            summary = "Slot $slot, $crypto, ${mods.size} modül",
            diagnosisTitle = diagTitle,
            diagnosisDetail = diagDetail
        )
    }

    // 13) SARJ DEVRESI VE PMIC
    fun auditChargerPmic(): RootChargerPmicReport {
        val out = runCmd(
            """
            U=/sys/class/power_supply/usb
            B=/sys/class/power_supply/battery
            W=/sys/class/power_supply/wireless
            echo "U_ON=${'$'}(cat "${'$'}U/online" 2>/dev/null)"
            echo "U_TYPE=${'$'}(cat "${'$'}U/real_type" "${'$'}U/usb_type" "${'$'}U/type" 2>/dev/null | head -n 1)"
            echo "PD_ACT=${'$'}(cat "${'$'}U/pd_active" 2>/dev/null)"
            echo "IN_LIM=${'$'}(cat "${'$'}U/input_current_limit" "${'$'}B/input_current_limit" "${'$'}U/current_max" 2>/dev/null | head -n 1)"
            echo "U_VMAX=${'$'}(cat "${'$'}U/voltage_max" "${'$'}U/voltage_now" 2>/dev/null | head -n 1)"
            echo "U_CMAX=${'$'}(cat "${'$'}U/current_max" 2>/dev/null)"
            echo "CC_MAX=${'$'}(cat "${'$'}B/constant_charge_current_max" "${'$'}B/constant_charge_current" 2>/dev/null | head -n 1)"
            echo "W_ON=${'$'}(cat "${'$'}W/online" 2>/dev/null)"
            echo "W_VNOW=${'$'}(cat "${'$'}W/voltage_now" "${'$'}W/voltage_max" 2>/dev/null | head -n 1)"
            echo "W_CNOW=${'$'}(cat "${'$'}W/current_now" "${'$'}W/current_max" 2>/dev/null | head -n 1)"
            echo "W_MODE=${'$'}(cat "${'$'}B/wpc_op_mode" "${'$'}W/type" 2>/dev/null | head -n 1)"
            echo "B_RES=${'$'}(cat "${'$'}B/resistance" "${'$'}B/resistance_id" 2>/dev/null | head -n 1)"
            echo "B_STAT=${'$'}(cat "${'$'}B/status" 2>/dev/null)"
            echo "B_MISC=${'$'}(cat "${'$'}B/batt_misc_event" "${'$'}B/batt_current_event" 2>/dev/null | head -n 1)"
            """.trimIndent()
        )
        val kv = parseKeyValues(out)

        val usbOnline = kv["U_ON"] == "1"
        val rawUsbType = kv["U_TYPE"].orEmpty()
        val usbType = Regex("\\[([^]]+)]").find(rawUsbType)?.groupValues?.getOrNull(1)
            ?: rawUsbType.ifBlank { "-" }
        val pdActive = when (kv["PD_ACT"]) {
            "2" -> "PPS Aktif"
            "1" -> "USB PD Aktif"
            "0" -> "Pasif"
            else -> kv["PD_ACT"]?.ifBlank { "-" } ?: "-"
        }
        val inLimitMa = normalizeMa(kv["IN_LIM"]?.toLongOrNull())
        val maxVoltMv = normalizeMv(kv["U_VMAX"]?.toLongOrNull())
        val maxCurMa = normalizeMa(kv["U_CMAX"]?.toLongOrNull())
        val ccMaxMa = normalizeMa(kv["CC_MAX"]?.toLongOrNull())

        val wOnline = kv["W_ON"] == "1"
        val wVoltMv = normalizeMv(kv["W_VNOW"]?.toLongOrNull())
        val wCurMa = normalizeMa(kv["W_CNOW"]?.toLongOrNull())
        val wMode = kv["W_MODE"]?.ifBlank { "-" } ?: "-"

        val resRaw = kv["B_RES"]?.toLongOrNull()
        val resText = when {
            resRaw == null || resRaw <= 0L -> "-"
            resRaw > 1000L -> "${resRaw / 1000L} mΩ"
            else -> "$resRaw mΩ"
        }
        val chgStatus = kv["B_STAT"]?.ifBlank { "-" } ?: "-"
        val miscVal = kv["B_MISC"]?.trim() ?: ""
        val miscCode = parseHexOrInt(miscVal) ?: 0
        val miscText = if (miscVal.isBlank() || miscCode == 0) "Normal (0x0)" else miscVal

        val issues = mutableListOf<String>()
        if (miscCode > 0) issues += "PMIC olay bayrağı aktif ($miscVal)."
        if (usbOnline && inLimitMa != null && inLimitMa in 1..400) {
            issues += "Giriş akımı düşük sınırlanmış ($inLimitMa mA)."
        }

        val hasAny = usbType != "-" || inLimitMa != null || ccMaxMa != null || chgStatus != "-"
        val status = when {
            issues.isNotEmpty() -> TestStatus.WARN
            hasAny -> TestStatus.PASS
            else -> TestStatus.WARN
        }
        val diagTitle = when {
            issues.isNotEmpty() -> "PMIC şarj uyarısı"
            hasAny -> "Şarj devresi normal"
            else -> "PMIC verisi sınırlı"
        }
        val diagDetail = if (issues.isNotEmpty()) {
            issues.joinToString(" ")
        } else {
            val activeSrc = when {
                usbOnline -> "USB ($usbType)"
                wOnline -> "Kablosuz ($wMode)"
                else -> "Batarya"
            }
            "Kaynak: $activeSrc, durum: $chgStatus, PD: $pdActive."
        }

        val summary = buildList {
            if (usbOnline) add("USB $usbType") else if (wOnline) add("Kablosuz") else add("Deşarj")
            inLimitMa?.let { add("Limit $it mA") }
            if (pdActive != "-" && pdActive != "Pasif") add(pdActive)
        }.joinToString(", ").ifBlank { chgStatus }

        return RootChargerPmicReport(
            usbOnline = usbOnline,
            usbType = usbType,
            pdActive = pdActive,
            inputCurrentLimitMa = inLimitMa,
            maxVoltageMv = maxVoltMv,
            maxCurrentMa = maxCurMa,
            constantChargeCurrentMa = ccMaxMa,
            wirelessOnline = wOnline,
            wirelessVoltageMv = wVoltMv,
            wirelessCurrentMa = wCurMa,
            wirelessMode = wMode,
            batteryResistanceMohm = resText,
            chargeStatus = chgStatus,
            miscEvent = miscText,
            status = status,
            summary = summary,
            diagnosisTitle = diagTitle,
            diagnosisDetail = diagDetail
        )
    }

    // 14) EKRAN KALIBRASYONU VE HDR
    fun auditDisplayDeep(): RootDisplayDeepReport {
        val out = runCmd(
            """
            echo "D_CNT=${'$'}(dumpsys display 2>/dev/null | grep -c 'DisplayDeviceInfo{')"
            echo "D_MODE=${'$'}(dumpsys display 2>/dev/null | grep -m 1 'mActiveMode=' | head -c 140)"
            echo "D_MODES=${'$'}(dumpsys display 2>/dev/null | grep -m 1 'supportedModes=' | head -c 260)"
            echo "D_HDR=${'$'}(dumpsys display 2>/dev/null | grep -m 1 'hdrCapabilities' | head -c 180)"
            echo "D_COLOR=${'$'}(dumpsys display 2>/dev/null | grep -m 1 'colorMode' | head -c 120)"
            echo "D_WCG=${'$'}(dumpsys display 2>/dev/null | grep -m 1 'isWideColorGamut' | head -c 80)"
            for b in /sys/class/backlight/*; do
              if [ -r "${'$'}b/brightness" ]; then
                echo "BL_CUR=${'$'}(cat "${'$'}b/actual_brightness" "${'$'}b/brightness" 2>/dev/null | head -n 1)"
                echo "BL_MAX=${'$'}(cat "${'$'}b/max_brightness" 2>/dev/null)"
                break
              fi
            done
            echo "HBM=${'$'}(cat /sys/class/lcd/panel/hbm_mode /sys/class/backlight/*/hbm_mode 2>/dev/null | head -n 1)"
            echo "AOD=${'$'}(cat /sys/class/lcd/panel/alpm 2>/dev/null | head -n 1)"
            echo "MDNIE=${'$'}(cat /sys/class/mdnie/mdnie/mode 2>/dev/null | head -n 1)"
            """.trimIndent()
        )
        val kv = parseKeyValues(out)

        val dispCount = (kv["D_CNT"]?.toIntOrNull() ?: 1).coerceAtLeast(1)
        val activeModeRaw = kv["D_MODE"].orEmpty()
        val resMatch = Regex("width=(\\d+), height=(\\d+)").find(activeModeRaw)
        val fpsMatch = Regex("fps=([0-9.]+)").find(activeModeRaw)
        val activeRes = if (resMatch != null) {
            val w = resMatch.groupValues[1]
            val h = resMatch.groupValues[2]
            val fps = fpsMatch?.groupValues?.getOrNull(1)?.toFloatOrNull()?.roundToInt()?.let { ", $it Hz" } ?: ""
            "${w}x${h}$fps"
        } else "-"

        val rates = Regex("fps=([0-9.]+)").findAll(kv["D_MODES"].orEmpty())
            .mapNotNull { it.groupValues[1].toFloatOrNull()?.roundToInt() }
            .distinct()
            .sorted()
            .toList()
        val ratesText = if (rates.isNotEmpty()) rates.joinToString(" / ") { "$it Hz" } else "-"

        val hdrRaw = kv["D_HDR"].orEmpty()
        val hdrTypes = Regex("supportedHdrTypes=\\[([^]]*)]").find(hdrRaw)?.groupValues?.getOrNull(1).orEmpty()
            .split(',').mapNotNull { it.trim().toIntOrNull() }.map { code ->
                when (code) {
                    1 -> "Dolby Vision"
                    2 -> "HDR10"
                    3 -> "HLG"
                    4 -> "HDR10+"
                    else -> "HDR #$code"
                }
            }
        val hdrMaxLum = Regex("maxLuminance=([0-9.]+)").find(hdrRaw)?.groupValues?.getOrNull(1)?.toFloatOrNull()?.roundToInt()
        val hdrText = buildList {
            if (hdrTypes.isNotEmpty()) add(hdrTypes.joinToString(", "))
            hdrMaxLum?.takeIf { it > 0 }?.let { add("$it nit") }
        }.joinToString(" · ").ifBlank { "SDR" }

        val wcgText = when {
            kv["D_WCG"]?.contains("true", true) == true -> "DCI-P3 Destekli"
            kv["D_WCG"]?.contains("false", true) == true -> "sRGB"
            else -> "-"
        }
        val blCur = kv["BL_CUR"]
        val blMax = kv["BL_MAX"]
        val blText = if (!blCur.isNullOrBlank() && !blMax.isNullOrBlank()) "$blCur / $blMax" else "-"

        val colorModeCode = Regex("colorMode=(-?\\d+)").find(kv["D_COLOR"].orEmpty())?.groupValues?.getOrNull(1)?.toIntOrNull()
        val colorModeText = when (colorModeCode) {
            0 -> "Doğal / Varsayılan"
            7 -> "DCI-P3"
            9 -> "Display P3"
            null -> "-"
            else -> "Mod $colorModeCode"
        }

        val hbmText = kv["HBM"]?.ifBlank { "-" } ?: "-"
        val aodText = kv["AOD"]?.ifBlank { "-" } ?: "-"
        val mdnieText = kv["MDNIE"]?.ifBlank { "-" } ?: "-"

        val hasData = activeRes != "-" || blText != "-" || hdrTypes.isNotEmpty()
        val status = if (hasData) TestStatus.PASS else TestStatus.WARN
        val diagTitle = if (hasData) "Ekran hattı doğrulandı" else "Ekran verisi sınırlı"
        val diagDetail = if (hasData) {
            "$dispCount ekran, $activeRes, $hdrText."
        } else {
            "dumpsys display ayrıntısı okunamadı."
        }

        return RootDisplayDeepReport(
            displayCount = dispCount,
            activeResolution = activeRes,
            supportedRefreshRates = ratesText,
            hdrCapabilities = hdrText,
            wideColorGamut = wcgText,
            backlightCurrentMax = blText,
            hbmMode = hbmText,
            colorMode = colorModeText,
            aodState = aodText,
            mdnieMode = mdnieText,
            status = status,
            summary = listOfNotNull(
                activeRes.takeIf { it != "-" },
                hdrTypes.firstOrNull()
            ).joinToString(", ").ifBlank { "$dispCount ekran" },
            diagnosisTitle = diagTitle,
            diagnosisDetail = diagDetail
        )
    }

    // 15) KAMERA ISP, OIS VE FLAS
    fun auditCameraIsp(): RootCameraIspReport {
        val out = runCmd(
            """
            echo "CAM_CNT=${'$'}(dumpsys media.camera 2>/dev/null | grep -cE '^== Camera device [0-9]+|Camera [0-9]+ information:')"
            echo "CAM_HAL=${'$'}(dumpsys media.camera 2>/dev/null | grep -m 1 -iE 'provider|ICameraProvider|HAL' | head -c 120)"
            echo "CAM_CLI=${'$'}(dumpsys media.camera 2>/dev/null | grep -cE 'Device [0-9]+ is open|Active Client')"
            echo "CAM_CONC=${'$'}(dumpsys media.camera 2>/dev/null | grep -m 1 -i 'concurrent' | head -c 100)"
            echo "OIS_FW=${'$'}(cat /sys/class/camera/ois/ois_fwver /sys/class/camera/ois/fw_version 2>/dev/null | head -n 1)"
            echo "OIS_CHK=${'$'}(cat /sys/class/camera/ois/check_ois /sys/class/camera/ois/ois_rawdata 2>/dev/null | head -n 1)"
            echo "RCAM_FW=${'$'}(cat /sys/class/camera/rear/rear_camfw /sys/class/camera/rear/rear_sensorid 2>/dev/null | head -n 1)"
            echo "FCAM_FW=${'$'}(cat /sys/class/camera/front/front_camfw /sys/class/camera/front/front_sensorid 2>/dev/null | head -n 1)"
            echo "FLASH=${'$'}(ls /sys/class/leds 2>/dev/null | grep -iE 'torch|flash' | tr '\n' ', ')"
            """.trimIndent()
        )
        val kv = parseKeyValues(out)

        val camCount = kv["CAM_CNT"]?.toIntOrNull() ?: 0
        val halText = kv["CAM_HAL"]?.trim()?.take(80)?.ifBlank { "Camera2 HAL" } ?: "Camera2 HAL"
        val activeClients = kv["CAM_CLI"]?.toIntOrNull() ?: 0
        val oisFw = kv["OIS_FW"]?.trim()?.ifBlank { "-" } ?: "-"
        val oisChkRaw = kv["OIS_CHK"]?.trim().orEmpty()
        val oisFailed = oisChkRaw.contains("FAIL", true) || oisChkRaw.contains("NG", true)
        val oisStatus = when {
            oisChkRaw.isNotBlank() -> oisChkRaw.take(48)
            oisFw != "-" -> "Aktif"
            else -> "-"
        }
        val rearFw = kv["RCAM_FW"]?.trim()?.take(48)?.ifBlank { "-" } ?: "-"
        val frontFw = kv["FCAM_FW"]?.trim()?.take(48)?.ifBlank { "-" } ?: "-"
        val flashDrv = kv["FLASH"]?.trimEnd(',', ' ')?.ifBlank { "Camera2 Torch" } ?: "Camera2 Torch"
        val concurrent = if (!kv["CAM_CONC"].isNullOrBlank()) "Destekli" else "-"

        val status = when {
            oisFailed -> TestStatus.FAIL
            camCount == 0 && rearFw == "-" -> TestStatus.WARN
            activeClients > 0 -> TestStatus.WARN
            else -> TestStatus.PASS
        }
        val diagTitle = when {
            oisFailed -> "OIS modül hatası"
            activeClients > 0 -> "Açık kamera oturumu var"
            status == TestStatus.PASS -> "Kamera ISP ve sürücüler aktif"
            else -> "Kamera HAL verisi sınırlı"
        }
        val diagDetail = when {
            oisFailed -> "OIS kontrolü hata döndürdü: $oisChkRaw."
            activeClients > 0 -> "$activeClients aktif kamera istemcisi açık."
            else -> "$camCount mantıksal kamera, OIS: $oisStatus, flaş: $flashDrv."
        }

        val summary = buildList {
            if (camCount > 0) add("$camCount kamera")
            if (oisFw != "-") add("OIS $oisFw")
            add(if (activeClients == 0) "Boşta" else "$activeClients açık")
        }.joinToString(", ")

        return RootCameraIspReport(
            halService = halText,
            cameraDeviceCount = camCount,
            activeClients = activeClients,
            oisFirmware = oisFw,
            oisStatus = oisStatus,
            rearCamFirmware = rearFw,
            frontCamFirmware = frontFw,
            flashDriver = flashDrv,
            concurrentSupport = concurrent,
            status = status,
            summary = summary,
            diagnosisTitle = diagTitle,
            diagnosisDetail = diagDetail
        )
    }

    // 16) 5G NR, VOLTE VE ESIM
    fun auditCellularDeep(): RootCellularDeepReport {
        val props = readProps(
            "persist.radio.multisim.config",
            "ro.telephony.sim_slots.count",
            "gsm.operator.numeric",
            "persist.dbg.ims_volte_enable",
            "persist.dbg.wfc_avail_ovr"
        )
        val out = runCmd(
            """
            echo "SVC=${'$'}(dumpsys telephony.registry 2>/dev/null | grep -m 1 'mServiceState=' | head -c 420)"
            echo "SIG=${'$'}(dumpsys telephony.registry 2>/dev/null | grep -m 1 'mSignalStrength=' | head -c 380)"
            echo "IMS=${'$'}(dumpsys ims 2>/dev/null | grep -iE 'volte|vowifi|registered|FEATURE_VOICE|CAPABILITY_TYPE_VOICE' | head -n 4 | tr '\n' '; ' | head -c 220)"
            echo "EUICC=${'$'}(dumpsys euicc_controller 2>/dev/null | grep -iE 'EuiccCard|isEnabled|mCardId|profile' | head -n 4 | tr '\n' '; ' | head -c 200)"
            echo "SUBS=${'$'}(dumpsys isub 2>/dev/null | grep -c 'SubscriptionInfo')"
            """.trimIndent()
        )
        val kv = parseKeyValues(out)
        val svc = kv["SVC"].orEmpty()
        val sig = kv["SIG"].orEmpty()
        val ims = kv["IMS"].orEmpty()
        val euicc = kv["EUICC"].orEmpty()

        val nrState = Regex("nrState=([A-Z_]+)").find(svc)?.groupValues?.getOrNull(1)?.let {
            when (it) {
                "CONNECTED" -> "5G Bağlı"
                "NOT_RESTRICTED" -> "5G Hazır"
                "RESTRICTED" -> "5G Kısıtlı"
                else -> it
            }
        } ?: "LTE / 4G"

        val rsrp = Regex("rsrp=(-?\\d+)").find(sig)?.groupValues?.getOrNull(1)
            ?.takeIf { it != "2147483647" }?.let { "$it dBm" } ?: "-"
        val rsrq = Regex("rsrq=(-?\\d+)").find(sig)?.groupValues?.getOrNull(1)
            ?.takeIf { it != "2147483647" }?.let { "$it dB" } ?: "-"
        val sinr = Regex("(?:rssnr|ssSinr)=(-?\\d+)").find(sig)?.groupValues?.getOrNull(1)
            ?.takeIf { it != "2147483647" }?.let { "$it dB" } ?: "-"
        val bw = Regex("mCellBandwidthKhz=\\[([^]]+)]").find(svc)?.groupValues?.getOrNull(1)
            ?.takeIf { it.isNotBlank() && it != "0" }?.let { "$it kHz" } ?: "-"

        val volte = when {
            ims.contains("CAPABILITY_TYPE_VOICE", true) || ims.contains("registered", true) -> "Aktif"
            props["persist.dbg.ims_volte_enable"] == "1" -> "Destekli"
            else -> "-"
        }
        val vowifi = when {
            ims.contains("vowifi", true) || props["persist.dbg.wfc_avail_ovr"] == "1" -> "Destekli"
            else -> "-"
        }
        val simSlots = props["ro.telephony.sim_slots.count"]
            ?: when (props["persist.radio.multisim.config"]?.lowercase(Locale.US)) {
                "dsds", "dsda" -> "2 (Çift SIM)"
                "ssss" -> "1"
                else -> "-"
            }
        val esimSupported = when {
            euicc.contains("isEnabled=true", true) || euicc.contains("EuiccCard", true) -> "Var"
            euicc.isNotBlank() -> "Mevcut"
            else -> "Yok"
        }
        val subCount = kv["SUBS"]?.toIntOrNull() ?: 0
        val esimProfiles = if (subCount > 0) "$subCount abonelik" else "-"
        val mccMnc = props["gsm.operator.numeric"]?.ifBlank { "-" } ?: "-"

        val inService = svc.contains("IN_SERVICE")
        val status = when {
            inService -> TestStatus.PASS
            svc.isNotBlank() -> TestStatus.WARN
            else -> TestStatus.WARN
        }
        val diagTitle = if (inService) "Şebeke bağlantısı aktif" else "Hücresel şebeke yok"
        val diagDetail = if (inService) {
            "$nrState, RSRP $rsrp, VoLTE $volte, eSIM $esimSupported."
        } else {
            "SIM takılı değil veya uçak modunda olabilir."
        }

        val summary = buildList {
            add(nrState)
            if (rsrp != "-") add(rsrp)
            if (esimSupported == "Var") add("eSIM")
        }.joinToString(", ")

        return RootCellularDeepReport(
            nrState = nrState,
            rsrpDbm = rsrp,
            rsrqDb = rsrq,
            sinrDb = sinr,
            cellBandwidth = bw,
            volteStatus = volte,
            vowifiStatus = vowifi,
            simSlotCount = simSlots,
            esimSupported = esimSupported,
            esimActiveProfiles = esimProfiles,
            operatorMccMnc = mccMnc,
            status = status,
            summary = summary,
            diagnosisTitle = diagTitle,
            diagnosisDetail = diagDetail
        )
    }

    // 17) DRM, KEYBOX VE TEE
    fun auditDrmKeystore(): RootDrmKeystoreReport {
        val props = readProps(
            "ro.boot.vbmeta.digest",
            "sys.oem_unlock_allowed",
            "ro.hardware.keystore",
            "ro.hardware.gatekeeper"
        )
        val out = runCmd(
            """
            echo "WV_LVL=${'$'}(dumpsys media.drm 2>/dev/null | grep -m 1 -iE 'securityLevel|security_level' | head -c 80)"
            echo "WV_VER=${'$'}(dumpsys media.drm 2>/dev/null | grep -m 1 -iE 'Widevine|OEMCrypto|version:' | head -c 100)"
            echo "WV_SYS=${'$'}(dumpsys media.drm 2>/dev/null | grep -m 1 -i 'systemId' | head -c 60)"
            echo "PR_DRM=${'$'}(dumpsys media.drm 2>/dev/null | grep -m 1 -i 'PlayReady' | head -c 60)"
            echo "KM_SVC=${'$'}(service list 2>/dev/null | grep -iE 'keymint|keymaster' | head -n 2 | tr '\n' '; ' | head -c 140)"
            echo "SB_FEAT=${'$'}(pm list features 2>/dev/null | grep -m 1 'strongbox_keystore')"
            echo "TEE=${'$'}(ps -A 2>/dev/null | grep -oE 'qseecomd|tzdaemon|teegris|trusty|beanpod|mcDriverDaemon|tee-supplicant' | sort -u | tr '\n' ', ')"
            """.trimIndent()
        )
        val kv = parseKeyValues(out)

        val wvRaw = kv["WV_LVL"].orEmpty()
        val wvLevel = when {
            wvRaw.contains("L1", true) -> "L1"
            wvRaw.contains("L2", true) -> "L2"
            wvRaw.contains("L3", true) -> "L3"
            else -> "-"
        }
        val wvVer = kv["WV_VER"]?.trim()?.take(48)?.ifBlank { "-" } ?: "-"
        val wvSysId = Regex("(\\d{3,10})").find(kv["WV_SYS"].orEmpty())?.groupValues?.getOrNull(1) ?: "-"
        val playReady = if (!kv["PR_DRM"].isNullOrBlank()) "Mevcut" else "Yok"

        val kmRaw = kv["KM_SVC"].orEmpty()
        val keymint = when {
            kmRaw.contains("keymint", true) -> "KeyMint (Donanım)"
            kmRaw.contains("keymaster", true) -> "Keymaster (Donanım)"
            else -> props["ro.hardware.keystore"]?.ifBlank { "Standart" } ?: "Standart"
        }
        val strongBox = if (!kv["SB_FEAT"].isNullOrBlank()) "Var" else "Yok"
        val tee = kv["TEE"]?.trimEnd(',', ' ')?.ifBlank { props["ro.hardware.gatekeeper"] ?: "-" } ?: "-"
        val digest = props["ro.boot.vbmeta.digest"]?.take(16)?.ifBlank { "-" } ?: "-"
        val oemUnlock = when (props["sys.oem_unlock_allowed"]) {
            "1" -> "Açık"
            "0" -> "Kapalı"
            else -> "-"
        }

        val issues = mutableListOf<String>()
        if (wvLevel == "L3") issues += "Widevine L3 seviyesine düşmüş."
        if (oemUnlock == "Açık") issues += "OEM kilit açma izni etkin."

        val status = when {
            issues.isNotEmpty() -> TestStatus.WARN
            wvLevel == "L1" || tee != "-" -> TestStatus.PASS
            else -> TestStatus.WARN
        }
        val diagTitle = when {
            wvLevel == "L3" -> "Widevine L3 uyarısı"
            issues.isNotEmpty() -> "Güvenlik ayarı uyarısı"
            else -> "Donanım DRM ve TEE aktif"
        }
        val diagDetail = if (issues.isNotEmpty()) {
            issues.joinToString(" ")
        } else {
            "Widevine $wvLevel, $keymint, StrongBox $strongBox."
        }

        val summary = buildList {
            if (wvLevel != "-") add("Widevine $wvLevel")
            add(keymint.substringBefore(" "))
            if (strongBox == "Var") add("StrongBox")
        }.joinToString(", ")

        return RootDrmKeystoreReport(
            widevineLevel = wvLevel,
            widevineVersion = wvVer,
            widevineSystemId = wvSysId,
            playReadyStatus = playReady,
            keymintVersion = keymint,
            strongBoxPresent = strongBox,
            teeProvider = tee,
            vbmetaDigest = digest,
            oemUnlockAllowed = oemUnlock,
            status = status,
            summary = summary,
            diagnosisTitle = diagTitle,
            diagnosisDetail = diagDetail
        )
    }

    // 18) SES CODEC, DAC VE HAPTIK
    fun auditAudioCodec(): RootAudioCodecReport {
        val out = runCmd(
            """
            echo "AF_SR=${'$'}(dumpsys media.audio_flinger 2>/dev/null | grep -m 1 -iE 'Sample rate:' | head -c 80)"
            echo "AF_FMT=${'$'}(dumpsys media.audio_flinger 2>/dev/null | grep -m 1 -iE 'HAL format:|Format:' | head -c 80)"
            echo "DOLBY=${'$'}(dumpsys media.audio_flinger 2>/dev/null | grep -m 1 -iE 'dolby|spatial|atmos|dirac' | head -c 80)"
            echo "BT_CODEC=${'$'}(dumpsys bluetooth_manager 2>/dev/null | grep -m 1 -iE 'mCodecType|Active codec|LDAC|aptX|AAC|SBC' | head -c 110)"
            echo "BT_LIST=${'$'}(dumpsys bluetooth_manager 2>/dev/null | grep -oE 'LDAC|APTX_HD|APTX|LHDC|LC3|AAC|SBC' | sort -u | tr '\n' ', ')"
            echo "PCM_CNT=${'$'}(wc -l < /proc/asound/pcm 2>/dev/null)"
            echo "PCM_TOP=${'$'}(head -n 3 /proc/asound/pcm 2>/dev/null | tr '\n' '; ' | head -c 140)"
            echo "VIB_DRV=${'$'}(ls /sys/class/leds 2>/dev/null | grep -iE 'vib|haptic' | head -n 1)"
            echo "VIB_F0=${'$'}(cat /sys/class/leds/vibrator*/f0 /sys/class/timed_output/vibrator/f0 /sys/class/sec/vib/motor_f0 2>/dev/null | head -n 1)"
            echo "VIB_TYP=${'$'}(cat /sys/class/timed_output/vibrator/motor_type /sys/class/leds/vibrator*/device/name 2>/dev/null | head -n 1)"
            """.trimIndent()
        )
        val kv = parseKeyValues(out)

        val srNum = Regex("(\\d{4,6})").find(kv["AF_SR"].orEmpty())?.groupValues?.getOrNull(1)
        val sampleRate = srNum?.let { "$it Hz" } ?: "-"
        val format = kv["AF_FMT"]?.substringAfter(":")?.trim()?.take(36)?.ifBlank { "-" } ?: "-"
        val spatial = if (!kv["DOLBY"].isNullOrBlank()) "Var" else "Standart"
        val btCodec = Regex("(LDAC|APTX_HD|APTX|LHDC|LC3|AAC|SBC)", RegexOption.IGNORE_CASE)
            .find(kv["BT_CODEC"].orEmpty())?.groupValues?.getOrNull(1)?.uppercase(Locale.US) ?: "Bağlı değil"
        val btSupported = kv["BT_LIST"]?.trimEnd(',', ' ')?.ifBlank { "SBC, AAC" } ?: "SBC, AAC"
        val pcmCount = kv["PCM_CNT"]?.trim()?.toIntOrNull() ?: 0
        val pcmPreview = kv["PCM_TOP"]?.trimEnd(';', ' ')?.ifBlank { "-" } ?: "-"

        val vibDriver = kv["VIB_DRV"]?.ifBlank { "Standart HAL" } ?: "Standart HAL"
        val vibF0Raw = kv["VIB_F0"]?.trim()
        val vibF0 = vibF0Raw?.takeIf { it.isNotBlank() }?.let { "$it Hz" } ?: "-"
        val vibType = kv["VIB_TYP"]?.trim()?.ifBlank { "-" } ?: "-"

        val hasAudio = sampleRate != "-" || pcmCount > 0
        val status = if (hasAudio) TestStatus.PASS else TestStatus.WARN
        val diagTitle = if (hasAudio) "Ses yolu ve DAC aktif" else "Ses HAL verisi sınırlı"
        val diagDetail = if (hasAudio) {
            "$sampleRate, $pcmCount ALSA PCM kanalı, BT: $btSupported."
        } else {
            "AudioFlinger veya ALSA verisi okunamadı."
        }

        val summary = buildList {
            if (sampleRate != "-") add(sampleRate)
            if (pcmCount > 0) add("$pcmCount PCM")
            if (vibF0 != "-") add("LRA $vibF0")
        }.joinToString(", ").ifBlank { "Ses HAL okundu" }

        return RootAudioCodecReport(
            primarySampleRate = sampleRate,
            primaryFormat = format,
            spatialDolbySupport = spatial,
            btActiveCodec = btCodec,
            btSupportedCodecs = btSupported,
            alsaPcmCount = pcmCount,
            alsaPcmPreview = pcmPreview,
            hapticDriver = vibDriver,
            hapticResonantHz = vibF0,
            hapticMotorType = vibType,
            status = status,
            summary = summary,
            diagnosisTitle = diagTitle,
            diagnosisDetail = diagDetail
        )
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
            11 -> ">%100"
            else -> "0x${code.toString(16)}"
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
        return if (avg10 != null && avg60 != null) "%$avg10 / %$avg60" else "-"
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
