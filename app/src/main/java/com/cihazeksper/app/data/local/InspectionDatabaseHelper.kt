package com.cihazeksper.app.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.cihazeksper.app.data.model.*

/**
 * Kişisel Kısıt (Offline Çalışma): Tüm ekspertiz kayıtlarını cihaz içi SQLite veritabanında
 * (cihaz_eksper.db) internet veya bulut gerektirmeden saklar.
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
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS device_snapshots")
        db.execSQL("DROP TABLE IF EXISTS test_results")
        db.execSQL("DROP TABLE IF EXISTS inspections")
        onCreate(db)
    }

    fun saveInspection(
        inspection: Inspection,
        results: List<TestResult>,
        snapshot: DeviceSnapshot
    ): Long {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val insValues = ContentValues().apply {
                put("deviceModel", inspection.deviceModel)
                put("androidVersion", inspection.androidVersion)
                put("createdAtEpochMs", inspection.createdAtEpochMs)
                put("healthScore", inspection.healthScore)
                put("batteryTempStartC", inspection.batteryTempStartC)
                put("batteryTempEndC", inspection.batteryTempEndC)
                put("imeiStatus", inspection.imeiStatus)
                put("notes", inspection.notes)
            }
            val inspectionId = db.insertOrThrow("inspections", null, insValues)

            for (res in results) {
                val resValues = ContentValues().apply {
                    put("inspectionId", inspectionId)
                    put("category", res.category.name)
                    put("testName", res.testName)
                    put("status", res.status.name)
                    put("measuredValue", res.measuredValue)
                    put("durationMs", res.durationMs)
                }
                db.insertOrThrow("test_results", null, resValues)
            }

            val snapValues = ContentValues().apply {
                put("inspectionId", inspectionId)
                put("totalRamGb", snapshot.totalRamGb)
                put("cpuCores", snapshot.cpuCores)
                put("sensorCount", snapshot.sensorCount)
                put("batteryLevelPct", snapshot.batteryLevelPct)
            }
            db.insertOrThrow("device_snapshots", null, snapValues)

            db.setTransactionSuccessful()
            return inspectionId
        } finally {
            db.endTransaction()
        }
    }

    fun loadAllInspections(): List<InspectionWithResults> {
        val db = readableDatabase
        val list = mutableListOf<InspectionWithResults>()
        db.rawQuery("SELECT * FROM inspections ORDER BY createdAtEpochMs DESC", null).use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(c.getColumnIndexOrThrow("id"))
                val ins = Inspection(
                    id = id,
                    deviceModel = c.getString(c.getColumnIndexOrThrow("deviceModel")),
                    androidVersion = c.getString(c.getColumnIndexOrThrow("androidVersion")),
                    createdAtEpochMs = c.getLong(c.getColumnIndexOrThrow("createdAtEpochMs")),
                    healthScore = c.getInt(c.getColumnIndexOrThrow("healthScore")),
                    batteryTempStartC = c.getFloat(c.getColumnIndexOrThrow("batteryTempStartC")),
                    batteryTempEndC = c.getFloat(c.getColumnIndexOrThrow("batteryTempEndC")),
                    imeiStatus = c.getString(c.getColumnIndexOrThrow("imeiStatus")),
                    notes = c.getString(c.getColumnIndexOrThrow("notes"))
                )
                list.add(InspectionWithResults(ins, loadResultsFor(db, id)))
            }
        }
        return list
    }

    private fun loadResultsFor(db: SQLiteDatabase, inspectionId: Long): List<TestResult> {
        val out = mutableListOf<TestResult>()
        db.rawQuery(
            "SELECT * FROM test_results WHERE inspectionId = ? ORDER BY id ASC",
            arrayOf(inspectionId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                val catName = c.getString(c.getColumnIndexOrThrow("category"))
                val stName = c.getString(c.getColumnIndexOrThrow("status"))
                out.add(
                    TestResult(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        inspectionId = inspectionId,
                        category = runCatching { TestCategory.valueOf(catName) }.getOrDefault(TestCategory.SCREEN),
                        testName = c.getString(c.getColumnIndexOrThrow("testName")),
                        status = runCatching { TestStatus.valueOf(stName) }.getOrDefault(TestStatus.PENDING),
                        measuredValue = c.getString(c.getColumnIndexOrThrow("measuredValue")),
                        durationMs = c.getLong(c.getColumnIndexOrThrow("durationMs"))
                    )
                )
            }
        }
        return out
    }

    fun deleteInspection(inspectionId: Long) {
        writableDatabase.delete("inspections", "id = ?", arrayOf(inspectionId.toString()))
    }

    companion object {
        private const val DB_NAME = "cihaz_eksper.db"
        private const val DB_VERSION = 1
    }
}
