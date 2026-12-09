package com.cihazeksper.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import com.cihazeksper.app.ui.DashboardScreen
import com.cihazeksper.app.ui.screens.*
import com.cihazeksper.app.ui.theme.CihazEksperTheme
import com.cihazeksper.app.viewmodel.AppRoute
import com.cihazeksper.app.viewmodel.InspectionViewModel

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: InspectionViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel = ViewModelProvider(this)[InspectionViewModel::class.java]

        setContent {
            CihazEksperTheme {
                val state by viewModel.uiState.collectAsState()

                BackHandler(enabled = state.route != AppRoute.DASHBOARD) {
                    viewModel.goHome()
                }

                when (state.route) {
                    AppRoute.DASHBOARD -> DashboardScreen(
                        snapshot = state.snapshot,
                        completedTestCount = state.sessionResults.size,
                        savedHistoryCount = state.history.size,
                        errorMessage = state.errorMessage,
                        onDismissError = viewModel::clearError,
                        onStartQuickFlow = viewModel::startQuickFlow,
                        onOpenScreenTest = { viewModel.navigateTo(AppRoute.SCREEN_TEST) },
                        onOpenBatteryTest = { viewModel.navigateTo(AppRoute.BATTERY_TEST) },
                        onOpenAudioTest = { viewModel.navigateTo(AppRoute.AUDIO_TEST) },
                        onOpenSensorTest = { viewModel.navigateTo(AppRoute.SENSOR_TEST) },
                        onOpenStressTest = { viewModel.navigateTo(AppRoute.STRESS_TEST) },
                        onOpenImeiCameraTest = { viewModel.navigateTo(AppRoute.IMEI_CAMERA_TEST) },
                        onOpenReport = { viewModel.navigateTo(AppRoute.REPORT) },
                        onOpenHistory = { viewModel.navigateTo(AppRoute.HISTORY) }
                    )

                    AppRoute.SCREEN_TEST -> ScreenTestScreen(
                        onBack = viewModel::goHome,
                        onResultRecorded = viewModel::recordResult,
                        onNextInFlow = if (state.inQuickFlow) ({
                            viewModel.navigateTo(AppRoute.BATTERY_TEST, quickFlow = true)
                        }) else null
                    )

                    AppRoute.BATTERY_TEST -> BatteryChargingTestScreen(
                        onBack = viewModel::goHome,
                        onResultRecorded = viewModel::recordResult,
                        onNextInFlow = if (state.inQuickFlow) ({
                            viewModel.navigateTo(AppRoute.AUDIO_TEST, quickFlow = true)
                        }) else null
                    )

                    AppRoute.AUDIO_TEST -> AudioVibrationTestScreen(
                        onBack = viewModel::goHome,
                        onResultRecorded = viewModel::recordResult,
                        onNextInFlow = if (state.inQuickFlow) ({
                            viewModel.navigateTo(AppRoute.SENSOR_TEST, quickFlow = true)
                        }) else null
                    )

                    AppRoute.SENSOR_TEST -> SensorTestScreen(
                        onBack = viewModel::goHome,
                        onResultRecorded = viewModel::recordResult,
                        onNextInFlow = if (state.inQuickFlow) ({
                            viewModel.navigateTo(AppRoute.STRESS_TEST, quickFlow = true)
                        }) else null
                    )

                    AppRoute.STRESS_TEST -> StressTestScreen(
                        onBack = viewModel::goHome,
                        onResultRecorded = viewModel::recordResult,
                        onNextInFlow = if (state.inQuickFlow) ({
                            viewModel.navigateTo(AppRoute.IMEI_CAMERA_TEST, quickFlow = true)
                        }) else null
                    )

                    AppRoute.IMEI_CAMERA_TEST -> ImeiCameraConnectivityScreen(
                        onBack = viewModel::goHome,
                        onResultRecorded = viewModel::recordResult,
                        onImeiStatusUpdated = viewModel::updateImeiStatus,
                        onNextInFlow = if (state.inQuickFlow) ({
                            viewModel.navigateTo(AppRoute.REPORT, quickFlow = false)
                        }) else null
                    )

                    AppRoute.REPORT -> ReportSummaryScreen(
                        snapshot = state.snapshot,
                        sessionStartTempC = state.sessionStartTempC,
                        imeiStatus = state.imeiStatus,
                        results = state.sessionResults,
                        saved = state.reportSaved,
                        isSaving = state.isDbBusy,
                        errorMessage = state.errorMessage,
                        userMessage = state.userMessage,
                        onSaveOffline = viewModel::saveCurrentReportOffline,
                        onOpenHistory = { viewModel.navigateTo(AppRoute.HISTORY) },
                        onBack = viewModel::goHome
                    )

                    AppRoute.HISTORY -> HistoryScreen(
                        inspections = state.history,
                        errorMessage = state.errorMessage,
                        onDelete = viewModel::deleteHistoryItem,
                        onBack = viewModel::goHome
                    )
                }
            }
        }
    }
}
