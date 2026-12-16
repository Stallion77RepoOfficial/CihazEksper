package com.cihazeksper.app.data.export

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.cihazeksper.app.data.model.DeviceSnapshot
import com.cihazeksper.app.data.model.InspectionWithResults
import com.cihazeksper.app.data.model.TestResult
import com.cihazeksper.app.data.model.TestStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportExporter {

    private fun formatDate(epochMs: Long): String =
        SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(epochMs))

    fun formatCurrentReportText(
        snapshot: DeviceSnapshot,
        score: Int,
        sessionStartTempC: Float,
        imeiStatus: String,
        notes: String,
        results: List<TestResult>,
        createdAtMs: Long = System.currentTimeMillis()
    ): String {
        val passCount = results.count { it.status == TestStatus.PASS }
        val warnCount = results.count { it.status == TestStatus.WARN }
        val failCount = results.count { it.status == TestStatus.FAIL }

        return buildString {
            appendLine("CihazEksper Donanım Ekspertiz Raporu")
            appendLine("Tarih: ${formatDate(createdAtMs)}")
            appendLine("Cihaz: ${snapshot.deviceModel} (${snapshot.androidVersion})")
            appendLine("Donanım: RAM ${snapshot.totalRamGb}, CPU ${snapshot.cpuCores} çekirdek, Depolama ${snapshot.storageFreeGb} boş / ${snapshot.storageTotalGb}, Ekran ${snapshot.refreshRateHz} Hz")
            appendLine("Sağlık Skoru: $score / 100 (Geçti: $passCount, Uyarı: $warnCount, Kaldı: $failCount)")
            appendLine(String.format(Locale.US, "Pil Sıcaklığı: %.1f C -> %.1f C", sessionStartTempC, snapshot.batteryTempC))
            appendLine("IMEI Durumu: $imeiStatus")
            if (notes.isNotBlank()) {
                appendLine("Not: ${notes.trim()}")
            }
            appendLine()
            appendLine("Test Sonuçları:")
            results.forEach { r ->
                appendLine("- ${r.testName}: ${r.status.label} (${r.measuredValue})")
            }
        }.trim()
    }

    fun formatSavedReportText(item: InspectionWithResults): String {
        val ins = item.inspection
        val passCount = item.results.count { it.status == TestStatus.PASS }
        val warnCount = item.results.count { it.status == TestStatus.WARN }
        val failCount = item.results.count { it.status == TestStatus.FAIL }

        return buildString {
            appendLine("CihazEksper Donanım Ekspertiz Raporu")
            appendLine("Tarih: ${formatDate(ins.createdAtEpochMs)}")
            appendLine("Cihaz: ${ins.deviceModel} (${ins.androidVersion})")
            appendLine("Sağlık Skoru: ${ins.healthScore} / 100 (Geçti: $passCount, Uyarı: $warnCount, Kaldı: $failCount)")
            appendLine(String.format(Locale.US, "Pil Sıcaklığı: %.1f C -> %.1f C", ins.batteryTempStartC, ins.batteryTempEndC))
            appendLine("IMEI Durumu: ${ins.imeiStatus}")
            if (ins.notes.isNotBlank()) {
                appendLine("Not: ${ins.notes}")
            }
            appendLine()
            appendLine("Test Sonuçları:")
            item.results.forEach { r ->
                appendLine("- ${r.testName}: ${r.status.label} (${r.measuredValue})")
            }
        }.trim()
    }

    fun copyToClipboard(context: Context, text: String): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("CihazEksper Raporu", text))
            true
        }.getOrDefault(false)
    }

    fun shareText(context: Context, text: String, subject: String): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(Intent.createChooser(intent, "Raporu Paylaş"))
            true
        }.getOrDefault(false)
    }

    fun writeToUri(context: Context, uri: Uri, text: String): Result<Unit> {
        return runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(text.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Dosya yazılamadı")
        }
    }
}
