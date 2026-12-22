# Mağaza Sayfası, ASO, Tanıtım Planı, Gelir Modeli ve Testçi Geri Bildirimleri (`v0.3.8`)

## 1. Google Play Mağaza Sayfası Metinleri (`com.cihazeksper` — `v0.3.8`, `versionCode = 10`)

- **Uygulama Kısa Adı (26 / 30 karakter):**  
  `CihazEksper: Telefon Testi`

- **Kısa Açıklama (76 / 80 karakter):**  
  `İnternetsiz 2. el telefon testi: 3B stres, ekran, batarya, sensör, PDF ve QR`

- **Tam Açıklama (yalnızca `v0.3.8` içinde gerçekten çalışan özellikler):**
  > İkinci el telefon alırken veya kendi cihazınızın donanım sağlığını kontrol ederken internet, SIM kart ya da hesap girişi gerekmeden 2 dakikada kapsamlı donanım testi yapın.
  >
  > **CihazEksper**, reklamsız ve %100 çevrimdışı (offline) çalışan bir Android donanım ekspertiz uygulamasıdır. Açılışta cihazdaki 24 donanım bileşeninin varlığını tarar, tüm sonuçları ağırlıklı 0–100 Sağlık Skoruyla cihaz içi SQLite veritabanına kaydeder ve paylaşılabilir PDF + QR güven belgesi üretir.
  >
  > **Neler Test Edilebilir?**
  > - **Ekran ve Dokunmatik:** Ayarlanabilir dokunmatik ölü bölge ızgarası (`5x8`, `6x9`, `8x12` — `%100` tam hücre doğrulaması), çoklu dokunma (`2/3/5` parmak), 6 renk tam ekran ölü piksel/AMOLED yanık taraması, parlaklık ve yenileme hızı (`Hz`) kontrolü.
  > - **Batarya ve Şarj:** Otomatik kablolu şarj soketi tak-çıkar doğrulama, kablosuz şarj algılama, canlı voltaj (`mV`), akım (`mA`), güç (`W`), kalan yük (`mAh`) ve canlı sıcaklık eğrisi.
  > - **Ses ve Titreşim:** Ayarlanabilir süreli mikrofon RMS ölçümü, hoparlör akustik loopback testi (`440/1000/2000 Hz`), canlı kablolu 3.5 mm / USB-C kulaklık algılama ve ivmeölçer doğrulamalı titreşim testi.
  > - **Donanım Sensörleri:** İvmeölçer, jiroskop, manyetometre, yakınlık (wake-up destekli), ortam ışığı, barometre, dönüş vektörü ve adım sayar canlı takibi.
  > - **CPU / GPU / RAM 3B Stres ve Termal Kısma Eğrisi:** Tam ekran OpenGL ES 3B sahne, canlı FPS, çok çekirdekli CPU kısma, RAM bant genişliği, ayarlanabilir termal koruma limiti (`42–48 °C`) ve zamana bağlı **Sıcaklık ↔ FPS / Kısma Korelasyon Grafiği** (kısma başlangıç sıcaklığı işaretli).
  > - **Depolama Hız Testi:** Ayarlanabilir boyutla (`32–256 MB`) sıralı yazma/okuma (`MB/s`), veri bütünlüğü ve rastgele 4K `IOPS` ölçümü (geçici dosya test bitiminde silinir).
  > - **Biyometrik, Kamera ve Tuşlar:** Canlı `BiometricPrompt` parmak izi / yüz tanıma eşleşme testi, Camera2 sensör bilgileri, ayarlanabilir flaş testi ve fiziksel Ses Açma / Kısma tuş doğrulaması.
  > - **Bağlantılar ve NFC:** Wi-Fi (`2.4/5/6 GHz`), Hücresel/SIM, Bluetooth/BLE, canlı **NFC kart/etiket okuma** (Tag UID + teknoloji) ve GPS/GNSS konum kilidi.
  > - **PDF + QR Sertifika, Değerleme ve Kıyaslama:** Parça bazlı tahmini değer aralığı, dükkan logolu kurumsal A4 PDF + SHA-256 doğrulama kodlu (`CE-...`) QR sertifika, ikili yan yana ve çoklu **Toplu Cihaz Kıyaslama**, geçmiş arama/filtreleme.
  > - **İsteğe Bağlı Servis Modu (Salt-Okunur Root):** Varsayılan kapalıdır; root yetkili cihazlarda kullanıcı açtığında pil döngüsü/SOH, UFS NAND ömrü, Knox/Bootloader, SoC termal bölgeler, USB-C nem sensörü ve modem/IMEI denetimi sunar.
  >
  > **Gizlilik:** CihazEksper `INTERNET` izni istemez. Tüm test verileri, raporlar ve seçilen dükkan logosu yalnızca cihazınızda kalır.

