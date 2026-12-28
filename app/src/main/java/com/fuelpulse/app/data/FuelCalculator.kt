package com.fuelpulse.app.data

import kotlin.math.ceil

data class FuelTriple(
    val quantityLiters: Double,
    val pricePerLiter: Double,
    val totalCost: Double
)

data class EntryMetrics(
    val entry: FuelEntry,
    val distanceKm: Double?,
    val cycleDistanceKm: Double?,
    val cycleLiters: Double?,
    val cycleCost: Double?,
    val mileageKmPerL: Double?,
    val consumptionLPer100Km: Double?,
    val costPerKm: Double?,
    val costPer100Km: Double?,
    val estimatedRangeKm: Double?,
    val isBaseline: Boolean,
    val isAwaitingNextAnchor: Boolean,
    val includesPartialFills: Boolean,
    val cycleMethod: FillType? = null
) {
    /** Backwards-friendly alias kept concise for callers. */
    val isAwaitingFullTank: Boolean get() = isAwaitingNextAnchor
}

data class VehicleSummary(
    val entryCount: Int = 0,
    val measuredCycleCount: Int = 0,
    val latestOdometerKm: Double = 0.0,
    val totalDistanceKm: Double = 0.0,
    val totalFuelLiters: Double = 0.0,
    val totalCost: Double = 0.0,
    val last30DaysSpend: Double = 0.0,
    val last30DaysDistanceKm: Double = 0.0,
    val averageMileageKmPerL: Double? = null,
    val lastMileageKmPerL: Double? = null,
    val bestMileageKmPerL: Double? = null,
    val worstMileageKmPerL: Double? = null,
    val averageConsumptionLPer100Km: Double? = null,
    val averageCostPerKm: Double? = null,
    val lastCostPerKm: Double? = null,
    val averagePricePerLiter: Double? = null,
    val latestPricePerLiter: Double? = null,
    val currentFuelInTankLiters: Double = 0.0,
    val currentFuelLevelPercent: Double = 0.0,
    val currentFuelBasisLabel: String = "",
    val estimatedCurrentTankRangeKm: Double? = null,
    val estimatedCurrentSafeRangeKm: Double? = null,
    val estimatedFullTankRangeKm: Double? = null,
    val bestFullTankRangeKm: Double? = null,
    val safeRangeBeforeReserveKm: Double? = null,
    val reserveRangeKm: Double? = null,
    val estimatedFullTankCost: Double? = null,
    val estimatedCo2Kg: Double = 0.0,
    val pendingPartialLiters: Double = 0.0,
    val pendingPartialCost: Double = 0.0,
    val lastFillType: FillType? = null
)

data class QuickCalcResult(
    val distanceKm: Double,
    val quantityLiters: Double,
    val pricePerLiter: Double,
    val totalCost: Double,
    val mileageKmPerL: Double,
    val consumptionLPer100Km: Double,
    val costPerKm: Double,
    val costPer100Km: Double,
    val fullTankRangeKm: Double,
    val safeRangeBeforeReserveKm: Double,
    val reserveRangeKm: Double,
    val fullTankCost: Double,
    val co2Kg: Double
)

data class RemainingRangeResult(
    val fuelRemainingLiters: Double,
    val fuelPercent: Double,
    val estimatedRemainingKm: Double,
    val distanceToReserveKm: Double,
    val isInReserve: Boolean,
    val litersToFillUp: Double,
    val costToFillUp: Double
)

data class TripEstimateResult(
    val distanceKm: Double,
    val fuelRequiredLiters: Double,
    val totalFuelCost: Double,
    val costPerKm: Double,
    val costPerPerson: Double,
    val tanksRequired: Double,
    val refuelingStops: Int,
    val co2Kg: Double
)

enum class FuelField { QUANTITY, PRICE, TOTAL }

object FuelCalculator {
    const val KM_TO_MI = 0.62137119
    const val L_TO_GAL_US = 0.26417205
    const val L_TO_GAL_UK = 0.21996925
    const val KMPL_TO_MPG_US = 2.35214583
    const val KMPL_TO_MPG_UK = 2.82480936
    private const val THIRTY_DAYS_MS = 30L * 86_400_000L

