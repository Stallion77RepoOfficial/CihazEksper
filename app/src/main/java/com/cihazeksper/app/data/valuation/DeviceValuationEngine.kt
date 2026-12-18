package com.cihazeksper.app.data.valuation

import com.cihazeksper.app.data.model.DeviceSnapshot
import com.cihazeksper.app.data.model.InspectionWithResults
import com.cihazeksper.app.data.model.TestCategory
import com.cihazeksper.app.data.model.TestResult
import com.cihazeksper.app.data.model.TestStatus
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

data class ModuleScoreBreakdown(
    val category: TestCategory,
    val weight: Int,
    val score: Int,
    val testCount: Int,
    val passCount: Int,
    val warnCount: Int,
    val failCount: Int,
    val status: TestStatus
)

data class ValuationDeduction(
    val category: TestCategory,
    val reason: String,
    val deductionPct: Int,
    val deductionTry: Int
)

data class DeviceValuationReport(
    val weightedScore: Int,
    val conditionLabel: String,
    val baseReferenceTry: Int,
    val isCustomReference: Boolean,
    val totalDeductionPct: Int,
    val totalDeductionTry: Int,
    val estimatedMidTry: Int,
    val estimatedMinTry: Int,
    val estimatedMaxTry: Int,
    val modules: List<ModuleScoreBreakdown>,
    val deductions: List<ValuationDeduction>
)

object DeviceValuationEngine {

    private data class CategorySpec(
        val weight: Int,
        val failDeductPct: Int,
        val warnDeductPct: Int,
        val failReason: String,
        val warnReason: String
    )

    private val specs: Map<TestCategory, CategorySpec> = mapOf(
        TestCategory.SCREEN to CategorySpec(22, 28, 10, "Ekran veya dokunmatik onarım maliyeti", "Ekran uyarısı"),
        TestCategory.IMEI to CategorySpec(14, 35, 12, "IMEI doğrulama / kayıt riski", "IMEI kontrol uyarısı"),
        TestCategory.BATTERY to CategorySpec(12, 10, 4, "Batarya veya şarj soketi değişimi", "Pil ısınma veya şarj uyarısı"),
        TestCategory.CAMERA to CategorySpec(12, 12, 5, "Kamera veya flaş modülü arızası", "Kamera modülü uyarısı"),
        TestCategory.STRESS to CategorySpec(10, 14, 6, "Yük altında kararsızlık / bellek hatası", "Termal kısma (throttling) uyarısı"),
        TestCategory.AUDIO to CategorySpec(8, 8, 3, "Mikrofon, hoparlör veya titreşim arızası", "Ses bileşeni uyarısı"),
        TestCategory.STORAGE to CategorySpec(6, 10, 4, "Depolama bütünlük / hız sorunu", "Düşük depolama hızı"),
        TestCategory.SENSOR to CategorySpec(6, 6, 2, "Donanım sensörü tepkisiz", "Sensör kısmi uyarısı"),
        TestCategory.BIOMETRIC to CategorySpec(5, 8, 3, "Biyometrik sensör veya tuş arızası", "Biyometrik kayıt / tuş uyarısı"),
        TestCategory.CONNECTIVITY to CategorySpec(5, 9, 4, "Wi-Fi, Bluetooth, GPS veya modem sorunu", "Bağlantı / konum kilidi uyarısı"),
        TestCategory.ROOT_AUDIT to CategorySpec(10, 15, 6, "Derin donanım veya orijinallik riski (Root)", "Bootloader / Knox / donanım uyarısı (Root)")
    )

    fun estimateBaseReferenceTry(
        deviceModel: String,
        totalRamGb: String = "",
        storageTotalGb: String = "",
        refreshRateHz: Int = 60
    ): Int {
        val m = deviceModel.lowercase(Locale.US)
        val ramNum = Regex("""(\d+(\.\d+)?)""").find(totalRamGb)?.value?.toDoubleOrNull() ?: 6.0
        val storNum = Regex("""(\d+(\.\d+)?)""").find(storageTotalGb)?.value?.toDoubleOrNull() ?: 128.0

        val base = when {
            m.contains("sm-f9") || m.contains("fold") -> 54000
            m.contains("sm-f7") || m.contains("flip") -> 34000
            m.contains("ultra") || m.contains("sm-s938") || m.contains("sm-s928") || m.contains("sm-s918") -> 44000
            m.contains("sm-s9") || m.contains("pixel 9") || m.contains("pixel 8") || m.contains("xiaomi 14") || m.contains("xiaomi 15") -> 29000
            m.contains("pro") || m.contains("plus") || m.contains("sm-a5") -> 18500
            m.contains("redmi") || m.contains("poco") || m.contains("sm-a") || m.contains("sm-m") -> 12500
            else -> 15000
        }

        var adjusted = base
        if (ramNum >= 10.0) adjusted += 4000
        else if (ramNum >= 7.5) adjusted += 1500
        else if (ramNum < 5.0) adjusted -= 3000

        if (storNum >= 400.0) adjusted += 5000
        else if (storNum >= 200.0) adjusted += 2000
        else if (storNum < 90.0) adjusted -= 2000

        if (refreshRateHz >= 120) adjusted += 1500

        return roundTo250(adjusted.coerceIn(5000, 95000))
    }

