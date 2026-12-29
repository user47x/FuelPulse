package com.fuelpulse.app

import com.fuelpulse.app.data.EfficiencyUnit
import com.fuelpulse.app.data.FillType
import com.fuelpulse.app.data.FuelCalculator
import com.fuelpulse.app.data.FuelEntry
import com.fuelpulse.app.data.FuelField
import com.fuelpulse.app.data.FuelType
import com.fuelpulse.app.data.Vehicle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FuelCalculatorTest {

    @Test
    fun resolveFuelNumbers_computesMissingThirdField() {
        val fromQtyPrice = FuelCalculator.resolveFuelNumbers(20.0, 100.0, null)
        assertNotNull(fromQtyPrice)
        assertEquals(2000.0, fromQtyPrice!!.totalCost, 0.001)

        val fromQtyTotal = FuelCalculator.resolveFuelNumbers(25.0, null, 2500.0)
        assertNotNull(fromQtyTotal)
        assertEquals(100.0, fromQtyTotal!!.pricePerLiter, 0.001)

        val fromPriceTotal = FuelCalculator.resolveFuelNumbers(null, 105.0, 2100.0)
        assertNotNull(fromPriceTotal)
        assertEquals(20.0, fromPriceTotal!!.quantityLiters, 0.001)

        val overrideTotal = FuelCalculator.resolveFuelNumbers(10.0, 100.0, 1500.0, FuelField.TOTAL)
        assertNotNull(overrideTotal)
        assertEquals(15.0, overrideTotal!!.quantityLiters, 0.001)

        assertNull(FuelCalculator.resolveFuelNumbers(20.0, null, null))
        assertNull(FuelCalculator.resolveFuelNumbers(-5.0, 100.0, null))
    }

    @Test
    fun computeEntryMetrics_handlesFullAndPartialFillsAccurately() {
        val entries = listOf(
            FuelEntry(
                id = 1, vehicleId = 1, timestampMillis = 1000L,
                odometerKm = 10000.0, quantityLiters = 30.0,
                pricePerLiter = 100.0, totalCost = 3000.0, fillType = FillType.FULL
            ),
            FuelEntry(
                id = 2, vehicleId = 1, timestampMillis = 2000L,
                odometerKm = 10480.0, quantityLiters = 30.0,
                pricePerLiter = 102.0, totalCost = 3060.0, fillType = FillType.FULL
            ),
            FuelEntry(
                id = 3, vehicleId = 1, timestampMillis = 3000L,
                odometerKm = 10700.0, quantityLiters = 10.0,
                pricePerLiter = 104.0, totalCost = 1040.0, fillType = FillType.PARTIAL
            ),
            FuelEntry(
                id = 4, vehicleId = 1, timestampMillis = 4000L,
                odometerKm = 11080.0, quantityLiters = 30.0,
                pricePerLiter = 105.0, totalCost = 3150.0, fillType = FillType.FULL
            )
        )

        val metrics = FuelCalculator.computeEntryMetrics(entries, tankCapacityLiters = 40.0)
        assertEquals(4, metrics.size)
        assertTrue(metrics[0].isBaseline)
        assertNull(metrics[0].mileageKmPerL)

        assertEquals(480.0, metrics[1].cycleDistanceKm!!, 0.001)
        assertEquals(16.0, metrics[1].mileageKmPerL!!, 0.001)
        assertEquals(FillType.FULL, metrics[1].cycleMethod)
        assertFalse(metrics[1].includesPartialFills)

        assertTrue(metrics[2].isAwaitingNextAnchor)
        assertNull(metrics[2].mileageKmPerL)

        assertTrue(metrics[3].includesPartialFills)
        assertEquals(600.0, metrics[3].cycleDistanceKm!!, 0.001)
        assertEquals(40.0, metrics[3].cycleLiters!!, 0.001)
        assertEquals(15.0, metrics[3].mileageKmPerL!!, 0.001)

        val vehicle = Vehicle(id = 1, name = "Test Car", tankCapacityLiters = 40.0, reserveLiters = 5.0)
        val summary = FuelCalculator.computeSummary(vehicle, metrics, nowMillis = 5000L)
        assertEquals(1080.0 / 70.0, summary.averageMileageKmPerL!!, 0.001)
        assertEquals(40.0, summary.currentFuelInTankLiters, 0.001)
        assertEquals(summary.estimatedFullTankRangeKm!!, summary.estimatedCurrentTankRangeKm!!, 0.01)
    }

    @Test
    fun computeEntryMetrics_handlesReserveToReserveAndTankRangeAccurately() {
        val entries = listOf(
            // Reserve hit #1 at 10,000 km -> fill 5 L
            FuelEntry(
                id = 1, vehicleId = 1, timestampMillis = 1000L,
                odometerKm = 10000.0, quantityLiters = 5.0,
                pricePerLiter = 100.0, totalCost = 500.0, fillType = FillType.RESERVE
            ),
            // Reserve hit #2 at 10,250 km -> burned 5 L over 250 km = 50 km/L, then filled 6 L
            FuelEntry(
                id = 2, vehicleId = 1, timestampMillis = 2000L,
                odometerKm = 10250.0, quantityLiters = 6.0,
                pricePerLiter = 102.0, totalCost = 612.0, fillType = FillType.RESERVE
            ),
            // Partial fill of 2 L at 10,400 km
            FuelEntry(
                id = 3, vehicleId = 1, timestampMillis = 3000L,
                odometerKm = 10400.0, quantityLiters = 2.0,
                pricePerLiter = 104.0, totalCost = 208.0, fillType = FillType.PARTIAL
            ),
            // Reserve hit #3 at 10,650 km -> burned (6 + 2 = 8 L) over 400 km = 50 km/L, then filled 4 L
            FuelEntry(
                id = 4, vehicleId = 1, timestampMillis = 4000L,
                odometerKm = 10650.0, quantityLiters = 4.0,
                pricePerLiter = 105.0, totalCost = 420.0, fillType = FillType.RESERVE
            )
        )

        val bike = Vehicle(id = 1, name = "Bike", tankCapacityLiters = 12.0, reserveLiters = 2.0)
        val metrics = FuelCalculator.computeEntryMetrics(entries, tankCapacityLiters = bike.tankCapacityLiters)

        assertTrue(metrics[0].isBaseline)
        assertNull(metrics[0].mileageKmPerL)

        // Cycle 1: 250 km / 5 L = 50.0 km/L, cost = 500 / 250 = 2.0/km
        assertEquals(FillType.RESERVE, metrics[1].cycleMethod)
        assertEquals(250.0, metrics[1].cycleDistanceKm!!, 0.001)
        assertEquals(5.0, metrics[1].cycleLiters!!, 0.001)
        assertEquals(50.0, metrics[1].mileageKmPerL!!, 0.001)
        assertEquals(2.0, metrics[1].costPerKm!!, 0.001)

        // Partial awaiting next anchor
        assertTrue(metrics[2].isAwaitingNextAnchor)
        assertNull(metrics[2].mileageKmPerL)

        // Cycle 2: 400 km / (6 + 2) L = 50.0 km/L, cost = (612 + 208) / 400 = 2.05/km
        assertEquals(FillType.RESERVE, metrics[3].cycleMethod)
        assertTrue(metrics[3].includesPartialFills)
        assertEquals(400.0, metrics[3].cycleDistanceKm!!, 0.001)
        assertEquals(8.0, metrics[3].cycleLiters!!, 0.001)
        assertEquals(50.0, metrics[3].mileageKmPerL!!, 0.001)
        assertEquals(820.0 / 400.0, metrics[3].costPerKm!!, 0.001)

        // Summary: fuel currently in tank = reserve(2.0) + latest reserve fill(4.0) = 6.0 L (50%)
        // Tank range = 50.0 * 6.0 = 300 km (NOT full tank range of 600 km!)
        val summary = FuelCalculator.computeSummary(bike, metrics, nowMillis = 5000L)
        assertEquals(50.0, summary.averageMileageKmPerL!!, 0.001)
        assertEquals(6.0, summary.currentFuelInTankLiters, 0.001)
        assertEquals(50.0, summary.currentFuelLevelPercent, 0.001)
        assertEquals(300.0, summary.estimatedCurrentTankRangeKm!!, 0.01)
        assertEquals(200.0, summary.estimatedCurrentSafeRangeKm!!, 0.01)
        assertEquals(600.0, summary.estimatedFullTankRangeKm!!, 0.01)
    }

    @Test
    fun computeEntryMetrics_resetsBaselineWhenSwitchingAnchorType() {
        val entries = listOf(
            FuelEntry(
                id = 1, vehicleId = 1, timestampMillis = 1000L,
                odometerKm = 1000.0, quantityLiters = 5.0,
                pricePerLiter = 100.0, totalCost = 500.0, fillType = FillType.RESERVE
            ),
            FuelEntry(
                id = 2, vehicleId = 1, timestampMillis = 2000L,
                odometerKm = 1200.0, quantityLiters = 10.0,
                pricePerLiter = 100.0, totalCost = 1000.0, fillType = FillType.FULL
            ),
            FuelEntry(
                id = 3, vehicleId = 1, timestampMillis = 3000L,
                odometerKm = 1360.0, quantityLiters = 8.0,
                pricePerLiter = 100.0, totalCost = 800.0, fillType = FillType.FULL
            )
        )
        val metrics = FuelCalculator.computeEntryMetrics(entries, 40.0)
        assertTrue(metrics[0].isBaseline)
        assertTrue(metrics[1].isBaseline)
        assertNull(metrics[1].mileageKmPerL)
        assertEquals(20.0, metrics[2].mileageKmPerL!!, 0.001)
    }

    @Test
    fun computeQuickStats_calculatesSpecsAndRejectsInvalidInput() {
        val result = FuelCalculator.computeQuickStats(
            previousOdometerKm = 1000.0,
            currentOdometerKm = 1450.0,
            quantityLiters = 25.0,
            pricePerLiter = 100.0,
            tankCapacityLiters = 40.0,
            reserveLiters = 5.0,
            fuelType = FuelType.PETROL
        )
        assertNotNull(result)
        assertEquals(450.0, result!!.distanceKm, 0.001)
        assertEquals(18.0, result.mileageKmPerL, 0.001)
        assertEquals(2500.0, result.totalCost, 0.001)
        assertEquals(720.0, result.fullTankRangeKm, 0.001)
        assertEquals(630.0, result.safeRangeBeforeReserveKm, 0.001)
        assertEquals(90.0, result.reserveRangeKm, 0.001)
        assertEquals(4000.0, result.fullTankCost, 0.001)
        assertNull(FuelCalculator.computeQuickStats(1500.0, 1400.0, 20.0, 100.0, 40.0, 5.0))
    }

    @Test
    fun computeRemainingRange_detectsReserveAndFillCost() {
        val normal = FuelCalculator.computeRemainingRange(20.0, 15.0, 40.0, 5.0, 100.0)!!
        assertFalse(normal.isInReserve)
        assertEquals(300.0, normal.estimatedRemainingKm, 0.001)
        assertEquals(200.0, normal.distanceToReserveKm, 0.001)
        assertEquals(2500.0, normal.costToFillUp, 0.001)

        val reserve = FuelCalculator.computeRemainingRange(20.0, 4.0, 40.0, 5.0, 100.0)!!
        assertTrue(reserve.isInReserve)
        assertEquals(0.0, reserve.distanceToReserveKm, 0.001)
    }

    @Test
    fun computeTripEstimate_calculatesFuelCostSplitAndStops() {
        val trip = FuelCalculator.computeTripEstimate(800.0, 16.0, 100.0, 35.0, 4)!!
        assertEquals(50.0, trip.fuelRequiredLiters, 0.001)
        assertEquals(5000.0, trip.totalFuelCost, 0.001)
        assertEquals(1250.0, trip.costPerPerson, 0.001)
        assertEquals(6.25, trip.costPerKm, 0.001)
        assertEquals(1, trip.refuelingStops)
    }

    @Test
    fun unitConversions_roundTripProperly() {
        val km = 100.0
        val miles = FuelCalculator.convertDistance(km, EfficiencyUnit.MPG_US)
        assertEquals(km, FuelCalculator.distanceInputToKm(miles, EfficiencyUnit.MPG_US), 0.001)

        val liters = 40.0
        val gallonsUs = FuelCalculator.convertVolume(liters, EfficiencyUnit.MPG_US)
        assertEquals(liters, FuelCalculator.volumeInputToLiters(gallonsUs, EfficiencyUnit.MPG_US), 0.001)

        assertEquals(23.521, FuelCalculator.convertEfficiency(10.0, EfficiencyUnit.MPG_US), 0.01)
        assertEquals(28.248, FuelCalculator.convertEfficiency(10.0, EfficiencyUnit.MPG_UK), 0.01)
        assertEquals(5.0, FuelCalculator.convertEfficiency(20.0, EfficiencyUnit.L_PER_100KM), 0.001)
    }

    @Test
    fun computeStationStats_ranksBestMileageStationFirstForReserveCycles() {
        val entries = listOf(
            // Station A: 10 L burned over 160 km = 16 km/L
            FuelEntry(
                id = 1, vehicleId = 1, timestampMillis = 1000L,
                odometerKm = 1000.0, quantityLiters = 10.0,
                pricePerLiter = 100.0, totalCost = 1000.0,
                fillType = FillType.RESERVE, station = "Pump A"
            ),
            // Station B: 10 L burned over 200 km = 20 km/L (BEST)
            FuelEntry(
                id = 2, vehicleId = 1, timestampMillis = 2000L,
                odometerKm = 1160.0, quantityLiters = 10.0,
                pricePerLiter = 102.0, totalCost = 1020.0,
                fillType = FillType.RESERVE, station = "Pump B"
            ),
            FuelEntry(
                id = 3, vehicleId = 1, timestampMillis = 3000L,
                odometerKm = 1360.0, quantityLiters = 10.0,
                pricePerLiter = 104.0, totalCost = 1040.0,
                fillType = FillType.RESERVE, station = "Pump A"
            )
        )
        val metrics = FuelCalculator.computeEntryMetrics(entries, 35.0)
        val stats = FuelCalculator.computeStationStats(metrics)
        assertEquals(2, stats.size)
        assertEquals("Pump B", stats[0].stationName)
        assertEquals(20.0, stats[0].averageMileageKmPerL, 0.001)
        assertEquals("Pump A", stats[1].stationName)
        assertEquals(16.0, stats[1].averageMileageKmPerL, 0.001)
    }

    @Test
    fun computeSummary_calculatesCostToFillCurrentTankToFullExample() {
        // User's exact example: 35L tank, 5L reserve + 10L fill = 15L currently in tank -> needs 20L * ₹100 = ₹2,000
        val car = Vehicle(id = 1, name = "Car", tankCapacityLiters = 35.0, reserveLiters = 5.0)
        val entries = listOf(
            FuelEntry(
                id = 1, vehicleId = 1, timestampMillis = 1000L,
                odometerKm = 1000.0, quantityLiters = 10.0,
                pricePerLiter = 100.0, totalCost = 1000.0, fillType = FillType.RESERVE
            )
        )
        val metrics = FuelCalculator.computeEntryMetrics(entries, car.tankCapacityLiters)
        val summary = FuelCalculator.computeSummary(car, metrics, nowMillis = 2000L)
        assertEquals(15.0, summary.currentFuelInTankLiters, 0.001)
        assertEquals(20.0, summary.litersNeededToFillTank, 0.001)
        assertEquals(2000.0, summary.costToFillCurrentTankToFull!!, 0.001)
    }

    @Test
    fun computeDocumentAlerts_sortsByUrgencyAndFlagsOneMonthWindow() {
        val dayMs = 86_400_000L
        val now = 1_767_000_000_000L
        val vehicle = Vehicle(
            id = 1,
            name = "Car",
            insuranceExpiryMillis = now + 90 * dayMs,
            pucExpiryMillis = now + 15 * dayMs,
            rcExpiryMillis = now + 5 * dayMs
        )
        val alerts = FuelCalculator.computeDocumentAlerts(vehicle, nowMillis = now)
        assertEquals(3, alerts.size)
        assertEquals("RC", alerts[0].type.shortLabel)
        assertTrue(alerts[0].isWarningWindow)
        assertTrue(alerts[0].isUrgent)
        assertEquals("PUC", alerts[1].type.shortLabel)
        assertTrue(alerts[1].isWarningWindow)
        assertFalse(alerts[1].isUrgent)
        assertEquals("Insurance", alerts[2].type.shortLabel)
        assertFalse(alerts[2].isWarningWindow)
        assertEquals("Expired", FuelCalculator.formatCountdown(-100L))
    }
}