    fun resolveFuelNumbers(
        quantity: Double?,
        pricePerLiter: Double?,
        totalCost: Double?,
        lastEdited: FuelField? = null
    ): FuelTriple? {
        val q = quantity?.takeIf { it > 0.0 && it.isFinite() }
        val p = pricePerLiter?.takeIf { it > 0.0 && it.isFinite() }
        val t = totalCost?.takeIf { it > 0.0 && it.isFinite() }

        return when {
            q != null && p != null && t == null -> FuelTriple(q, p, q * p)
            q != null && t != null && p == null -> FuelTriple(q, t / q, t)
            p != null && t != null && q == null -> FuelTriple(t / p, p, t)
            q != null && p != null && t != null -> when (lastEdited) {
                FuelField.TOTAL -> FuelTriple(t / p, p, t)
                FuelField.PRICE -> FuelTriple(q, p, q * p)
                FuelField.QUANTITY, null -> FuelTriple(q, p, q * p)
            }
            else -> null
        }
    }

    /**
     * Computes exact same-level mileage cycles for both:
     *  - Full-to-Full: fuel burned between full anchor and this full fill = partials + this fill quantity.
     *  - Reserve-to-Reserve: fuel burned between previous reserve hit and this reserve hit = previous reserve fill + partials in between.
     */
    fun computeEntryMetrics(
        entries: List<FuelEntry>,
        tankCapacityLiters: Double
    ): List<EntryMetrics> {
        if (entries.isEmpty()) return emptyList()

        val sorted = entries.sortedWith(
            compareBy<FuelEntry> { it.odometerKm }
                .thenBy { it.timestampMillis }
                .thenBy { it.id }
        )

        val results = mutableListOf<EntryMetrics>()
        var anchorType: FillType? = null
        var anchorOdometer: Double? = null
        var anchorLiters = 0.0
        var anchorCost = 0.0
        var prevOdometer: Double? = null
        var pendingLiters = 0.0
        var pendingCost = 0.0
        var hasPendingPartial = false

        for (entry in sorted) {
            val stepDistance = prevOdometer?.let { (entry.odometerKm - it).takeIf { d -> d > 0.0 } }
            prevOdometer = entry.odometerKm

            when (entry.fillType) {
                FillType.PARTIAL -> {
                    if (anchorOdometer != null) {
                        pendingLiters += entry.quantityLiters
                        pendingCost += entry.totalCost
                        hasPendingPartial = true
                    }
                    results.add(
                        EntryMetrics(
                            entry = entry,
                            distanceKm = stepDistance,
                            cycleDistanceKm = null,
                            cycleLiters = null,
                            cycleCost = null,
                            mileageKmPerL = null,
                            consumptionLPer100Km = null,
                            costPerKm = null,
                            costPer100Km = null,
                            estimatedRangeKm = null,
                            isBaseline = anchorOdometer == null,
                            isAwaitingNextAnchor = true,
                            includesPartialFills = false
                        )
                    )
                }

                FillType.FULL -> {
                    if (anchorType == FillType.FULL && anchorOdometer != null) {
                        val cycleDist = entry.odometerKm - anchorOdometer
                        val cycleLiters = pendingLiters + entry.quantityLiters
                        val cycleCost = pendingCost + entry.totalCost
                        val valid = cycleDist > 0.0 && cycleLiters > 0.0
                        val mileage = if (valid) cycleDist / cycleLiters else null
                        val lPer100 = if (valid) (cycleLiters / cycleDist) * 100.0 else null
                        val costPerKm = if (valid && cycleCost >= 0.0) cycleCost / cycleDist else null
                        val estRange = if (mileage != null && tankCapacityLiters > 0.0) {
                            mileage * tankCapacityLiters
                        } else null

                        results.add(
                            EntryMetrics(
                                entry = entry,
                                distanceKm = stepDistance,
                                cycleDistanceKm = if (valid) cycleDist else null,
                                cycleLiters = if (valid) cycleLiters else null,
                                cycleCost = if (valid) cycleCost else null,
                                mileageKmPerL = mileage,
                                consumptionLPer100Km = lPer100,
                                costPerKm = costPerKm,
                                costPer100Km = costPerKm?.times(100.0),
                                estimatedRangeKm = estRange,
                                isBaseline = false,
                                isAwaitingNextAnchor = false,
                                includesPartialFills = hasPendingPartial,
                                cycleMethod = FillType.FULL
                            )
                        )
                    } else {
                        results.add(
                            EntryMetrics(
                                entry = entry,
                                distanceKm = stepDistance,
                                cycleDistanceKm = null,
                                cycleLiters = null,
                                cycleCost = null,
                                mileageKmPerL = null,
                                consumptionLPer100Km = null,
                                costPerKm = null,
                                costPer100Km = null,
                                estimatedRangeKm = null,
                                isBaseline = true,
                                isAwaitingNextAnchor = false,
                                includesPartialFills = false
                            )
                        )
                    }
                    anchorType = FillType.FULL
                    anchorOdometer = entry.odometerKm
                    anchorLiters = 0.0
                    anchorCost = 0.0
                    pendingLiters = 0.0
                    pendingCost = 0.0
                    hasPendingPartial = false
                }

                FillType.RESERVE -> {
                    if (anchorType == FillType.RESERVE && anchorOdometer != null) {
                        val cycleDist = entry.odometerKm - anchorOdometer
                        val cycleLiters = anchorLiters + pendingLiters
                        val cycleCost = anchorCost + pendingCost
                        val valid = cycleDist > 0.0 && cycleLiters > 0.0
                        val mileage = if (valid) cycleDist / cycleLiters else null
                        val lPer100 = if (valid) (cycleLiters / cycleDist) * 100.0 else null
                        val costPerKm = if (valid && cycleCost >= 0.0) cycleCost / cycleDist else null
                        val estRange = if (mileage != null && tankCapacityLiters > 0.0) {
                            mileage * tankCapacityLiters
                        } else null

                        results.add(
                            EntryMetrics(
                                entry = entry,
                                distanceKm = stepDistance,
                                cycleDistanceKm = if (valid) cycleDist else null,
                                cycleLiters = if (valid) cycleLiters else null,
                                cycleCost = if (valid) cycleCost else null,
                                mileageKmPerL = mileage,
                                consumptionLPer100Km = lPer100,
                                costPerKm = costPerKm,
                                costPer100Km = costPerKm?.times(100.0),
                                estimatedRangeKm = estRange,
                                isBaseline = false,
                                isAwaitingNextAnchor = false,
                                includesPartialFills = hasPendingPartial,
                                cycleMethod = FillType.RESERVE
                            )
                        )
                    } else {
                        results.add(
                            EntryMetrics(
                                entry = entry,
                                distanceKm = stepDistance,
                                cycleDistanceKm = null,
                                cycleLiters = null,
                                cycleCost = null,
                                mileageKmPerL = null,
                                consumptionLPer100Km = null,
                                costPerKm = null,
                                costPer100Km = null,
                                estimatedRangeKm = null,
                                isBaseline = true,
                                isAwaitingNextAnchor = false,
                                includesPartialFills = false
                            )
                        )
                    }
                    anchorType = FillType.RESERVE
                    anchorOdometer = entry.odometerKm
                    anchorLiters = entry.quantityLiters
                    anchorCost = entry.totalCost
                    pendingLiters = 0.0
                    pendingCost = 0.0
                    hasPendingPartial = false
                }
            }
        }

        return results
    }

