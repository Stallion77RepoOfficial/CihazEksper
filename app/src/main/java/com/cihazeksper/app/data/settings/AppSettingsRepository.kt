package com.cihazeksper.app.data.settings

import android.content.Context

enum class OperationMode(val label: String, val shortLabel: String, val description: String) {
    STANDARD(
        label = "Standart (Root'suz)",
        shortLabel = "Standart",
        description = "Tüm Android cihazlarda ek yetki gerektirmeden çalışır."
    ),
    ROOT_LIBSU(
        label = "Gelişmiş Servis (Root / libsu)",
        shortLabel = "Root (libsu)",
        description = "Salt-okunur libsu kabuğu ile pil döngüsü, SOH %, UFS ömrü, Knox, termal bölgeler ve oto IMEI okur."
    )
}

data class AppSettings(
    val operationMode: OperationMode = OperationMode.STANDARD,
    val compareDefaultDiffOnly: Boolean = false,
    val compareShowPriceDelta: Boolean = true,
    val stressThermalLimitC: Float = 45f,
    val stressDefaultDurationSec: Int = 30,
    val screenAutoMaxBrightness: Boolean = false,
    val reportIncludeValuation: Boolean = true,
    val technicianTag: String = ""
) {
    val isRootMode: Boolean get() = operationMode == OperationMode.ROOT_LIBSU
}

class AppSettingsRepository(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): AppSettings {
        val modeName = prefs.getString(KEY_MODE, OperationMode.STANDARD.name)
        val mode = runCatching { OperationMode.valueOf(modeName ?: "") }.getOrDefault(OperationMode.STANDARD)
        return AppSettings(
            operationMode = mode,
            compareDefaultDiffOnly = prefs.getBoolean(KEY_COMPARE_DIFF_ONLY, false),
            compareShowPriceDelta = prefs.getBoolean(KEY_COMPARE_PRICE_DELTA, true),
            stressThermalLimitC = prefs.getFloat(KEY_STRESS_THERMAL_C, 45f).coerceIn(40f, 52f),
            stressDefaultDurationSec = prefs.getInt(KEY_STRESS_DURATION, 30).let {
                if (it in listOf(15, 30, 60)) it else 30
            },
            screenAutoMaxBrightness = prefs.getBoolean(KEY_SCREEN_MAX_BRIGHT, false),
            reportIncludeValuation = prefs.getBoolean(KEY_REPORT_VALUATION, true),
            technicianTag = prefs.getString(KEY_TECH_TAG, "").orEmpty().take(40)
        )
    }

    fun save(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_MODE, settings.operationMode.name)
            .putBoolean(KEY_COMPARE_DIFF_ONLY, settings.compareDefaultDiffOnly)
            .putBoolean(KEY_COMPARE_PRICE_DELTA, settings.compareShowPriceDelta)
            .putFloat(KEY_STRESS_THERMAL_C, settings.stressThermalLimitC)
            .putInt(KEY_STRESS_DURATION, settings.stressDefaultDurationSec)
            .putBoolean(KEY_SCREEN_MAX_BRIGHT, settings.screenAutoMaxBrightness)
            .putBoolean(KEY_REPORT_VALUATION, settings.reportIncludeValuation)
            .putString(KEY_TECH_TAG, settings.technicianTag.trim().take(40))
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "cihaz_eksper_settings"
        private const val KEY_MODE = "operation_mode"
        private const val KEY_COMPARE_DIFF_ONLY = "compare_diff_only"
        private const val KEY_COMPARE_PRICE_DELTA = "compare_price_delta"
        private const val KEY_STRESS_THERMAL_C = "stress_thermal_limit_c"
        private const val KEY_STRESS_DURATION = "stress_default_duration_sec"
        private const val KEY_SCREEN_MAX_BRIGHT = "screen_auto_max_brightness"
        private const val KEY_REPORT_VALUATION = "report_include_valuation"
        private const val KEY_TECH_TAG = "technician_tag"
    }
}
