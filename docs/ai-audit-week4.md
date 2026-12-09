# Hafta 4 — AI Kod Denetimi ("AI Hataları" Tablosu ve Önce/Sonra Kanıtları)

Bu belge, Hafta 3'te AI desteğiyle üretilen kodun **Hafta 4** kapsamında kılavuzdaki 5 kontrol sorusuna göre (*Veri doğrulanıyor mu? Güvenlik kuralları var mı? Hata durumunda ne oluyor? Gereksiz veritabanı çağrısı var mı? Ekran döndürülünce ne oluyor?*) sorgulanması sonucunda tespit edilen **3 somut sorunu** ve düzeltmelerini belgeler.

---

## Sorun #1 — Ekran Döndürülünce Aktif Test Sonuçlarının ve Rotanın Silinmesi (Durum Yönetimi & Kaynak Sızıntısı)
- **Konum:** `MainActivity.kt` (satır 29, 33–37)
- **Neden Sorun?** `route`, `inQuickFlow`, `sessionResults` ve `history` durumları doğrudan `Activity.onCreate()` içinde `remember { ... }` ile tutuluyordu. Telefon yatay çevrildiğinde (configuration change) `MainActivity` yeniden oluştuğu için kullanıcının tamamladığı tüm donanım testleri sıfırlanıyor ve Ana Sayfaya geri atılıyordu. Ayrıca her `onCreate()` çağrısında yeni `InspectionDatabaseHelper(this)` açılıyor ve hiç kapatılmıyordu.
- **Önce (Hafta 3):**
```kotlin
val db = InspectionDatabaseHelper(this)
setContent {
    var route by remember { mutableStateOf(AppRoute.DASHBOARD) }
    var inQuickFlow by remember { mutableStateOf(false) }
    val sessionResults = remember { mutableStateListOf<TestResult>() }
    var history by remember { mutableStateOf(db.loadAllInspections()) }
```
- **Sonra (Hafta 4 — `viewmodel/InspectionViewModel.kt` + `MainActivity.kt`):**
```kotlin
class InspectionViewModel(application: Application) : AndroidViewModel(application) {
    private val db = InspectionDatabaseHelper(application.applicationContext)
    private val _uiState = MutableStateFlow(InspectionUiState(...))
    val uiState: StateFlow<InspectionUiState> = _uiState.asStateFlow()

    override fun onCleared() {
        super.onCleared()
        runCatching { db.close() }
    }
}
// MainActivity.kt içinde:
viewModel = ViewModelProvider(this)[InspectionViewModel::class.java]
val state by viewModel.uiState.collectAsState()
```

---

## Sorun #2 — SQLite N+1 Sorgu Problemi, Main Thread Disk I/O ve Veri Doğrulama Eksikliği
- **Konum:** `InspectionDatabaseHelper.kt` (`saveInspection` satır 73–119, `loadAllInspections` satır 121–167) ve `MainActivity.kt` (satır 37, 72, 118, 131)
- **Neden Sorun?**
  1. `loadAllInspections()` her kayıt için döngü içinde `loadResultsFor(db, id)` çağırarak **N+1 SQL sorgusu** üretiyordu (50 raporda 51 ayrı sorgu).
  2. Tüm `saveInspection`, `loadAllInspections` ve `deleteInspection` çağrıları **Main Thread'de** çalışıyordu (UI donma/ANR riski).
  3. `saveInspection()` boş test listesini, 0–100 dışındaki skorları veya boş `deviceModel` değerlerini doğrulamıyor; `SQLiteException` fırlatıldığında uygulama çöküyordu.
- **Önce (Hafta 3):**
```kotlin
db.rawQuery("SELECT * FROM inspections ORDER BY createdAtEpochMs DESC", null).use { c ->
    while (c.moveToNext()) {
        val id = c.getLong(c.getColumnIndexOrThrow("id"))
        // Her rapor için ayrı SQL sorgusu (N+1!)
        list.add(InspectionWithResults(ins, loadResultsFor(db, id)))
    }
}
```
- **Sonra (Hafta 4 — Sabit 2 Sorgu + İndeks + Doğrulama + `Dispatchers.IO`):**
```kotlin
// 1. Sorgu: Tüm sonuçları tek seferde okuyup inspectionId bazında grupla
val resultsByInspection = HashMap<Long, MutableList<TestResult>>()
db.rawQuery("SELECT * FROM test_results ORDER BY id ASC", null).use { rc -> ... }
// 2. Sorgu: Raporları okuyup bellek içi haritadan eşleştir (O(1) sorgu sayısı)
// saveInspection() içinde veri doğrulama:
require(results.isNotEmpty()) { "Kaydedilecek en az 1 test sonucu olmalıdır." }
val safeScore = inspection.healthScore.coerceIn(0, 100)
// ViewModel içinde Main Thread dışı güvenli çağrı:
val saveRes = withContext(Dispatchers.IO) { runCatching { db.saveInspection(...) } }
```

---

## Sorun #3 — Hata Yönetimi, Offline Ağ Koruması ve Yanlış Sıcaklık/IMEI Kayıt Mantığı
- **Konum:** `MainActivity.kt` (satır 114–116), `DeviceInfoProvider.kt` (satır 20–50)
- **Neden Sorun?**
  1. Rapor kaydedilirken `batteryTempStartC` ve `batteryTempEndC` alanlarının ikisine de aynı anlık sıcaklık yazılıyordu (stres testi öncesi/sonrası ısınma farkı Δ°C kayboluyordu) ve `imeiStatus` sabit `"Hafta 4'te eklenecek"` kaydediliyordu.
  2. `DeviceInfoProvider.readSnapshot()` sistem servislerinde hata yakalama (`runCatching`) yapmıyordu ve gerçek ağ durumunu (`ConnectivityManager`) bilmiyordu; çevrimdışı ortamda harici BTK veya arama `Intent` çağrılarında çökme riski oluşuyordu.
- **Önce (Hafta 3):**
```kotlin
batteryTempStartC = snapshot.batteryTempC,
batteryTempEndC = snapshot.batteryTempC, // Başlangıç-bitiş farkı yok!
imeiStatus = "Hafta 4'te eklenecek"
```
- **Sonra (Hafta 4 — Gerçek Δ°C, Gerçek IMEI Durumu ve Offline Koruması):**
```kotlin
// InspectionViewModel.kt:
batteryTempStartC = current.sessionStartTempC,
batteryTempEndC = latestSnap.batteryTempC,
imeiStatus = current.imeiStatus
// DeviceInfoProvider.kt:
fun readNetworkStatus(context: Context): Pair<Boolean, String> // ConnectivityManager + runCatching
// ImeiCameraConnectivityScreen.kt:
if (!connInfo.isOnline) {
    offlineNotice = "İnternet bağlantısı yok (Offline mod). Luhn kontrolü çevrimdışı çalışır..."
    return
}
runCatching { context.startActivity(intent) }.onFailure { offlineNotice = "..." }
```
