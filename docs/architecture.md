# Nihai Teknik Mimari ve Veri Modeli (`v0.3.8`, `versionCode = 10`)

![CihazEksper Nihai Mimari Diyagramı](architecture-final.png)

## 1. Katmanlı Mimari Özeti (MVVM + %100 Offline-First)

Uygulama, **sıfır `INTERNET` izni** ve **canlı donanım sensörleri** kişisel kısıtı doğrultusunda 4 net katmana ayrılmıştır:

```text
[1. Sunum Katmanı — Jetpack Compose (MainActivity + 14 Ekran)]
  DashboardScreen · HardwareInventoryScreen · ScreenTestScreen · BatteryChargingTestScreen
  AudioVibrationTestScreen · SensorTestScreen · StressTestScreen · StorageBenchmarkScreen
  BiometricCameraKeysScreen · ConnectivityImeiScreen · ReportSummaryScreen · HistoryScreen
  CompareReportsScreen (İkili & Toplu) · SettingsScreen (Esnaf Pro & Mod) · RootDiagnosticsScreen
          │  Events / Callbacks                     ▲ StateFlow<InspectionUiState>
          ▼                                         │
[2. ViewModel Katmanı]
  InspectionViewModel (AndroidViewModel · viewModelScope · Dispatchers.IO · onCleared db.close)
          │
          ▼
[3. Donanım Probları, İş Mantığı ve Sertifika Motorları]
  ├─ Standart Problar : DeviceInfoProvider · Gpu3DStressRenderer (OpenGL ES 2.0) · ImeiValidator
  │                     Android APIs (SensorManager, BatteryManager, AudioRecord, Camera2,
  │                     NfcAdapter.enableReaderMode, BiometricPrompt, StatFs, LocationManager)
  ├─ Değerleme        : DeviceValuationEngine (ağırlıklı 0–100 skor + parça bazlı TL kesintisi)
  ├─ Sertifika / Çıktı: PdfCertificateGenerator (A4 PDF + Logo + SHA-256 CE-... + ZXing QR + Termal Grafik)
  │                     ReportExporter (ACTION_SEND paylaşım, pano, TXT dışa aktarma)
  └─ Derin Servis     : RootDiagnosticsEngine (libsu:core:6.0.0 — varsayılan kapalı, salt-okunur 12 modül)
          │
          ▼
[4. Yerel Veri Katmanı (App-Private Storage — %100 Offline)]
  ├─ InspectionDatabaseHelper (SQLiteOpenHelper — cihaz_eksper.db v2, 3 tablo, sabit 2 sorgu, CASCADE)
  ├─ AppSettingsRepository (SharedPreferences — çalışma modu, test ayarları, Esnaf Pro kimlik)
  └─ Yerel Dosyalar (filesDir/shop_logo.png, cacheDir/reports/*.pdf via FileProvider)
```

---

## 2. Hafta 2 Planlanan vs. Nihai (`v0.3.8`) Mimari Değişiklikleri

