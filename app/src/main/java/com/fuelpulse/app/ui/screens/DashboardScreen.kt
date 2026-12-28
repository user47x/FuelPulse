package com.fuelpulse.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fuelpulse.app.data.EfficiencyUnit
import com.fuelpulse.app.data.FuelCalculator
import com.fuelpulse.app.ui.FormatUtils
import com.fuelpulse.app.ui.MainUiState
import com.fuelpulse.app.ui.components.AppIcons
import com.fuelpulse.app.ui.components.ChartPoint
import com.fuelpulse.app.ui.components.TrendLineChart
import com.fuelpulse.app.ui.theme.AccentAmber
import com.fuelpulse.app.ui.theme.LocalBrandPalette

@Composable
fun DashboardScreen(
    state: MainUiState,
    onSelectVehicle: (Long) -> Unit,
    onOpenQuickLog: () -> Unit,
    onOpenRangeCalc: () -> Unit,
    contentPadding: PaddingValues = PaddingValues()
) {
    val vehicle = state.selectedVehicle
    val summary = state.summary
    val unit = state.settings.efficiencyUnit
    val currency = state.settings.currencySymbol
    val brand = LocalBrandPalette.current

    val mileagePoints = state.entryMetrics
        .filter { it.mileageKmPerL != null }
        .map {
            ChartPoint(
                label = FormatUtils.dateCompact(it.entry.timestampMillis),
                value = FuelCalculator.convertEfficiency(it.mileageKmPerL!!, unit)
            )
        }

    val pricePoints = state.entryMetrics
        .filter { it.entry.pricePerLiter > 0.0 }
        .map {
            val v = if (vehicle?.fuelType?.name == "CNG" && !unit.isImperial) {
                it.entry.pricePerLiter
            } else {
                FuelCalculator.convertPricePerUnit(it.entry.pricePerLiter, unit)
            }
            ChartPoint(
                label = FormatUtils.dateCompact(it.entry.timestampMillis),
                value = v
            )
        }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 92.dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "FuelPulse",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Mileage, range & cost insights",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    onClick = onOpenRangeCalc
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Route,
                            contentDescription = "Trip calculator",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Trip & Range",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        // Vehicle switcher chips
        if (state.vehicles.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.vehicles, key = { it.id }) { v ->
                        val selected = v.id == vehicle?.id
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectVehicle(v.id) },
                            label = { Text(v.name) },
                            leadingIcon = if (selected) {
                                {
                                    Icon(
                                        imageVector = AppIcons.Car,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }
        }

        // Hero Mileage & Tank Range Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(brand.deep, brand.primary)
                        )
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(
                                text = "AVG MILEAGE",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = FormatUtils.efficiencyValue(summary.averageMileageKmPerL, unit),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = Color.White
                                )
                                Text(
                                    text = unit.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = brand.primaryBright,
                                    modifier = Modifier.padding(bottom = 5.dp)
                                )
                            }
                            if (summary.lastMileageKmPerL != null) {
                                Text(
                                    text = "Last cycle: ${FormatUtils.efficiency(summary.lastMileageKmPerL, unit)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.84f)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = "TANK RANGE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                                Text(
                                    text = FormatUtils.distance(summary.estimatedCurrentTankRangeKm, unit, decimals = 0),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = brand.primaryBright
                                )
                                if (summary.currentFuelInTankLiters > 0.0) {
                                    Text(
                                        text = "${summary.currentFuelLevelPercent.toInt()}% • ${summary.currentFuelBasisLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.18f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        HeroSubStat(
                            label = "Fuel in Tank",
                            value = FormatUtils.volume(summary.currentFuelInTankLiters, unit, vehicle?.fuelType)
                        )
                        HeroSubStat(
                            label = "Full Range",
                            value = FormatUtils.distance(summary.estimatedFullTankRangeKm, unit, 0)
                        )
                        HeroSubStat(
                            label = "Reserve",
                            value = FormatUtils.distance(summary.reserveRangeKm, unit, 0)
                        )
                    }
                }
            }
        }

        // Pending partial fill notice
        if (summary.pendingPartialLiters > 0.0) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AccentAmber.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Warning,
                            contentDescription = null,
                            tint = AccentAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "${FormatUtils.volume(summary.pendingPartialLiters, unit, vehicle?.fuelType)} " +
                                "(${FormatUtils.money(summary.pendingPartialCost, currency, 0)}) in partial fills included until the next Reserve or Full fill.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // 2x2 Key Metrics Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        title = "Cost per ${unit.distanceLabel}",
                        value = FormatUtils.costPerDistance(summary.averageCostPerKm, unit, currency),
                        subtitle = summary.lastCostPerKm?.let {
                            "Last: ${FormatUtils.costPerDistance(it, unit, currency)}"
                        } ?: "Need 2 same-level fills",
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Avg Fuel Price",
                        value = FormatUtils.pricePerUnit(summary.averagePricePerLiter, unit, currency, vehicle?.fuelType),
                        subtitle = summary.latestPricePerLiter?.let {
                            "Latest: ${FormatUtils.pricePerUnit(it, unit, currency, vehicle?.fuelType)}"
                        } ?: "No fills logged",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val altUnit = if (unit == EfficiencyUnit.KM_PER_L) EfficiencyUnit.L_PER_100KM else EfficiencyUnit.KM_PER_L
                    MetricCard(
                        title = "Consumption",
                        value = FormatUtils.efficiency(summary.averageMileageKmPerL, altUnit),
                        subtitle = "Odo: ${FormatUtils.distance(summary.latestOdometerKm, unit, 0)}",
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Last 30 Days",
                        value = FormatUtils.money(summary.last30DaysSpend, currency, 0),
                        subtitle = "Dist: ${FormatUtils.distance(summary.last30DaysDistanceKm, unit, 0)}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Mileage trend chart
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Mileage Trend",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Same-level efficiency (Reserve-to-Reserve & Full-to-Full)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    TrendLineChart(
                        points = mileagePoints,
                        unitSuffix = unit.label,
                        lineColor = MaterialTheme.colorScheme.primary,
                        averageValue = summary.averageMileageKmPerL?.let {
                            FuelCalculator.convertEfficiency(it, unit)
                        }
                    )
                }
            }
        }

        // Lifetime summary card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Vehicle Lifetime Summary",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SummaryRow("Total Distance Tracked", FormatUtils.distance(summary.totalDistanceKm, unit, 1))
                    SummaryRow("Total Fuel Logged", FormatUtils.volume(summary.totalFuelLiters, unit, vehicle?.fuelType))
                    SummaryRow("Total Fuel Spend", FormatUtils.money(summary.totalCost, currency))
                    SummaryRow("Best Mileage", FormatUtils.efficiency(summary.bestMileageKmPerL, unit))
                    SummaryRow("Lowest Mileage", FormatUtils.efficiency(summary.worstMileageKmPerL, unit))
                    SummaryRow("Safe Tank Range (excl. reserve)", FormatUtils.distance(summary.estimatedCurrentSafeRangeKm, unit, 0))
                    SummaryRow("Full Tank Cost", FormatUtils.money(summary.estimatedFullTankCost, currency, 0))
                    SummaryRow("Tank Capacity", FormatUtils.volume(vehicle?.tankCapacityLiters, unit, vehicle?.fuelType))
                    SummaryRow("Est. Tailpipe CO₂", "${FormatUtils.number(summary.estimatedCo2Kg, 1)} kg")
                }
            }
        }

        // Fuel price trend chart
        if (pricePoints.size >= 2) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Fuel Price Trend",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(10.dp))
                        val priceAvg = summary.averagePricePerLiter?.let {
                            if (vehicle?.fuelType?.name == "CNG" && !unit.isImperial) it
                            else FuelCalculator.convertPricePerUnit(it, unit)
                        }
                        TrendLineChart(
                            points = pricePoints,
                            unitSuffix = "$currency/${FormatUtils.volumeUnitLabel(unit, vehicle?.fuelType)}",
                            lineColor = AccentAmber,
                            averageValue = priceAvg
                        )
                    }
                }
            }
        }

        if (summary.entryCount == 0) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(16.dp),
                    onClick = onOpenQuickLog,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Ready to track?",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Tap + to log your first Reserve fill-up and calculate real mileage and tank range.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroSubStat(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.72f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White
        )
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
