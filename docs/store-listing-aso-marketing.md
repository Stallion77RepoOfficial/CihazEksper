# Hafta 5 — Mağaza Sayfası, ASO, Tanıtım Planı, Gelir Modeli ve Testçi Geri Bildirimleri

## 1. Google Play Mağaza Sayfası Metinleri (`com.cihazeksper` — v0.3.3)

- **Uygulama Kısa Adı (26 / 30 karakter):**  
  `CihazEksper: Telefon Testi`

- **Kısa Açıklama (80 / 80 karakter):**  
  `İnternetsiz 2. el telefon testi: 3B stres, ekran, batarya, sensör, IMEI ve rapor`

- **Tam Açıklama (1.425 / 4.000 karakter — yalnızca uygulamada gerçekten çalışan özellikler):**
  > İkinci el telefon alırken veya kendi cihazınızın donanım sağlığını kontrol ederken internet, SIM kart ya da hesap girişi gerekmeden 2 dakikada kapsamlı donanım testi yapın.
  >
  > **CihazEksper**, reklamsız ve %100 çevrimdışı (offline) çalışan profesyonel bir Android donanım ekspertiz aracıdır. Açılışta cihazdaki 24 donanım bileşeninin varlığını tarar ve tüm test sonuçlarını 0–100 Sağlık Skoruyla cihaz içi SQLite veritabanına kaydeder.
  >
  > **Neler Test Edilebilir?**
  > - **Ekran ve Dokunmatik:** Ayarlanabilir dokunmatik ölü bölge ızgarası (5x8, 6x9, 8x12), çoklu dokunma (2/3/5 parmak), 6 renk tam ekran ölü piksel/AMOLED yanık taraması, parlaklık ve yenileme hızı (Hz) kontrolü.
  > - **Batarya ve Şarj:** Otomatik kablolu şarj soketi tak-çıkar doğrulama, kablosuz şarj algılama, canlı voltaj (mV), akım (mA), güç (W), kalan yük (mAh) ve sıcaklık grafiği.
  > - **Ses ve Titreşim:** Ayarlanabilir süreli mikrofon RMS ölçümü, hoparlör akustik loopback testi (440/1000/2000 Hz), kablolu 3.5 mm / USB-C kulaklık algılama ve ivmeölçer doğrulamalı titreşim testi.
  > - **Donanım Sensörleri:** İvmeölçer, jiroskop, manyetometre, yakınlık (wake-up destekli), ortam ışığı, barometre, dönüş vektörü ve adım sayar canlı takibi.
  > - **CPU / GPU / RAM 3B Stres:** Tam ekran OpenGL ES 3B sahne, canlı FPS, çok çekirdekli CPU kısma (throttling), RAM bant genişliği ve ayarlanabilir termal koruma limiti.
  > - **Depolama Hız Testi:** Ayarlanabilir dosya boyutuyla (32–256 MB) sıralı yazma/okuma (MB/s), veri bütünlüğü ve rastgele 4K IOPS ölçümü.
  > - **Biyometrik, Kamera ve Tuşlar:** Parmak izi / yüz tanıma (`BiometricPrompt`), Camera2 sensör bilgileri, ayarlanabilir flaş testi ve fiziksel Ses Açma / Kısma tuş doğrulaması.
  > - **Bağlantı, Konum ve IMEI:** Wi-Fi (2.4/5/6 GHz), Hücresel/SIM, Bluetooth/BLE, NFC, GPS/GNSS konum kilidi, yerel 15 haneli IMEI Luhn kontrolü, `*#06#` kısayolu ve resmi BTK/e-Devlet yönlendirmesi.
  > - **Çevrimdışı Rapor ve Paylaşım:** 0–100 Sağlık Skoru, ekspertiz notu, yerel SQLite geçmiş arşivi, arama/filtreleme, metin paylaşımı ve TXT dışa aktarma.
  >
  > **Gizlilik:** CihazEksper `INTERNET` izni istemez. Tüm test verileri ve raporlar yalnızca cihazınızda kalır.

