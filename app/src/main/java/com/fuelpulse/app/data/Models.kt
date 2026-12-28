package com.fuelpulse.app.data

enum class FuelType(val displayName: String, val unitLabel: String) {
    PETROL("Petrol", "L"),
    DIESEL("Diesel", "L"),
    E20("E20 Ethanol", "L"),
    CNG("CNG", "kg"),
    LPG("LPG", "L");

    companion object {
        fun fromName(value: String?): FuelType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: PETROL
    }
}

enum class FillType(val label: String) {
    RESERVE("Reserve"),
    PARTIAL("Partial"),
    FULL("Full");

    companion object {
        fun fromName(value: String?, fallbackFullTank: Boolean = false): FillType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
                ?: if (fallbackFullTank) FULL else PARTIAL
    }
}

enum class EfficiencyUnit(
    val label: String,
    val distanceLabel: String,
    val volumeLabel: String
) {
    KM_PER_L("km/L", "km", "L"),
    L_PER_100KM("L/100 km", "km", "L"),
    MPG_US("MPG (US)", "mi", "gal"),
    MPG_UK("MPG (UK)", "mi", "gal");

    val isImperial: Boolean get() = this == MPG_US || this == MPG_UK

    companion object {
        fun fromName(value: String?): EfficiencyUnit =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: KM_PER_L
    }
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    AMOLED("AMOLED");

    companion object {
        fun fromName(value: String?): ThemeMode =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: SYSTEM
    }
}

enum class AccentColor(
    val label: String,
    val lightPrimary: Long,
    val darkPrimary: Long,
    val deepHex: Long,
    val lightContainer: Long,
    val darkContainer: Long
) {
    TEAL("Teal", 0xFF0D9488, 0xFF2DD4BF, 0xFF0B3D3A, 0xFFCCFBF1, 0xFF115E59),
    BLUE("Blue", 0xFF2563EB, 0xFF60A5FA, 0xFF172554, 0xFFDBEAFE, 0xFF1E3A8A),
    EMERALD("Emerald", 0xFF059669, 0xFF34D399, 0xFF064E3B, 0xFFD1FAE5, 0xFF065F46),
    AMBER("Amber", 0xFFD97706, 0xFFFBBF24, 0xFF451A03, 0xFFFEF3C7, 0xFF78350F),
    CRIMSON("Crimson", 0xFFDC2626, 0xFFF87171, 0xFF450A0A, 0xFFFEE2E2, 0xFF7F1D1D),
    VIOLET("Violet", 0xFF7C3AED, 0xFFA78BFA, 0xFF2E1065, 0xFFEDE9FE, 0xFF4C1D95);

    companion object {
        fun fromName(value: String?): AccentColor =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: TEAL
    }
}

data class Vehicle(
    val id: Long = 0L,
    val name: String,
    val fuelType: FuelType = FuelType.PETROL,
    val tankCapacityLiters: Double = 40.0,
    val reserveLiters: Double = 5.0,
    val initialOdometerKm: Double = 0.0
)

data class FuelEntry(
    val id: Long = 0L,
    val vehicleId: Long,
    val timestampMillis: Long,
    val odometerKm: Double,
    val quantityLiters: Double,
    val pricePerLiter: Double,
    val totalCost: Double,
    val fillType: FillType = FillType.RESERVE,
    val fuelType: FuelType = FuelType.PETROL,
    val station: String = "",
    val notes: String = ""
) {
    val isFullTank: Boolean get() = fillType == FillType.FULL
    val isReserve: Boolean get() = fillType == FillType.RESERVE
}

data class AppSettings(
    val selectedVehicleId: Long = -1L,
    val efficiencyUnit: EfficiencyUnit = EfficiencyUnit.KM_PER_L,
    val currencySymbol: String = "₹",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentColor: AccentColor = AccentColor.TEAL
)
