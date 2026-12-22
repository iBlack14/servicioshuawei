package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.compatibility.CompatibilityEngine
import com.example.core.AdbCommandItem
import com.example.core.DeviceInspector
import com.example.core.FullDiagnosticReport
import com.example.core.LocationLabState
import com.example.data.AppDatabase
import com.example.data.DiagnosticRepository
import com.example.data.DiagnosticSnapshotEntity
import com.example.data.ReportSerializer
import com.example.diagnostics.PackageInspector
import com.example.hms.HmsInspector
import com.example.indrive.InDriveAuditor
import com.example.location.LocationLabManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ScanUiState {
    data object Idle : ScanUiState
    data object Scanning : ScanUiState
    data class Ready(val report: FullDiagnosticReport) : ScanUiState
    data class Error(val message: String) : ScanUiState
}

enum class HistoryFilter(val label: String) {
    ALL("Todos"),
    BLOCKED("Bloqueados"),
    PARTIAL("Parciales"),
    OK("Completos")
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val deviceInspector = DeviceInspector(application)
    private val packageInspector = PackageInspector(application)
    private val hmsInspector = HmsInspector(packageInspector)
    private val inDriveAuditor = InDriveAuditor(application, packageInspector)
    private val compatibilityEngine = CompatibilityEngine()
    val locationLab = LocationLabManager(application)

    private val repository = DiagnosticRepository(
        AppDatabase.getInstance(application).diagnosticSnapshotDao()
    )

    private val _scanState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val scanState: StateFlow<ScanUiState> = _scanState.asStateFlow()

    val locationState: StateFlow<LocationLabState> = locationLab.state

    val historyList: StateFlow<List<DiagnosticSnapshotEntity>> = repository.historyFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private val _historyFilter = MutableStateFlow(HistoryFilter.ALL)
    val historyFilter: StateFlow<HistoryFilter> = _historyFilter.asStateFlow()

    private val _selectedSnapshotForExport = MutableStateFlow<DiagnosticSnapshotEntity?>(null)
    val selectedSnapshotForExport: StateFlow<DiagnosticSnapshotEntity?> = _selectedSnapshotForExport.asStateFlow()

    private val _comparisonSelection = MutableStateFlow<List<Long>>(emptyList())
    val comparisonSelection: StateFlow<List<Long>> = _comparisonSelection.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val adbCommands: List<AdbCommandItem> = compatibilityEngine.getAdbReferenceCommands()

    init {
        runFullDiagnostic(saveToHistory = true)
    }

    fun runFullDiagnostic(saveToHistory: Boolean = true) {
        if (_scanState.value is ScanUiState.Scanning) return
        _scanState.value = ScanUiState.Scanning
        viewModelScope.launch(Dispatchers.IO) {
            try {
                locationLab.refreshSnapshot()
                val device = deviceInspector.inspect()
                val gmsPackages = packageInspector.inspectGmsEcosystem()
                val systemPackages = packageInspector.inspectSystemWebPackages()
                val containerPackages = packageInspector.inspectCompatibilityContainers()
                val hmsPackages = hmsInspector.inspectHmsEcosystem()
                val isLocEnabled = locationLab.isSystemLocationEnabled()
                val inDriveAudit = inDriveAuditor.audit(
                    gmsPackages = gmsPackages,
                    hmsPackages = hmsPackages,
                    systemLocationEnabled = isLocEnabled
                )
                val providers = locationLab.snapshotProviders()
                val report = compatibilityEngine.buildReport(
                    device = device,
                    gmsPackages = gmsPackages,
                    hmsPackages = hmsPackages,
                    systemPackages = systemPackages,
                    containerPackages = containerPackages,
                    inDriveAudit = inDriveAudit,
                    locationProviders = providers,
                    hasCoarseLocation = locationLab.hasCoarsePermission(),
                    hasFineLocation = locationLab.hasFinePermission(),
                    hasBackgroundLocation = locationLab.hasBackgroundPermission(),
                    isSystemLocationEnabled = isLocEnabled
                )
                _scanState.value = ScanUiState.Ready(report)
                if (saveToHistory) {
                    repository.saveReport(report)
                    _snackbarMessage.value = "Diagnóstico completado y guardado en historial."
                }
            } catch (t: Throwable) {
                _scanState.value = ScanUiState.Error(
                    t.message ?: "No se pudo completar el diagnóstico del sistema."
                )
            }
        }
    }

    fun onPermissionsUpdated() {
        locationLab.refreshSnapshot()
        runFullDiagnostic(saveToHistory = false)
    }

    fun toggleLocationTest() {
        if (locationLab.state.value.isListening) {
            locationLab.stopListening()
        } else {
            locationLab.startListening()
        }
    }

    fun setLocationInterval(intervalMs: Long) {
        locationLab.setIntervalMs(intervalMs)
    }

    fun setHistoryFilter(filter: HistoryFilter) {
        _historyFilter.value = filter
    }

    fun openExportForCurrentReport() {
        val current = (_scanState.value as? ScanUiState.Ready)?.report ?: return
        _selectedSnapshotForExport.value = ReportSerializer.toSnapshotEntity(current)
    }

    fun openExportForSnapshot(snapshot: DiagnosticSnapshotEntity) {
        _selectedSnapshotForExport.value = snapshot
    }

    fun closeExportPreview() {
        _selectedSnapshotForExport.value = null
    }

    fun toggleComparisonSelection(id: Long) {
        _comparisonSelection.update { current ->
            when {
                current.contains(id) -> current - id
                current.size >= 2 -> listOf(current.last(), id)
                else -> current + id
            }
        }
    }

    fun clearComparisonSelection() {
        _comparisonSelection.value = emptyList()
    }

    fun deleteSnapshot(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteById(id)
            _comparisonSelection.update { it - id }
            _snackbarMessage.value = "Registro eliminado del historial."
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearAll()
            _comparisonSelection.value = emptyList()
            _snackbarMessage.value = "Historial local borrado."
        }
    }

    fun postMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun consumeMessage() {
        _snackbarMessage.value = null
    }

    override fun onCleared() {
        locationLab.stopListening()
        super.onCleared()
    }
}