    fun computeSummary(
        vehicle: Vehicle,
        metrics: List<EntryMetrics>,
        nowMillis: Long = System.currentTimeMillis()
    ): VehicleSummary {
        if (metrics.isEmpty()) {
            return VehicleSummary(
                latestOdometerKm = vehicle.initialOdometerKm,
                currentFuelInTankLiters = 0.0,
                currentFuelBasisLabel = "No fills logged"
            )
        }

        val entries = metrics.map { it.entry }
        val minOdo = entries.minOf { it.odometerKm }
        val maxOdo = entries.maxOf { it.odometerKm }
        val totalDistance = (maxOdo - minOdo).coerceAtLeast(0.0)
        val totalLiters = entries.sumOf { it.quantityLiters }
        val totalCost = entries.sumOf { it.totalCost }

        val validCycles = metrics.filter { it.mileageKmPerL != null && it.cycleDistanceKm != null && it.cycleLiters != null }
        val cycleDistSum = validCycles.sumOf { it.cycleDistanceKm ?: 0.0 }
        val cycleLitersSum = validCycles.sumOf { it.cycleLiters ?: 0.0 }
        val cycleCostSum = validCycles.sumOf { it.cycleCost ?: 0.0 }

        val avgMileage = if (cycleDistSum > 0.0 && cycleLitersSum > 0.0) {
            cycleDistSum / cycleLitersSum
        } else null

        val lastMeasured = validCycles.lastOrNull()
        val bestMileage = validCycles.maxOfOrNull { it.mileageKmPerL ?: 0.0 }
        val worstMileage = validCycles.minOfOrNull { it.mileageKmPerL ?: Double.MAX_VALUE }
        val avgCostPerKm = when {
            cycleDistSum > 0.0 -> cycleCostSum / cycleDistSum
            totalDistance > 0.0 && entries.size > 1 -> totalCost / totalDistance
            else -> null
        }

        val avgPrice = if (totalLiters > 0.0) totalCost / totalLiters else null
        val latestPrice = entries.lastOrNull { it.pricePerLiter > 0.0 }?.pricePerLiter

        val cutoff = nowMillis - THIRTY_DAYS_MS
        val recentMetrics = metrics.filter { it.entry.timestampMillis >= cutoff }
        val last30Spend = recentMetrics.sumOf { it.entry.totalCost }
        val last30Dist = recentMetrics.mapNotNull { it.distanceKm }.sum()

        // Find last anchor (FULL or RESERVE) for trailing partials & actual fuel currently in tank
        val lastAnchorIdx = metrics.indexOfLast { it.entry.fillType != FillType.PARTIAL }
        val trailingPartials = if (lastAnchorIdx >= 0 && lastAnchorIdx < metrics.lastIndex) {
            metrics.subList(lastAnchorIdx + 1, metrics.size).map { it.entry }
        } else if (lastAnchorIdx == -1) {
            entries
        } else emptyList()

        val partialsAfterLiters = trailingPartials.sumOf { it.quantityLiters }
        val tankCap = vehicle.tankCapacityLiters.coerceAtLeast(0.0)
        val (currentFuelLiters, fuelBasisLabel) = when {
            lastAnchorIdx == -1 -> {
                val est = partialsAfterLiters.coerceIn(0.0, tankCap)
                est to "From partial fills"
            }
            metrics[lastAnchorIdx].entry.fillType == FillType.FULL -> {
                tankCap to "Full tank"
            }
            else -> {
                val lastReserve = metrics[lastAnchorIdx].entry
                val est = (vehicle.reserveLiters + lastReserve.quantityLiters + partialsAfterLiters)
                    .coerceIn(0.0, tankCap)
                val label = if (partialsAfterLiters > 0.0) "Reserve + fill + partial" else "Reserve + last fill"
                est to label
            }
        }

        val fuelPercent = if (tankCap > 0.0) (currentFuelLiters / tankCap * 100.0).coerceIn(0.0, 100.0) else 0.0
        val co2 = entries.sumOf { it.quantityLiters * co2Factor(it.fuelType) }
        val safeUsableLiters = (tankCap - vehicle.reserveLiters).coerceAtLeast(0.0)
        val currentSafeLiters = (currentFuelLiters - vehicle.reserveLiters).coerceAtLeast(0.0)

        return VehicleSummary(
            entryCount = entries.size,
            measuredCycleCount = validCycles.size,
            latestOdometerKm = maxOdo,
            totalDistanceKm = totalDistance,
            totalFuelLiters = totalLiters,
            totalCost = totalCost,
            last30DaysSpend = last30Spend,
            last30DaysDistanceKm = last30Dist,
            averageMileageKmPerL = avgMileage,
            lastMileageKmPerL = lastMeasured?.mileageKmPerL,
            bestMileageKmPerL = bestMileage,
            worstMileageKmPerL = worstMileage,
            averageConsumptionLPer100Km = avgMileage?.takeIf { it > 0.0 }?.let { 100.0 / it },
            averageCostPerKm = avgCostPerKm,
            lastCostPerKm = lastMeasured?.costPerKm,
            averagePricePerLiter = avgPrice,
            latestPricePerLiter = latestPrice,
            currentFuelInTankLiters = currentFuelLiters,
            currentFuelLevelPercent = fuelPercent,
            currentFuelBasisLabel = fuelBasisLabel,
            estimatedCurrentTankRangeKm = avgMileage?.let { it * currentFuelLiters },
            estimatedCurrentSafeRangeKm = avgMileage?.let { it * currentSafeLiters },
            estimatedFullTankRangeKm = avgMileage?.let { it * tankCap },
            bestFullTankRangeKm = bestMileage?.let { it * tankCap },
            safeRangeBeforeReserveKm = avgMileage?.let { it * safeUsableLiters },
            reserveRangeKm = avgMileage?.let { it * vehicle.reserveLiters },
            estimatedFullTankCost = latestPrice?.let { it * tankCap },
            estimatedCo2Kg = co2,
            pendingPartialLiters = partialsAfterLiters,
            pendingPartialCost = trailingPartials.sumOf { it.totalCost },
            lastFillType = entries.lastOrNull()?.fillType
        )
    }

