# CihazEksper – Gizlilik Politikası (Privacy Policy)

**Son güncelleme:** 16 Aralık 2026  
**Uygulama adı:** CihazEksper  
**Paket adı:** `com.cihazeksper`  
**Sürüm:** `0.3.3` (`versionCode: 5`)  
**Geliştirici:** Berke Gülaçar (`Stallion77.dev` / `Stallion77RepoOfficial`)

## 1. Genel Bilgilendirme

CihazEksper, Android cihazların donanım bileşenlerini, sensörlerini, ekranını, bataryasını, depolamasını ve bağlantı birimlerini **%100 çevrimdışı (offline)** olarak test etmek amacıyla geliştirilmiş bir donanım teşhis uygulamasıdır.

Kullanıcı gizliliği temel ilkedir. Uygulama `INTERNET` izni talep etmez, reklam SDK'sı veya analitik takip aracı içermez ve hiçbir veriyi harici bir sunucuya veya üçüncü tarafa göndermez.

## 2. İşlenen Veriler ve Saklama Yeri

CihazEksper, yalnızca donanım testlerini çalıştırmak ve cihaz içi ekspertiz raporu üretmek için aşağıdaki teknik bilgileri **yalnızca cihaz üzerinde** işler:

- Cihaz marka/modeli, Android sürümü, işlemci çekirdek sayısı, mimari (ABI), toplam RAM ve depolama kapasitesi
- Batarya seviyesi, sıcaklığı (°C), voltajı (mV), anlık akımı (mA) ve şarj bağlantı durumu
- Donanım sensör ölçümleri (ivmeölçer, jiroskop, manyetometre, yakınlık, ortam ışığı, barometre, dönüş vektörü, adım sayar)
- Ekran, dokunmatik, ses, titreşim, depolama hızı, 3B GPU/CPU/RAM stres, kamera/flaş ve fiziksel tuş test sonuçları
- Kullanıcının isteğe bağlı girdiği ekspertiz notu ve 15 haneli IMEI Luhn kontrol sonucu

Kaydedilen raporlar yalnızca uygulamanın kendisine ait cihaz içi yerel SQLite veritabanında (`cihaz_eksper.db`) tutulur. Kullanıcı istediği raporu **Geçmiş** ekranından kalıcı olarak silebilir veya uygulamayı kaldırdığında tüm veriler cihazdan silinir.

## 3. Uygulama İzinlerinin Kullanım Amacı

Uygulamanın kullandığı her izin yalnızca ilgili test ekranı açıldığında ve kullanıcı onayıyla çalışır:

| İzin | Kullanım Amacı | Veri Sunucuya Gönderilir mi? |
| :--- | :--- | :--- |
| `RECORD_AUDIO` | Mikrofon ses algılama ve hoparlör akustik loopback testi (ses bellekte anlık RMS olarak hesaplanır, kayıt dosyası oluşturulmaz). | Hayır |
| `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` | Yalnızca kullanıcı **GPS / GNSS Konum Alıcısı** testini başlattığında uydu/konum kilidini doğrulamak için kullanılır. Konum geçmişi saklanmaz. | Hayır |
| `USE_BIOMETRIC` | Cihazdaki parmak izi veya yüz tanıma donanımının Android `BiometricPrompt` ile çalıştığını doğrulamak için kullanılır. Biyometrik veriye uygulama erişmez. | Hayır |
| `NFC` | Cihazda NFC modülünün varlığını ve açık/kapalı durumunu okumak için kullanılır. | Hayır |
| `ACCESS_WIFI_STATE` / `ACCESS_NETWORK_STATE` | Wi-Fi bant desteğini (2.4/5/6 GHz) okumak ve çevrimdışı ortamda harici BTK bağlantısına basıldığında kullanıcıyı uyarmak için kullanılır. | Hayır |
| `VIBRATE` | Titreşim motoru testini çalıştırmak için kullanılır. | Hayır |

Uygulama; kimlik, hesap girişi, telefon numarası, rehber, SMS, çağrı kaydı, fotoğraf/medya arşivi veya otomatik IMEI (`READ_PHONE_STATE`) erişimi talep etmez.

## 4. Üçüncü Taraf Bağlantılar ve Rapor Paylaşımı

- **Rapor Paylaşımı / TXT Dışa Aktarma:** Kullanıcı kendi isteğiyle "Paylaş" veya "TXT" düğmesine bastığında rapor metni Android paylaşım menüsü üzerinden kullanıcının seçtiği uygulamaya aktarılır.
- **BTK e-Devlet Yönlendirmesi:** Kullanıcı isteğiyle tarayıcıda resmi `https://www.turkiye.gov.tr/imei-sorgulama` sayfasını açar; CihazEksper bu sayfaya veri iletmez.

## 5. Çocukların Gizliliği

CihazEksper teknik bir donanım test aracıdır, hiçbir kişisel veri toplamaz ve PEGI 3 derecelendirmesine uygundur.

## 6. İletişim

Gizlilik politikası ile ilgili sorularınız için GitHub deposu üzerinden iletişime geçebilirsiniz:  
https://github.com/Stallion77RepoOfficial/CihazEksper
