package com.fuelpulse.app.ui

import android.app.Application
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fuelpulse.app.data.AccentColor
import com.fuelpulse.app.data.AppSettings
import com.fuelpulse.app.data.DocumentExpiryAlert
import com.fuelpulse.app.data.DocumentType
import com.fuelpulse.app.data.EfficiencyUnit
import com.fuelpulse.app.data.EntryMetrics
import com.fuelpulse.app.data.FillType
import com.fuelpulse.app.data.FuelCalculator
import com.fuelpulse.app.data.FuelEntry
import com.fuelpulse.app.data.FuelRepository
import com.fuelpulse.app.data.FuelType
import com.fuelpulse.app.data.StationStat
import com.fuelpulse.app.data.ThemeMode
import com.fuelpulse.app.data.Vehicle
import com.fuelpulse.app.data.VehicleSummary
import com.fuelpulse.app.widget.FuelPulseWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class MainUiState(
    val vehicles: List<Vehicle> = emptyList(),
    val selectedVehicle: Vehicle? = null,
    val entryMetrics: List<EntryMetrics> = emptyList(),
    val stationStats: List<StationStat> = emptyList(),
    val documentAlerts: List<DocumentExpiryAlert> = emptyList(),
    val summary: VehicleSummary = VehicleSummary(),
    val settings: AppSettings = AppSettings(),
    val editingEntry: FuelEntry? = null,
    val toastMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FuelRepository(application)
    private val _editingEntry = MutableStateFlow<FuelEntry?>(null)
    private val _toastMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<MainUiState> = combine(
        repository.vehicles,
        repository.entries,
        repository.settings,
        _editingEntry,
        _toastMessage
    ) { vehicles, allEntries, settings, editing, toast ->
        val selected = vehicles.firstOrNull { it.id == settings.selectedVehicleId } ?: vehicles.firstOrNull()
        val vehicleEntries = if (selected != null) {
            allEntries.filter { it.vehicleId == selected.id }
        } else emptyList()
        val metrics = if (selected != null) {
            FuelCalculator.computeEntryMetrics(vehicleEntries, selected.tankCapacityLiters)
        } else emptyList()
        val stationStats = FuelCalculator.computeStationStats(metrics)
        val docAlerts = FuelCalculator.computeDocumentAlerts(selected)
        val summary = if (selected != null) {
            FuelCalculator.computeSummary(selected, metrics)
        } else VehicleSummary()

        MainUiState(
            vehicles = vehicles,
            selectedVehicle = selected,
            entryMetrics = metrics,
            stationStats = stationStats,
            documentAlerts = docAlerts,
            summary = summary,
            settings = settings,
            editingEntry = editing,
            toastMessage = toast
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState()
    )

    private fun refreshWidgets() {
        FuelPulseWidgetProvider.refreshAll(getApplication())
    }

    fun selectVehicle(vehicleId: Long) {
        repository.selectVehicle(vehicleId)
        refreshWidgets()
    }

    fun startEditingEntry(entry: FuelEntry) {
        _editingEntry.value = entry
    }

    fun clearEditingEntry() {
        _editingEntry.value = null
    }

    fun saveEntry(
        odometerKm: Double,
        quantityLiters: Double,
        pricePerLiter: Double,
        totalCost: Double,
        fillType: FillType,
        fuelType: FuelType,
        station: String,
        notes: String,
        timestampMillis: Long
    ): Boolean {
        val vehicle = uiState.value.selectedVehicle ?: return false
        val editing = _editingEntry.value
        val entry = FuelEntry(
            id = editing?.id ?: 0L,
            vehicleId = editing?.vehicleId ?: vehicle.id,
            timestampMillis = timestampMillis,
            odometerKm = odometerKm,
            quantityLiters = quantityLiters,
            pricePerLiter = pricePerLiter,
            totalCost = totalCost,
            fillType = fillType,
            fuelType = fuelType,
            station = station,
            notes = notes
        )
        if (editing != null) {
            repository.updateEntry(entry)
            _editingEntry.value = null
            _toastMessage.value = "Fill-up updated"
        } else {
            repository.addEntry(entry)
            _toastMessage.value = "Fill-up logged"
        }
        refreshWidgets()
        return true
    }

    fun deleteEntry(entryId: Long) {
        repository.deleteEntry(entryId)
        _toastMessage.value = "Fill-up deleted"
        refreshWidgets()
    }

    fun addVehicle(
        name: String,
        fuelType: FuelType,
        tankCapacityLiters: Double,
        reserveLiters: Double,
        initialOdometerKm: Double
    ) {
        repository.addVehicle(
            Vehicle(
                name = name,
                fuelType = fuelType,
                tankCapacityLiters = tankCapacityLiters,
                reserveLiters = reserveLiters,
                initialOdometerKm = initialOdometerKm
            )
        )
        _toastMessage.value = "Vehicle added"
        refreshWidgets()
    }

    fun updateVehicle(vehicle: Vehicle) {
        repository.updateVehicle(vehicle)
        _toastMessage.value = "Vehicle updated"
        refreshWidgets()
    }

    fun updateDocumentExpiry(type: DocumentType, expiryMillis: Long?) {
        val vehicle = uiState.value.selectedVehicle ?: return
        val updated = when (type) {
            DocumentType.INSURANCE -> vehicle.copy(insuranceExpiryMillis = expiryMillis)
            DocumentType.PUC -> vehicle.copy(pucExpiryMillis = expiryMillis)
            DocumentType.RC -> vehicle.copy(rcExpiryMillis = expiryMillis)
        }
        repository.updateVehicle(updated)
        _toastMessage.value = if (expiryMillis != null) {
            "${type.shortLabel} expiry saved — countdown updated"
        } else {
            "${type.shortLabel} expiry cleared"
        }
        refreshWidgets()
    }

    fun deleteVehicle(vehicleId: Long) {
        repository.deleteVehicle(vehicleId)
        _toastMessage.value = "Vehicle deleted"
        refreshWidgets()
    }

    fun setEfficiencyUnit(unit: EfficiencyUnit) {
        repository.updateSettings(repository.settings.value.copy(efficiencyUnit = unit))
        refreshWidgets()
    }

    fun setCurrencySymbol(symbol: String) {
        repository.updateSettings(repository.settings.value.copy(currencySymbol = symbol))
        refreshWidgets()
    }

    fun setThemeMode(mode: ThemeMode) {
        repository.updateSettings(repository.settings.value.copy(themeMode = mode))
        refreshWidgets()
    }

    fun setAccentColor(accent: AccentColor) {
        repository.updateSettings(repository.settings.value.copy(accentColor = accent))
        refreshWidgets()
    }

    fun loadDemoData() {
        repository.loadDemoData()
        _toastMessage.value = "Sample vehicles & fill-ups loaded"
        refreshWidgets()
    }

    fun clearAllData() {
        repository.clearAllData()
        _toastMessage.value = "All data cleared"
        refreshWidgets()
    }

    fun exportCsv() {
        val state = uiState.value
        val vehicle = state.selectedVehicle ?: return
        if (state.entryMetrics.isEmpty()) {
            _toastMessage.value = "No entries to export"
            return
        }
        val app = getApplication<Application>()
        val file = repository.exportVehicleCsv(vehicle, state.entryMetrics)
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "ETHRA - ${vehicle.name} log")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(shareIntent, "Export CSV Log").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        app.startActivity(chooser)
    }

    fun showMessage(msg: String) {
        _toastMessage.value = msg
    }

    fun consumeToast() {
        _toastMessage.value = null
    }
}
