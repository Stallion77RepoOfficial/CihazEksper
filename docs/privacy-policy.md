# CihazEksper – Gizlilik Politikası (Privacy Policy)

**Son güncelleme:** 22 Aralık 2026  
**Uygulama adı:** CihazEksper  
**Paket adı:** `com.cihazeksper`  
**Sürüm:** `0.3.8` (`versionCode: 10`)  
**Geliştirici:** Berke Gülaçar (`Stallion77.dev` / `Stallion77RepoOfficial`)

## 1. Genel Bilgilendirme

CihazEksper, Android cihazların donanım bileşenlerini, sensörlerini, ekranını, bataryasını, depolamasını ve bağlantı birimlerini **%100 çevrimdışı (offline)** olarak test etmek amacıyla geliştirilmiş bir donanım teşhis uygulamasıdır.

Kullanıcı gizliliği temel ilkedir. Uygulama `INTERNET` izni talep etmez, reklam SDK'sı veya analitik takip aracı içermez ve hiçbir veriyi harici bir sunucuya veya üçüncü tarafa göndermez.

## 2. İşlenen Veriler ve Saklama Yeri

CihazEksper, yalnızca donanım testlerini çalıştırmak ve cihaz içi ekspertiz raporu/sertifikası üretmek için aşağıdaki bilgileri **yalnızca cihaz üzerinde** işler:

- Cihaz marka/modeli, Android sürümü, işlemci çekirdek sayısı, mimari (ABI), toplam RAM ve depolama kapasitesi
- Batarya seviyesi, sıcaklığı (°C), voltajı (mV), anlık akımı (mA) ve şarj bağlantı durumu
- Donanım sensör ölçümleri (ivmeölçer, jiroskop, manyetometre, yakınlık, ortam ışığı, barometre, dönüş vektörü, adım sayar)
- Ekran, dokunmatik, ses, titreşim, depolama hızı, 3B GPU/CPU/RAM stres + termal kısma zaman serisi, kamera/flaş, NFC kart okuma (yalnız anlık bellekte, kaydedilmez) ve fiziksel tuş test sonuçları
- Kullanıcının isteğe bağlı girdiği ekspertiz notu, kurumsal dükkan adı/iletişim/teknisyen bilgisi ve galeriden seçtiği dükkan logosu (`filesDir/shop_logo.png`)
- Kullanıcının Ayarlar ekranından isteğe bağlı açtığı salt-okunur Root servis modunda okunan yerel sistem telemetrisi (varsayılan kapalıdır, cihaz dışına aktarılmaz)

Kaydedilen raporlar yalnızca uygulamanın kendisine ait cihaz içi yerel SQLite veritabanında (`cihaz_eksper.db`) tutulur. Kullanıcı istediği raporu **Geçmiş** ekranından, seçtiği dükkan logosunu **Ayarlar** ekranından kalıcı olarak silebilir; uygulama kaldırıldığında tüm veriler cihazdan silinir.

## 3. Uygulama İzinlerinin Kullanım Amacı

Uygulamanın kullandığı her izin yalnızca ilgili test ekranı açıldığında ve kullanıcı onayıyla çalışır:

| İzin | Kullanım Amacı | Veri Sunucuya Gönderilir mi? |
| :--- | :--- | :--- |
| `RECORD_AUDIO` | Mikrofon ses algılama ve hoparlör akustik loopback testi (ses bellekte anlık RMS olarak hesaplanır, ses dosyası kaydedilmez). | Hayır |
| `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` | Yalnızca kullanıcı **GPS / GNSS Konum Alıcısı** testini başlattığında uydu/konum kilidini doğrulamak için kullanılır. Konum geçmişi saklanmaz. | Hayır |
| `USE_BIOMETRIC` | Cihazdaki parmak izi veya yüz tanıma donanımının Android `BiometricPrompt` ile canlı eşleşme yaptığını doğrulamak için kullanılır. Biyometrik veriye uygulama erişmez. | Hayır |
| `NFC` | Cihazda NFC modülünün durumunu okumak ve kullanıcı testi başlattığında canlı kart/etiket UID algılaması yapmak için kullanılır. | Hayır |
| `ACCESS_WIFI_STATE` / `ACCESS_NETWORK_STATE` | Wi-Fi bant desteğini (`2.4/5/6 GHz`) ve yerel bağlantı türünü göstermek için kullanılır. | Hayır |
| `VIBRATE` | Titreşim motoru testini çalıştırmak için kullanılır. | Hayır |

Uygulama; kimlik, hesap girişi, telefon numarası, rehber, SMS, çağrı kaydı, arka plan konumu veya otomatik medya arşivi erişimi talep etmez. Dükkan logosu yalnızca kullanıcının sistem görsel seçicisi (`ACTION_GET_CONTENT`) ile açıkça seçtiği tek görselden alınır.

## 4. Rapor ve PDF + QR Paylaşımı

Kullanıcı kendi isteğiyle **PDF + QR**, **İndir** veya **Paylaş** düğmesine bastığında oluşturulan PDF sertifikası veya metin özeti yalnızca Android paylaşım menüsü (`FileProvider` geçici URI izni) aracılığıyla kullanıcının seçtiği uygulamaya aktarılır.

## 5. Çocukların Gizliliği

CihazEksper teknik bir donanım test aracıdır, hiçbir kişisel veri toplamaz ve PEGI 3 derecelendirmesine uygundur.

## 6. İletişim

Gizlilik politikası ile ilgili sorularınız için GitHub deposu üzerinden iletişime geçebilirsiniz:  
https://github.com/Stallion77RepoOfficial/CihazEksper
