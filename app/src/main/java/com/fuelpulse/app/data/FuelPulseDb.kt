package com.fuelpulse.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class FuelPulseDb(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_VEHICLES (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                fuel_type TEXT NOT NULL,
                tank_capacity REAL NOT NULL,
                reserve_liters REAL NOT NULL,
                initial_odometer REAL NOT NULL,
                insurance_expiry_millis INTEGER,
                puc_expiry_millis INTEGER,
                rc_expiry_millis INTEGER
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_ENTRIES (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                vehicle_id INTEGER NOT NULL,
                timestamp_millis INTEGER NOT NULL,
                odometer_km REAL NOT NULL,
                quantity_liters REAL NOT NULL,
                price_per_liter REAL NOT NULL,
                total_cost REAL NOT NULL,
                is_full_tank INTEGER NOT NULL,
                fill_type TEXT NOT NULL DEFAULT 'RESERVE',
                fuel_type TEXT NOT NULL,
                station TEXT NOT NULL DEFAULT '',
                notes TEXT NOT NULL DEFAULT '',
                FOREIGN KEY (vehicle_id) REFERENCES $TABLE_VEHICLES(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL("CREATE INDEX idx_entries_vehicle_odo ON $TABLE_ENTRIES(vehicle_id, odometer_km)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE $TABLE_ENTRIES ADD COLUMN fill_type TEXT NOT NULL DEFAULT 'PARTIAL'")
            db.execSQL("UPDATE $TABLE_ENTRIES SET fill_type = CASE WHEN is_full_tank = 1 THEN 'FULL' ELSE 'PARTIAL' END")
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE $TABLE_VEHICLES ADD COLUMN insurance_expiry_millis INTEGER")
            db.execSQL("ALTER TABLE $TABLE_VEHICLES ADD COLUMN puc_expiry_millis INTEGER")
            db.execSQL("ALTER TABLE $TABLE_VEHICLES ADD COLUMN rc_expiry_millis INTEGER")
        }
    }

    fun getAllVehicles(): List<Vehicle> {
        val list = mutableListOf<Vehicle>()
        readableDatabase.query(
            TABLE_VEHICLES,
            null,
            null,
            null,
            null,
            null,
            "id ASC"
        ).use { c ->
            val insCol = c.getColumnIndex("insurance_expiry_millis")
            val pucCol = c.getColumnIndex("puc_expiry_millis")
            val rcCol = c.getColumnIndex("rc_expiry_millis")
            while (c.moveToNext()) {
                list.add(
                    Vehicle(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        name = c.getString(c.getColumnIndexOrThrow("name")),
                        fuelType = FuelType.fromName(c.getString(c.getColumnIndexOrThrow("fuel_type"))),
                        tankCapacityLiters = c.getDouble(c.getColumnIndexOrThrow("tank_capacity")),
                        reserveLiters = c.getDouble(c.getColumnIndexOrThrow("reserve_liters")),
                        initialOdometerKm = c.getDouble(c.getColumnIndexOrThrow("initial_odometer")),
                        insuranceExpiryMillis = if (insCol >= 0 && !c.isNull(insCol)) c.getLong(insCol) else null,
                        pucExpiryMillis = if (pucCol >= 0 && !c.isNull(pucCol)) c.getLong(pucCol) else null,
                        rcExpiryMillis = if (rcCol >= 0 && !c.isNull(rcCol)) c.getLong(rcCol) else null
                    )
                )
            }
        }
        return list
    }

    fun insertVehicle(vehicle: Vehicle): Long {
        val values = vehicleToValues(vehicle)
        return writableDatabase.insert(TABLE_VEHICLES, null, values)
    }

    fun updateVehicle(vehicle: Vehicle) {
        val values = vehicleToValues(vehicle)
        writableDatabase.update(
            TABLE_VEHICLES,
            values,
            "id = ?",
            arrayOf(vehicle.id.toString())
        )
    }

    private fun vehicleToValues(vehicle: Vehicle): ContentValues = ContentValues().apply {
        put("name", vehicle.name.trim())
        put("fuel_type", vehicle.fuelType.name)
        put("tank_capacity", vehicle.tankCapacityLiters)
        put("reserve_liters", vehicle.reserveLiters)
        put("initial_odometer", vehicle.initialOdometerKm)
        if (vehicle.insuranceExpiryMillis != null) put("insurance_expiry_millis", vehicle.insuranceExpiryMillis)
        else putNull("insurance_expiry_millis")
        if (vehicle.pucExpiryMillis != null) put("puc_expiry_millis", vehicle.pucExpiryMillis)
        else putNull("puc_expiry_millis")
        if (vehicle.rcExpiryMillis != null) put("rc_expiry_millis", vehicle.rcExpiryMillis)
        else putNull("rc_expiry_millis")
    }

    fun deleteVehicle(vehicleId: Long) {
        writableDatabase.delete(
            TABLE_VEHICLES,
            "id = ?",
            arrayOf(vehicleId.toString())
        )
    }

    fun getAllEntries(): List<FuelEntry> {
        val list = mutableListOf<FuelEntry>()
        readableDatabase.query(
            TABLE_ENTRIES,
            null,
            null,
            null,
            null,
            null,
            "odometer_km ASC, timestamp_millis ASC, id ASC"
        ).use { c ->
            val fillTypeCol = c.getColumnIndex("fill_type")
            while (c.moveToNext()) {
                val isFull = c.getInt(c.getColumnIndexOrThrow("is_full_tank")) == 1
                val rawFillType = if (fillTypeCol >= 0) c.getString(fillTypeCol) else null
                list.add(
                    FuelEntry(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        vehicleId = c.getLong(c.getColumnIndexOrThrow("vehicle_id")),
                        timestampMillis = c.getLong(c.getColumnIndexOrThrow("timestamp_millis")),
                        odometerKm = c.getDouble(c.getColumnIndexOrThrow("odometer_km")),
                        quantityLiters = c.getDouble(c.getColumnIndexOrThrow("quantity_liters")),
                        pricePerLiter = c.getDouble(c.getColumnIndexOrThrow("price_per_liter")),
                        totalCost = c.getDouble(c.getColumnIndexOrThrow("total_cost")),
                        fillType = FillType.fromName(rawFillType, fallbackFullTank = isFull),
                        fuelType = FuelType.fromName(c.getString(c.getColumnIndexOrThrow("fuel_type"))),
                        station = c.getString(c.getColumnIndexOrThrow("station")),
                        notes = c.getString(c.getColumnIndexOrThrow("notes"))
                    )
                )
            }
        }
        return list
    }

    fun insertEntry(entry: FuelEntry): Long {
        val values = ContentValues().apply {
            put("vehicle_id", entry.vehicleId)
            put("timestamp_millis", entry.timestampMillis)
            put("odometer_km", entry.odometerKm)
            put("quantity_liters", entry.quantityLiters)
            put("price_per_liter", entry.pricePerLiter)
            put("total_cost", entry.totalCost)
            put("is_full_tank", if (entry.fillType == FillType.FULL) 1 else 0)
            put("fill_type", entry.fillType.name)
            put("fuel_type", entry.fuelType.name)
            put("station", entry.station.trim())
            put("notes", entry.notes.trim())
        }
        return writableDatabase.insert(TABLE_ENTRIES, null, values)
    }

    fun updateEntry(entry: FuelEntry) {
        val values = ContentValues().apply {
            put("vehicle_id", entry.vehicleId)
            put("timestamp_millis", entry.timestampMillis)
            put("odometer_km", entry.odometerKm)
            put("quantity_liters", entry.quantityLiters)
            put("price_per_liter", entry.pricePerLiter)
            put("total_cost", entry.totalCost)
            put("is_full_tank", if (entry.fillType == FillType.FULL) 1 else 0)
            put("fill_type", entry.fillType.name)
            put("fuel_type", entry.fuelType.name)
            put("station", entry.station.trim())
            put("notes", entry.notes.trim())
        }
        writableDatabase.update(
            TABLE_ENTRIES,
            values,
            "id = ?",
            arrayOf(entry.id.toString())
        )
    }

    fun deleteEntry(entryId: Long) {
        writableDatabase.delete(
            TABLE_ENTRIES,
            "id = ?",
            arrayOf(entryId.toString())
        )
    }

    fun clearAll() {
        writableDatabase.execSQL("DELETE FROM $TABLE_ENTRIES")
        writableDatabase.execSQL("DELETE FROM $TABLE_VEHICLES")
    }

    companion object {
        private const val DB_NAME = "fuelpulse.db"
        private const val DB_VERSION = 3
        private const val TABLE_VEHICLES = "vehicles"
        private const val TABLE_ENTRIES = "fuel_entries"
    }
}
