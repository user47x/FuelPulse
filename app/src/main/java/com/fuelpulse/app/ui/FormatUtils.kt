package com.fuelpulse.app.ui

import com.fuelpulse.app.data.EfficiencyUnit
import com.fuelpulse.app.data.FuelCalculator
import com.fuelpulse.app.data.FuelType
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FormatUtils {
    private val oneDec = DecimalFormat("#,##0.0")
    private val twoDec = DecimalFormat("#,##0.00")
    private val intFmt = DecimalFormat("#,##0")
    private val dateShort = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    private val dateCompact = SimpleDateFormat("dd MMM", Locale.getDefault())

    fun efficiency(kmPerL: Double?, unit: EfficiencyUnit): String {
        if (kmPerL == null || !kmPerL.isFinite() || kmPerL <= 0.0) return "--"
        val converted = FuelCalculator.convertEfficiency(kmPerL, unit)
        return "${twoDec.format(converted)} ${unit.label}"
    }

    fun efficiencyValue(kmPerL: Double?, unit: EfficiencyUnit): String {
        if (kmPerL == null || !kmPerL.isFinite() || kmPerL <= 0.0) return "--"
        val converted = FuelCalculator.convertEfficiency(kmPerL, unit)
        return twoDec.format(converted)
    }

    fun distance(km: Double?, unit: EfficiencyUnit, decimals: Int = 1): String {
        if (km == null || !km.isFinite()) return "--"
        val value = FuelCalculator.convertDistance(km, unit)
        val formatted = if (decimals == 0) intFmt.format(value) else oneDec.format(value)
        return "$formatted ${unit.distanceLabel}"
    }

    fun volume(liters: Double?, unit: EfficiencyUnit, fuelType: FuelType? = null): String {
        if (liters == null || !liters.isFinite()) return "--"
        val label = if (fuelType == FuelType.CNG && !unit.isImperial) "kg" else unit.volumeLabel
        val value = if (fuelType == FuelType.CNG && !unit.isImperial) {
            liters
        } else {
            FuelCalculator.convertVolume(liters, unit)
        }
        return "${twoDec.format(value)} $label"
    }

    fun money(amount: Double?, symbol: String, decimals: Int = 2): String {
        if (amount == null || !amount.isFinite()) return "--"
        return if (decimals == 0) "$symbol${intFmt.format(amount)}" else "$symbol${twoDec.format(amount)}"
    }

    fun costPerDistance(costPerKm: Double?, unit: EfficiencyUnit, symbol: String): String {
        if (costPerKm == null || !costPerKm.isFinite()) return "--"
        val value = FuelCalculator.convertCostPerDistance(costPerKm, unit)
        return "$symbol${twoDec.format(value)}/${unit.distanceLabel}"
    }

    fun pricePerUnit(pricePerLiter: Double?, unit: EfficiencyUnit, symbol: String, fuelType: FuelType? = null): String {
        if (pricePerLiter == null || !pricePerLiter.isFinite()) return "--"
        val label = if (fuelType == FuelType.CNG && !unit.isImperial) "kg" else unit.volumeLabel
        val value = if (fuelType == FuelType.CNG && !unit.isImperial) {
            pricePerLiter
        } else {
            FuelCalculator.convertPricePerUnit(pricePerLiter, unit)
        }
        return "$symbol${twoDec.format(value)}/$label"
    }

    fun number(value: Double, decimals: Int = 2): String =
        if (decimals == 0) String.format(Locale.US, "%.0f", value)
        else if (decimals == 1) String.format(Locale.US, "%.1f", value)
        else String.format(Locale.US, "%.2f", value)

    fun date(millis: Long): String = dateShort.format(Date(millis))

    fun dateCompact(millis: Long): String = dateCompact.format(Date(millis))

    fun parseDouble(text: String): Double? =
        text.trim().replace(",", "").toDoubleOrNull()?.takeIf { it.isFinite() }

    fun volumeUnitLabel(unit: EfficiencyUnit, fuelType: FuelType? = null): String =
        if (fuelType == FuelType.CNG && !unit.isImperial) "kg" else unit.volumeLabel
}
