package com.cihazeksper.app.data.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.cihazeksper.app.data.model.DeviceSnapshot
import com.cihazeksper.app.data.model.InspectionWithResults
import com.cihazeksper.app.data.model.StressTelemetrySummary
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

data class CertificateBranding(
    val shopName: String = "",
    val shopContact: String = "",
    val technicianTag: String = "",
    val logoPath: String = ""
) {
    val isCorporate: Boolean get() = shopName.isNotBlank() || logoPath.isNotBlank()
}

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
    val valuation: DeviceValuationReport,
    val branding: CertificateBranding = CertificateBranding(),
    val stressTelemetry: StressTelemetrySummary? = null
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
        valuation: DeviceValuationReport,
        branding: CertificateBranding = CertificateBranding(),
        stressTelemetry: StressTelemetrySummary? = null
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
        valuation = valuation,
        branding = branding,
        stressTelemetry = stressTelemetry
    )

    fun fromSavedInspection(
        item: InspectionWithResults,
        valuation: DeviceValuationReport,
        branding: CertificateBranding = CertificateBranding()
    ): CertificateInput {
        val ins = item.inspection
        return CertificateInput(
            deviceModel = ins.deviceModel,
            androidVersion = ins.androidVersion,
            hardwareSummary = "Cihaz içi SQLite kaydı, ${item.results.size} test",
            createdAtMs = ins.createdAtEpochMs,
            batteryTempStartC = ins.batteryTempStartC,
            batteryTempEndC = ins.batteryTempEndC,
            imeiStatus = ins.imeiStatus,
            notes = ins.notes.trim(),
            results = item.results,
            valuation = valuation,
            branding = branding
        )
    }

    fun computeVerificationCode(input: CertificateInput): String {
        val canonical = buildString {
            append(input.deviceModel).append('|')
            append(input.createdAtMs).append('|')
            append(input.valuation.weightedScore).append('|')
            append(input.imeiStatus).append('|')
            append(input.branding.shopName.trim()).append('|')
            append(input.branding.technicianTag.trim()).append('|')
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
            appendLine(if (input.branding.isCorporate) "CIHAZEKSPER KURUMSAL SERTIFIKA" else "CIHAZEKSPER GUVEN BELGESI")
            appendLine("Sertifika: $code")
            if (input.branding.shopName.isNotBlank()) {
                appendLine("Servis: ${input.branding.shopName.trim()}")
            }
            if (input.branding.shopContact.isNotBlank()) {
                appendLine("Iletisim: ${input.branding.shopContact.trim()}")
            }
            if (input.branding.technicianTag.isNotBlank()) {
                appendLine("Teknisyen: ${input.branding.technicianTag.trim()}")
            }
            appendLine("Tarih: $dateStr")
            appendLine("Cihaz: ${input.deviceModel}")
            appendLine("Skor: ${input.valuation.weightedScore}/100 (${input.valuation.conditionLabel})")
            appendLine("Deger: $valRange")
            appendLine("Test: $pass Gecti / $warn Uyari / $fail Kaldi")
            appendLine(String.format(Locale.US, "Pil: %.1f->%.1f C", input.batteryTempStartC, input.batteryTempEndC))
            input.stressTelemetry?.let { st ->
                val onset = st.throttlingOnsetTempC?.let { String.format(Locale.US, "Kisma %.1f C", it) } ?: "Kisma yok"
                appendLine(String.format(Locale.US, "Stres: Tepe %.1f C, %s", st.peakTempC, onset))
            }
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

        val darkBg = Paint().apply { color = Color.parseColor("#141B19") }
        val cardFill = Paint().apply { color = Color.parseColor("#F5F7F6") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#CBD5D1")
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

        val footerBrand = input.branding.shopName.trim().ifBlank { "CihazEksper" }

        fun drawFooter(canvas: Canvas, num: Int) {
            val lineY = PAGE_H - 34f
            canvas.drawLine(MARGIN, lineY, PAGE_W - MARGIN, lineY, borderPaint)
            canvas.drawText(
                "$footerBrand — Çevrimdışı Donanım Sertifikası | Kimlik: $code",
                MARGIN,
                PAGE_H - 20f,
                mutedPaint
            )
            val pText = "Sayfa $num"
            canvas.drawText(pText, PAGE_W - MARGIN - mutedPaint.measureText(pText), PAGE_H - 20f, mutedPaint)
        }

        // ===== UST BANNER + DUKKAN LOGOSU + QR KOD =====
        val headerH = 132f
        c.drawRect(0f, 0f, PAGE_W.toFloat(), headerH, darkBg)

        val shopLogoBmp = input.branding.logoPath.takeIf { it.isNotBlank() && File(it).exists() }?.let { path ->
            runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
        }

        var textLeft = MARGIN
        if (shopLogoBmp != null) {
            val logoBoxSize = 68f
            val logoBoxTop = 28f
            val logoBox = RectF(MARGIN, logoBoxTop, MARGIN + logoBoxSize, logoBoxTop + logoBoxSize)
            c.drawRoundRect(logoBox, 8f, 8f, Paint().apply { color = Color.WHITE })
            val pad = 5f
            val innerW = logoBoxSize - pad * 2
            val innerH = logoBoxSize - pad * 2
            val aspect = shopLogoBmp.width.toFloat() / shopLogoBmp.height.coerceAtLeast(1).toFloat()
            val drawW: Float
            val drawH: Float
            if (aspect >= 1f) {
                drawW = innerW
                drawH = innerW / aspect
            } else {
                drawH = innerH
                drawW = innerH * aspect
            }
            val dstLeft = MARGIN + pad + (innerW - drawW) / 2f
            val dstTop = logoBoxTop + pad + (innerH - drawH) / 2f
            c.drawBitmap(shopLogoBmp, null, RectF(dstLeft, dstTop, dstLeft + drawW, dstTop + drawH), null)
            shopLogoBmp.recycle()
            textLeft = MARGIN + logoBoxSize + 14f
        }

        val headerTitle = input.branding.shopName.trim().ifBlank { "CihazEksper" }
        val headerSubtitle = if (input.branding.isCorporate) {
            "CihazEksper Kurumsal Donanım Sertifikası"
        } else {
            "İkinci El Telefon Donanım Ekspertiz Belgesi"
        }
        val maxTitleChars = if (shopLogoBmp != null) 28 else 36
        c.drawText(trimText(headerTitle, maxTitleChars), textLeft, 34f, titlePaint)
        subHeaderPaint.color = Color.parseColor("#CBD5E1")
        c.drawText(headerSubtitle, textLeft, 50f, subHeaderPaint)

        val contactLine = listOfNotNull(
            input.branding.shopContact.trim().takeIf { it.isNotEmpty() },
            input.branding.technicianTag.trim().takeIf { it.isNotEmpty() }?.let { "Teknisyen: $it" }
        ).joinToString(" · ")

        var infoY = 68f
        if (contactLine.isNotBlank()) {
            c.drawText(trimText(contactLine, 52), textLeft, infoY, subHeaderPaint)
            infoY += 15f
        }
        subHeaderPaint.color = Color.parseColor("#72D5BE")
        c.drawText("Sertifika Kimliği: $code", textLeft, infoY, subHeaderPaint)
        subHeaderPaint.color = Color.parseColor("#CBD5E1")
        infoY += 15f
        c.drawText("Tarih: $dateStr", textLeft, infoY, subHeaderPaint)
        infoY += 15f
        c.drawText("Cihaz: ${trimText("${input.deviceModel} (${input.androidVersion})", 46)}", textLeft, infoY, subHeaderPaint)

        // Beyaz cerceveli QR Kod (sag ustte)
        val qrSize = 96f
        val qrLeft = PAGE_W - MARGIN - qrSize
        val qrTop = 18f
        val qrBox = RectF(qrLeft - 4f, qrTop - 4f, qrLeft + qrSize + 4f, qrTop + qrSize + 4f)
        c.drawRoundRect(qrBox, 6f, 6f, Paint().apply { color = Color.WHITE })
        c.drawBitmap(qrBitmap, null, RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize), null)

        var y = headerH + 16f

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

        // ===== STRES SICAKLIK <-> FPS / KISMA GRAFIGI (VARSA) =====
        val st = input.stressTelemetry
        if (st != null && st.samples.size >= 2) {
            c.drawText("Stres Termal Kısma Korelasyon Grafiği (Sıcaklık ↔ FPS)", MARGIN, y, sectionPaint)
            y += 10f

            val chartH = 74f
            val chartRect = RectF(MARGIN, y, PAGE_W - MARGIN, y + chartH)
            c.drawRoundRect(chartRect, 6f, 6f, cardFill)
            c.drawRoundRect(chartRect, 6f, 6f, borderPaint)

            val padL = MARGIN + 28f
            val padR = PAGE_W - MARGIN - 28f
            val padT = y + 10f
            val padB = y + chartH - 14f
            val plotW = (padR - padL).coerceAtLeast(20f)
            val plotH = (padB - padT).coerceAtLeast(20f)

            val samples = st.samples
            val useFps = st.gpuEnabled && samples.any { it.fps > 0 }
            val perfVals = samples.map { if (useFps) it.fps.toFloat() else it.cpuKops.toFloat() }
            val minPerf = (perfVals.filter { it > 0f }.minOrNull() ?: 0f).let { (it * 0.85f).coerceAtLeast(0f) }
            val maxPerf = (perfVals.maxOrNull() ?: 60f).coerceAtLeast(minPerf + 10f)
            val perfSpan = (maxPerf - minPerf).coerceAtLeast(10f)

            val minTemp = (samples.minOfOrNull { it.tempC } ?: 25f) - 1f
            val maxTemp = (samples.maxOfOrNull { it.tempC } ?: 45f) + 1f
            val tempSpan = (maxTemp - minTemp).coerceAtLeast(3f)
            val maxSec = samples.lastOrNull()?.elapsedSec?.coerceAtLeast(1) ?: 1

            fun px(sec: Int): Float = padL + (sec.toFloat() / maxSec.toFloat()).coerceIn(0f, 1f) * plotW

            val gridPaint = Paint().apply {
                color = Color.parseColor("#E2E8F0")
                strokeWidth = 0.7f
            }
            for (g in 0..2) {
                val gy = padT + plotH * (g / 2f)
                c.drawLine(padL, gy, padR, gy, gridPaint)
            }

            // Kisma barlari
            val throttleBarPaint = Paint().apply {
                color = Color.argb(65, 220, 38, 38)
                strokeWidth = (plotW / samples.size.coerceAtLeast(1)).coerceIn(2f, 8f)
            }
            samples.forEach { s ->
                if (s.throttlingPct > 0f) {
                    val bx = px(s.elapsedSec)
                    val bh = ((s.throttlingPct / 100f).coerceIn(0f, 1f)) * plotH
                    c.drawLine(bx, padB, bx, padB - bh, throttleBarPaint)
                }
            }

            // Performans cizgisi
            val perfPath = Path()
            var perfStarted = false
            samples.forEach { s ->
                val pv = if (useFps) s.fps.toFloat() else s.cpuKops.toFloat()
                if (pv > 0f) {
                    val x = px(s.elapsedSec)
                    val py = padB - (((pv - minPerf) / perfSpan).coerceIn(0f, 1f) * plotH)
                    if (!perfStarted) {
                        perfPath.moveTo(x, py)
                        perfStarted = true
                    } else {
                        perfPath.lineTo(x, py)
                    }
                }
            }
            if (perfStarted) {
                val perfLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#0E6B58")
                    style = Paint.Style.STROKE
                    strokeWidth = 1.8f
                }
                c.drawPath(perfPath, perfLinePaint)
            }

            // Sicaklik cizgisi
            val tempPath = Path()
            samples.forEachIndexed { idx, s ->
                val x = px(s.elapsedSec)
                val ty = padB - (((s.tempC - minTemp) / tempSpan).coerceIn(0f, 1f) * plotH)
                if (idx == 0) tempPath.moveTo(x, ty) else tempPath.lineTo(x, ty)
            }
            val tempLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D97706")
                style = Paint.Style.STROKE
                strokeWidth = 1.8f
            }
            c.drawPath(tempPath, tempLinePaint)

            // Kisma baslangic dikey cizgisi
            if (st.throttlingOnsetSec != null && st.throttlingOnsetTempC != null) {
                val ox = px(st.throttlingOnsetSec)
                val oy = padB - (((st.throttlingOnsetTempC - minTemp) / tempSpan).coerceIn(0f, 1f) * plotH)
                val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#DC2626")
                    style = Paint.Style.STROKE
                    strokeWidth = 1.2f
                    pathEffect = DashPathEffect(floatArrayOf(4f, 3f), 0f)
                }
                c.drawLine(ox, padT, ox, padB, dashPaint)
                c.drawCircle(ox, oy, 3.2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#DC2626") })
            }

            // Eksen etiketleri
            val miniAxisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#475569")
                textSize = 7.2f
            }
            c.drawText(if (useFps) "${maxPerf.toInt()}" else "${maxPerf.toInt()}K", MARGIN + 4f, padT + 5f, miniAxisPaint)
            c.drawText(if (useFps) "${minPerf.toInt()}" else "${minPerf.toInt()}K", MARGIN + 4f, padB, miniAxisPaint)
            val maxTStr = String.format(Locale.US, "%.0fC", maxTemp)
            val minTStr = String.format(Locale.US, "%.0fC", minTemp)
            c.drawText(maxTStr, padR + 3f, padT + 5f, miniAxisPaint)
            c.drawText(minTStr, padR + 3f, padB, miniAxisPaint)
            c.drawText("0 sn", padL, y + chartH - 4f, miniAxisPaint)
            val endSecStr = "$maxSec sn"
            c.drawText(endSecStr, padR - miniAxisPaint.measureText(endSecStr), y + chartH - 4f, miniAxisPaint)

            y += chartH + 11f
            val onsetSummary = if (st.throttlingOnsetTempC != null && st.throttlingOnsetSec != null) {
                String.format(Locale.US, "Kısma başlangıcı: %.1f C (%d. sn)", st.throttlingOnsetTempC, st.throttlingOnsetSec)
            } else {
                "Kısma gözlenmedi"
            }
            c.drawText(
                String.format(
                    Locale.US,
                    "Yeşil: %s   |   Turuncu: Sıcaklık (Tepe %.1f C)   |   %s (Tepe kısma %%%.0f)",
                    if (useFps) "FPS" else "CPU",
                    st.peakTempC,
                    onsetSummary,
                    st.peakThrottlingPct
                ),
                MARGIN,
                y,
                mutedPaint
            )
            y += 14f
        }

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
        if (y + 56f > PAGE_H - 46f) {
            drawFooter(c, pageNum)
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
            c = page.canvas
            y = MARGIN
        }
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
                c.drawText("$footerBrand Sertifika — $code (Devam)", MARGIN, y + 10f, sectionPaint)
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
