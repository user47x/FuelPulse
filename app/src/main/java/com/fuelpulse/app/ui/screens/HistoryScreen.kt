package com.fuelpulse.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fuelpulse.app.data.EfficiencyUnit
import com.fuelpulse.app.data.EntryMetrics
import com.fuelpulse.app.data.FillType
import com.fuelpulse.app.data.FuelEntry
import com.fuelpulse.app.ui.FormatUtils
import com.fuelpulse.app.ui.MainUiState
import com.fuelpulse.app.ui.components.AppIcons
import com.fuelpulse.app.ui.theme.AccentAmber
import com.fuelpulse.app.ui.theme.AccentGreen
import com.fuelpulse.app.ui.theme.AccentRed

private enum class HistoryFilter(val label: String) {
    ALL("All"),
    RESERVE("Reserve"),
    PARTIAL("Partial"),
    FULL("Full")
}

@Composable
fun HistoryScreen(
    state: MainUiState,
    onEditEntry: (FuelEntry) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onExportCsv: () -> Unit,
    contentPadding: PaddingValues = PaddingValues()
) {
    var filter by remember { mutableStateOf(HistoryFilter.ALL) }
    var pendingDelete by remember { mutableStateOf<FuelEntry?>(null) }

    val unit = state.settings.efficiencyUnit
    val currency = state.settings.currencySymbol
    val avgMileage = state.summary.averageMileageKmPerL

    val itemsToShow = state.entryMetrics
        .asReversed()
        .filter {
            when (filter) {
                HistoryFilter.ALL -> true
                HistoryFilter.RESERVE -> it.entry.fillType == FillType.RESERVE
                HistoryFilter.PARTIAL -> it.entry.fillType == FillType.PARTIAL
                HistoryFilter.FULL -> it.entry.fillType == FillType.FULL
            }
        }

    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete fill-up?") },
            text = {
                Text(
                    "Remove the fill-up at ${FormatUtils.distance(pendingDelete!!.odometerKm, unit, 0)} " +
                        "(${FormatUtils.money(pendingDelete!!.totalCost, currency)})? Mileage stats will recalculate."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteEntry(pendingDelete!!.id)
                    pendingDelete = null
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Fill-Up History",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${state.selectedVehicle?.name ?: "No vehicle"} • ${state.entryMetrics.size} logs",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onExportCsv,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Share,
                        contentDescription = "Export CSV",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.size(6.dp))
                    Text("CSV")
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(HistoryFilter.entries) { option ->
                    FilterChip(
                        selected = filter == option,
                        onClick = { filter = option },
                        label = { Text(option.label) }
                    )
                }
            }
        }

        if (itemsToShow.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = AppIcons.GasStation,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "No fill-ups match this filter",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Log a fill-up from the Add / Calc tab to build your history.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(itemsToShow, key = { it.entry.id }) { row ->
                HistoryEntryCard(
                    row = row,
                    avgMileageKmPerL = avgMileage,
                    unit = unit,
                    currency = currency,
                    onEdit = { onEditEntry(row.entry) },
                    onDelete = { pendingDelete = row.entry }
                )
            }
        }
    }
}

@Composable
private fun HistoryEntryCard(
    row: EntryMetrics,
    avgMileageKmPerL: Double?,
    unit: EfficiencyUnit,
    currency: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val e = row.entry
    val badgeInfo: Pair<String, Color> = when {
        row.mileageKmPerL != null -> {
            val color = when {
                avgMileageKmPerL == null -> MaterialTheme.colorScheme.primary
                row.mileageKmPerL >= avgMileageKmPerL * 0.99 -> AccentGreen
                row.mileageKmPerL >= avgMileageKmPerL * 0.90 -> AccentAmber
                else -> AccentRed
            }
            FormatUtils.efficiency(row.mileageKmPerL, unit) to color
        }
        row.isBaseline && e.fillType == FillType.RESERVE -> "Reserve base" to MaterialTheme.colorScheme.primary
        row.isBaseline && e.fillType == FillType.FULL -> "Full base" to MaterialTheme.colorScheme.secondary
        row.isAwaitingNextAnchor -> "Partial (pending)" to AccentAmber
        else -> "No span" to MaterialTheme.colorScheme.secondary
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = FormatUtils.date(e.timestampMillis),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = buildString {
                            append(FormatUtils.distance(e.odometerKm, unit, 0))
                            if (row.distanceKm != null) {
                                append("  (+${FormatUtils.distance(row.distanceKm, unit, 1)})")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = badgeInfo.second.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = badgeInfo.first,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = badgeInfo.second,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniStat("Quantity", FormatUtils.volume(e.quantityLiters, unit, e.fuelType))
                MiniStat("Price", FormatUtils.pricePerUnit(e.pricePerLiter, unit, currency, e.fuelType))
                MiniStat("Total", FormatUtils.money(e.totalCost, currency))
                MiniStat("Type", e.fillType.label)
            }

            if (row.costPerKm != null || row.cycleLiters != null) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Cost: ${FormatUtils.costPerDistance(row.costPerKm, unit, currency)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (row.cycleMethod == FillType.RESERVE && row.cycleLiters != null) {
                        Text(
                            text = "Used ${FormatUtils.volume(row.cycleLiters, unit, e.fuelType)}${if (row.includesPartialFills) " (+partial)" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else if (row.includesPartialFills) {
                        Text(
                            text = "Includes prior partial",
                            style = MaterialTheme.typography.labelSmall,
                            color = AccentAmber
                        )
                    } else {
                        Text(
                            text = "Est. range: ${FormatUtils.distance(row.estimatedRangeKm, unit, 0)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (e.station.isNotBlank() || e.notes.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                val meta = listOf(e.station, e.notes).filter { it.isNotBlank() }.joinToString(" • ")
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = AppIcons.Edit,
                        contentDescription = "Edit fill-up",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = AppIcons.Delete,
                        contentDescription = "Delete fill-up",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