    fun evaluate(
        snapshot: DeviceSnapshot,
        results: List<TestResult>,
        customReferenceTry: Int? = null
    ): DeviceValuationReport {
        val autoRef = estimateBaseReferenceTry(
            deviceModel = snapshot.deviceModel,
            totalRamGb = snapshot.totalRamGb,
            storageTotalGb = snapshot.storageTotalGb,
            refreshRateHz = snapshot.refreshRateHz
        )
        return evaluateCore(
            results = results,
            baseRef = customReferenceTry?.coerceIn(1000, 500000) ?: autoRef,
            isCustomRef = customReferenceTry != null
        )
    }

    fun evaluateSaved(
        item: InspectionWithResults,
        customReferenceTry: Int? = null
    ): DeviceValuationReport {
        val autoRef = estimateBaseReferenceTry(
            deviceModel = item.inspection.deviceModel,
            totalRamGb = item.totalRamGb
        )
        return evaluateCore(
            results = item.results,
            baseRef = customReferenceTry?.coerceIn(1000, 500000) ?: autoRef,
            isCustomRef = customReferenceTry != null
        )
    }

    private fun evaluateCore(
        results: List<TestResult>,
        baseRef: Int,
        isCustomRef: Boolean
    ): DeviceValuationReport {
        if (results.isEmpty()) {
            return DeviceValuationReport(
                weightedScore = 0,
                conditionLabel = "Test sonucu yok",
                baseReferenceTry = baseRef,
                isCustomReference = isCustomRef,
                totalDeductionPct = 0,
                totalDeductionTry = 0,
                estimatedMidTry = baseRef,
                estimatedMinTry = roundTo250((baseRef * 0.94).roundToInt()),
                estimatedMaxTry = roundTo250((baseRef * 1.06).roundToInt()),
                modules = emptyList(),
                deductions = emptyList()
            )
        }

        val grouped = results.groupBy { it.category }
        val modules = mutableListOf<ModuleScoreBreakdown>()
        val deductions = mutableListOf<ValuationDeduction>()

        var totalWeight = 0
        var weightedSum = 0
        var rawDeductPct = 0

        for (cat in TestCategory.entries) {
            val list = grouped[cat] ?: continue
            val spec = specs[cat] ?: CategorySpec(6, 8, 3, "Donanım arızası", "Donanım uyarısı")

            val pass = list.count { it.status == TestStatus.PASS }
            val warn = list.count { it.status == TestStatus.WARN }
            val fail = list.count { it.status == TestStatus.FAIL }

            val modScore = ((pass * 100 + warn * 65) / list.size.coerceAtLeast(1)).coerceIn(0, 100)
            val modStatus = when {
                fail > 0 -> TestStatus.FAIL
                warn > 0 -> TestStatus.WARN
                pass > 0 -> TestStatus.PASS
                else -> TestStatus.PENDING
            }

            modules += ModuleScoreBreakdown(
                category = cat,
                weight = spec.weight,
                score = modScore,
                testCount = list.size,
                passCount = pass,
                warnCount = warn,
                failCount = fail,
                status = modStatus
            )

            totalWeight += spec.weight
            weightedSum += modScore * spec.weight

            if (fail > 0) {
                val pct = spec.failDeductPct
                rawDeductPct += pct
                deductions += ValuationDeduction(
                    category = cat,
                    reason = spec.failReason,
                    deductionPct = pct,
                    deductionTry = roundTo50((baseRef * (pct / 100.0)).roundToInt())
                )
            } else if (warn > 0) {
                val pct = spec.warnDeductPct
                rawDeductPct += pct
                deductions += ValuationDeduction(
                    category = cat,
                    reason = spec.warnReason,
                    deductionPct = pct,
                    deductionTry = roundTo50((baseRef * (pct / 100.0)).roundToInt())
                )
            }
        }

        val finalScore = if (totalWeight > 0) (weightedSum / totalWeight).coerceIn(0, 100) else 0
        val cappedDeductPct = rawDeductPct.coerceIn(0, 75)
        val totalDeductTry = roundTo50((baseRef * (cappedDeductPct / 100.0)).roundToInt())
        val mid = roundTo250((baseRef - totalDeductTry).coerceAtLeast((baseRef * 0.25).roundToInt()))
        val minVal = roundTo250((mid * 0.94).roundToInt().coerceAtLeast(1000))
        val maxVal = roundTo250((mid * 1.06).roundToInt().coerceAtLeast(minVal))

        val condition = when {
            finalScore >= 90 -> "Çok İyi"
            finalScore >= 75 -> "İyi"
            finalScore >= 55 -> "Orta"
            else -> "Riskli"
        }

        return DeviceValuationReport(
            weightedScore = finalScore,
            conditionLabel = condition,
            baseReferenceTry = baseRef,
            isCustomReference = isCustomRef,
            totalDeductionPct = cappedDeductPct,
            totalDeductionTry = totalDeductTry,
            estimatedMidTry = mid,
            estimatedMinTry = minVal,
            estimatedMaxTry = maxVal,
            modules = modules.sortedByDescending { it.weight },
            deductions = deductions.sortedByDescending { it.deductionPct }
        )
    }

    fun formatTry(amount: Int): String {
        val nf = NumberFormat.getIntegerInstance(Locale.forLanguageTag("tr-TR"))
        return "${nf.format(amount)} TL"
    }

    fun formatRangeCompact(minTry: Int, maxTry: Int): String {
        val nf = NumberFormat.getIntegerInstance(Locale.forLanguageTag("tr-TR"))
        return "${nf.format(minTry)} - ${nf.format(maxTry)} TL"
    }

    private fun roundTo250(v: Int): Int = ((v + 125) / 250) * 250
    private fun roundTo50(v: Int): Int = ((v + 25) / 50) * 50
}