    fun computeQuickStats(
        previousOdometerKm: Double,
        currentOdometerKm: Double,
        quantityLiters: Double,
        pricePerLiter: Double,
        tankCapacityLiters: Double,
        reserveLiters: Double,
        fuelType: FuelType = FuelType.PETROL
    ): QuickCalcResult? {
        val distance = currentOdometerKm - previousOdometerKm
        if (distance <= 0.0 || quantityLiters <= 0.0 || pricePerLiter < 0.0) return null

        val totalCost = quantityLiters * pricePerLiter
        val mileage = distance / quantityLiters
        val lPer100 = (quantityLiters / distance) * 100.0
        val costPerKm = totalCost / distance
        val safeCap = (tankCapacityLiters - reserveLiters).coerceAtLeast(0.0)

        return QuickCalcResult(
            distanceKm = distance,
            quantityLiters = quantityLiters,
            pricePerLiter = pricePerLiter,
            totalCost = totalCost,
            mileageKmPerL = mileage,
            consumptionLPer100Km = lPer100,
            costPerKm = costPerKm,
            costPer100Km = costPerKm * 100.0,
            fullTankRangeKm = mileage * tankCapacityLiters.coerceAtLeast(0.0),
            safeRangeBeforeReserveKm = mileage * safeCap,
            reserveRangeKm = mileage * reserveLiters.coerceAtLeast(0.0),
            fullTankCost = pricePerLiter * tankCapacityLiters.coerceAtLeast(0.0),
            co2Kg = quantityLiters * co2Factor(fuelType)
        )
    }

