package com.cihazeksper.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import com.cihazeksper.app.data.local.InspectionDatabaseHelper
import com.cihazeksper.app.data.model.Inspection
import com.cihazeksper.app.data.model.TestResult
import com.cihazeksper.app.hardware.DeviceInfoProvider
import com.cihazeksper.app.ui.DashboardScreen
import com.cihazeksper.app.ui.screens.*
import com.cihazeksper.app.ui.theme.CihazEksperTheme

private enum class AppRoute {
    DASHBOARD,
    SCREEN_TEST,
    BATTERY_TEST,
    AUDIO_TEST,
    SENSOR_TEST,
    REPORT,
    HISTORY
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val db = InspectionDatabaseHelper(this)

        setContent {
            CihazEksperTheme {
                var route by remember { mutableStateOf(AppRoute.DASHBOARD) }
                var inQuickFlow by remember { mutableStateOf(false) }
                var snapshot by remember { mutableStateOf(DeviceInfoProvider.readSnapshot(this)) }
                val sessionResults = remember { mutableStateListOf<TestResult>() }
                var history by remember { mutableStateOf(db.loadAllInspections()) }

                fun recordResult(res: TestResult) {
                    val idx = sessionResults.indexOfFirst { it.testName == res.testName }
                    if (idx >= 0) sessionResults[idx] = res else sessionResults.add(res)
                }

                fun goHome() {
                    inQuickFlow = false
                    snapshot = DeviceInfoProvider.readSnapshot(this)
                    route = AppRoute.DASHBOARD
                }

                BackHandler(enabled = route != AppRoute.DASHBOARD) {
                    goHome()
                }

                when (route) {
                    AppRoute.DASHBOARD -> DashboardScreen(
                        snapshot = snapshot,
                        completedTestCount = sessionResults.size,
                        savedHistoryCount = history.size,
                        onStartQuickFlow = {
                            inQuickFlow = true
                            route = AppRoute.SCREEN_TEST
                        },
                        onOpenScreenTest = { inQuickFlow = false; route = AppRoute.SCREEN_TEST },
                        onOpenBatteryTest = { inQuickFlow = false; route = AppRoute.BATTERY_TEST },
                        onOpenAudioTest = { inQuickFlow = false; route = AppRoute.AUDIO_TEST },
                        onOpenSensorTest = { inQuickFlow = false; route = AppRoute.SENSOR_TEST },
                        onOpenReport = {
                            snapshot = DeviceInfoProvider.readSnapshot(this)
                            route = AppRoute.REPORT
                        },
                        onOpenHistory = {
                            history = db.loadAllInspections()
                            route = AppRoute.HISTORY
                        }
                    )

                    AppRoute.SCREEN_TEST -> ScreenTestScreen(
                        onBack = ::goHome,
                        onResultRecorded = ::recordResult,
                        onNextInFlow = if (inQuickFlow) ({ route = AppRoute.BATTERY_TEST }) else null
                    )

                    AppRoute.BATTERY_TEST -> BatteryChargingTestScreen(
                        onBack = ::goHome,
                        onResultRecorded = ::recordResult,
                        onNextInFlow = if (inQuickFlow) ({ route = AppRoute.AUDIO_TEST }) else null
                    )

                    AppRoute.AUDIO_TEST -> AudioVibrationTestScreen(
                        onBack = ::goHome,
                        onResultRecorded = ::recordResult,
                        onNextInFlow = if (inQuickFlow) ({ route = AppRoute.SENSOR_TEST }) else null
                    )

                    AppRoute.SENSOR_TEST -> SensorTestScreen(
                        onBack = ::goHome,
                        onResultRecorded = ::recordResult,
                        onNextInFlow = if (inQuickFlow) ({
                            snapshot = DeviceInfoProvider.readSnapshot(this)
                            route = AppRoute.REPORT
                        }) else null
                    )

                    AppRoute.REPORT -> ReportSummaryScreen(
                        snapshot = snapshot,
                        results = sessionResults.toList(),
                        onSaveOffline = {
                            val score = calculateHealthScore(sessionResults)
                            val ins = Inspection(
                                deviceModel = snapshot.deviceModel,
                                androidVersion = snapshot.androidVersion,
                                createdAtEpochMs = System.currentTimeMillis(),
                                healthScore = score,
                                batteryTempStartC = snapshot.batteryTempC,
                                batteryTempEndC = snapshot.batteryTempC,
                                imeiStatus = "Hafta 4'te eklenecek"
                            )
                            db.saveInspection(ins, sessionResults.toList(), snapshot)
                            history = db.loadAllInspections()
                        },
                        onOpenHistory = {
                            history = db.loadAllInspections()
                            route = AppRoute.HISTORY
                        },
                        onBack = ::goHome
                    )

                    AppRoute.HISTORY -> HistoryScreen(
                        inspections = history,
                        onDelete = { id ->
                            db.deleteInspection(id)
                            history = db.loadAllInspections()
                        },
                        onBack = ::goHome
                    )
                }
            }
        }
    }
}
