package com.cihazeksper.app.data.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.cihazeksper.app.data.model.DeviceSnapshot
import com.cihazeksper.app.data.model.InspectionWithResults
import com.cihazeksper.app.data.model.TestResult
import com.cihazeksper.app.data.model.TestStatus
import com.cihazeksper.app.data.valuation.DeviceValuationEngine
import com.cihazeksper.app.data.valuation.DeviceValuationReport
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CertificateInput(
    val deviceModel: String,
    val androidVersion: String,
    val hardwareSummary: String,
    val createdAtMs: Long,
    val batteryTempStartC: Float,
    val batteryTempEndC: Float,
    val imeiStatus: String,
    val notes: String,
    val results: List<TestResult>,
    val valuation: DeviceValuationReport
)

data class GeneratedCertificate(
    val verificationCode: String,
    val qrPayload: String,
    val qrBitmap: Bitmap,
    val pdfBytes: ByteArray
)

object PdfCertificateGenerator {

    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 34f

    fun fromCurrentSession(
        snapshot: DeviceSnapshot,
        sessionStartTempC: Float,
        imeiStatus: String,
        notes: String,
        results: List<TestResult>,
        valuation: DeviceValuationReport
    ): CertificateInput = CertificateInput(
        deviceModel = snapshot.deviceModel,
        androidVersion = snapshot.androidVersion,
        hardwareSummary = "RAM ${snapshot.totalRamGb}, CPU ${snapshot.cpuCores} çekirdek, Depolama ${snapshot.storageFreeGb} boş / ${snapshot.storageTotalGb}, Ekran ${snapshot.refreshRateHz} Hz",
        createdAtMs = System.currentTimeMillis(),
        batteryTempStartC = sessionStartTempC,
        batteryTempEndC = snapshot.batteryTempC,
        imeiStatus = imeiStatus,
        notes = notes.trim(),
        results = results,
        valuation = valuation
    )

    fun fromSavedInspection(
        item: InspectionWithResults,
        valuation: DeviceValuationReport
    ): CertificateInput {
        val ins = item.inspection
        return CertificateInput(
            deviceModel = ins.deviceModel,
            androidVersion = ins.androidVersion,
            hardwareSummary = "Cihaz içi SQLite kaydı (${item.results.size} test)",
            createdAtMs = ins.createdAtEpochMs,
            batteryTempStartC = ins.batteryTempStartC,
            batteryTempEndC = ins.batteryTempEndC,
            imeiStatus = ins.imeiStatus,
            notes = ins.notes.trim(),
            results = item.results,
            valuation = valuation
        )
    }