## 2. ASO — 10 Anahtar Kelime, Yerleşim ve Gerekçe

| # | Anahtar Kelime | Kullanıldığı Yer | Gerekçe |
| :--- | :--- | :--- | :--- |
| 1 | `telefon testi` | Kısa ad, kısa açıklama, tam açıklama | Türkçe Play Store'da en yüksek hacimli genel arama terimi. |
| 2 | `ikinci el telefon ekspertiz` | Kısa açıklama ("2. el telefon"), tam açıklama ilk cümle | Doğrudan problem cümlemize ve 3 personamızın alım-satım niyetine karşılık gelir. |
| 3 | `ölü piksel testi` | Tam açıklama (Ekran bölümü) | İkinci el AMOLED/LCD ekran kontrolünde kullanıcıların tek başına en sık aradığı sorgu. |
| 4 | `dokunmatik ekran testi` | Tam açıklama (Ekran bölümü) | Dokunmatik kör nokta ve hayalet dokunma sorunlarını arayan alıcıları hedefler. |
| 5 | `batarya sağlık ve şarj testi` | Kısa açıklama, tam açıklama (Batarya) | Şarj soketi temassızlığı ve pil ısınması şüphesi olan kullanıcıları yakalar. |
| 6 | `imei kontrol luhn` | Kısa açıklama, tam açıklama (IMEI) | Türkiye pazarında rakiplerde bulunmayan ayrıştırıcı yerel sorgu. |
| 7 | `cpu gpu stres testi` | Kısa açıklama ("3B stres"), tam açıklama | 3B OpenGL ES performans ve termal kısma (throttling) testi arayan ileri kullanıcılar. |
| 8 | `donanım sensör testi` | Kısa açıklama, tam açıklama | Yakınlık, jiroskop, pusula ve ivmeölçer arızalarını test etmek isteyen kullanıcılar. |
| 9 | `depolama hız testi` | Tam açıklama (Depolama bölümü) | UFS/eMMC okuma-yazma ve 4K IOPS testi arayan teknik kullanıcılar. |
| 10 | `internetsiz telefon testi` | Kısa açıklama ilk kelime, tam açıklama | Offline kısıtımızı ve reklamsız/SIM kartsız kullanım avantajımızı vurgular. |

## 3. 4 Haftalık Tanıtım Planı ve Ölçüm Kriterleri

| Hafta | Hedef Persona | Kanal | İçerik / Etkinlik | Ölçüm Kriteri (KPI) |
| :--- | :--- | :--- | :--- | :--- |
| **Hafta 1** | Persona 1 (Mert — Üniversite Öğrencisi) | Kampüs duyuru panoları, bilgisayar/yazılım kulüpleri, öğrenci WhatsApp/Telegram grupları | "2. el telefon alırken 2 dakikada yakalanan 5 gizli arıza" kısa demo videosu + QR kodlu Play Store test linki | 25+ kurulum, 12+ kapalı testçi katılımı, >= 5 geri bildirim |
| **Hafta 2** | Persona 2 (Hakan — 2. El Telefon Esnafı) | Yerel telefon tamir/satış dükkanlarına saha ziyareti + esnaf Facebook/Telegram grupları | İnternetsiz 0–100 Ekspertiz Raporu + WhatsApp paylaşımı canlı dükkan demosu | 5+ telefon dükkanında deneme, 3+ esnaf geri bildirimi |
| **Hafta 3** | Persona 3 (Selin — Bireysel İlan Satıcısı) | Teknoloji forumları (Technopat, DonanımHaber), Reddit (`r/Android`, `r/Turkey`), YouTube Shorts / Reels | "Telefonunu satmadan önce ilanına 100 puanlık donanım raporu ekle" 45 sn ekran kaydı + 3B stres demosu | 100+ video görüntülenme, %20+ mağaza sayfası dönüşüm oranı |
| **Hafta 4** | Tüm Personalar | Google Play Üretim / Açık Test + GitHub Releases + Kulüp demo günü | v1.0 sürüm notları, ASO anahtar kelime optimizasyonu ve kullanıcı yorumlarına yanıt | 150+ toplam kurulum, >= 4.5 mağaza puanı, <%1 çökme (crash-free %99+) |

