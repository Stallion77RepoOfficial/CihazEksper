# CihazEksper — İkinci El Telefon Donanım ve Sensör Ekspertizi

**Paket Adı:** `com.cihazeksper` | **Güncel Sürüm:** `1.0.0` (`versionCode = 11`) | **Min SDK:** Android 8.0 (API 26) | **Hedef SDK:** Android 16 (API 36)

## Problem Tanımı
İkinci el telefon satın alan kullanıcılar, alım anında ekrandaki ölü piksel ve dokunmatik kör noktalarını, bozuk sensörleri, yüksek yük altında ısınma/kısma sorununu ve cihaz bileşen geçmişini hızlıca test edemedikleri için arızalı cihaz alarak maddi zarara uğramaktadır. Satıcılar ve telefon esnafı da cihazlarının donanım sağlığını internet gerektirmeden doğrulanabilir bir sertifikayla kanıtlayacak güvenilir bir ekspertiz aracına ihtiyaç duymaktadır.

## Özellikler (`v1.0.0`)
- **Material Design 3 ve Tema Seçimi:** Açık, Koyu ve Sistem temalarını destekleyen Material Design 3 arayüzü.
- **Başlangıç Donanım Envanteri:** 24 donanım bileşeninin (`Var` / `Yok`) açılışta taranması ve sistem özeti (`ABI`, RAM, depolama, ekran Hz).
- **Ekran ve Dokunmatik:** Ayarlanabilir dokunmatik ızgara (`5x8`, `6x9`, `8x12`, `%100` tam hücre doğrulaması), çoklu dokunma (`2/3/5` parmak), 6 renk tam ekran ölü piksel ve parlaklık kontrolü (`rememberSaveable` ile döndürme/katlama korumalı).
- **Batarya ve Şarj:** Otomatik kablolu soket tak-çıkar doğrulaması, kablosuz şarj algılama, canlı voltaj (`mV`), akım (`mA`), güç (`W`), kalan yük (`mAh`) ve canlı sıcaklık eğrisi.
- **Ses ve Titreşim:** Ayarlanabilir süreli mikrofon RMS testi (`Dispatchers.IO`), hoparlör akustik loopback (`440/1000/2000 Hz`), canlı 3.5 mm / USB-C kulaklık jack algılama (`AudioDeviceCallback`) ve ivmeölçer doğrulamalı titreşim testi.
- **Tüm Donanım Sensörleri:** İvmeölçer, jiroskop, manyetometre, yakınlık (wake-up destekli), ortam ışığı, barometre, dönüş vektörü ve adım sayar (her doğrulanan sensör anında kaydedilir).
- **Tam Ekran 3B Stres ve Termal Kısma Eğrisi:** OpenGL ES 3B sahne (`Gpu3DStressRenderer`), ayarlanabilir süre (`15–120 sn / Süresiz`), 3B yoğunluk (`Düşük–Ultra`), çok çekirdekli CPU yükü, RAM bant genişliği, termal güvenlik limiti (`42–48 °C`), canlı HUD sparkline ve zamana bağlı **Sıcaklık ↔ FPS / Kısma Korelasyon Grafiği**.
- **Depolama Hız Testi:** Ayarlanabilir boyutla (`32–256 MB`) `fsync` sıralı yazma, veri bütünlüklü sıralı okuma ve rastgele 4K `IOPS` ölçümü (geçici test dosyası `finally` bloğunda silinir).
- **Biyometrik, Kamera ve Tuşlar:** Canlı `BiometricPrompt` parmak izi / yüz tanıma eşleşme doğrulaması (`BIOMETRIC_STRONG | BIOMETRIC_WEAK`, süre ölçümü), Camera2 sensör taraması + ayarlanabilir flaş süresi ve fiziksel Ses Açma / Kısma tuş yakalama.
- **Bağlantılar ve NFC:** Wi-Fi (2.4/5/6 GHz), Hücresel/SIM, Bluetooth/BLE, canlı **NFC kart/etiket okuma** (`enableReaderMode` Tag UID + teknoloji) ve ayarlanabilir süreli GPS/GNSS kilidi.
- **Kurumsal PDF + QR Sertifika ve Değerleme:** Ağırlıklı modül puanı, parça bazlı piyasa değer tahmini, galeriden dükkan logosu + firma başlığı/iletişim/teknisyen imzası, SHA-256 sertifika kimliği (`CE-XXXXXXXXXXXX`), taranabilir ZXing QR kod ve PDF içi vektörel termal kısma grafiği.
- **İkili ve Toplu Cihaz Kıyaslama:** Yerel SQLite (`cihaz_eksper.db`) geçmişinden 2 cihazı yan yana kıyaslama veya tüm kayıtlı cihazları skor, tahmini değer, sıcaklık artışı (`Δ°C`) ve tarihe göre tek tabloda sıralayıp paylaşma.
- **Opsiyonel Derin Servis Modu (Salt-Okunur Root / `libsu`):** Varsayılan kapalı, Ayarlar'dan açıldığında 20 bağımsız modülde pil döngüsü/SOH/CISD, OEM pil orijinallik ve ilk kullanım tarihi, şarj devresi/PMIC, CPU L1/L2/L3 ECC/NPU/dokunmatik IC, Knox/Bootloader/AVB, DRM/Widevine L1-L3/HDCP/Keybox/KeyMint/TEE, UFS NAND ömrü, SoC/termal bölgeler, otomatik IMEI 1/2 + modem, 5G NR/CA/VoLTE/eSIM, panel/kamera ID + dmesg, ekran kalibrasyonu/HDR/LTPO/kapak paneli, kamera ISP/OIS/kalibrasyon/flaş, ses codec/DAC/Dolby/haptik, güç/wakelock, LPDDR/PSI/panic, RF çipler, iç konnektör/menteşe, USB-C sıvı algılama/PD ve sistem/şifreleme/amfi denetimi.

## Kişisel Teknik Kısıt
- **Canlı Donanım Sensörleri ve %100 Çevrimdışı (Offline) Çalışma:** Uygulama `INTERNET` izni istemez. Tüm donanım testleri doğrudan Android donanım servisleri (`SensorManager`, `BatteryManager`, `AudioRecord`, `CameraManager`, `OpenGL ES`, `StatFs`, `BiometricPrompt`) üzerinden çalışır ve sonuçlar cihaz içi SQLite veritabanında saklanır.

## Kurulum ve Derleme
```bash
git clone https://github.com/Stallion77RepoOfficial/CihazEksper.git
cd CihazEksper
# Debug APK:
gradle assembleDebug
# İmzalı Release APK & AAB (repo dışındaki keystore.properties ile):
gradle assembleRelease bundleRelease --no-daemon
```

## Mimari Özet
![CihazEksper Nihai Mimari Diyagramı](docs/architecture-final.png)

## Proje Belgeleri
- [Nihai Teknik Mimari ve Veri Modeli](docs/architecture.md)
- [Final Savunma ve Change Request Kılavuzu](docs/defense-guide.md)
- [Gizlilik Politikası](docs/privacy-policy.md) ([HTML](docs/privacy-policy.html))
- [Hedef Personalar](docs/personas.md)
- [Rakip İncelemesi](docs/competitors.md)
- [Hafta 4 AI Kod Denetimi (AI Hataları)](docs/ai-audit-week4.md)
- [Hafta 5 Test Planı ve Hata Listesi](docs/test-plan-week5.md)
- [Mağaza Sayfası, ASO ve Tanıtım Planı](docs/store-listing-aso-marketing.md)
- [Kümülatif AI Günlüğü](docs/ai-log.md)
