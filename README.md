# CihazEksper — İkinci El Telefon Donanım ve Sensör Ekspertizi

**Paket Adı:** `com.cihazeksper` | **Güncel Sürüm:** `0.3.3` (`versionCode = 5`) | **Min SDK:** Android 8.0 (API 26) | **Hedef SDK:** Android 16 (API 36)

## Problem Tanımı
İkinci el telefon satın alan kullanıcılar, alım anında ekrandaki ölü piksel ve dokunmatik kör noktalarını, bozuk sensörleri, yüksek yük altında ısınma/performans düşüşünü ve IMEI durumunu hızlıca test edemedikleri için arızalı cihaz alarak maddi zarara uğramaktadır. Satıcılar ve bireysel kullanıcılar da cihazlarının donanım sağlığını internet gerektirmeden tek ekranda kanıtlayacak güvenilir bir ekspertiz aracına ihtiyaç duymaktadır.

## Özellikler (`v0.3.3`)
- **Başlangıç Donanım Envanteri:** 24 donanım bileşeninin (`Var` / `Yok`) açılışta taranması ve sistem özeti (`ABI`, RAM, depolama, ekran Hz).
- **Ekran ve Dokunmatik:** Ayarlanabilir dokunmatik ızgara (`5x8`, `6x9`, `8x12`), çoklu dokunma (`2/3/5` parmak), 6 renk tam ekran ölü piksel ve parlaklık kontrolü (`rememberSaveable` ile döndürme/katlama korumalı).
- **Batarya ve Şarj:** Otomatik kablolu soket tak-çıkar doğrulaması, kablosuz şarj algılama, canlı voltaj (`mV`), akım (`mA`), güç (`W`), kalan yük (`mAh`) ve canlı sıcaklık eğrisi.
- **Ses ve Titreşim:** Ayarlanabilir süreli mikrofon RMS testi (`Dispatchers.IO`), hoparlör akustik loopback (`440/1000/2000 Hz`), canlı 3.5 mm / USB-C kulaklık jack algılama (`AudioDeviceCallback`) ve ivmeölçer doğrulamalı titreşim testi.
- **Tüm Donanım Sensörleri:** İvmeölçer, jiroskop, manyetometre, yakınlık (wake-up destekli), ortam ışığı, barometre, dönüş vektörü ve adım sayar.
- **Tam Ekran 3B Stres Testi:** OpenGL ES 3B sahne (`Gpu3DStressRenderer`), ayarlanabilir süre (`15–120 sn / Süresiz`), 3B yoğunluk (`Düşük–Ultra`), çok çekirdekli CPU throttling, RAM bant genişliği ve termal güvenlik limiti.
- **Depolama Hız Testi:** Ayarlanabilir boyutla (`32–256 MB`) `fsync` sıralı yazma, veri bütünlüklü sıralı okuma ve rastgele 4K `IOPS` ölçümü.
- **Biyometrik, Kamera ve Tuşlar:** Parmak izi / yüz tanıma (`BiometricPrompt`), Camera2 sensör taraması + ayarlanabilir flaş süresi ve fiziksel Ses Açma / Kısma tuş yakalama.
- **Bağlantı, Konum ve IMEI:** Wi-Fi (2.4/5/6 GHz), Hücresel/SIM, Bluetooth/BLE, NFC, ayarlanabilir süreli GPS/GNSS kilidi, yerel 15 haneli IMEI Luhn kontrolü, `*#06#` ve çevrimdışı korumalı BTK yönlendirmesi.
- **Çevrimdışı Rapor, Geçmiş ve Paylaşım:** 0–100 Sağlık Skoru, ekspertiz notu, yerel SQLite arşivi (`cihaz_eksper.db`), arama/skor filtresi, silme onayı, metin paylaşımı, pano kopyalama ve TXT dışa aktarma.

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

## Proje Belgeleri
- [Gizlilik Politikası](docs/privacy-policy.md) ([HTML](docs/privacy-policy.html))
- [Teknik Mimari ve Veri Modeli](docs/architecture.md)
- [Hedef Personalar](docs/personas.md)
- [Rakip İncelemesi](docs/competitors.md)
- [Hafta 4 AI Kod Denetimi](docs/ai-audit-week4.md)
- [Hafta 5 Test Planı ve Hata Listesi](docs/test-plan-week5.md)
- [Hafta 5 Mağaza Sayfası, ASO ve Tanıtım Planı](docs/store-listing-aso-marketing.md)
- [Kümülatif AI Günlüğü](docs/ai-log.md)
