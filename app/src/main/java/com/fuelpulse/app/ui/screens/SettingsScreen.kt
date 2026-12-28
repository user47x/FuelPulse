package com.fuelpulse.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fuelpulse.app.data.AccentColor
import com.fuelpulse.app.data.EfficiencyUnit
import com.fuelpulse.app.data.FuelType
import com.fuelpulse.app.data.ThemeMode
import com.fuelpulse.app.data.Vehicle
import com.fuelpulse.app.ui.FormatUtils
import com.fuelpulse.app.ui.MainUiState
import com.fuelpulse.app.ui.components.AppIcons

@Composable
fun SettingsScreen(
    state: MainUiState,
    onSelectVehicle: (Long) -> Unit,
    onAddVehicle: (String, FuelType, Double, Double, Double) -> Unit,
    onUpdateVehicle: (Vehicle) -> Unit,
    onDeleteVehicle: (Long) -> Unit,
    onSetEfficiencyUnit: (EfficiencyUnit) -> Unit,
    onSetCurrency: (String) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAccentColor: (AccentColor) -> Unit,
    onLoadDemoData: () -> Unit,
    onClearAllData: () -> Unit,
    onExportCsv: () -> Unit,
    contentPadding: PaddingValues = PaddingValues()
) {
    var showVehicleDialog by remember { mutableStateOf(false) }
    var editingVehicle by remember { mutableStateOf<Vehicle?>(null) }
    var deletingVehicle by remember { mutableStateOf<Vehicle?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    val currencies = listOf("₹", "$", "€", "£", "AED", "MYR")

    if (showVehicleDialog || editingVehicle != null) {
        VehicleEditorDialog(
            initial = editingVehicle,
            onDismiss = {
                showVehicleDialog = false
                editingVehicle = null
            },
            onSave = { name, fuelType, tankCap, reserve, initOdo ->
                if (editingVehicle != null) {
                    onUpdateVehicle(
                        editingVehicle!!.copy(
                            name = name,
                            fuelType = fuelType,
                            tankCapacityLiters = tankCap,
                            reserveLiters = reserve,
                            initialOdometerKm = initOdo
                        )
                    )
                } else {
                    onAddVehicle(name, fuelType, tankCap, reserve, initOdo)
                }
                showVehicleDialog = false
                editingVehicle = null
            }
        )
    }

    if (deletingVehicle != null) {
        AlertDialog(
            onDismissRequest = { deletingVehicle = null },
            title = { Text("Delete vehicle?") },
            text = {
                Text("Delete \"${deletingVehicle!!.name}\" and all of its logged fill-ups? This cannot be undone.")
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteVehicle(deletingVehicle!!.id)
                    deletingVehicle = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deletingVehicle = null }) { Text("Cancel") }
            }
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear all data?") },
            text = { Text("Removes all vehicles and fill-up history and resets to a blank vehicle.") },
            confirmButton = {
                TextButton(onClick = {
                    onClearAllData()
                    confirmClear = false
                }) { Text("Clear All", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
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
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Vehicles & Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Manage tank specs, AMOLED theme, accents & widget",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Vehicles Card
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("My Vehicles", style = MaterialTheme.typography.titleMedium)
                        Button(
                            onClick = { showVehicleDialog = true },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(AppIcons.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Add")
                        }
                    }

                    state.vehicles.forEach { v ->
                        val isSelected = v.id == state.selectedVehicle?.id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            onClick = { onSelectVehicle(v.id) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = v.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${v.fuelType.displayName} • Tank ${FormatUtils.number(v.tankCapacityLiters, 1)} ${v.fuelType.unitLabel} • Reserve ${FormatUtils.number(v.reserveLiters, 1)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row {
                                    IconButton(onClick = { editingVehicle = v }, modifier = Modifier.size(34.dp)) {
                                        Icon(AppIcons.Edit, contentDescription = "Edit vehicle", modifier = Modifier.size(18.dp))
                                    }
                                    if (state.vehicles.size > 1) {
                                        IconButton(onClick = { deletingVehicle = v }, modifier = Modifier.size(34.dp)) {
                                            Icon(
                                                AppIcons.Delete,
                                                contentDescription = "Delete vehicle",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Appearance: Theme (incl. AMOLED) & Accent Colour
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Appearance", style = MaterialTheme.typography.titleMedium)

                    Text("Theme Mode", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ThemeMode.entries) { mode ->
                            FilterChip(
                                selected = state.settings.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(mode.label) }
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Accent Colour", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            state.settings.accentColor.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AccentColor.entries.forEach { accent ->
                            val selected = state.settings.accentColor == accent
                            val swatch = Color(accent.lightPrimary)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .then(
                                        if (selected) {
                                            Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        } else {
                                            Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                        }
                                    )
                                    .clickable { onSetAccentColor(accent) }
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = AppIcons.Check,
                                        contentDescription = accent.label,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Units & Currency Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Units & Currency", style = MaterialTheme.typography.titleMedium)

                    Text("Mileage Unit", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(EfficiencyUnit.entries) { unit ->
                            FilterChip(
                                selected = state.settings.efficiencyUnit == unit,
                                onClick = { onSetEfficiencyUnit(unit) },
                                label = { Text(unit.label) }
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text("Currency", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(currencies) { symbol ->
                            FilterChip(
                                selected = state.settings.currencySymbol == symbol,
                                onClick = { onSetCurrency(symbol) },
                                label = { Text(symbol) }
                            )
                        }
                    }
                }
            }
        }

        // Home Screen Widget tip card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Home Screen Widget",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        "Long-press your Android home screen → Widgets → FuelPulse Overview. Tap the widget anytime to jump straight into Add / Calc (Reserve mode).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Data Tools Card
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
                    Text("Data & Backup", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(
                        onClick = onExportCsv,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(AppIcons.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Export Current Vehicle Log (CSV)")
                    }
                    OutlinedButton(
                        onClick = onLoadDemoData,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Load Sample Vehicles & Fill-Ups")
                    }
                    TextButton(
                        onClick = { confirmClear = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Clear All Data", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "FuelPulse v1.1.0 • Offline-first local SQLite storage",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Supports exact Reserve-to-Reserve and Full-to-Full cycles, accumulating partial fills automatically.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun VehicleEditorDialog(
    initial: Vehicle?,
    onDismiss: () -> Unit,
    onSave: (String, FuelType, Double, Double, Double) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var fuelType by remember { mutableStateOf(initial?.fuelType ?: FuelType.PETROL) }
    var tankCap by remember { mutableStateOf(initial?.tankCapacityLiters?.let { FormatUtils.number(it, 1) } ?: "40.0") }
    var reserve by remember { mutableStateOf(initial?.reserveLiters?.let { FormatUtils.number(it, 1) } ?: "5.0") }
    var initOdo by remember { mutableStateOf(initial?.initialOdometerKm?.let { FormatUtils.number(it, 0) } ?: "0") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial != null) "Edit Vehicle" else "Add Vehicle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Vehicle Name") },
                    placeholder = { Text("e.g. Swift, Activa, Creta") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FuelType.entries) { ft ->
                        FilterChip(
                            selected = fuelType == ft,
                            onClick = { fuelType = ft },
                            label = { Text(ft.displayName) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = tankCap,
                        onValueChange = { tankCap = it },
                        label = { Text("Tank (${fuelType.unitLabel})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = reserve,
                        onValueChange = { reserve = it },
                        label = { Text("Reserve (${fuelType.unitLabel})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = initOdo,
                    onValueChange = { initOdo = it },
                    label = { Text("Current Odometer (km)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val cap = FormatUtils.parseDouble(tankCap)
                val res = FormatUtils.parseDouble(reserve) ?: 0.0
                val odo = FormatUtils.parseDouble(initOdo) ?: 0.0
                when {
                    name.isBlank() -> error = "Enter a vehicle name"
                    cap == null || cap <= 0.0 -> error = "Enter a valid tank capacity"
                    res < 0.0 || res >= cap -> error = "Reserve must be less than tank capacity"
                    else -> onSave(name.trim(), fuelType, cap, res, odo.coerceAtLeast(0.0))
                }
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
