package com.cihazeksper.app.data.model

enum class TestCategory(val displayName: String) {
    SCREEN("Ekran"),
    BATTERY("Batarya ve Şarj"),
    AUDIO("Ses ve Titreşim"),
    SENSOR("Sensörler"),
    STRESS("CPU / GPU / RAM"),
    STORAGE("Depolama"),
    BIOMETRIC("Biyometrik ve Tuşlar"),
    CAMERA("Kamera ve Flaş"),
    CONNECTIVITY("Bağlantı ve Konum"),
    IMEI("IMEI"),
    ROOT_AUDIT("Derin Servis (Root)")
}

enum class TestStatus(val label: String) {
    PENDING("Bekliyor"),
    PASS("Geçti"),
    WARN("Uyarı"),
    FAIL("Kaldı")
}

data class Inspection(
    val id: Long = 0L,
    val deviceModel: String,
    val androidVersion: String,
    val createdAtEpochMs: Long,
    val healthScore: Int,
    val batteryTempStartC: Float,
    val batteryTempEndC: Float,
    val imeiStatus: String,
    val notes: String = ""
)

data class TestResult(
    val id: Long = 0L,
    val inspectionId: Long = 0L,
    val category: TestCategory,
    val testName: String,
    val status: TestStatus,
    val measuredValue: String,
    val durationMs: Long = 0L
)

data class InspectionWithResults(
    val inspection: Inspection,
    val results: List<TestResult>,
    val totalRamGb: String = ""
)

data class HardwareCapability(
    val id: String,
    val group: String,
    val name: String,
    val supported: Boolean,
    val detail: String
)

data class DeviceSnapshot(
    val deviceModel: String,
    val androidVersion: String,
    val totalRamGb: String,
    val cpuCores: Int,
    val sensorCount: Int,
    val batteryTempC: Float,
    val batteryLevelPct: Int = 0,
    val storageFreeGb: String = "-",
    val storageTotalGb: String = "-",
    val refreshRateHz: Int = 60,
    val isOfflineReady: Boolean = true,
    val hasInternet: Boolean = false,
    val networkLabel: String = "Çevrimdışı",
    val capabilities: List<HardwareCapability> = emptyList()
)

data class StressSample(
    val elapsedSec: Int,
    val tempC: Float,
    val fps: Int,
    val cpuKops: Int,
    val throttlingPct: Float
)

data class StressTelemetrySummary(
    val samples: List<StressSample> = emptyList(),
    val throttlingOnsetSec: Int? = null,
    val throttlingOnsetTempC: Float? = null,
    val startTempC: Float = 0f,
    val peakTempC: Float = 0f,
    val endTempC: Float = 0f,
    val peakThrottlingPct: Float = 0f,
    val avgFps: Int = 0,
    val minFps: Int = 0,
    val gpuRenderer: String = "",
    val gpuEnabled: Boolean = true,
    val cpuEnabled: Boolean = true
)
