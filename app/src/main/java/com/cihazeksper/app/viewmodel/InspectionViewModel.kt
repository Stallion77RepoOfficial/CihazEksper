package com.cihazeksper.app.viewmodel

import android.app.Application
import android.view.KeyEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cihazeksper.app.data.local.InspectionDatabaseHelper
import com.cihazeksper.app.data.model.DeviceSnapshot
import com.cihazeksper.app.data.model.Inspection
import com.cihazeksper.app.data.model.InspectionWithResults
import com.cihazeksper.app.data.model.StressTelemetrySummary
import com.cihazeksper.app.data.model.TestCategory
import com.cihazeksper.app.data.model.TestResult
import com.cihazeksper.app.data.model.TestStatus
import com.cihazeksper.app.data.settings.AppSettings
import com.cihazeksper.app.data.settings.AppSettingsRepository
import com.cihazeksper.app.data.settings.OperationMode
import com.cihazeksper.app.hardware.DeviceInfoProvider
import com.cihazeksper.app.hardware.FullRootAuditBundle
import com.cihazeksper.app.hardware.RootDiagnosticsEngine
import com.cihazeksper.app.hardware.RootSection
import com.cihazeksper.app.ui.screens.calculateHealthScore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppRoute {
    DASHBOARD,
    HARDWARE_INVENTORY,
    SCREEN_TEST,
    BATTERY_TEST,
    AUDIO_TEST,
    SENSOR_TEST,
    STRESS_TEST,
    STORAGE_TEST,
    BIOMETRIC_CAMERA_TEST,
    CONNECTIVITY_IMEI_TEST,
    REPORT,
    HISTORY,
    COMPARE_REPORTS,
    SETTINGS,
    ROOT_DIAGNOSTICS
}

data class InspectionUiState(
    val route: AppRoute = AppRoute.DASHBOARD,
    val inQuickFlow: Boolean = false,
    val snapshot: DeviceSnapshot,
    val sessionStartTempC: Float,
    val sessionResults: List<TestResult> = emptyList(),
    val imeiStatus: String = "Yalnızca Root modunda",
    val sessionNotes: String = "",
    val history: List<InspectionWithResults> = emptyList(),
    val reportSaved: Boolean = false,
    val isDbBusy: Boolean = false,
    val userMessage: String? = null,
    val errorMessage: String? = null,
    val volumeUpVerified: Boolean = false,
    val volumeDownVerified: Boolean = false,
    val compareFirstId: Long? = null,
    val compareSecondId: Long? = null,
    val settings: AppSettings = AppSettings(),
    val rootAudit: FullRootAuditBundle = FullRootAuditBundle(),
    val isRootBusy: Boolean = false,
    val rootInitialSection: RootSection = RootSection.BATTERY,
    val sessionStressTelemetry: StressTelemetrySummary? = null
) {
    val categoryStatuses: Map<TestCategory, TestStatus>
        get() = sessionResults
            .groupBy { it.category }
            .mapValues { (_, list) ->
                when {
                    list.any { it.status == TestStatus.FAIL } -> TestStatus.FAIL
                    list.any { it.status == TestStatus.WARN } -> TestStatus.WARN
                    list.any { it.status == TestStatus.PASS } -> TestStatus.PASS
                    else -> TestStatus.PENDING
                }
            }
}

class InspectionViewModel(application: Application) : AndroidViewModel(application) {

    private val db = InspectionDatabaseHelper(application.applicationContext)
    private val settingsRepo = AppSettingsRepository(application.applicationContext)
    private val initialSnapshot = DeviceInfoProvider.readSnapshot(application.applicationContext)
    private val initialSettings = settingsRepo.load()

    private val _uiState = MutableStateFlow(
        InspectionUiState(
            snapshot = initialSnapshot,
            sessionStartTempC = initialSnapshot.batteryTempC,
            settings = initialSettings
        )
    )
    val uiState: StateFlow<InspectionUiState> = _uiState.asStateFlow()

    init {
        loadHistoryAsync()
        if (initialSettings.isRootMode) {
            probeRootAndTelemetry(forceReconnect = false)
        }
    }

    fun updateSettings(newSettings: AppSettings) {
        settingsRepo.save(newSettings)
        _uiState.update { it.copy(settings = newSettings) }
    }

    fun setOperationMode(mode: OperationMode) {
        val updated = _uiState.value.settings.copy(operationMode = mode)
        settingsRepo.save(updated)
        _uiState.update { it.copy(settings = updated) }
        if (mode == OperationMode.ROOT_LIBSU) {
            probeRootAndTelemetry(forceReconnect = true)
        } else {
            viewModelScope.launch(Dispatchers.IO) {
                RootDiagnosticsEngine.closeShell()
            }
            _uiState.update {
                it.copy(
                    rootAudit = FullRootAuditBundle(),
                    isRootBusy = false
                )
            }
        }
    }

