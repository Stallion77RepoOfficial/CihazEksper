# Final Oturumu — Sunum, Canlı Demo, Kod Savunması ve Change Request Kılavuzu (`v0.3.8`)

**Öğrenci:** Berke Gülaçar (`231903046`) · **Proje:** CihazEksper (`com.cihazeksper`) · **Son Sürüm:** `v0.3.8` (`versionCode = 10`)

---

## 1. 5 Dakikalık Sunum Akışı

1. **Problem (45 sn):** İkinci el telefon alım-satımında alıcılar ölü piksel, dokunmatik kör nokta, temassız şarj soketi, bozuk sensör ve yük altında gizli ısınma/kısma (throttling) gibi arızaları 2 dakikada test edemiyor. Satıcı ve esnaf ise cihazın sağlamlığını kanıtlayacak çevrimdışı bir güven belgesi sunamıyor.
2. **Hedef Kullanıcılar (45 sn):**
   - *Mert (Öğrenci/Alıcı):* İnternetsiz ortamda 2 dakikada hızlı kontrol.
   - *Hakan (Telefon Esnafı):* Günde 5–10 cihazı standart sırayla test, dükkan logolu PDF+QR sertifika ve Toplu Kıyaslama.
   - *Selin (Bireysel Satıcı):* İlanına doğrulanabilir 0–100 skorlu rapor ekleme.
3. **Çözüm ve Kişisel Kısıt (1.5 dk):** **Canlı Donanım Sensörleri + %100 Çevrimdışı (Offline) Çalışma.** `INTERNET` izni hiç yok; tüm testler doğrudan Android donanım servisleri (`SensorManager`, `BatteryManager`, `AudioRecord`, `Camera2`, `OpenGL ES`, `NfcAdapter`, `BiometricPrompt`) üzerinden çalışır ve `cihaz_eksper.db` SQLite veritabanına kaydedilir.
4. **Mimari & Öne Çıkan Kararlar (1 dk):** 4 katmanlı MVVM (`Jetpack Compose -> InspectionViewModel -> Donanım/Sertifika Motorları -> SQLite`), reklamsız Freemium (Esnaf Pro = dükkan logolu PDF+QR + Toplu Kıyaslama), varsayılan kapalı opsiyonel salt-okunur Root servis modu (`libsu`).
5. **AI Kullanım Özeti (1 dk):** 6 haftada `35` AI günlüğü satırı; AI'ın 664 cihazı eleyen manifest hatasını, SQLite N+1 / döndürme state kaybını, Main Thread mikrofon donmasını ve Root false positive uyarılarını yakalayıp gerçek cihazda düzelttim.

---

## 2. 5 Dakikalık Canlı Demo Sırası (Uçak Modu / İnternetsiz!)

1. **Uçak modunu aç** → Uygulamanın internetsiz ve sıfır çökme ile açıldığını göster (**Ana Sayfa** + **Donanım Envanteri** `24/24`).
2. **Biyometrik, Kamera ve Tuşlar** → `Doğrulamayı Başlat` ile canlı `BiometricPrompt` eşleşmesini (`Bekliyor -> Geçti`) ve yan ses tuşlarını göster.
3. **CPU / GPU / RAM 3B Stres** (`15 sn`) → Tam ekran OpenGL ES 3B sahne + canlı HUD sparkline + bitişte **Sıcaklık ve Kısma Eğrisi** (`Kısma Başlangıcı` işaretçisi).
4. **Ayarlar (Esnaf Pro)** → Dükkan logosu + firma adı alanlarını ve en altta `v0.3.8, Kod 10` sürüm bilgisini göster.
5. **Rapor + QR + Toplu Kıyaslama** → Ağırlıklı skor, parça bazlı TL tahmini, **QR Güven Belgesi (`CE-...`)** önizlemesi, PDF paylaşımı ve **Geçmiş Raporları Karşılaştır -> Toplu Kıyaslama** sekmesi.

---

## 3. Hangi Özellik Hangi Dosyada? (Change Request Haritası)

