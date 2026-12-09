package com.cihazeksper.app.hardware

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import com.cihazeksper.app.data.model.DeviceSnapshot
import java.util.Locale

/**
 * Temel cihaz özetini (model, RAM, CPU, sensör sayısı, pil seviyesi/sıcaklığı ve ağ durumu)
 * tamamen güvenli ve offline-uyumlu biçimde okur.
 */
object DeviceInfoProvider {

    fun readNetworkStatus(context: Context): Pair<Boolean, String> {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false to "Çevrimdışı (Offline)"
            val network = cm.activeNetwork ?: return false to "Çevrimdışı (Offline)"
            val caps = cm.getNetworkCapabilities(network) ?: return false to "Çevrimdışı (Offline)"
            val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            if (!hasInternet) return false to "Çevrimdışı (Offline)"

            val transport = when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi Bağlı"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobil Veri Bağlı"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet Bağlı"
                else -> "Ağ Bağlı"
            }
            true to transport
        }.getOrDefault(false to "Çevrimdışı (Offline)")
    }

    fun readSnapshot(context: Context): DeviceSnapshot {
        val model = runCatching {
            "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}".trim()
        }.getOrDefault("Android Cihaz").ifBlank { "Android Cihaz" }

        val androidVer = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"

        val totalRamGb = runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            am.getMemoryInfo(memInfo)
            String.format(Locale.US, "%.1f GB", memInfo.totalMem / (1024.0 * 1024.0 * 1024.0))
        }.getOrDefault("Bilinmiyor")

        val cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)

        val sensorCount = runCatching {
            val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            sm.getSensorList(Sensor.TYPE_ALL).size
        }.getOrDefault(0)

        val (tempC, pct) = runCatching {
            val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val rawTemp = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
            val t = (rawTemp / 10f).coerceIn(-20f, 100f)
            val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val p = if (level >= 0 && scale > 0) ((level * 100) / scale).coerceIn(0, 100) else 0
            t to p
        }.getOrDefault(0f to 0)

        val (hasNet, netLabel) = readNetworkStatus(context)

        return DeviceSnapshot(
            deviceModel = model,
            androidVersion = androidVer,
            totalRamGb = totalRamGb,
            cpuCores = cpuCores,
            sensorCount = sensorCount,
            batteryTempC = tempC,
            batteryLevelPct = pct,
            isOfflineReady = true,
            hasInternet = hasNet,
            networkLabel = netLabel
        )
    }
}