    fun probeRootAndTelemetry(forceReconnect: Boolean = true) {
        if (_uiState.value.isRootBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRootBusy = true) }
            val (status, telemetry) = withContext(Dispatchers.IO) {
                val st = RootDiagnosticsEngine.probeRootAccess(forceReconnect = forceReconnect)
                val tel = if (st.isRootGranted) RootDiagnosticsEngine.readQuickTelemetry() else com.cihazeksper.app.hardware.RootQuickTelemetry()
                st to tel
            }
            _uiState.update { state ->
                state.copy(
                    rootAudit = state.rootAudit.copy(status = status, telemetry = telemetry),
                    isRootBusy = false
                )
            }
        }
    }

    fun runSingleRootSection(section: RootSection) {
        if (_uiState.value.isRootBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRootBusy = true) }
            val (updatedBundle, newResult) = withContext(Dispatchers.IO) {
                RootDiagnosticsEngine.runSingleSection(section, _uiState.value.rootAudit)
            }
            _uiState.update { state ->
                val merged = state.sessionResults.toMutableList()
                if (newResult != null) {
                    val idx = merged.indexOfFirst { it.testName == newResult.testName }
                    if (idx >= 0) merged[idx] = newResult else merged.add(newResult)
                }
                val newImei = if (section == RootSection.MODEM_IMEI) {
                    updatedBundle.modemImei?.let { m ->
                        if (m.imei1 != null && m.imei1Valid) {
                            val suffix = if (m.imei2 != null) ", IMEI 2 mevcut" else ""
                            "Geçerli, TAC ${m.imei1.take(8)}$suffix"
                        } else state.imeiStatus
                    } ?: state.imeiStatus
                } else state.imeiStatus

                state.copy(
                    rootAudit = updatedBundle,
                    sessionResults = merged,
                    imeiStatus = newImei,
                    reportSaved = if (newResult != null) false else state.reportSaved,
                    isRootBusy = false
                )
            }
        }
    }

    fun openRootDiagnostics(section: RootSection = RootSection.BATTERY) {
        _uiState.update {
            it.copy(
                route = AppRoute.ROOT_DIAGNOSTICS,
                inQuickFlow = false,
                rootInitialSection = section,
                errorMessage = null
            )
        }
        if (!_uiState.value.rootAudit.status.isRootGranted && !_uiState.value.isRootBusy) {
            probeRootAndTelemetry(forceReconnect = true)
        }
    }

    fun refreshSnapshot() {
        val snap = DeviceInfoProvider.readSnapshot(getApplication())
        _uiState.update { it.copy(snapshot = snap) }
    }

    fun navigateTo(route: AppRoute, quickFlow: Boolean = false) {
        val snap = if (route == AppRoute.DASHBOARD || route == AppRoute.REPORT || route == AppRoute.HARDWARE_INVENTORY) {
            DeviceInfoProvider.readSnapshot(getApplication())
        } else {
            _uiState.value.snapshot
        }
        _uiState.update {
            it.copy(
                route = route,
                inQuickFlow = quickFlow,
                snapshot = snap,
                errorMessage = null
            )
        }
        if (route == AppRoute.HISTORY || route == AppRoute.COMPARE_REPORTS) {
            loadHistoryAsync()
        }
    }

    fun openCompare(firstId: Long? = null, secondId: Long? = null) {
        _uiState.update {
            it.copy(
                route = AppRoute.COMPARE_REPORTS,
                inQuickFlow = false,
                compareFirstId = firstId,
                compareSecondId = secondId,
                errorMessage = null
            )
        }
        loadHistoryAsync()
    }

    fun startQuickFlow() {
        val snap = DeviceInfoProvider.readSnapshot(getApplication())
        _uiState.update {
            it.copy(
                route = AppRoute.SCREEN_TEST,
                inQuickFlow = true,
                snapshot = snap,
                sessionStartTempC = snap.batteryTempC,
                errorMessage = null,
                userMessage = null
            )
        }
    }

    fun goHome() {
        val snap = DeviceInfoProvider.readSnapshot(getApplication())
        _uiState.update {
            it.copy(
                route = AppRoute.DASHBOARD,
                inQuickFlow = false,
                snapshot = snap,
                errorMessage = null
            )
        }
    }

    fun onHardwareKeyDown(keyCode: Int): Boolean {
        if (_uiState.value.route != AppRoute.BIOMETRIC_CAMERA_TEST) return false
        return when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> {
                _uiState.update { it.copy(volumeUpVerified = true) }
                true
            }
            KeyEvent.KEYCODE_VOLUME_DOWN -> {
                _uiState.update { it.copy(volumeDownVerified = true) }
                true
            }
            else -> false
        }
    }

    fun resetHardwareKeys() {
        _uiState.update { it.copy(volumeUpVerified = false, volumeDownVerified = false) }
    }

    fun recordResult(result: TestResult) {
        _uiState.update { state ->
            val updated = state.sessionResults.toMutableList()
            val idx = updated.indexOfFirst { it.testName == result.testName }
            if (idx >= 0) updated[idx] = result else updated.add(result)
            state.copy(
                sessionResults = updated,
                reportSaved = false,
                errorMessage = null
            )
        }
    }

    fun updateImeiStatus(status: String) {
        _uiState.update { it.copy(imeiStatus = status, reportSaved = false) }
    }

    fun updateSessionNotes(notes: String) {
        _uiState.update { it.copy(sessionNotes = notes.take(240), reportSaved = false) }
    }

    fun recordStressTelemetry(summary: StressTelemetrySummary) {
        _uiState.update { it.copy(sessionStressTelemetry = summary) }
    }

    fun resetSession() {
        val snap = DeviceInfoProvider.readSnapshot(getApplication())
        _uiState.update {
            it.copy(
                snapshot = snap,
                sessionStartTempC = snap.batteryTempC,
                sessionResults = emptyList(),
                rootAudit = it.rootAudit.clearResults(),
                sessionStressTelemetry = null,
                imeiStatus = "Yalnızca Root modunda",
                sessionNotes = "",
                reportSaved = false,
                volumeUpVerified = false,
                volumeDownVerified = false,
                userMessage = null,
                errorMessage = null
            )
        }
    }

    fun saveCurrentReportOffline() {
        val current = _uiState.value
        if (current.sessionResults.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Kaydetmek için en az bir test çalıştırın.") }
            return
        }
        if (current.isDbBusy) return

        viewModelScope.launch {
            _uiState.update { it.copy(isDbBusy = true, errorMessage = null, userMessage = null) }
            val latestSnap = DeviceInfoProvider.readSnapshot(getApplication())
            val score = calculateHealthScore(current.sessionResults)
            val inspection = Inspection(
                deviceModel = latestSnap.deviceModel,
                androidVersion = latestSnap.androidVersion,
                createdAtEpochMs = System.currentTimeMillis(),
                healthScore = score,
                batteryTempStartC = current.sessionStartTempC,
                batteryTempEndC = latestSnap.batteryTempC,
                imeiStatus = current.imeiStatus,
                notes = current.sessionNotes.trim()
            )
            val saveRes = withContext(Dispatchers.IO) {
                runCatching {
                    db.saveInspection(inspection, current.sessionResults, latestSnap)
                    db.loadAllInspections()
                }
            }
            saveRes.onSuccess { list ->
                _uiState.update {
                    it.copy(
                        snapshot = latestSnap,
                        history = list,
                        reportSaved = true,
                        isDbBusy = false,
                        userMessage = "Rapor cihaza kaydedildi."
                    )
                }
            }.onFailure { ex ->
                _uiState.update {
                    it.copy(
                        isDbBusy = false,
                        errorMessage = "Rapor kaydedilemedi: ${ex.localizedMessage ?: "Depolama hatası"}"
                    )
                }
            }
        }
    }

    fun deleteHistoryItem(inspectionId: Long) {
        if (_uiState.value.isDbBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isDbBusy = true, errorMessage = null) }
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    db.deleteInspection(inspectionId)
                    db.loadAllInspections()
                }
            }
            res.onSuccess { list ->
                _uiState.update { it.copy(history = list, isDbBusy = false) }
            }.onFailure { ex ->
                _uiState.update {
                    it.copy(
                        isDbBusy = false,
                        errorMessage = "Kayıt silinemedi: ${ex.localizedMessage ?: "Veritabanı hatası"}"
                    )
                }
            }
        }
    }

    fun loadHistoryAsync() {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching { db.loadAllInspections() }
            }
            res.onSuccess { list ->
                _uiState.update { it.copy(history = list) }
            }.onFailure { ex ->
                _uiState.update {
                    it.copy(errorMessage = "Geçmiş okunamadı: ${ex.localizedMessage ?: "SQLite hatası"}")
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        runCatching { db.close() }
    }
}