| Özellik / Değişiklik İstendiğinde | Dosya Yolu | Ana Sınıf / Fonksiyon |
| :--- | :--- | :--- |
| Rota, oturum state, ses tuşları, sıfırlama | `viewmodel/InspectionViewModel.kt` | `AppRoute`, `InspectionUiState`, `recordResult`, `resetSession`, `saveCurrentReportOffline` |
| Ekran geçişleri ve tuş yakalama | `MainActivity.kt` | `dispatchKeyEvent`, `when (state.route)` |
| Ana sayfa kartları (Standart / Root dinamik) | `ui/DashboardScreen.kt` | `DashboardScreen`, `TestTile` |
| SQLite tabloları, indeks, CRUD (sabit 2 sorgu) | `data/local/InspectionDatabaseHelper.kt` | `onCreate`, `saveInspection`, `loadAllInspections`, `deleteInspection` |
| Ayarlar ve Esnaf Pro logo kaydı | `data/settings/AppSettingsRepository.kt` | `AppSettings`, `load`, `save`, `importShopLogo`, `removeShopLogo` |
| Ayarlar arayüzü (Mod, Esnaf Pro, Sürüm) | `ui/screens/SettingsScreen.kt` | `SettingsScreen` |
| Parça bazlı TL değer tahmini ve ağırlıklı skor | `data/valuation/DeviceValuationEngine.kt` | `specs`, `estimateBaseReferenceTry`, `evaluate`, `evaluateSaved` |
| A4 PDF + Logo + QR + SHA-256 + Termal grafik | `data/export/PdfCertificateGenerator.kt` | `computeVerificationCode`, `buildQrPayload`, `generateQrBitmap`, `renderPdf` |
| Ekran: 54/54 dokunmatik, çoklu, ölü piksel | `ui/screens/ScreenTestScreen.kt` | `ScreenTestScreen` |
| Batarya: soket tak-çıkar, voltaj, sıcaklık eğrisi | `ui/screens/BatteryChargingTestScreen.kt` | `BatteryChargingTestScreen` |
| Ses: mic RMS (`Dispatchers.IO`), loopback, jack | `ui/screens/AudioVibrationTestScreen.kt` | `AudioVibrationTestScreen` |
| Sensörler: 8 sensör, wake-up yakınlık | `ui/screens/SensorTestScreen.kt` | `SensorTestScreen` |
| 3B OpenGL ES stres + Sıcaklık↔FPS kısma grafiği | `ui/screens/StressTestScreen.kt` + `hardware/Gpu3DStressRenderer.kt` | `StressTestScreen`, `ThermalCorrelationCard`, `Gpu3DStressRenderer` |
| Depolama: sıralı MB/s, 4K IOPS, `finally` silme | `ui/screens/StorageBenchmarkScreen.kt` | `StorageBenchmarkScreen` |
| Biyometrik (`BiometricPrompt`), Camera2, Tuşlar | `ui/screens/BiometricCameraKeysScreen.kt` | `inspectBiometrics`, `launchBiometricTest`, `runCameraFlashTest` |
| Bağlantılar: Wi-Fi, BT, NFC kart okuma, GPS | `ui/screens/ConnectivityImeiScreen.kt` | `ConnectivityImeiScreen` (`NfcAdapter.enableReaderMode`) |
| Rapor, Geçmiş, Arama, Filtre, Silme Onayı | `ui/screens/ReportAndHistoryScreens.kt` | `ReportSummaryScreen`, `HistoryScreen` |
| İkili ve Toplu Cihaz Kıyaslama | `ui/screens/CompareReportsScreen.kt` | `CompareReportsScreen`, `CompareViewMode.BATCH` |
| Opsiyonel salt-okunur Root 12 servis modülü | `hardware/RootDiagnosticsEngine.kt` + `ui/screens/RootDiagnosticsScreen.kt` | `probeRootAccess`, `runSingleSection`, 12 `audit*` fonksiyonu |
| Ortak bileşenler ve tema renkleri | `ui/components/CommonUi.kt` + `ui/theme/Theme.kt` | `FlatCard`, `KeyValueRow`, `DiagnosticTopBar`, `OptionRow` |

---

## 4. Kılavuzdaki 7 Örnek Savunma Sorusuna Net Cevaplar

1. **Giriş işlemi kodun neresinde gerçekleşiyor?**  
   Uygulama 2. el alım-satımda sürtünmesiz ve internetsiz çalışması için kasıtlı olarak girişsiz (login-free) tasarlanmıştır. Açılış doğrudan `MainActivity.onCreate()` → `InspectionViewModel` → `DashboardScreen` akışıyla başlar. Tek kimlik doğrulama akışı, donanımı test eden canlı `BiometricPrompt` çağrısıdır (`BiometricCameraKeysScreen.kt` → `launchBiometricTest()`).