| Alan | Hafta 2 İlk Tasarım | Nihai Uygulama (`v0.3.8`) | Neden Değişti? |
| :--- | :--- | :--- | :--- |
| **Yerel DB Motoru** | Room (`InspectionDao`) | Doğrudan `SQLiteOpenHelper` (`InspectionDatabaseHelper.kt`) | KSP/kapt derleme bağımlılığı olmadan sıfır ek boyutla tam SQL kontrolü, `FOREIGN KEY ON DELETE CASCADE`, indeks ve sabit 2 sorgulu (`N+1`'siz) okuma sağladı. |
| **ViewModel Sayısı** | 3 ayrı ViewModel (`Dashboard`, `Inspection`, `Report`) | Tek paylaşılan `InspectionViewModel` (`StateFlow<InspectionUiState>`) | Tüm test ekranları, stres zaman serisi (`StressTelemetrySummary`), fiziksel ses tuşları ve Rapor/Geçmiş tek oturum state'ini tutarlı paylaşır; döndürme/katlamada veri kaybolmaz. |
| **Ekran Sayısı** | 6 ekran (temel ekspertiz akışı) | 14 ekran + 12 bağımsız Root servis modülü | 3B OpenGL ES stres + termal kısma grafiği, Depolama I/O, Biyometrik/Kamera/Tuşlar, NFC kart okuma, Ayarlar (Esnaf Pro logo), İkili/Toplu Kıyaslama ve opsiyonel Root teşhisi eklendi. |
| **Sertifika & Değerleme** | Yalnız ham 0–100 skor + metin özet | `DeviceValuationEngine` + `PdfCertificateGenerator` (A4 PDF + Logo + QR + SHA-256) | Alıcı-satıcı güven kanıtı ve Freemium "Esnaf Pro" gelir modelini somutlaştırmak için eklendi. |

---

## 3. Üç Mimari Karşılaştırması (Kişisel Kısıt Gerekçesi)

| Kriter | Firebase (Firestore) | REST API (Özel Backend) | Yerel SQLite *(Seçilen)* |
| :--- | :--- | :--- | :--- |
| **Offline Çalışma** | Kısıtlı cache; ilk kurulum ve senkronizasyon internet ister | İnternet olmadan çalışmaz (ek yerel cache gerekir) | **%100 çevrimdışı** çalışır, SIM/Wi-Fi gerekmez |
| **Gecikme / Hız** | Ağ gecikmesine bağlı | Sunucu + ağ gecikmesine bağlı | Milisaniye düzeyinde anlık okuma/yazma |
| **Maliyet & Gizlilik** | Kota aşımında ücretli, SDK büyük, veri buluta çıkar | Sunucu hosting, SSL ve API bakımı gerekir | Sıfır sunucu maliyeti, sıfır `INTERNET` izni, PEGI 3 |
| **Dezavantajı** | **Seçilmeme nedeni:** 2. el alımında cihaz genelde internetsizdir; bulut bağımlılığı kişisel kısıta aykırıdır. | **Seçilmeme nedeni:** Tek cihazda yerel donanım testi için sunucu kurmak gereksiz yük yaratır ve offline ortamda çalışmaz. | Cihazlar arası otomatik bulut senkronizasyonu yoktur (paylaşım çevrimdışı PDF+QR ve metin dışa aktarma ile çözülür). |

---

## 4. Nihai Veri Modeli (`cihaz_eksper.db`, Şema v2)

| Tablo / Depo | Sütunlar / Anahtarlar | Nerede Tutulur? | Kim Erişebilir? |
| :--- | :--- | :--- | :--- |
| `inspections` | `id (PK)`, `deviceModel`, `androidVersion`, `createdAtEpochMs`, `healthScore (0–100)`, `batteryTempStartC`, `batteryTempEndC`, `imeiStatus`, `notes` | Cihaz içi SQLite (`cihaz_eksper.db`) | Yalnız uygulama (App-private) |
| `test_results` | `id (PK)`, `inspectionId (FK -> inspections.id ON DELETE CASCADE)`, `category`, `testName`, `status (PASS/WARN/FAIL)`, `measuredValue`, `durationMs` + `idx_test_results_inspectionId` | Cihaz içi SQLite (`cihaz_eksper.db`) | Yalnız uygulama (App-private) |
| `device_snapshots` | `id (PK)`, `inspectionId (FK -> inspections.id ON DELETE CASCADE)`, `totalRamGb`, `cpuCores`, `sensorCount`, `batteryLevelPct` | Cihaz içi SQLite (`cihaz_eksper.db`) | Yalnız uygulama (App-private) |
| `cihaz_eksper_settings` | `operation_mode`, `compare_diff_only`, `compare_price_delta`, `stress_thermal_limit_c`, `stress_default_duration_sec`, `screen_auto_max_brightness`, `report_include_valuation`, `technician_tag`, `shop_name`, `shop_contact`, `shop_logo_path`, `shop_logo_version` | SharedPreferences (`MODE_PRIVATE`) | Yalnız uygulama (App-private) |
| `shop_logo.png` & `reports/*.pdf` | Esnaf Pro dükkan logosu (max 256×256 PNG) ve geçici paylaşılan PDF sertifikaları | `filesDir` ve `cacheDir/reports` (`FileProvider` ile yalnız paylaşım anında geçici okuma izni) | Yalnız uygulama; PDF yalnız kullanıcının seçtiği uygulamayla paylaşılır |