## 4. Gelir Modeli Seçimi ve Savunması

- **Seçilen Model:** **Çekirdek Özellikler Tamamen Ücretsiz ve Reklamsız (Freemium — İsteğe Bağlı Tek Seferlik Esnaf Pro Paketi)**
- **Neden Reklam Seçilmedi?** Uygulamanın temel kişisel kısıtı **%100 çevrimdışı (offline)** çalışmasıdır ve `INTERNET` izni yoktur. Reklam SDK'ları internet gerektirir, açılış/test akışını yavaşlatır (rakiplerdeki en büyük şikayet) ve gizlilik taahhüdümüzü bozar.
- **Neden Abonelik Seçilmedi?** Bireysel alıcı (Mert) ve satıcı (Selin) uygulamayı yılda yalnızca 1–2 kez telefon değiştirirken kullanır; aylık abonelik bu profil için yüksek sürtünme yaratır ve terk oranını artırır.
- **Neden Freemium (Tek Seferlik Esnaf Pro) En Uygun?** Tüm donanım testleri, 3B stres, IMEI Luhn ve yerel SQLite geçmişi sonsuza kadar ücretsiz ve reklamsız kalır (yüksek organik büyüme ve güven). Günde 5–10 telefon işleyen esnaf (Persona 2 — Hakan) için ileride tek seferlik makul bir ödeme ile dükkan logolu PDF ekspertiz sertifikası ve yan yana cihaz karşılaştırma paketi sunulması sürdürülebilir ve kullanıcı dostu bir modeldir.

## 5. Testçi Geri Bildirimleri ve Uygulamaya Yansıtılan Değişiklikler

| # | Testçi Profili | Geri Bildirim | Uygulamaya Yansıtılan Değişiklik (`v0.3.3`) |
| :--- | :--- | :--- | :--- |
| 1 | Testçi 1 (Öğrenci — 2. El Alıcı) | "Ekspertiz bittikten sonra sonucu arkadaşıma veya satıcıya WhatsApp'tan atmak istiyorum; sadece ekran görüntüsü almak yetmiyor, bir de cihaza kasa notu yazabilsem çok iyi olur." | `ReportExporter.kt` eklendi; Rapor ekranına **Ekspertiz Notu** alanı, tek dokunuşla **Paylaş** (`ACTION_SEND`), **Kopyala** ve **TXT İndir** özellikleri eklendi (`ReportAndHistoryScreens.kt`). |
| 2 | Testçi 2 (İkinci El Telefon Satıcısı) | "Çok sayıda telefon test edince Geçmiş ekranında eski raporu bulmak zor oluyor, çöp kutusuna yanlışlıkla basınca sormadan siliyor ve bir cihaz bitince yeni cihaza geçmek için testi sıfırlama butonu yok." | `HistoryScreen`'e **canlı arama**, **skor filtresi** (`Tümü / 80+ / 55-79 / <55`), **tüm test satırlarını açma (genişlet/daralt)** ve **Silme Onay Diyaloğu**; Ana Sayfaya **Sıfırla** (Yeni Oturum) düğmesi eklendi. |
| 3 | Testçi 3 (Samsung Z Fold Kullanıcısı) | "Telefonu katlayıp açınca veya yatay çevirince Ekran/Dokunmatik testinde kaldığım sekme başa dönüyor; bir de 3B stres sonuç ekranında uzun GPU adı sol başlığa yapışıyor." | `ScreenTestScreen` ve `BatteryChargingTestScreen` durumları `rememberSaveable` ile korundu; `CommonUi.kt` içindeki `KeyValueRow` ağırlık/sağ hizalama ve 2 satır taşma korumasıyla düzeltildi; Play Console 664 cihaz uyarısı `AndroidManifest.xml`'de giderildi. |
