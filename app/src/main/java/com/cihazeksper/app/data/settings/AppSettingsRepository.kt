package com.cihazeksper.app.data.settings

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

enum class ThemeMode(val label: String) {
    SYSTEM("Sistem"),
    LIGHT("Açık"),
    DARK("Koyu")
}

enum class OperationMode(val label: String, val shortLabel: String, val description: String) {
    STANDARD(
        label = "Standart",
        shortLabel = "Standart",
        description = "Ek yetki gerektirmeyen donanım testleri"
    ),
    ROOT_LIBSU(
        label = "Gelişmiş Servis",
        shortLabel = "Root",
        description = "Salt-okunur libsu ile 20 donanım ve çekirdek denetimi"
    )
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val operationMode: OperationMode = OperationMode.STANDARD,
    val compareDefaultDiffOnly: Boolean = false,
    val compareShowPriceDelta: Boolean = true,
    val stressThermalLimitC: Float = 45f,
    val stressDefaultDurationSec: Int = 30,
    val screenAutoMaxBrightness: Boolean = false,
    val reportIncludeValuation: Boolean = true,
    val technicianTag: String = "",
    val shopName: String = "",
    val shopContact: String = "",
    val shopLogoPath: String = "",
    val shopLogoVersion: Long = 0L
) {
    val isRootMode: Boolean get() = operationMode == OperationMode.ROOT_LIBSU
    val hasCorporateBranding: Boolean get() = shopName.isNotBlank() || shopLogoPath.isNotBlank()
}

class AppSettingsRepository(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): AppSettings {
        val themeName = prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)
        val theme = runCatching { ThemeMode.valueOf(themeName ?: "") }.getOrDefault(ThemeMode.SYSTEM)
        val modeName = prefs.getString(KEY_MODE, OperationMode.STANDARD.name)
        val mode = runCatching { OperationMode.valueOf(modeName ?: "") }.getOrDefault(OperationMode.STANDARD)
        return AppSettings(
            themeMode = theme,
            operationMode = mode,
            compareDefaultDiffOnly = prefs.getBoolean(KEY_COMPARE_DIFF_ONLY, false),
            compareShowPriceDelta = prefs.getBoolean(KEY_COMPARE_PRICE_DELTA, true),
            stressThermalLimitC = prefs.getFloat(KEY_STRESS_THERMAL_C, 45f).coerceIn(40f, 52f),
            stressDefaultDurationSec = prefs.getInt(KEY_STRESS_DURATION, 30).let {
                if (it in listOf(15, 30, 60)) it else 30
            },
            screenAutoMaxBrightness = prefs.getBoolean(KEY_SCREEN_MAX_BRIGHT, false),
            reportIncludeValuation = prefs.getBoolean(KEY_REPORT_VALUATION, true),
            technicianTag = prefs.getString(KEY_TECH_TAG, "").orEmpty().take(40),
            shopName = prefs.getString(KEY_SHOP_NAME, "").orEmpty().take(42),
            shopContact = prefs.getString(KEY_SHOP_CONTACT, "").orEmpty().take(48),
            shopLogoPath = prefs.getString(KEY_SHOP_LOGO_PATH, "").orEmpty().let { p ->
                if (p.isNotBlank() && File(p).exists()) p else ""
            },
            shopLogoVersion = prefs.getLong(KEY_SHOP_LOGO_VER, 0L)
        )
    }

    fun save(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_THEME, settings.themeMode.name)
            .putString(KEY_MODE, settings.operationMode.name)
            .putBoolean(KEY_COMPARE_DIFF_ONLY, settings.compareDefaultDiffOnly)
            .putBoolean(KEY_COMPARE_PRICE_DELTA, settings.compareShowPriceDelta)
            .putFloat(KEY_STRESS_THERMAL_C, settings.stressThermalLimitC)
            .putInt(KEY_STRESS_DURATION, settings.stressDefaultDurationSec)
            .putBoolean(KEY_SCREEN_MAX_BRIGHT, settings.screenAutoMaxBrightness)
            .putBoolean(KEY_REPORT_VALUATION, settings.reportIncludeValuation)
            .putString(KEY_TECH_TAG, settings.technicianTag.trim().take(40))
            .putString(KEY_SHOP_NAME, settings.shopName.trim().take(42))
            .putString(KEY_SHOP_CONTACT, settings.shopContact.trim().take(48))
            .putString(KEY_SHOP_LOGO_PATH, settings.shopLogoPath)
            .putLong(KEY_SHOP_LOGO_VER, settings.shopLogoVersion)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "cihaz_eksper_settings"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_MODE = "operation_mode"
        private const val KEY_COMPARE_DIFF_ONLY = "compare_diff_only"
        private const val KEY_COMPARE_PRICE_DELTA = "compare_price_delta"
        private const val KEY_STRESS_THERMAL_C = "stress_thermal_limit_c"
        private const val KEY_STRESS_DURATION = "stress_default_duration_sec"
        private const val KEY_SCREEN_MAX_BRIGHT = "screen_auto_max_brightness"
        private const val KEY_REPORT_VALUATION = "report_include_valuation"
        private const val KEY_TECH_TAG = "technician_tag"
        private const val KEY_SHOP_NAME = "shop_name"
        private const val KEY_SHOP_CONTACT = "shop_contact"
        private const val KEY_SHOP_LOGO_PATH = "shop_logo_path"
        private const val KEY_SHOP_LOGO_VER = "shop_logo_version"

        fun importShopLogo(context: Context, uri: Uri): Result<String> {
            return runCatching {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                } ?: error("Görsel okunamadı")

                val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight).coerceAtLeast(1)
                var sample = 1
                while (maxDim / sample > 512) {
                    sample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: error("Görsel çözümlenemedi")

                val targetMax = 256f
                val scale = (targetMax / max(decoded.width, decoded.height).coerceAtLeast(1)).coerceAtMost(1f)
                val finalBmp = if (scale < 1f) {
                    val w = (decoded.width * scale).toInt().coerceAtLeast(1)
                    val h = (decoded.height * scale).toInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(decoded, w, h, true).also {
                        if (it !== decoded) decoded.recycle()
                    }
                } else {
                    decoded
                }

                val outFile = File(context.applicationContext.filesDir, "shop_logo.png")
                FileOutputStream(outFile).use { fos ->
                    finalBmp.compress(Bitmap.CompressFormat.PNG, 95, fos)
                    fos.flush()
                }
                finalBmp.recycle()
                outFile.absolutePath
            }
        }

        fun removeShopLogo(context: Context) {
            runCatching {
                val outFile = File(context.applicationContext.filesDir, "shop_logo.png")
                if (outFile.exists()) outFile.delete()
            }
        }
    }
}
