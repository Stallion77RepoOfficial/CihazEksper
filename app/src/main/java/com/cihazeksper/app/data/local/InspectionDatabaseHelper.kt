package com.cihazeksper.app.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.cihazeksper.app.data.model.*

/**
 * Kişisel Kısıt (Offline Çalışma): Tüm ekspertiz kayıtlarını cihaz içi SQLite veritabanında
 * (cihaz_eksper.db) internet veya bulut gerektirmeden saklar.
 *
 * Hafta 4 AI Kod Denetimi Düzeltmeleri (#2):
 * - N+1 SQL sorgu problemi giderildi: loadAllInspections() artık sabit 2 sorguda tüm sonuçları gruplar.
 * - Girdi doğrulama eklendi: boş sonuç listesi, 0..100 dışı skor ve boş model/metin koruması.
 * - Tüm çağrılar ViewModel üzerinden Dispatchers.IO iş parçacığında hata yakalamalı çalıştırılır.
 */
class InspectionDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE inspections (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                deviceModel TEXT NOT NULL,
                androidVersion TEXT NOT NULL,
                createdAtEpochMs INTEGER NOT NULL,
                healthScore INTEGER NOT NULL,
                batteryTempStartC REAL NOT NULL,
                batteryTempEndC REAL NOT NULL,
                imeiStatus TEXT NOT NULL,
                notes TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE test_results (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                inspectionId INTEGER NOT NULL,
                category TEXT NOT NULL,
                testName TEXT NOT NULL,
                status TEXT NOT NULL,
                measuredValue TEXT NOT NULL,
                durationMs INTEGER NOT NULL,
                FOREIGN KEY(inspectionId) REFERENCES inspections(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE device_snapshots (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                inspectionId INTEGER NOT NULL,
                totalRamGb TEXT NOT NULL,
                cpuCores INTEGER NOT NULL,
                sensorCount INTEGER NOT NULL,
                batteryLevelPct INTEGER NOT NULL,
                FOREIGN KEY(inspectionId) REFERENCES inspections(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_test_results_inspectionId ON test_results(inspectionId)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_test_results_inspectionId ON test_results(inspectionId)")
        }
    }

    fun saveInspection(
        inspection: Inspection,
        results: List<TestResult>,
        snapshot: DeviceSnapshot
    ): Long {
        require(results.isNotEmpty()) { "Kaydedilecek en az 1 test sonucu olmalıdır." }

        val safeModel = inspection.deviceModel.trim().ifBlank { "Bilinmeyen Cihaz" }.take(80)
        val safeAndroid = inspection.androidVersion.trim().ifBlank { "Android" }.take(60)
        val safeScore = inspection.healthScore.coerceIn(0, 100)
        val safeStartTemp = inspection.batteryTempStartC.coerceIn(-20f, 100f)
        val safeEndTemp = inspection.batteryTempEndC.coerceIn(-20f, 100f)
        val safeImei = inspection.imeiStatus.trim().ifBlank { "Kontrol edilmedi" }.take(80)
        val safeNotes = inspection.notes.trim().take(400)

        val db = writableDatabase
        db.beginTransaction()
        try {
            val insValues = ContentValues().apply {
                put("deviceModel", safeModel)
                put("androidVersion", safeAndroid)
                put("createdAtEpochMs", inspection.createdAtEpochMs.coerceAtLeast(0L))
                put("healthScore", safeScore)
                put("batteryTempStartC", safeStartTemp)
                put("batteryTempEndC", safeEndTemp)
                put("imeiStatus", safeImei)
                put("notes", safeNotes)
            }
            val inspectionId = db.insertOrThrow("inspections", null, insValues)

            for (res in results) {
                val resValues = ContentValues().apply {
                    put("inspectionId", inspectionId)
                    put("category", res.category.name)
                    put("testName", res.testName.trim().ifBlank { "Test" }.take(100))
                    put("status", res.status.name)
                    put("measuredValue", res.measuredValue.trim().take(240))
                    put("durationMs", res.durationMs.coerceAtLeast(0L))
                }
                db.insertOrThrow("test_results", null, resValues)
            }

            val snapValues = ContentValues().apply {
                put("inspectionId", inspectionId)
                put("totalRamGb", snapshot.totalRamGb.trim().take(32))
                put("cpuCores", snapshot.cpuCores.coerceAtLeast(1))
                put("sensorCount", snapshot.sensorCount.coerceAtLeast(0))
                put("batteryLevelPct", snapshot.batteryLevelPct.coerceIn(0, 100))
            }
            db.insertOrThrow("device_snapshots", null, snapValues)

            db.setTransactionSuccessful()
            return inspectionId
        } finally {
            db.endTransaction()
        }
    }

    /**
     * N+1 sorgusunu önlemek için tüm test_results satırlarını tek sorguda okuyup
     * inspectionId bazında bellek içi haritada gruplar (toplam sabit 2 SQL sorgusu).
     */
    fun loadAllInspections(): List<InspectionWithResults> {
        val db = readableDatabase

        val resultsByInspection = HashMap<Long, MutableList<TestResult>>()
        db.rawQuery("SELECT * FROM test_results ORDER BY id ASC", null).use { rc ->
            val idxId = rc.getColumnIndexOrThrow("id")
            val idxInsId = rc.getColumnIndexOrThrow("inspectionId")
            val idxCat = rc.getColumnIndexOrThrow("category")
            val idxName = rc.getColumnIndexOrThrow("testName")
            val idxStatus = rc.getColumnIndexOrThrow("status")
            val idxVal = rc.getColumnIndexOrThrow("measuredValue")
            val idxDur = rc.getColumnIndexOrThrow("durationMs")

            while (rc.moveToNext()) {
                val insId = rc.getLong(idxInsId)
                val catName = rc.getString(idxCat)
                val stName = rc.getString(idxStatus)
                val item = TestResult(
                    id = rc.getLong(idxId),
                    inspectionId = insId,
                    category = runCatching { TestCategory.valueOf(catName) }.getOrDefault(TestCategory.SCREEN),
                    testName = rc.getString(idxName),
                    status = runCatching { TestStatus.valueOf(stName) }.getOrDefault(TestStatus.PENDING),
                    measuredValue = rc.getString(idxVal),
                    durationMs = rc.getLong(idxDur)
                )
                resultsByInspection.getOrPut(insId) { mutableListOf() }.add(item)
            }
        }

        val ramByInspection = HashMap<Long, String>()
        db.rawQuery("SELECT inspectionId, totalRamGb FROM device_snapshots", null).use { sc ->
            val idxInsId = sc.getColumnIndexOrThrow("inspectionId")
            val idxRam = sc.getColumnIndexOrThrow("totalRamGb")
            while (sc.moveToNext()) {
                ramByInspection[sc.getLong(idxInsId)] = sc.getString(idxRam)
            }
        }

        val list = mutableListOf<InspectionWithResults>()
        db.rawQuery("SELECT * FROM inspections ORDER BY createdAtEpochMs DESC", null).use { c ->
            val idxId = c.getColumnIndexOrThrow("id")
            val idxModel = c.getColumnIndexOrThrow("deviceModel")
            val idxVer = c.getColumnIndexOrThrow("androidVersion")
            val idxTime = c.getColumnIndexOrThrow("createdAtEpochMs")
            val idxScore = c.getColumnIndexOrThrow("healthScore")
            val idxTStart = c.getColumnIndexOrThrow("batteryTempStartC")
            val idxTEnd = c.getColumnIndexOrThrow("batteryTempEndC")
            val idxImei = c.getColumnIndexOrThrow("imeiStatus")
            val idxNotes = c.getColumnIndexOrThrow("notes")

            while (c.moveToNext()) {
                val id = c.getLong(idxId)
                val ins = Inspection(
                    id = id,
                    deviceModel = c.getString(idxModel),
                    androidVersion = c.getString(idxVer),
                    createdAtEpochMs = c.getLong(idxTime),
                    healthScore = c.getInt(idxScore),
                    batteryTempStartC = c.getFloat(idxTStart),
                    batteryTempEndC = c.getFloat(idxTEnd),
                    imeiStatus = c.getString(idxImei),
                    notes = c.getString(idxNotes)
                )
                list.add(
                    InspectionWithResults(
                        inspection = ins,
                        results = resultsByInspection[id].orEmpty(),
                        totalRamGb = ramByInspection[id].orEmpty()
                    )
                )
            }
        }
        return list
    }

    fun deleteInspection(inspectionId: Long): Int {
        require(inspectionId > 0L) { "Geçersiz rapor kimliği: $inspectionId" }
        return writableDatabase.delete("inspections", "id = ?", arrayOf(inspectionId.toString()))
    }

    companion object {
        private const val DB_NAME = "cihaz_eksper.db"
        private const val DB_VERSION = 2
    }
}
