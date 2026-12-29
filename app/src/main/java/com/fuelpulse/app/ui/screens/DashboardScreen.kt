package com.fuelpulse.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fuelpulse.app.data.EfficiencyUnit
import com.fuelpulse.app.data.FuelCalculator
import com.fuelpulse.app.data.StationStat
import com.fuelpulse.app.ui.FormatUtils
import com.fuelpulse.app.ui.MainUiState
import com.fuelpulse.app.ui.components.AppIcons
import com.fuelpulse.app.ui.components.ChartPoint
import com.fuelpulse.app.ui.components.TrendLineChart
import com.fuelpulse.app.ui.theme.AccentAmber
import com.fuelpulse.app.ui.theme.AccentBlue
import com.fuelpulse.app.ui.theme.AccentGreen
import com.fuelpulse.app.ui.theme.AccentOrange
import com.fuelpulse.app.ui.theme.AccentPink
import com.fuelpulse.app.ui.theme.AccentRed
import com.fuelpulse.app.ui.theme.AccentViolet
import com.fuelpulse.app.ui.theme.LocalBrandPalette
import kotlinx.coroutines.delay

@Composable
fun DashboardScreen(
    state: MainUiState,
    onSelectVehicle: (Long) -> Unit,
    onOpenQuickLog: () -> Unit,
    onOpenRangeCalc: () -> Unit,
    onOpenDocs: () -> Unit,
    contentPadding: PaddingValues = PaddingValues()
) {
    val vehicle = state.selectedVehicle
    val summary = state.summary
    val unit = state.settings.efficiencyUnit
    val currency = state.settings.currencySymbol
    val brand = LocalBrandPalette.current

    // Live countdown ticker for document expiry alerts
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val warningAlerts = remember(vehicle, nowMillis) {
        FuelCalculator.computeDocumentAlerts(vehicle, nowMillis)
            .filter { it.isWarningWindow }
    }

    var trendTab by remember { mutableIntStateOf(0) } // 0 = Trend chart, 1 = By Station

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
        // Header: ETHRA Mileage and cost calculator
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ETHRA",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Mileage and cost calculator",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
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
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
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

        // Document Expiry Countdown Alert Banner (shown when <= 31 days remain or expired)
        if (warningAlerts.isNotEmpty()) {
            items(warningAlerts, key = { "alert_${it.type.name}" }) { alert ->
                val bannerColor = if (alert.isUrgent) AccentRed else AccentOrange
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = bannerColor.copy(alpha = if (brand.isDark) 0.22f else 0.12f),
                    border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.55f)),
                    onClick = onOpenDocs,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = AppIcons.Warning,
                                contentDescription = null,
                                tint = bannerColor,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = if (alert.isExpired) {
                                        "${alert.type.shortLabel} EXPIRED!"
                                    } else {
                                        "${alert.type.shortLabel} expiring soon"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = bannerColor
                                )
                                Text(
                                    text = "Due ${FormatUtils.date(alert.expiryMillis)} • Tap to renew & reset",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = bannerColor
                        ) {
                            Text(
                                text = FuelCalculator.formatCountdown(alert.millisRemaining),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        // Colorful 3-stop Hero Mileage & Tank Range Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(brand.deep, brand.gradientMid, brand.gradientEnd)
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
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White.copy(alpha = 0.82f)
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
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFFFEF08A),
                                    modifier = Modifier.padding(bottom = 5.dp)
                                )
                            }
                            if (summary.lastMileageKmPerL != null) {
                                Text(
                                    text = "Last cycle: ${FormatUtils.efficiency(summary.lastMileageKmPerL, unit)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White.copy(alpha = 0.18f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = "TANK RANGE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White.copy(alpha = 0.84f)
                                )
                                Text(
                                    text = FormatUtils.distance(summary.estimatedCurrentTankRangeKm, unit, decimals = 0),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFFFEF08A)
                                )
                                if (summary.currentFuelInTankLiters > 0.0) {
                                    Text(
                                        text = "${summary.currentFuelLevelPercent.toInt()}% • ${summary.currentFuelBasisLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.24f))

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
                    color = AccentAmber.copy(alpha = 0.14f),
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

        // Colorful 2x2 Key Metrics Grid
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
                        accent = AccentGreen,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Avg Fuel Price",
                        value = FormatUtils.pricePerUnit(summary.averagePricePerLiter, unit, currency, vehicle?.fuelType),
                        subtitle = summary.latestPricePerLiter?.let {
                            "Latest: ${FormatUtils.pricePerUnit(it, unit, currency, vehicle?.fuelType)}"
                        } ?: "No fills logged",
                        accent = AccentOrange,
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
                        accent = AccentBlue,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Last 30 Days",
                        value = FormatUtils.money(summary.last30DaysSpend, currency, 0),
                        subtitle = "Dist: ${FormatUtils.distance(summary.last30DaysDistanceKm, unit, 0)}",
                        accent = AccentViolet,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Mileage Trend + By Station tabbed card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (trendTab == 0) "Mileage Trend" else "Best Fuel Stations",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (trendTab == 0) {
                                    "Same-level efficiency across cycles"
                                } else {
                                    "Which station gives better mileage"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Tab switcher: Trend | By Station
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Trend", "By Station").forEachIndexed { idx, label ->
                            val selected = trendTab == idx
                            Surface(
                                onClick = { trendTab = idx },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    if (trendTab == 0) {
                        TrendLineChart(
                            points = mileagePoints,
                            unitSuffix = unit.label,
                            lineColor = MaterialTheme.colorScheme.primary,
                            averageValue = summary.averageMileageKmPerL?.let {
                                FuelCalculator.convertEfficiency(it, unit)
                            }
                        )
                    } else {
                        StationComparisonList(
                            stats = state.stationStats,
                            unit = unit,
                            currency = currency,
                            fuelType = vehicle?.fuelType
                        )
                    }
                }
            }
        }

        // Lifetime summary card including "Cost to Fill Tank Now"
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

                    // Highlighted Cost to Full Tank row (based on remaining space in current tank)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AccentGreen.copy(alpha = if (brand.isDark) 0.18f else 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Cost to Full Tank",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = AccentGreen
                                )
                                Text(
                                    text = if (summary.litersNeededToFillTank > 0.0) {
                                        "Need ${FormatUtils.volume(summary.litersNeededToFillTank, unit, vehicle?.fuelType)} to fill from ${FormatUtils.volume(summary.currentFuelInTankLiters, unit, vehicle?.fuelType)}"
                                    } else {
                                        "Tank is already full"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = FormatUtils.money(summary.costToFillCurrentTankToFull, currency),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = AccentGreen
                            )
                        }
                    }

                    SummaryRow("Total Distance Tracked", FormatUtils.distance(summary.totalDistanceKm, unit, 1))
                    SummaryRow("Total Fuel Logged", FormatUtils.volume(summary.totalFuelLiters, unit, vehicle?.fuelType))
                    SummaryRow("Total Fuel Spend", FormatUtils.money(summary.totalCost, currency))
                    SummaryRow("Best Mileage", FormatUtils.efficiency(summary.bestMileageKmPerL, unit))
                    SummaryRow("Lowest Mileage", FormatUtils.efficiency(summary.worstMileageKmPerL, unit))
                    SummaryRow("Safe Tank Range (excl. reserve)", FormatUtils.distance(summary.estimatedCurrentSafeRangeKm, unit, 0))
                    SummaryRow("Empty-to-Full Tank Cost", FormatUtils.money(summary.estimatedFullTankCost, currency, 0))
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
                            lineColor = AccentPink,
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
private fun StationComparisonList(
    stats: List<StationStat>,
    unit: EfficiencyUnit,
    currency: String,
    fuelType: com.fuelpulse.app.data.FuelType?
) {
    if (stats.isEmpty()) {
        Text(
            text = "Add station names when logging fill-ups (or tap the GPS pin) to compare which petrol station gives the best mileage.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }

    val bestKmpl = stats.maxOf { it.averageMileageKmPerL }.coerceAtLeast(0.1)
    val palette = listOf(AccentGreen, AccentBlue, AccentViolet, AccentOrange, AccentPink)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        stats.forEachIndexed { idx, s ->
            val ratio = (s.averageMileageKmPerL / bestKmpl).toFloat().coerceIn(0.1f, 1f)
            val barColor = palette[idx % palette.size]
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = s.stationName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (idx == 0) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = AccentGreen
                            ) {
                                Text(
                                    text = "BEST",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = FormatUtils.efficiency(s.averageMileageKmPerL, unit),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = barColor
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(ratio)
                            .clip(RoundedCornerShape(6.dp))
                            .background(barColor)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${s.cycleCount} cycle${if (s.cycleCount > 1) "s" else ""} • ${FormatUtils.distance(s.totalDistanceKm, unit, 0)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Avg ${FormatUtils.pricePerUnit(s.averagePricePerLiter, unit, currency, fuelType)} • ${FormatUtils.costPerDistance(s.averageCostPerKm, unit, currency)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
            color = Color.White.copy(alpha = 0.78f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White
        )
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val brand = LocalBrandPalette.current
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = if (brand.isAmoled) {
                Color(0xFF0E0E12)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(1.dp, accent.copy(alpha = if (brand.isDark) 0.42f else 0.25f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(accent.copy(alpha = if (brand.isDark) 0.12f else 0.06f))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = accent
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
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