2. **Bu veriyi neden böyle saklıyorsunuz?**  
   Test raporları ilişkisel 3 tabloda (`inspections`, `test_results`, `device_snapshots`) yerel SQLite (`cihaz_eksper.db`) içinde saklanır; çünkü kişisel kısıtımız %100 offline çalışmadır ve bir rapor silindiğinde `ON DELETE CASCADE` alt test satırlarını otomatik temizler. `loadAllInspections()` N+1 sorguyu önlemek için sabit 2 sorgu + bellek içi `HashMap` gruplaması kullanır; tüm DB işlemleri `Dispatchers.IO` üzerinde çalışır. Tercihler `SharedPreferences`, dükkan logosu ise kalıcı URI izni gerektirmemesi için `filesDir/shop_logo.png` olarak saklanır.
3. **İnternet yokken bu ekran ne yapıyor?**  
   Uygulamanın `AndroidManifest.xml` dosyasında `INTERNET` izni yoktur. Dolayısıyla tüm ekranlar (24 bileşen envanteri, 3B stres + kısma grafiği, depolama I/O, NFC kart okuma, canlı `BiometricPrompt`, SQLite arşiv, A4 PDF + ZXing QR üretimi, İkili/Toplu Kıyaslama) internet olmadan birebir aynı şekilde çalışır.
4. **Bir servis / izin çağrısı başarısız olursa ne olur?**  
   Her donanım/dosya/DB çağrısı `runCatching` ile sarılıdır. İzin reddedilirse (ör. mikrofon veya GPS) uygulama çökmez, ilgili kartta `Uyarı` durumu ve açık mesaj gösterilir. Depolama testindeki geçici dosya hata olsa bile `finally` bloğunda silinir. Sensör ve yayın dinleyicileri `DisposableEffect(onDispose)` içinde serbest bırakılır.
5. **Bu kodu AI mı yazdı? Yazdıysa neyi neden değiştirdiniz?**  
   Evet, AI yardımcı olarak kullanıldı ve 35 satırlık `docs/ai-log.md` tutuldu. Ancak AI kodunu doğrudan bırakmadım:
   - `MainActivity`'de `remember` ile tutulan state'i döndürmede silinmesin diye `InspectionViewModel` (`StateFlow`) yapısına taşıdım.
   - `InspectionDatabaseHelper`'daki N+1 SQL döngüsünü sabit 2 sorguya indirip `Dispatchers.IO` + girdi doğrulaması ekledim.
   - Main Thread'de ekranı kilitleyen `AudioRecord.read()` döngüsünü `Dispatchers.IO`'ya aldım.
   - Play Console'da 664 cihazı eleyen `android.hardware.location` implied-feature hatasını `required="false"` + `glEsVersion="0x00020000"` ile çözdüm.
   - Gerçek SM-F966B cihazında yakaladığım UFS `ioerr_cnt=1` / `dmesg i2cerr=0` false positive'lerini ve Rapor kesinti satırı taşmasını düzelttim.
6. **Şu fonksiyonu şimdi başka bir şekilde yazabilir misiniz?**  
   (Örn. `ImeiValidator.isValidLuhn` fonksiyonel `foldIndexed` ile yeniden yazılabilir; `DeviceValuationEngine` puan hesabı ağırlıklı ortalama yerine tek geçiş `sumOf` ile yazılabilir; `ThermalCorrelationCard` eşiği dinamik parametreye bağlanabilir.)
7. **Mağaza sayfanızdaki iddiaları uygulama gerçekten karşılıyor mu?**  
   Evet. `docs/store-listing-aso-marketing.md` içindeki her madde (24 envanter, 54/54 dokunmatik, 3B stres + termal kısma grafiği, 4K IOPS, canlı `BiometricPrompt`, NFC kart okuma, dükkan logolu PDF+QR, İkili/Toplu Kıyaslama ve isteğe bağlı Root servis modu) `v0.3.8` sürümünde birebir çalışmaktadır; olmayan hiçbir özellik vaat edilmemiştir.