    fun computeVerificationCode(input: CertificateInput): String {
        val canonical = buildString {
            append(input.deviceModel).append('|')
            append(input.createdAtMs).append('|')
            append(input.valuation.weightedScore).append('|')
            append(input.imeiStatus).append('|')
            input.results.forEach { r ->
                append(r.testName).append(':').append(r.status.name).append(';')
            }
        }
        val digest = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8))
        val hex = digest.take(6).joinToString("") { "%02X".format(it) }
        return "CE-$hex"
    }

    fun buildQrPayload(input: CertificateInput, code: String): String {
        val dateStr = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(input.createdAtMs))
        val pass = input.results.count { it.status == TestStatus.PASS }
        val warn = input.results.count { it.status == TestStatus.WARN }
        val fail = input.results.count { it.status == TestStatus.FAIL }
        val valRange = "${DeviceValuationEngine.formatTry(input.valuation.estimatedMinTry)} - ${DeviceValuationEngine.formatTry(input.valuation.estimatedMaxTry)}"

        return buildString {
            appendLine("CIHAZEKSPER GUVEN BELGESI")
            appendLine("Kod: $code")
            appendLine("Tarih: $dateStr")
            appendLine("Cihaz: ${input.deviceModel}")
            appendLine("Skor: ${input.valuation.weightedScore}/100 (${input.valuation.conditionLabel})")
            appendLine("Deger: $valRange")
            appendLine("Test: $pass Gecti / $warn Uyari / $fail Kaldi")
            appendLine(String.format(Locale.US, "Pil: %.1f->%.1f C", input.batteryTempStartC, input.batteryTempEndC))
            append("IMEI: ${input.imeiStatus}")
        }
    }

    fun generateQrBitmap(payload: String, sizePx: Int = 360): Bitmap {
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 2
        )
        val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val w = matrix.width
        val h = matrix.height
        val pixels = IntArray(w * h)
        for (y in 0 until h) {
            val offset = y * w
            for (x in 0 until w) {
                pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
            }
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, w, 0, 0, w, h)
        }
    }

    fun generate(input: CertificateInput): GeneratedCertificate {
        val code = computeVerificationCode(input)
        val qrPayload = buildQrPayload(input, code)
        val qrBitmap = generateQrBitmap(qrPayload, 360)
        val pdfBytes = renderPdf(input, code, qrBitmap)
        return GeneratedCertificate(
            verificationCode = code,
            qrPayload = qrPayload,
            qrBitmap = qrBitmap,
            pdfBytes = pdfBytes
        )
    }

    fun sharePdf(context: Context, cert: GeneratedCertificate, deviceModel: String): Result<File> {
        return runCatching {
            val dir = File(context.cacheDir, "reports").apply { mkdirs() }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val safeModel = deviceModel.replace(Regex("[^A-Za-z0-9_-]"), "_").take(24)
            val file = File(dir, "CihazEksper_${safeModel}_$stamp.pdf")
            FileOutputStream(file).use { it.write(cert.pdfBytes) }

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_SUBJECT, "CihazEksper Güven Belgesi - $deviceModel (${cert.verificationCode})")
                putExtra(Intent.EXTRA_TEXT, cert.qrPayload)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "PDF Güven Belgesini Paylaş"))
            file
        }
    }

    fun writePdfToUri(context: Context, uri: Uri, pdfBytes: ByteArray): Result<Unit> {
        return runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(pdfBytes)
                out.flush()
            } ?: error("PDF dosyası yazılamadı")
        }
    }

    private fun renderPdf(input: CertificateInput, code: String, qrBitmap: Bitmap): ByteArray {
        val doc = PdfDocument()
        val dateStr = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(input.createdAtMs))

        val darkBg = Paint().apply { color = Color.parseColor("#0B0E14") }
        val cardFill = Paint().apply { color = Color.parseColor("#F8FAFC") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 9.5f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 9.2f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 8.4f
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 9.2f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bigNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 22f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        fun statusColorInt(st: TestStatus): Int = when (st) {
            TestStatus.PASS -> Color.parseColor("#059669")
            TestStatus.WARN -> Color.parseColor("#D97706")
            TestStatus.FAIL -> Color.parseColor("#DC2626")
            TestStatus.PENDING -> Color.parseColor("#64748B")
        }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
        var c: Canvas = page.canvas

        fun drawFooter(canvas: Canvas, num: Int) {
            val lineY = PAGE_H - 34f
            canvas.drawLine(MARGIN, lineY, PAGE_W - MARGIN, lineY, borderPaint)
            canvas.drawText(
                "CihazEksper (com.cihazeksper) — Çevrimdışı Donanım Güven Belgesi | Doğrulama: $code",
                MARGIN,
                PAGE_H - 20f,
                mutedPaint
            )
            val pText = "Sayfa $num"
            canvas.drawText(pText, PAGE_W - MARGIN - mutedPaint.measureText(pText), PAGE_H - 20f, mutedPaint)
        }

        // ===== UST BANNER + QR KOD =====
        val headerH = 122f
        c.drawRect(0f, 0f, PAGE_W.toFloat(), headerH, darkBg)
        c.drawText("CihazEksper", MARGIN, 36f, titlePaint)
        c.drawText("İkinci El Telefon Donanım Ekspertiz Güven Belgesi", MARGIN, 53f, subHeaderPaint)
        c.drawText("Doğrulama Kodu: $code", MARGIN, 75f, subHeaderPaint.apply { color = Color.parseColor("#60A5FA") })
        subHeaderPaint.color = Color.parseColor("#CBD5E1")
        c.drawText("Belge Tarihi: $dateStr", MARGIN, 91f, subHeaderPaint)
        c.drawText("Cihaz: ${input.deviceModel} (${input.androidVersion})", MARGIN, 107f, subHeaderPaint)

        // Beyaz cerceveli QR Kod (sag ustte)
        val qrSize = 94f
        val qrLeft = PAGE_W - MARGIN - qrSize
        val qrTop = 14f
        val qrBox = RectF(qrLeft - 4f, qrTop - 4f, qrLeft + qrSize + 4f, qrTop + qrSize + 4f)
        c.drawRoundRect(qrBox, 6f, 6f, Paint().apply { color = Color.WHITE })
        c.drawBitmap(qrBitmap, null, RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize), null)

        var y = headerH + 18f

        // ===== SKOR VE DEGER TAHMINI (2 KUTU YAN YANA) =====
        val halfW = (PAGE_W - MARGIN * 2 - 12f) / 2f
        val boxH = 92f

        // Sol Kutu: Saglik Skoru
        val leftRect = RectF(MARGIN, y, MARGIN + halfW, y + boxH)
        c.drawRoundRect(leftRect, 8f, 8f, cardFill)
        c.drawRoundRect(leftRect, 8f, 8f, borderPaint)
        c.drawText("DONANIM SAĞLIK SKORU", MARGIN + 12f, y + 18f, mutedPaint)
        bigNumPaint.color = when {
            input.valuation.weightedScore >= 80 -> Color.parseColor("#059669")
            input.valuation.weightedScore >= 55 -> Color.parseColor("#D97706")
            else -> Color.parseColor("#DC2626")
        }
        c.drawText("${input.valuation.weightedScore} / 100", MARGIN + 12f, y + 46f, bigNumPaint)
        c.drawText("Durum: ${input.valuation.conditionLabel}", MARGIN + 12f, y + 63f, boldPaint)
        val pass = input.results.count { it.status == TestStatus.PASS }
        val warn = input.results.count { it.status == TestStatus.WARN }
        val fail = input.results.count { it.status == TestStatus.FAIL }
        c.drawText("Geçti: $pass   Uyarı: $warn   Kaldı: $fail", MARGIN + 12f, y + 79f, mutedPaint)

        // Sag Kutu: Parca Bazli Deger Tahmini
        val rightLeft = MARGIN + halfW + 12f
        val rightRect = RectF(rightLeft, y, rightLeft + halfW, y + boxH)
        c.drawRoundRect(rightRect, 8f, 8f, cardFill)
        c.drawRoundRect(rightRect, 8f, 8f, borderPaint)
        c.drawText("PARÇA BAZLI DEĞER TAHMİNİ", rightLeft + 12f, y + 18f, mutedPaint)
        val rangeText = "${DeviceValuationEngine.formatTry(input.valuation.estimatedMinTry)} – ${DeviceValuationEngine.formatTry(input.valuation.estimatedMaxTry)}"
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 13.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        c.drawText(rangeText, rightLeft + 12f, y + 43f, valPaint)
        val refLabel = if (input.valuation.isCustomReference) "Girilen Referans" else "Tahmini Referans"
        c.drawText("$refLabel: ${DeviceValuationEngine.formatTry(input.valuation.baseReferenceTry)}", rightLeft + 12f, y + 62f, bodyPaint)
        c.drawText(
            "Parça Kesintisi: -%${input.valuation.totalDeductionPct} (-${DeviceValuationEngine.formatTry(input.valuation.totalDeductionTry)})",
            rightLeft + 12f,
            y + 79f,
            mutedPaint
        )

        y += boxH + 14f

        // ===== CIHAZ VE OTURUM BILGILERI =====
        c.drawText("Cihaz Özeti: ${trimText(input.hardwareSummary, 88)}", MARGIN, y, bodyPaint)
        y += 14f
        c.drawText(
            String.format(Locale.US, "Pil Sıcaklığı: %.1f C -> %.1f C   |   IMEI Durumu: %s", input.batteryTempStartC, input.batteryTempEndC, input.imeiStatus),
            MARGIN,
            y,
            bodyPaint
        )
        y += 14f
        if (input.notes.isNotBlank()) {
            c.drawText("Ekspertiz Notu: ${trimText(input.notes, 84)}", MARGIN, y, boldPaint)
            y += 14f
        }
        y += 6f

        // ===== MODUL BAZLI PUAN KIRILIMI =====
        if (input.valuation.modules.isNotEmpty()) {
            c.drawText("Modül Bazlı Puan Kırılımı", MARGIN, y, sectionPaint)
            y += 12f
            val barTrackPaint = Paint().apply { color = Color.parseColor("#E2E8F0") }
            val barFillPaint = Paint()
            val colW = (PAGE_W - MARGIN * 2 - 16f) / 2f

            input.valuation.modules.forEachIndexed { idx, mod ->
                val col = idx % 2
                val bx = MARGIN + col * (colW + 16f)
                if (col == 0 && idx > 0) y += 22f

                c.drawText("${mod.category.displayName} (Ağırlık %${mod.weight})", bx, y + 8f, bodyPaint)
                val scText = "${mod.score}/100"
                boldPaint.color = statusColorInt(mod.status)
                c.drawText(scText, bx + colW - boldPaint.measureText(scText), y + 8f, boldPaint)
                boldPaint.color = Color.parseColor("#0F172A")

                val barTop = y + 12f
                c.drawRoundRect(RectF(bx, barTop, bx + colW, barTop + 5f), 2f, 2f, barTrackPaint)
                barFillPaint.color = statusColorInt(mod.status)
                val fillW = (colW * (mod.score / 100f)).coerceIn(2f, colW)
                c.drawRoundRect(RectF(bx, barTop, bx + fillW, barTop + 5f), 2f, 2f, barFillPaint)
            }
            y += 30f
        }

        // ===== PARCA KESINTILERI (VARSA) =====
        if (input.valuation.deductions.isNotEmpty()) {
            c.drawText("Değer Kesinti Kalemleri", MARGIN, y, sectionPaint)
            y += 13f
            input.valuation.deductions.forEach { d ->
                c.drawText(
                    "- ${d.category.displayName}: ${d.reason} (-%${d.deductionPct} / -${DeviceValuationEngine.formatTry(d.deductionTry)})",
                    MARGIN + 4f,
                    y,
                    bodyPaint
                )
                y += 13f
            }
            y += 6f
        }

        // ===== DETAYLI TEST SONUCLARI TABLOSU =====
        c.drawText("Detaylı Donanım Test Sonuçları (${input.results.size})", MARGIN, y, sectionPaint)
        y += 8f

        fun drawTableHeader(canvas: Canvas, startY: Float): Float {
            val hRect = RectF(MARGIN, startY, PAGE_W - MARGIN, startY + 20f)
            canvas.drawRect(hRect, Paint().apply { color = Color.parseColor("#E2E8F0") })
            canvas.drawRect(hRect, borderPaint)
            canvas.drawText("Test Adı", MARGIN + 6f, startY + 13f, boldPaint)
            canvas.drawText("Ölçülen Değer", MARGIN + 150f, startY + 13f, boldPaint)
            canvas.drawText("Durum", PAGE_W - MARGIN - 48f, startY + 13f, boldPaint)
            return startY + 20f
        }

        y = drawTableHeader(c, y)

        for (res in input.results) {
            if (y + 24f > PAGE_H - 46f) {
                drawFooter(c, pageNum)
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
                c = page.canvas
                y = MARGIN
                c.drawText("CihazEksper Güven Belgesi — $code (Devam)", MARGIN, y + 10f, sectionPaint)
                y += 20f
                y = drawTableHeader(c, y)
            }

            val rowH = 21f
            val rRect = RectF(MARGIN, y, PAGE_W - MARGIN, y + rowH)
            c.drawRect(rRect, borderPaint)
            c.drawText(trimText(res.testName, 26), MARGIN + 6f, y + 14f, bodyPaint)
            c.drawText(trimText(res.measuredValue, 58), MARGIN + 150f, y + 14f, mutedPaint)
            val stPaint = Paint(boldPaint).apply { color = statusColorInt(res.status) }
            c.drawText(res.status.label, PAGE_W - MARGIN - 48f, y + 14f, stPaint)
            y += rowH
        }

        drawFooter(c, pageNum)
        doc.finishPage(page)

        val baos = ByteArrayOutputStream()
        doc.writeTo(baos)
        doc.close()
        return baos.toByteArray()
    }

    private fun trimText(text: String, maxChars: Int): String =
        if (text.length <= maxChars) text else text.take(maxChars - 3) + "..."
}