    fun computeRemainingRange(
        mileageKmPerL: Double,
        fuelRemainingLiters: Double,
        tankCapacityLiters: Double,
        reserveLiters: Double,
        pricePerLiter: Double
    ): RemainingRangeResult? {
        if (mileageKmPerL <= 0.0 || tankCapacityLiters <= 0.0) return null
        val clamped = fuelRemainingLiters.coerceIn(0.0, tankCapacityLiters)
        val remainingKm = clamped * mileageKmPerL
        val distToReserve = (clamped - reserveLiters).coerceAtLeast(0.0) * mileageKmPerL
        val litersToFill = (tankCapacityLiters - clamped).coerceAtLeast(0.0)

        return RemainingRangeResult(
            fuelRemainingLiters = clamped,
            fuelPercent = (clamped / tankCapacityLiters) * 100.0,
            estimatedRemainingKm = remainingKm,
            distanceToReserveKm = distToReserve,
            isInReserve = clamped <= reserveLiters && clamped >= 0.0,
            litersToFillUp = litersToFill,
            costToFillUp = litersToFill * pricePerLiter.coerceAtLeast(0.0)
        )
    }

    fun computeTripEstimate(
        tripDistanceKm: Double,
        mileageKmPerL: Double,
        pricePerLiter: Double,
        tankCapacityLiters: Double,
        passengers: Int,
        fuelType: FuelType = FuelType.PETROL
    ): TripEstimateResult? {
        if (tripDistanceKm <= 0.0 || mileageKmPerL <= 0.0) return null
        val fuelNeeded = tripDistanceKm / mileageKmPerL
        val totalCost = fuelNeeded * pricePerLiter.coerceAtLeast(0.0)
        val safePassengers = passengers.coerceAtLeast(1)
        val tanksRequired = if (tankCapacityLiters > 0.0) fuelNeeded / tankCapacityLiters else 0.0
        val stops = if (tanksRequired > 1.0) ceil(tanksRequired).toInt() - 1 else 0

        return TripEstimateResult(
            distanceKm = tripDistanceKm,
            fuelRequiredLiters = fuelNeeded,
            totalFuelCost = totalCost,
            costPerKm = totalCost / tripDistanceKm,
            costPerPerson = totalCost / safePassengers,
            tanksRequired = tanksRequired,
            refuelingStops = stops,
            co2Kg = fuelNeeded * co2Factor(fuelType)
        )
    }