## 2. ASO — 10 Anahtar Kelime, Yerleşim ve Gerekçe

| # | Anahtar Kelime | Kullanıldığı Yer | Gerekçe |
| :--- | :--- | :--- | :--- |
| 1 | `telefon testi` | Kısa ad, kısa açıklama, tam açıklama | Türkçe Play Store'da en yüksek hacimli genel arama terimi. |
| 2 | `ikinci el telefon ekspertiz` | Kısa açıklama ("2. el telefon"), tam açıklama giriş | Doğrudan problem cümlemize ve 3 personamızın alım-satım niyetine karşılık gelir. |
| 3 | `ölü piksel testi` | Tam açıklama (Ekran bölümü) | İkinci el AMOLED/LCD ekran kontrolünde kullanıcıların tek başına en sık aradığı sorgu. |
| 4 | `dokunmatik ekran testi` | Tam açıklama (Ekran bölümü) | Dokunmatik kör nokta ve hayalet dokunma sorunlarını arayan alıcıları hedefler. |
| 5 | `batarya sağlık ve şarj testi` | Kısa açıklama, tam açıklama (Batarya) | Şarj soketi temassızlığı ve pil ısınması şüphesi olan kullanıcıları yakalar. |
| 6 | `pdf qr ekspertiz raporu` | Kısa açıklama ("PDF ve QR"), tam açıklama | Alıcı-satıcı güven belgesi ve dükkan logolu kurumsal sertifika arayan kullanıcıları hedefler. |
| 7 | `cpu gpu stres testi` | Kısa açıklama ("3B stres"), tam açıklama | 3B OpenGL ES performans ve termal kısma grafiği arayan ileri kullanıcılar. |
| 8 | `donanım sensör testi` | Kısa açıklama, tam açıklama | Yakınlık, jiroskop, pusula, NFC ve biyometrik arızalarını test etmek isteyen kullanıcılar. |
| 9 | `depolama hız testi` | Tam açıklama (Depolama bölümü) | UFS/eMMC okuma-yazma ve 4K IOPS testi arayan teknik kullanıcılar. |
| 10 | `internetsiz telefon testi` | Kısa açıklama ilk kelime, tam açıklama | Offline kısıtımızı ve reklamsız/SIM kartsız kullanım avantajımızı vurgular. |

## 3. 4 Haftalık Tanıtım Planı ve Ölçüm Kriterleri

| Hafta | Hedef Persona | Kanal | İçerik / Etkinlik | Ölçüm Kriteri (KPI) |
| :--- | :--- | :--- | :--- | :--- |
| **Hafta 1** | Persona 1 (Mert — Üniversite Öğrencisi) | Kampüs duyuru panoları, bilgisayar/yazılım kulüpleri, öğrenci grupları | "2. el telefon alırken 2 dakikada yakalanan 5 gizli arıza" kısa demo videosu + QR kodlu Play Store test linki | 25+ kurulum, 12+ testçi katılımı, >= 5 geri bildirim |
| **Hafta 2** | Persona 2 (Hakan — 2. El Telefon Esnafı) | Yerel telefon tamir/satış dükkanlarına saha ziyareti + esnaf grupları | Dükkan logolu PDF + QR sertifika ve Toplu Cihaz Kıyaslama canlı dükkan demosu | 5+ telefon dükkanında deneme, >= 3 esnaf geri bildirimi |
| **Hafta 3** | Persona 3 (Selin — Bireysel İlan Satıcısı) | Teknoloji forumları (Technopat, DonanımHaber), Reddit (`r/Android`, `r/Turkey`), YouTube Shorts / Reels | "İlanına QR doğrulamalı PDF rapor ve termal kısma grafiği ekle" 45 sn ekran kaydı | 100+ video görüntülenme, >= %20 mağaza dönüşümü |
| **Hafta 4** | Tüm Personalar | Google Play Açık/Üretim + GitHub Releases + Demo Günü | v1.0 sürüm notları, ASO güncellemesi ve kullanıcı yorumlarına yanıt | 150+ toplam kurulum, >= 4.5 puan, %99+ çökmesiz oturum |

