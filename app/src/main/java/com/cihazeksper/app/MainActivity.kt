package com.cihazeksper.app

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import com.cihazeksper.app.data.export.CertificateBranding
import com.cihazeksper.app.ui.DashboardScreen
import com.cihazeksper.app.ui.screens.*
import com.cihazeksper.app.ui.theme.CihazEksperTheme
import com.cihazeksper.app.viewmodel.AppRoute
import com.cihazeksper.app.viewmodel.InspectionViewModel

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: InspectionViewModel

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (::viewModel.isInitialized && viewModel.uiState.value.route == AppRoute.BIOMETRIC_CAMERA_TEST) {
            if (event.keyCode == KeyEvent.KEYCODE_VOLUME_UP || event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
                if (event.action == KeyEvent.ACTION_DOWN) {
                    viewModel.onHardwareKeyDown(event.keyCode)
                }
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel = ViewModelProvider(this)[InspectionViewModel::class.java]

        setContent {
            val state by viewModel.uiState.collectAsState()

            CihazEksperTheme(themeMode = state.settings.themeMode) {
                BackHandler(enabled = state.route != AppRoute.DASHBOARD) {
                    viewModel.goHome()
                }

                when (state.route) {
                    AppRoute.DASHBOARD -> DashboardScreen(
                        snapshot = state.snapshot,
                        categoryStatuses = state.categoryStatuses,
                        completedTestCount = state.sessionResults.size,
                        savedHistoryCount = state.history.size,
                        isRootMode = state.settings.isRootMode,
                        rootAudit = state.rootAudit,
                        isRootBusy = state.isRootBusy,
                        errorMessage = state.errorMessage,
                        onDismissError = viewModel::clearError,
                        onStartQuickFlow = viewModel::startQuickFlow,
                        onResetSession = viewModel::resetSession,
                        onOpenSettings = { viewModel.navigateTo(AppRoute.SETTINGS) },
                        onOpenRootSection = { sec -> viewModel.openRootDiagnostics(sec) },
                        onOpenHardwareInventory = { viewModel.navigateTo(AppRoute.HARDWARE_INVENTORY) },
                        onOpenScreenTest = { viewModel.navigateTo(AppRoute.SCREEN_TEST) },
                        onOpenBatteryTest = { viewModel.navigateTo(AppRoute.BATTERY_TEST) },
                        onOpenAudioTest = { viewModel.navigateTo(AppRoute.AUDIO_TEST) },
                        onOpenSensorTest = { viewModel.navigateTo(AppRoute.SENSOR_TEST) },
                        onOpenStressTest = { viewModel.navigateTo(AppRoute.STRESS_TEST) },
                        onOpenStorageTest = { viewModel.navigateTo(AppRoute.STORAGE_TEST) },
                        onOpenBiometricCameraTest = { viewModel.navigateTo(AppRoute.BIOMETRIC_CAMERA_TEST) },
                        onOpenConnectivityTest = { viewModel.navigateTo(AppRoute.CONNECTIVITY_TEST) },
                        onOpenReport = { viewModel.navigateTo(AppRoute.REPORT) },
                        onOpenHistory = { viewModel.navigateTo(AppRoute.HISTORY) },
                        onOpenCompare = { viewModel.openCompare() }
                    )

                    AppRoute.HARDWARE_INVENTORY -> HardwareInventoryScreen(
                        snapshot = state.snapshot,
                        onRefresh = viewModel::refreshSnapshot,
                        onBack = viewModel::goHome
                    )

                    AppRoute.SCREEN_TEST -> ScreenTestScreen(
                        autoMaxBrightness = state.settings.screenAutoMaxBrightness,
                        onBack = viewModel::goHome,
                        onResultRecorded = viewModel::recordResult,
                        onNextInFlow = if (state.inQuickFlow) ({
                            viewModel.navigateTo(AppRoute.BATTERY_TEST, quickFlow = true)
                        }) else null
                    )

                    AppRoute.BATTERY_TEST -> BatteryChargingTestScreen(
                        rootBattery = if (state.settings.isRootMode && state.rootAudit.status.isRootGranted) state.rootAudit.battery else null,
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
                        defaultDurationSec = state.settings.stressDefaultDurationSec,
                        defaultThermalLimitC = state.settings.stressThermalLimitC,
                        lastTelemetry = state.sessionStressTelemetry,
                        onBack = viewModel::goHome,
                        onResultRecorded = viewModel::recordResult,
                        onTelemetryRecorded = viewModel::recordStressTelemetry,
                        onNextInFlow = if (state.inQuickFlow) ({
                            viewModel.navigateTo(AppRoute.STORAGE_TEST, quickFlow = true)
                        }) else null
                    )

                    AppRoute.STORAGE_TEST -> StorageBenchmarkScreen(
                        onBack = viewModel::goHome,
                        onResultRecorded = viewModel::recordResult,
                        onNextInFlow = if (state.inQuickFlow) ({
                            viewModel.navigateTo(AppRoute.BIOMETRIC_CAMERA_TEST, quickFlow = true)
                        }) else null
                    )

                    AppRoute.BIOMETRIC_CAMERA_TEST -> BiometricCameraKeysScreen(
                        volumeUpVerified = state.volumeUpVerified,
                        volumeDownVerified = state.volumeDownVerified,
                        onResetKeys = viewModel::resetHardwareKeys,
                        onBack = viewModel::goHome,
                        onResultRecorded = viewModel::recordResult,
                        onNextInFlow = if (state.inQuickFlow) ({
                            viewModel.navigateTo(AppRoute.CONNECTIVITY_TEST, quickFlow = true)
                        }) else null
                    )

                    AppRoute.CONNECTIVITY_TEST -> ConnectivityScreen(
                        onBack = viewModel::goHome,
                        onResultRecorded = viewModel::recordResult,
                        onNextInFlow = if (state.inQuickFlow) ({
                            viewModel.navigateTo(AppRoute.REPORT, quickFlow = false)
                        }) else null
                    )

                    AppRoute.REPORT -> ReportSummaryScreen(
                        snapshot = state.snapshot,
                        sessionStartTempC = state.sessionStartTempC,
                        imeiStatus = state.imeiStatus,
                        notes = state.sessionNotes,
                        results = state.sessionResults,
                        saved = state.reportSaved,
                        isSaving = state.isDbBusy,
                        includeValuation = state.settings.reportIncludeValuation,
                        branding = CertificateBranding(
                            shopName = state.settings.shopName,
                            shopContact = state.settings.shopContact,
                            technicianTag = state.settings.technicianTag,
                            logoPath = state.settings.shopLogoPath
                        ),
                        stressTelemetry = state.sessionStressTelemetry,
                        errorMessage = state.errorMessage,
                        userMessage = state.userMessage,
                        onNotesChanged = viewModel::updateSessionNotes,
                        onSaveOffline = viewModel::saveCurrentReportOffline,
                        onOpenHistory = { viewModel.navigateTo(AppRoute.HISTORY) },
                        onBack = viewModel::goHome
                    )

                    AppRoute.HISTORY -> HistoryScreen(
                        inspections = state.history,
                        branding = CertificateBranding(
                            shopName = state.settings.shopName,
                            shopContact = state.settings.shopContact,
                            technicianTag = state.settings.technicianTag,
                            logoPath = state.settings.shopLogoPath
                        ),
                        errorMessage = state.errorMessage,
                        onDelete = viewModel::deleteHistoryItem,
                        onCompare = { a, b -> viewModel.openCompare(a, b) },
                        onBack = viewModel::goHome
                    )

                    AppRoute.COMPARE_REPORTS -> CompareReportsScreen(
                        inspections = state.history,
                        initialFirstId = state.compareFirstId,
                        initialSecondId = state.compareSecondId,
                        defaultDiffOnly = state.settings.compareDefaultDiffOnly,
                        showPriceDelta = state.settings.compareShowPriceDelta,
                        shopName = state.settings.shopName,
                        onBack = viewModel::goHome
                    )

                    AppRoute.SETTINGS -> SettingsScreen(
                        settings = state.settings,
                        rootStatus = state.rootAudit.status,
                        isRootProbing = state.isRootBusy,
                        onUpdateSettings = viewModel::updateSettings,
                        onSelectMode = viewModel::setOperationMode,
                        onProbeRoot = { viewModel.probeRootAndTelemetry(forceReconnect = true) },
                        onOpenRootDiagnostics = { viewModel.openRootDiagnostics() },
                        onBack = viewModel::goHome
                    )

                    AppRoute.ROOT_DIAGNOSTICS -> RootDiagnosticsScreen(
                        section = state.rootInitialSection,
                        bundle = state.rootAudit,
                        isRunning = state.isRootBusy,
                        onRunSection = viewModel::runSingleRootSection,
                        onProbeRoot = { viewModel.probeRootAndTelemetry(forceReconnect = true) },
                        onBack = viewModel::goHome
                    )
                }
            }
        }
    }
}
