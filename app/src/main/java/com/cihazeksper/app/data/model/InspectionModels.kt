package com.cihazeksper.app.data.model

/**
 * Hafta 3-4 — Offline SQLite veri modelleri (inspections, test_results, device_snapshots).
 */
enum class TestCategory(val displayName: String) {
    SCREEN("Ekran & Dokunmatik"),
    BATTERY("Batarya & Şarj Soketi"),
    AUDIO("Hoparlör, Mikrofon & Titreşim"),
    SENSOR("Donanım Sensörleri"),
    STRESS("CPU / GPU / RAM Stres"),
    IMEI("IMEI Doğrulama"),
    CAMERA("Kamera, Flaş & Bağlantı")
}

enum class TestStatus(val label: String) {
    PENDING("Bekliyor"),
    PASS("Geçti"),
    WARN("Uyarı"),
    FAIL("Sorunlu")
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
    val results: List<TestResult>
)

data class DeviceSnapshot(
    val deviceModel: String,
    val androidVersion: String,
    val totalRamGb: String,
    val cpuCores: Int,
    val sensorCount: Int,
    val batteryTempC: Float,
    val batteryLevelPct: Int = 0,
    val isOfflineReady: Boolean = true,
    val hasInternet: Boolean = false,
    val networkLabel: String = "Çevrimdışı (Offline)"
)