## 4. Gelir Modeli Seçimi ve Savunması

- **Seçilen Model:** **Freemium — Çekirdek Tüm Testler Sonsuza Kadar Ücretsiz ve Reklamsız + İsteğe Bağlı Tek Seferlik "Esnaf Pro" Kurumsal Paketi**
- **Neden Reklam Seçilmedi?** Uygulamanın kişisel kısıtı **%100 çevrimdışı (offline)** çalışmasıdır ve `INTERNET` izni yoktur. Reklam SDK'ları internet ister, açılışı yavaşlatır ve sıfır veri gizliliği ilkesini bozar.
- **Neden Abonelik Seçilmedi?** Bireysel alıcı (Mert) ve satıcı (Selin) uygulamayı yılda yalnızca 1–2 kez kullanır; aylık abonelik yüksek terk oranı yaratır.
- **Esnaf Pro'nun Somut Karşılığı (`v0.3.8`'de çalışır):** Günde 5–10 cihaz kontrol eden telefon esnafı (Persona 2 — Hakan) için Ayarlar ekranından eklenen **dükkan logolu ve kurumsal başlıklı PDF + QR sertifika (`CE-...` SHA-256 doğrulama kimliği + gömülü termal grafik)** ve **Toplu Cihaz Kıyaslama** (tüm kayıtlı cihazları skor/değer/Δ°C ile sıralama ve paylaşma) sunulur.

## 5. Testçi ve Eğitmen Geri Bildirimleri (Uygulamaya Yansıtılan Değişiklikler)

| # | Kaynak | Geri Bildirim | Uygulamaya Yansıtılan Değişiklik (`v0.3.3` – `v0.3.8`) |
| :--- | :--- | :--- | :--- |
| 1 | Testçi 1 (Öğrenci — Alıcı) | "Sonucu alıcıya/satıcıya güven belgesi olarak paylaşmak, not yazmak ve parçaların fiyata etkisini görmek istiyorum." | `ReportExporter`, `PdfCertificateGenerator` (A4 PDF + QR + SHA-256 `CE-...`) ve `DeviceValuationEngine` (parça bazlı TL tahmini) eklendi. |
| 2 | Testçi 2 (2. El Satıcı / Esnaf) | "Geçmişte arama/filtre, silme onayı, yeni testte sıfırlama ve çok cihazı tek tabloda kıyaslama gerekiyor." | `HistoryScreen` arama/skor filtresi/`AlertDialog` silme onayı, oturum `Sıfırla`, Esnaf Pro dükkan logosu ve `CompareReportsScreen` Toplu Kıyaslama eklendi. |
| 3 | Testçi 3 (Samsung Z Fold) | "Katlayınca Ekran sekmesi sıfırlanıyor; 3B stres sonucunda uzun GPU adı taşıyor." | `rememberSaveable` döndürme/katlama koruması, `KeyValueRow` taşma düzeltmesi ve `AndroidManifest.xml` 664 cihaz uyumluluk düzeltmesi yapıldı. |
| 4 | Eğitmen (Hafta 5 Değerlendirmesi) | "(1) Biyometrik canlı `BiometricPrompt`, (2) Esnaf Pro dükkan logolu PDF+QR ve toplu kıyaslama, (3) Stres Sıcaklık ↔ FPS termal kısma grafiği." | `v0.3.8` (`eebc0fe`) ile 3 maddenin tamamı eklendi ve gerçek SM-F966B cihazında (`118 FPS`, `37.4 C / 6. sn` kısma eğrisi, Apple Vision QR doğrulaması) kanıtlandı. |