    fun co2Factor(fuelType: FuelType): Double = when (fuelType) {
        FuelType.PETROL -> 2.31
        FuelType.DIESEL -> 2.68
        FuelType.E20 -> 1.97
        FuelType.CNG -> 2.75
        FuelType.LPG -> 1.51
    }

    fun convertEfficiency(kmPerL: Double, unit: EfficiencyUnit): Double = when (unit) {
        EfficiencyUnit.KM_PER_L -> kmPerL
        EfficiencyUnit.L_PER_100KM -> if (kmPerL > 0.0) 100.0 / kmPerL else 0.0
        EfficiencyUnit.MPG_US -> kmPerL * KMPL_TO_MPG_US
        EfficiencyUnit.MPG_UK -> kmPerL * KMPL_TO_MPG_UK
    }

    fun convertDistance(km: Double, unit: EfficiencyUnit): Double =
        if (unit.isImperial) km * KM_TO_MI else km

    fun distanceInputToKm(value: Double, unit: EfficiencyUnit): Double =
        if (unit.isImperial) value / KM_TO_MI else value

    fun convertVolume(liters: Double, unit: EfficiencyUnit): Double = when (unit) {
        EfficiencyUnit.MPG_US -> liters * L_TO_GAL_US
        EfficiencyUnit.MPG_UK -> liters * L_TO_GAL_UK
        else -> liters
    }

    fun volumeInputToLiters(value: Double, unit: EfficiencyUnit): Double = when (unit) {
        EfficiencyUnit.MPG_US -> value / L_TO_GAL_US
        EfficiencyUnit.MPG_UK -> value / L_TO_GAL_UK
        else -> value
    }

    fun convertCostPerDistance(costPerKm: Double, unit: EfficiencyUnit): Double =
        if (unit.isImperial) costPerKm / KM_TO_MI else costPerKm

    fun convertPricePerUnit(pricePerLiter: Double, unit: EfficiencyUnit): Double = when (unit) {
        EfficiencyUnit.MPG_US -> pricePerLiter / L_TO_GAL_US
        EfficiencyUnit.MPG_UK -> pricePerLiter / L_TO_GAL_UK
        else -> pricePerLiter
    }

    fun priceInputToPerLiter(value: Double, unit: EfficiencyUnit): Double = when (unit) {
        EfficiencyUnit.MPG_US -> value * L_TO_GAL_US
        EfficiencyUnit.MPG_UK -> value * L_TO_GAL_UK
        else -> value
    }
}
