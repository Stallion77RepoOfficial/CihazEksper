package com.cihazeksper.app.hardware

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.display.DisplayManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.nfc.NfcAdapter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Display
import com.cihazeksper.app.data.model.DeviceSnapshot
import com.cihazeksper.app.data.model.HardwareCapability
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Root gerektirmeden cihaz ozetini ve donanim varlik envanterini (22+ bilesen) okur.
 */
object DeviceInfoProvider {

    fun readNetworkStatus(context: Context): Pair<Boolean, String> {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false to "Çevrimdışı"
            val network = cm.activeNetwork ?: return false to "Çevrimdışı"
            val caps = cm.getNetworkCapabilities(network) ?: return false to "Çevrimdışı"
            if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                return false to "Çevrimdışı"
            }
            val label = when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Hücresel"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                else -> "Bağlı"
            }
            true to label
        }.getOrDefault(false to "Çevrimdışı")
    }

    fun probeCapabilities(context: Context): List<HardwareCapability> {
        val pm = context.packageManager
        val sm = runCatching { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }.getOrNull()
        val list = mutableListOf<HardwareCapability>()

        fun hasSensor(type: Int): Boolean =
            sm?.getDefaultSensor(type, true) != null || sm?.getDefaultSensor(type, false) != null ||
                (sm?.getSensorList(type)?.isNotEmpty() == true)

        // Baglanti ve Radyo
        list += HardwareCapability("wifi", "Bağlantı", "Wi-Fi", pm.hasSystemFeature(PackageManager.FEATURE_WIFI), if (pm.hasSystemFeature(PackageManager.FEATURE_WIFI)) "Destekleniyor" else "Yok")
        list += HardwareCapability("bt", "Bağlantı", "Bluetooth", pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH), if (pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)) "BLE destekli" else if (pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH)) "Klasik" else "Yok")
        val nfcAdapter = runCatching { NfcAdapter.getDefaultAdapter(context) }.getOrNull()
        val hasNfc = pm.hasSystemFeature(PackageManager.FEATURE_NFC) || nfcAdapter != null
        list += HardwareCapability("nfc", "Bağlantı", "NFC", hasNfc, when { !hasNfc -> "Yok"; nfcAdapter?.isEnabled == true -> "Açık"; else -> "Kapalı" })
        list += HardwareCapability("cellular", "Bağlantı", "Hücresel Ağ", pm.hasSystemFeature(PackageManager.FEATURE_TELEPHONY), if (pm.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)) "Modem mevcut" else "Yok")
        list += HardwareCapability("gps", "Bağlantı", "GPS / GNSS", pm.hasSystemFeature(PackageManager.FEATURE_LOCATION_GPS), if (pm.hasSystemFeature(PackageManager.FEATURE_LOCATION_GPS)) "Alıcı mevcut" else "Yok")

        // Biyometrik ve Guvenlik
        val hasFp = pm.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
        list += HardwareCapability("fingerprint", "Biyometrik", "Parmak İzi", hasFp, if (hasFp) "Sensör mevcut" else "Yok")
        val hasFace = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && pm.hasSystemFeature(PackageManager.FEATURE_FACE)
        list += HardwareCapability("face", "Biyometrik", "Yüz Tanıma", hasFace, if (hasFace) "Donanım destekli" else "Yok")
        val hasStrongBox = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && pm.hasSystemFeature(PackageManager.FEATURE_STRONGBOX_KEYSTORE)
        list += HardwareCapability("strongbox", "Biyometrik", "StrongBox Güvenlik", hasStrongBox, if (hasStrongBox) "Var" else "Standart TEE")

        // Kamera ve Ses
        var backCam = 0
        var frontCam = 0
        var hasFlash = pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)
        runCatching {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            for (id in cm.cameraIdList) {
                val ch = cm.getCameraCharacteristics(id)
                when (ch.get(CameraCharacteristics.LENS_FACING)) {
                    CameraCharacteristics.LENS_FACING_BACK -> backCam++
                    CameraCharacteristics.LENS_FACING_FRONT -> frontCam++
                }
                if (ch.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true) hasFlash = true
            }
        }
        list += HardwareCapability("camera_back", "Kamera ve Ses", "Arka Kamera", backCam > 0, if (backCam > 0) "$backCam sensör" else "Yok")
        list += HardwareCapability("camera_front", "Kamera ve Ses", "Ön Kamera", frontCam > 0, if (frontCam > 0) "$frontCam sensör" else "Yok")
        list += HardwareCapability("flash", "Kamera ve Ses", "Kamera Flaşı", hasFlash, if (hasFlash) "LED flaş" else "Yok")
        list += HardwareCapability("mic", "Kamera ve Ses", "Mikrofon", pm.hasSystemFeature(PackageManager.FEATURE_MICROPHONE), if (pm.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)) "Var" else "Yok")

        val wiredConnected = runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any {
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_USB_DEVICE
            }
        }.getOrDefault(false)
        list += HardwareCapability("headset", "Kamera ve Ses", "Kablolu Kulaklık / USB-C", true, if (wiredConnected) "Takılı" else "Takılı değil")

        val hasVib = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.hasVibrator()
            } else {
                @Suppress("DEPRECATION")
                (context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator).hasVibrator()
            }
        }.getOrDefault(false)
        list += HardwareCapability("vibrator", "Kamera ve Ses", "Titreşim Motoru", hasVib, if (hasVib) "Var" else "Yok")

        // Ekran ve Guc
        val (hz, hdr) = readDisplayInfo(context)
        list += HardwareCapability("display", "Ekran ve Güç", "Ekran Yenileme", true, "$hz Hz" + if (hdr) " (HDR)" else "")
        list += HardwareCapability("multitouch", "Ekran ve Güç", "Çoklu Dokunma", pm.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN_MULTITOUCH_DISTINCT), if (pm.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN_MULTITOUCH_DISTINCT)) "Çok noktalı" else "Temel")
        val batteryIntent = runCatching { context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }.getOrNull()
        val plugged = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val wirelessActive = plugged == BatteryManager.BATTERY_PLUGGED_WIRELESS
        list += HardwareCapability("wireless_charge", "Ekran ve Güç", "Kablosuz Şarj", true, if (wirelessActive) "Aktif" else "Ped ile test edilir")

        // Sensorler
        list += HardwareCapability("accel", "Sensörler", "İvmeölçer", hasSensor(Sensor.TYPE_ACCELEROMETER), if (hasSensor(Sensor.TYPE_ACCELEROMETER)) "Var" else "Yok")
        list += HardwareCapability("gyro", "Sensörler", "Jiroskop", hasSensor(Sensor.TYPE_GYROSCOPE), if (hasSensor(Sensor.TYPE_GYROSCOPE)) "Var" else "Yok")
        list += HardwareCapability("mag", "Sensörler", "Manyetometre", hasSensor(Sensor.TYPE_MAGNETIC_FIELD), if (hasSensor(Sensor.TYPE_MAGNETIC_FIELD)) "Var" else "Yok")
        list += HardwareCapability("prox", "Sensörler", "Yakınlık Sensörü", hasSensor(Sensor.TYPE_PROXIMITY), if (hasSensor(Sensor.TYPE_PROXIMITY)) "Var" else "Yok")
        list += HardwareCapability("light", "Sensörler", "Ortam Işığı", hasSensor(Sensor.TYPE_LIGHT), if (hasSensor(Sensor.TYPE_LIGHT)) "Var" else "Yok")
        list += HardwareCapability("baro", "Sensörler", "Barometre", hasSensor(Sensor.TYPE_PRESSURE), if (hasSensor(Sensor.TYPE_PRESSURE)) "Var" else "Yok")
        list += HardwareCapability("step", "Sensörler", "Adım Sayar", hasSensor(Sensor.TYPE_STEP_COUNTER), if (hasSensor(Sensor.TYPE_STEP_COUNTER)) "Var" else "Yok")

        return list
    }

    private fun readDisplayInfo(context: Context): Pair<Int, Boolean> {
        return runCatching {
            val dm = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
            val d = dm.getDisplay(Display.DEFAULT_DISPLAY)
            val hz = d?.refreshRate?.roundToInt()?.coerceAtLeast(30) ?: 60
            val hdr = d?.isHdr == true
            hz to hdr
        }.getOrDefault(60 to false)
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
        }.getOrDefault("-")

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

        val (freeGb, totalGb) = runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            val free = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)
            val tot = stat.totalBytes / (1024.0 * 1024.0 * 1024.0)
            String.format(Locale.US, "%.1f GB", free) to String.format(Locale.US, "%.0f GB", tot)
        }.getOrDefault("-" to "-")

        val (hz, _) = readDisplayInfo(context)
        val (hasNet, netLabel) = readNetworkStatus(context)
        val caps = probeCapabilities(context)

        return DeviceSnapshot(
            deviceModel = model,
            androidVersion = androidVer,
            totalRamGb = totalRamGb,
            cpuCores = cpuCores,
            sensorCount = sensorCount,
            batteryTempC = tempC,
            batteryLevelPct = pct,
            storageFreeGb = freeGb,
            storageTotalGb = totalGb,
            refreshRateHz = hz,
            isOfflineReady = true,
            hasInternet = hasNet,
            networkLabel = netLabel,
            capabilities = caps
        )
    }
}
