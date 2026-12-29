package com.fuelpulse.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

class FuelRepository(context: Context) {
    private val appContext = context.applicationContext
    private val db = FuelPulseDb(appContext)
    private val prefs = PreferencesStore(appContext)

    private val _vehicles = MutableStateFlow<List<Vehicle>>(emptyList())
    val vehicles: StateFlow<List<Vehicle>> = _vehicles.asStateFlow()

    private val _entries = MutableStateFlow<List<FuelEntry>>(emptyList())
    val entries: StateFlow<List<FuelEntry>> = _entries.asStateFlow()

    private val _settings = MutableStateFlow(prefs.load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    init {
        if (prefs.isFirstLaunch() && db.getAllVehicles().isEmpty()) {
            seedSampleData()
            prefs.markFirstLaunchDone()
        }
        reload()
    }

    fun reload() {
        val loadedVehicles = db.getAllVehicles()
        val loadedEntries = db.getAllEntries()
        _vehicles.value = loadedVehicles
        _entries.value = loadedEntries

        val currentSelected = _settings.value.selectedVehicleId
        if (loadedVehicles.isNotEmpty() && loadedVehicles.none { it.id == currentSelected }) {
            updateSettings(_settings.value.copy(selectedVehicleId = loadedVehicles.first().id))
        } else if (loadedVehicles.isEmpty() && currentSelected != -1L) {
            updateSettings(_settings.value.copy(selectedVehicleId = -1L))
        }
    }

    fun updateSettings(newSettings: AppSettings) {
        _settings.value = newSettings
        prefs.save(newSettings)
    }

    fun selectVehicle(vehicleId: Long) {
        updateSettings(_settings.value.copy(selectedVehicleId = vehicleId))
    }

    fun addVehicle(vehicle: Vehicle): Long {
        val id = db.insertVehicle(vehicle)
        reload()
        selectVehicle(id)
        return id
    }

    fun updateVehicle(vehicle: Vehicle) {
        db.updateVehicle(vehicle)
        reload()
    }

    fun deleteVehicle(vehicleId: Long) {
        db.deleteVehicle(vehicleId)
        reload()
    }

    fun addEntry(entry: FuelEntry): Long {
        val id = db.insertEntry(entry)
        reload()
        return id
    }

    fun updateEntry(entry: FuelEntry) {
        db.updateEntry(entry)
        reload()
    }

    fun deleteEntry(entryId: Long) {
        db.deleteEntry(entryId)
        reload()
    }

    fun loadDemoData() {
        seedSampleData()
        reload()
    }

    fun clearAllData() {
        db.clearAll()
        val defaultId = db.insertVehicle(
            Vehicle(
                name = "My Vehicle",
                fuelType = FuelType.PETROL,
                tankCapacityLiters = 40.0,
                reserveLiters = 5.0,
                initialOdometerKm = 0.0
            )
        )
        reload()
        selectVehicle(defaultId)
    }

    private fun seedSampleData() {
        val dayMs = 86_400_000L
        val now = System.currentTimeMillis()
        val carId = db.insertVehicle(
            Vehicle(
                name = "Hatchback (Sample)",
                fuelType = FuelType.PETROL,
                tankCapacityLiters = 37.0,
                reserveLiters = 5.0,
                initialOdometerKm = 12000.0,
                insuranceExpiryMillis = now + 185 * dayMs,
                pucExpiryMillis = now + 18 * dayMs, // Within 31-day countdown window so user sees alert + widget
                rcExpiryMillis = now + 920 * dayMs
            )
        )
        val carSamples = listOf(
            FuelEntry(
                vehicleId = carId,
                timestampMillis = now - 48 * dayMs,
                odometerKm = 12000.0,
                quantityLiters = 15.00,
                pricePerLiter = 102.50,
                totalCost = 1537.50,
                fillType = FillType.RESERVE,
                fuelType = FuelType.PETROL,
                station = "IndianOil Highway",
                notes = "Low fuel light ON — baseline reserve"
            ),
            FuelEntry(
                vehicleId = carId,
                timestampMillis = now - 35 * dayMs,
                odometerKm = 12246.0,
                quantityLiters = 16.00,
                pricePerLiter = 103.10,
                totalCost = 1649.60,
                fillType = FillType.RESERVE,
                fuelType = FuelType.PETROL,
                station = "HPCL City Pump",
                notes = "Reserve hit again (city + AC)"
            ),
            FuelEntry(
                vehicleId = carId,
                timestampMillis = now - 26 * dayMs,
                odometerKm = 12410.0,
                quantityLiters = 5.00,
                pricePerLiter = 103.80,
                totalCost = 519.00,
                fillType = FillType.PARTIAL,
                fuelType = FuelType.PETROL,
                station = "Shell Express",
                notes = "Quick partial top-up"
            ),
            FuelEntry(
                vehicleId = carId,
                timestampMillis = now - 16 * dayMs,
                odometerKm = 12612.0,
                quantityLiters = 18.00,
                pricePerLiter = 104.20,
                totalCost = 1875.60,
                fillType = FillType.RESERVE,
                fuelType = FuelType.PETROL,
                station = "Bharat Petroleum",
                notes = "Reserve hit (incl. prior partial)"
            ),
            FuelEntry(
                vehicleId = carId,
                timestampMillis = now - 5 * dayMs,
                odometerKm = 12925.0,
                quantityLiters = 14.50,
                pricePerLiter = 104.70,
                totalCost = 1518.15,
                fillType = FillType.RESERVE,
                fuelType = FuelType.PETROL,
                station = "IndianOil Highway",
                notes = "Reserve hit — smooth commute"
            )
        )
        carSamples.forEach { db.insertEntry(it) }

        val bikeId = db.insertVehicle(
            Vehicle(
                name = "Commuter Bike (Sample)",
                fuelType = FuelType.PETROL,
                tankCapacityLiters = 12.0,
                reserveLiters = 2.0,
                initialOdometerKm = 8400.0,
                insuranceExpiryMillis = now + 120 * dayMs,
                pucExpiryMillis = now + 95 * dayMs,
                rcExpiryMillis = now + 1400 * dayMs
            )
        )
        val bikeSamples = listOf(
            FuelEntry(
                vehicleId = bikeId,
                timestampMillis = now - 30 * dayMs,
                odometerKm = 8400.0,
                quantityLiters = 5.00,
                pricePerLiter = 103.10,
                totalCost = 515.50,
                fillType = FillType.RESERVE,
                fuelType = FuelType.PETROL,
                station = "HPCL Local",
                notes = "Hit reserve — baseline"
            ),
            FuelEntry(
                vehicleId = bikeId,
                timestampMillis = now - 15 * dayMs,
                odometerKm = 8658.0,
                quantityLiters = 5.50,
                pricePerLiter = 104.00,
                totalCost = 572.00,
                fillType = FillType.RESERVE,
                fuelType = FuelType.PETROL,
                station = "HPCL Local",
                notes = "Office commute"
            ),
            FuelEntry(
                vehicleId = bikeId,
                timestampMillis = now - 2 * dayMs,
                odometerKm = 8946.0,
                quantityLiters = 5.00,
                pricePerLiter = 104.70,
                totalCost = 523.50,
                fillType = FillType.RESERVE,
                fuelType = FuelType.PETROL,
                station = "IndianOil Corner",
                notes = "Steady ride"
            )
        )
        bikeSamples.forEach { db.insertEntry(it) }
    }

    fun exportVehicleCsv(vehicle: Vehicle, computedRows: List<EntryMetrics>): File {
        val exportDir = File(appContext.cacheDir, "exports").apply { mkdirs() }
        val safeName = vehicle.name.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_')
        val dateTag = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        val file = File(exportDir, "ethra_${safeName.ifBlank { "vehicle" }}_$dateTag.csv")
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        val sb = StringBuilder()
        sb.appendLine("Date,Odometer(km),Distance(km),Quantity(L),PricePerL,TotalCost,FillType,Mileage(km/L),Consumption(L/100km),CostPerKm,Station,Notes")
        computedRows.forEach { row ->
            val e = row.entry
            val dist = row.distanceKm?.let { formatCsv(it, 1) } ?: ""
            val kmpl = row.mileageKmPerL?.let { formatCsv(it, 2) } ?: ""
            val l100 = row.consumptionLPer100Km?.let { formatCsv(it, 2) } ?: ""
            val cpk = row.costPerKm?.let { formatCsv(it, 2) } ?: ""
            sb.appendLine(
                listOf(
                    dateFmt.format(Date(e.timestampMillis)),
                    formatCsv(e.odometerKm, 1),
                    dist,
                    formatCsv(e.quantityLiters, 2),
                    formatCsv(e.pricePerLiter, 2),
                    formatCsv(e.totalCost, 2),
                    e.fillType.label,
                    kmpl,
                    l100,
                    cpk,
                    csvEscape(e.station),
                    csvEscape(e.notes)
                ).joinToString(",")
            )
        }
        file.writeText(sb.toString())
        return file
    }

    private fun formatCsv(value: Double, decimals: Int): String =
        String.format(Locale.US, "%.${decimals}f", value)

    private fun csvEscape(value: String): String {
        val clean = value.replace("\"", "\"\"").replace("\n", " ")
        return if (clean.contains(",") || clean.contains("\"")) "\"$clean\"" else clean
    }

    companion object {
        fun round2(value: Double): Double = (value * 100.0).roundToLong() / 100.0
    }
}
