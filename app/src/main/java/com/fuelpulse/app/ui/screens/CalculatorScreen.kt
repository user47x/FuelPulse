package com.fuelpulse.app.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fuelpulse.app.data.DocumentType
import com.fuelpulse.app.data.EfficiencyUnit
import com.fuelpulse.app.data.FillType
import com.fuelpulse.app.data.FuelCalculator
import com.fuelpulse.app.data.FuelEntry
import com.fuelpulse.app.data.FuelField
import com.fuelpulse.app.data.FuelType
import com.fuelpulse.app.data.LocationHelper
import com.fuelpulse.app.ui.FormatUtils
import com.fuelpulse.app.ui.MainUiState
import com.fuelpulse.app.ui.components.AppIcons
import com.fuelpulse.app.ui.theme.AccentAmber
import com.fuelpulse.app.ui.theme.AccentBlue
import com.fuelpulse.app.ui.theme.AccentGreen
import com.fuelpulse.app.ui.theme.AccentOrange
import com.fuelpulse.app.ui.theme.AccentRed
import kotlinx.coroutines.delay
import java.util.Calendar

enum class CalcMode(val label: String) {
    LOG("Log Fill"),
    QUICK("Quick"),
    RANGE("Range"),
    DOCS("Docs")
}

@Composable
fun CalculatorScreen(
    state: MainUiState,
    initialMode: CalcMode,
    onModeConsumed: () -> Unit,
    onSaveEntry: (
        odometerKm: Double,
        quantityLiters: Double,
        pricePerLiter: Double,
        totalCost: Double,
        fillType: FillType,
        fuelType: FuelType,
        station: String,
        notes: String,
        timestampMillis: Long
    ) -> Boolean,
    onUpdateDocumentExpiry: (DocumentType, Long?) -> Unit,
    onShowMessage: (String) -> Unit,
    onCancelEdit: () -> Unit,
    contentPadding: PaddingValues = PaddingValues()
) {
    var mode by remember { mutableStateOf(initialMode) }

    LaunchedEffect(initialMode) {
        mode = initialMode
        onModeConsumed()
    }

    LaunchedEffect(state.editingEntry?.id) {
        if (state.editingEntry != null) {
            mode = CalcMode.LOG
        }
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
                    text = when {
                        state.editingEntry != null && mode == CalcMode.LOG -> "Edit Fill-Up"
                        mode == CalcMode.DOCS -> "Vehicle Docs & Expiry"
                        else -> "Fuel Calculator"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = when (mode) {
                        CalcMode.DOCS -> "Insurance, PUC & RC validity dates with 1-month countdown alerts."
                        else -> "Enter any 2 of quantity, price, or total — we compute the rest."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 4-tab mode switcher
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CalcMode.entries.forEach { tab ->
                    val selected = mode == tab
                    Surface(
                        onClick = { mode = tab },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        when (mode) {
            CalcMode.LOG -> item {
                LogFillForm(
                    state = state,
                    editing = state.editingEntry,
                    onSaveEntry = onSaveEntry,
                    onShowMessage = onShowMessage,
                    onCancelEdit = onCancelEdit
                )
            }
            CalcMode.QUICK -> item {
                QuickCalcForm(state = state)
            }
            CalcMode.RANGE -> item {
                RangeAndTripForm(state = state)
            }
            CalcMode.DOCS -> item {
                VehicleDocsForm(
                    state = state,
                    onUpdateDocumentExpiry = onUpdateDocumentExpiry
                )
            }
        }
    }
}

@Composable
private fun LogFillForm(
    state: MainUiState,
    editing: FuelEntry?,
    onSaveEntry: (Double, Double, Double, Double, FillType, FuelType, String, String, Long) -> Boolean,
    onShowMessage: (String) -> Unit,
    onCancelEdit: () -> Unit
) {
    val context = LocalContext.current
    val vehicle = state.selectedVehicle
    val unit = state.settings.efficiencyUnit
    val currency = state.settings.currencySymbol
    val isCngMetric = vehicle?.fuelType == FuelType.CNG && !unit.isImperial
    val volLabel = FormatUtils.volumeUnitLabel(unit, vehicle?.fuelType)

    var timestamp by remember(editing?.id) {
        mutableLongStateOf(editing?.timestampMillis ?: System.currentTimeMillis())
    }
    var odoText by remember(editing?.id, unit) {
        mutableStateOf(
            editing?.let { FormatUtils.number(FuelCalculator.convertDistance(it.odometerKm, unit), 1) } ?: ""
        )
    }
    var qtyText by remember(editing?.id, unit) {
        mutableStateOf(
            editing?.let {
                val v = if (isCngMetric) it.quantityLiters else FuelCalculator.convertVolume(it.quantityLiters, unit)
                FormatUtils.number(v, 2)
            } ?: ""
        )
    }
    var priceText by remember(editing?.id, unit, vehicle?.id) {
        val defaultPrice = editing?.pricePerLiter ?: state.summary.latestPricePerLiter
        mutableStateOf(
            defaultPrice?.let {
                val v = if (isCngMetric) it else FuelCalculator.convertPricePerUnit(it, unit)
                FormatUtils.number(v, 2)
            } ?: ""
        )
    }
    var totalText by remember(editing?.id) {
        mutableStateOf(editing?.let { FormatUtils.number(it.totalCost, 2) } ?: "")
    }
    var lastEdited by remember { mutableStateOf<FuelField?>(null) }
    var fillType by remember(editing?.id) { mutableStateOf(editing?.fillType ?: FillType.RESERVE) }
    var fuelType by remember(editing?.id, vehicle?.id) {
        mutableStateOf(editing?.fuelType ?: vehicle?.fuelType ?: FuelType.PETROL)
    }
    var station by remember(editing?.id) { mutableStateOf(editing?.station ?: "") }
    var notes by remember(editing?.id) { mutableStateOf(editing?.notes ?: "") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLocating by remember { mutableStateOf(false) }
    var gpsStatus by remember { mutableStateOf<String?>(null) }

    fun triggerGpsLookup(showFeedback: Boolean) {
        isLocating = true
        gpsStatus = "Getting GPS location…"
        LocationHelper.fetchStationName(context) { name, err ->
            isLocating = false
            if (!name.isNullOrBlank()) {
                station = name
                gpsStatus = "Auto-filled from GPS"
                if (showFeedback) onShowMessage("Station filled from GPS")
            } else {
                gpsStatus = err
                if (showFeedback && err != null) onShowMessage(err)
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            triggerGpsLookup(showFeedback = true)
        } else {
            gpsStatus = "GPS permission denied — enter manually"
            onShowMessage("Location permission denied")
        }
    }

    // Automatically fill station from GPS if permission is already enabled and station is blank (new fill only)
    LaunchedEffect(editing?.id) {
        if (editing == null && station.isBlank() && LocationHelper.hasLocationPermission(context)) {
            triggerGpsLookup(showFeedback = false)
        }
    }

    val entriesExcludingSelf = state.entryMetrics.map { it.entry }.filter { it.id != editing?.id }
    val currentOdoDisplay = FormatUtils.parseDouble(odoText)
    val currentOdoKm = currentOdoDisplay?.let { FuelCalculator.distanceInputToKm(it, unit) }

    val previousEntry = entriesExcludingSelf
        .filter { currentOdoKm == null || it.odometerKm < currentOdoKm }
        .maxByOrNull { it.odometerKm }

    val matchingAnchor = when (fillType) {
        FillType.RESERVE -> entriesExcludingSelf
            .filter { it.fillType == FillType.RESERVE && (currentOdoKm == null || it.odometerKm < currentOdoKm) }
            .maxByOrNull { it.odometerKm }
        FillType.FULL -> entriesExcludingSelf
            .filter { it.fillType == FillType.FULL && (currentOdoKm == null || it.odometerKm < currentOdoKm) }
            .maxByOrNull { it.odometerKm }
        FillType.PARTIAL -> null
    }

    val partialsBetween = if (matchingAnchor != null && currentOdoKm != null) {
        entriesExcludingSelf.filter {
            it.fillType == FillType.PARTIAL &&
                it.odometerKm > matchingAnchor.odometerKm &&
                it.odometerKm < currentOdoKm
        }
    } else emptyList()

    fun applyAutoCalc(changed: FuelField, newQty: String, newPrice: String, newTotal: String) {
        val q = FormatUtils.parseDouble(newQty)
        val p = FormatUtils.parseDouble(newPrice)
        val t = FormatUtils.parseDouble(newTotal)
        when (changed) {
            FuelField.QUANTITY -> {
                if (q != null && p != null) {
                    totalText = FormatUtils.number(q * p, 2)
                } else if (q != null && t != null && q > 0.0) {
                    priceText = FormatUtils.number(t / q, 2)
                }
            }
            FuelField.PRICE -> {
                if (p != null && q != null) {
                    totalText = FormatUtils.number(q * p, 2)
                } else if (p != null && t != null && p > 0.0) {
                    qtyText = FormatUtils.number(t / p, 2)
                }
            }
            FuelField.TOTAL -> {
                if (t != null && p != null && p > 0.0) {
                    qtyText = FormatUtils.number(t / p, 2)
                } else if (t != null && q != null && q > 0.0) {
                    priceText = FormatUtils.number(t / q, 2)
                }
            }
        }
    }

    val resolvedDisplayTriple = FuelCalculator.resolveFuelNumbers(
        quantity = FormatUtils.parseDouble(qtyText),
        pricePerLiter = FormatUtils.parseDouble(priceText),
        totalCost = FormatUtils.parseDouble(totalText),
        lastEdited = lastEdited
    )

    val resolvedLiters = resolvedDisplayTriple?.let {
        if (fuelType == FuelType.CNG && !unit.isImperial) it.quantityLiters
        else FuelCalculator.volumeInputToLiters(it.quantityLiters, unit)
    }
    val resolvedPricePerLiter = resolvedDisplayTriple?.let {
        if (fuelType == FuelType.CNG && !unit.isImperial) it.pricePerLiter
        else FuelCalculator.priceInputToPerLiter(it.pricePerLiter, unit)
    }
    val resolvedTotal = resolvedDisplayTriple?.totalCost

    val previewCycleDistanceKm = if (matchingAnchor != null && currentOdoKm != null) {
        (currentOdoKm - matchingAnchor.odometerKm).takeIf { it > 0.0 }
    } else null
    val previewCycleLiters: Double? = when (fillType) {
        FillType.RESERVE -> matchingAnchor?.let { it.quantityLiters + partialsBetween.sumOf { p -> p.quantityLiters } }
        FillType.FULL -> resolvedLiters?.let { partialsBetween.sumOf { p -> p.quantityLiters } + it }
        FillType.PARTIAL -> null
    }
    val previewCycleCost: Double? = when (fillType) {
        FillType.RESERVE -> matchingAnchor?.let { it.totalCost + partialsBetween.sumOf { p -> p.totalCost } }
        FillType.FULL -> resolvedTotal?.let { partialsBetween.sumOf { p -> p.totalCost } + it }
        FillType.PARTIAL -> null
    }
    val previewMileage = if (previewCycleDistanceKm != null && previewCycleLiters != null && previewCycleLiters > 0.0) {
        previewCycleDistanceKm / previewCycleLiters
    } else null

    val previewNextTankLiters = if (vehicle != null && resolvedLiters != null) {
        when (fillType) {
            FillType.FULL -> vehicle.tankCapacityLiters
            FillType.RESERVE -> (vehicle.reserveLiters + resolvedLiters).coerceAtMost(vehicle.tankCapacityLiters)
            FillType.PARTIAL -> null
        }
    } else null

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = vehicle?.name ?: "No Vehicle",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedButton(
                        onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
                            DatePickerDialog(
                                context,
                                { _, year, month, day ->
                                    cal.set(year, month, day)
                                    timestamp = cal.timeInMillis
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(FormatUtils.date(timestamp), style = MaterialTheme.typography.labelMedium)
                    }
                }

                // Odometer input
                OutlinedTextField(
                    value = odoText,
                    onValueChange = {
                        odoText = it
                        errorMessage = null
                    },
                    label = { Text("Odometer Reading (${unit.distanceLabel})") },
                    supportingText = {
                        val delta = if (previousEntry != null && currentOdoKm != null) {
                            currentOdoKm - previousEntry.odometerKm
                        } else null
                        val text = when {
                            delta != null && delta > 0.0 ->
                                "+${FormatUtils.distance(delta, unit, 1)} since last fill (${FormatUtils.distance(previousEntry!!.odometerKm, unit, 0)})"
                            delta != null && delta <= 0.0 ->
                                "Warning: lower than or equal to previous reading (${FormatUtils.distance(previousEntry!!.odometerKm, unit, 0)})"
                            previousEntry != null ->
                                "Previous: ${FormatUtils.distance(previousEntry.odometerKm, unit, 0)}"
                            else -> "First fill-up sets the baseline reading"
                        }
                        Text(text)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Qty & Price row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = {
                            qtyText = it
                            lastEdited = FuelField.QUANTITY
                            errorMessage = null
                            applyAutoCalc(FuelField.QUANTITY, it, priceText, totalText)
                        },
                        label = { Text("Quantity ($volLabel)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = {
                            priceText = it
                            lastEdited = FuelField.PRICE
                            errorMessage = null
                            applyAutoCalc(FuelField.PRICE, qtyText, it, totalText)
                        },
                        label = { Text("Price ($currency/$volLabel)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Total cost field
                OutlinedTextField(
                    value = totalText,
                    onValueChange = {
                        totalText = it
                        lastEdited = FuelField.TOTAL
                        errorMessage = null
                        applyAutoCalc(FuelField.TOTAL, qtyText, priceText, it)
                    },
                    label = { Text("Total Fuel Cost ($currency)") },
                    supportingText = { Text("Auto-calculates when Quantity & Price are entered, or vice versa") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Colorful 3-Button Fill Type selector: Reserve | Partial | Full (always defaults to Reserve)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Fill-Up Type",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            FillType.RESERVE to AccentOrange,
                            FillType.PARTIAL to AccentBlue,
                            FillType.FULL to AccentGreen
                        ).forEach { (type, typeColor) ->
                            val selected = fillType == type
                            Surface(
                                onClick = { fillType = type },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) typeColor else typeColor.copy(alpha = 0.12f),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) typeColor else typeColor.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = type.label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (selected) Color.White else typeColor
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = when (fillType) {
                            FillType.RESERVE -> "Low-fuel / reserve light ON. Uses exact Reserve-to-Reserve mileage."
                            FillType.PARTIAL -> "Partial top-up between stops. Accumulated into next Reserve or Full fill."
                            FillType.FULL -> "Filled to full tank. Uses exact Full-to-Full mileage."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Fuel type selector
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FuelType.entries) { ft ->
                        FilterChip(
                            selected = fuelType == ft,
                            onClick = { fuelType = ft },
                            label = { Text(ft.displayName) }
                        )
                    }
                }

                // Station with GPS auto-fill button
                OutlinedTextField(
                    value = station,
                    onValueChange = {
                        station = it
                        gpsStatus = null
                    },
                    label = { Text("Station (optional)") },
                    supportingText = gpsStatus?.let { msg -> { Text(msg) } },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                if (LocationHelper.hasLocationPermission(context)) {
                                    triggerGpsLookup(showFeedback = true)
                                } else {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            },
                            enabled = !isLocating
                        ) {
                            if (isLocating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = AppIcons.LocationPin,
                                    contentDescription = "Auto-fill station from GPS",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Live preview card
        if (previewMileage != null && previewCycleDistanceKm != null && previewCycleCost != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (fillType == FillType.RESERVE) {
                            "Live Preview (Reserve-to-Reserve)"
                        } else {
                            "Live Preview (Full-to-Full)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        PreviewCol("Mileage", FormatUtils.efficiency(previewMileage, unit))
                        PreviewCol("Distance", FormatUtils.distance(previewCycleDistanceKm, unit, 1))
                        PreviewCol("Cost/${unit.distanceLabel}", FormatUtils.costPerDistance(previewCycleCost / previewCycleDistanceKm, unit, currency))
                    }
                    if (previewNextTankLiters != null) {
                        Text(
                            text = "Tank range after fill: ${FormatUtils.distance(previewMileage * previewNextTankLiters, unit, 0)}" +
                                " (${FormatUtils.volume(previewNextTankLiters, unit, fuelType)} in tank)" +
                                if (partialsBetween.isNotEmpty()) " • incl. ${partialsBetween.size} partial" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (editing != null) {
                OutlinedButton(
                    onClick = onCancelEdit,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
            }
            Button(
                onClick = {
                    val odo = currentOdoKm
                    val liters = resolvedLiters
                    val price = resolvedPricePerLiter
                    val total = resolvedTotal
                    when {
                        vehicle == null -> errorMessage = "Add a vehicle first in the Vehicles tab."
                        odo == null || odo < 0.0 -> errorMessage = "Enter a valid odometer reading."
                        liters == null || liters <= 0.0 || price == null || total == null ->
                            errorMessage = "Enter at least 2 positive values among Quantity, Price, and Total."
                        else -> {
                            val ok = onSaveEntry(
                                odo, liters, price, total, fillType, fuelType, station, notes, timestamp
                            )
                            if (ok && editing == null) {
                                odoText = ""
                                qtyText = ""
                                totalText = ""
                                notes = ""
                                fillType = FillType.RESERVE
                                errorMessage = null
                            }
                        }
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = AppIcons.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(if (editing != null) "Update Fill-Up" else "Save Fill-Up")
            }
        }
    }
}

@Composable
private fun VehicleDocsForm(
    state: MainUiState,
    onUpdateDocumentExpiry: (DocumentType, Long?) -> Unit
) {
    val context = LocalContext.current
    val vehicle = state.selectedVehicle
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val alertsByType = remember(vehicle, nowMillis) {
        FuelCalculator.computeDocumentAlerts(vehicle, nowMillis).associateBy { it.type }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (vehicle == null) {
            Text("Add a vehicle first in the Vehicles tab.", style = MaterialTheme.typography.bodyMedium)
            return
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = AppIcons.Calendar,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Tracking expiry dates for ${vehicle.name}. Overview & Widget automatically start a live countdown when 31 days or less remain.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        DocumentType.entries.forEach { docType ->
            val accent = Color(docType.accentHex)
            val savedMillis = when (docType) {
                DocumentType.INSURANCE -> vehicle.insuranceExpiryMillis
                DocumentType.PUC -> vehicle.pucExpiryMillis
                DocumentType.RC -> vehicle.rcExpiryMillis
            }
            val alert = alertsByType[docType]

            val statusColor = when {
                alert == null -> MaterialTheme.colorScheme.onSurfaceVariant
                alert.isExpired || alert.isUrgent -> AccentRed
                alert.isWarningWindow -> AccentOrange
                else -> AccentGreen
            }
            val statusText = when {
                alert == null -> "Not set"
                alert.isExpired -> "EXPIRED"
                alert.isWarningWindow -> FuelCalculator.formatCountdown(alert.millisRemaining)
                else -> "${alert.daysRemaining} days left"
            }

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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                            Column {
                                Text(
                                    text = docType.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = savedMillis?.let { "Valid till ${FormatUtils.date(it)}" }
                                        ?: "Tap Set / Renew Date below",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = statusColor.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val cal = Calendar.getInstance().apply {
                                    timeInMillis = savedMillis ?: System.currentTimeMillis()
                                }
                                DatePickerDialog(
                                    context,
                                    { _, year, month, day ->
                                        cal.set(year, month, day, 23, 59, 59)
                                        cal.set(Calendar.MILLISECOND, 0)
                                        onUpdateDocumentExpiry(docType, cal.timeInMillis)
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (savedMillis != null) "Update / Renew Date" else "Set Expiry Date")
                        }
                        if (savedMillis != null) {
                            TextButton(onClick = { onUpdateDocumentExpiry(docType, null) }) {
                                Text("Clear", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickCalcForm(state: MainUiState) {
    val vehicle = state.selectedVehicle
    val unit = state.settings.efficiencyUnit
    val currency = state.settings.currencySymbol
    val volLabel = FormatUtils.volumeUnitLabel(unit, vehicle?.fuelType)

    var prevOdoText by remember { mutableStateOf("10000") }
    var currOdoText by remember { mutableStateOf("10450") }
    var qtyText by remember { mutableStateOf("25") }
    var priceText by remember(state.summary.latestPricePerLiter) {
        mutableStateOf(
            state.summary.latestPricePerLiter?.let {
                FormatUtils.number(FuelCalculator.convertPricePerUnit(it, unit), 2)
            } ?: "104.00"
        )
    }
    var totalText by remember { mutableStateOf("") }
    var tankText by remember(vehicle?.id, unit) {
        mutableStateOf(
            FormatUtils.number(
                FuelCalculator.convertVolume(vehicle?.tankCapacityLiters ?: 40.0, unit), 1
            )
        )
    }
    var reserveText by remember(vehicle?.id, unit) {
        mutableStateOf(
            FormatUtils.number(
                FuelCalculator.convertVolume(vehicle?.reserveLiters ?: 5.0, unit), 1
            )
        )
    }

    LaunchedEffect(Unit) {
        val q = FormatUtils.parseDouble(qtyText)
        val p = FormatUtils.parseDouble(priceText)
        if (q != null && p != null && totalText.isBlank()) {
            totalText = FormatUtils.number(q * p, 2)
        }
    }

    fun syncQuick(changed: FuelField, nq: String, np: String, nt: String) {
        val q = FormatUtils.parseDouble(nq)
        val p = FormatUtils.parseDouble(np)
        val t = FormatUtils.parseDouble(nt)
        when (changed) {
            FuelField.QUANTITY -> {
                if (q != null && p != null) totalText = FormatUtils.number(q * p, 2)
                else if (q != null && t != null && q > 0) priceText = FormatUtils.number(t / q, 2)
            }
            FuelField.PRICE -> {
                if (p != null && q != null) totalText = FormatUtils.number(q * p, 2)
                else if (p != null && t != null && p > 0) qtyText = FormatUtils.number(t / p, 2)
            }
            FuelField.TOTAL -> {
                if (t != null && p != null && p > 0) qtyText = FormatUtils.number(t / p, 2)
                else if (t != null && q != null && q > 0) priceText = FormatUtils.number(t / q, 2)
            }
        }
    }

    val prevKm = FormatUtils.parseDouble(prevOdoText)?.let { FuelCalculator.distanceInputToKm(it, unit) }
    val currKm = FormatUtils.parseDouble(currOdoText)?.let { FuelCalculator.distanceInputToKm(it, unit) }
    val triple = FuelCalculator.resolveFuelNumbers(
        FormatUtils.parseDouble(qtyText),
        FormatUtils.parseDouble(priceText),
        FormatUtils.parseDouble(totalText)
    )
    val tankL = FormatUtils.parseDouble(tankText)?.let { FuelCalculator.volumeInputToLiters(it, unit) } ?: 40.0
    val reserveL = FormatUtils.parseDouble(reserveText)?.let { FuelCalculator.volumeInputToLiters(it, unit) } ?: 5.0

    val result = if (prevKm != null && currKm != null && triple != null) {
        FuelCalculator.computeQuickStats(
            previousOdometerKm = prevKm,
            currentOdometerKm = currKm,
            quantityLiters = FuelCalculator.volumeInputToLiters(triple.quantityLiters, unit),
            pricePerLiter = FuelCalculator.priceInputToPerLiter(triple.pricePerLiter, unit),
            tankCapacityLiters = tankL,
            reserveLiters = reserveL,
            fuelType = vehicle?.fuelType ?: FuelType.PETROL
        )
    } else null

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                    text = "Instant One-Off Calculator",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = prevOdoText,
                        onValueChange = { prevOdoText = it },
                        label = { Text("Prev Odo (${unit.distanceLabel})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = currOdoText,
                        onValueChange = { currOdoText = it },
                        label = { Text("Curr Odo (${unit.distanceLabel})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = {
                            qtyText = it
                            syncQuick(FuelField.QUANTITY, it, priceText, totalText)
                        },
                        label = { Text("Fuel ($volLabel)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = {
                            priceText = it
                            syncQuick(FuelField.PRICE, qtyText, it, totalText)
                        },
                        label = { Text("Price ($currency/$volLabel)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = totalText,
                    onValueChange = {
                        totalText = it
                        syncQuick(FuelField.TOTAL, qtyText, priceText, it)
                    },
                    label = { Text("Total Amount ($currency)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = tankText,
                        onValueChange = { tankText = it },
                        label = { Text("Tank Capacity ($volLabel)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = reserveText,
                        onValueChange = { reserveText = it },
                        label = { Text("Reserve ($volLabel)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (result != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Calculated Specifications",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Mileage", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text(
                                FormatUtils.efficiency(result.mileageKmPerL, unit),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Full-Tank Range", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text(
                                FormatUtils.distance(result.fullTankRangeKm, unit, 0),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f))
                    SummaryRow("Distance Driven", FormatUtils.distance(result.distanceKm, unit, 1))
                    SummaryRow("Fuel Used", FormatUtils.volume(result.quantityLiters, unit, vehicle?.fuelType))
                    SummaryRow("Fuel Cost", FormatUtils.money(result.totalCost, currency))
                    SummaryRow("Cost per ${unit.distanceLabel}", FormatUtils.costPerDistance(result.costPerKm, unit, currency))
                    SummaryRow("Cost per 100 ${unit.distanceLabel}", FormatUtils.money(FuelCalculator.convertCostPerDistance(result.costPer100Km, unit), currency))
                    SummaryRow("L/100 km", "${FormatUtils.number(result.consumptionLPer100Km, 2)} L/100km")
                    SummaryRow("MPG (US) / (UK)", "${FormatUtils.number(FuelCalculator.convertEfficiency(result.mileageKmPerL, EfficiencyUnit.MPG_US), 1)} / ${FormatUtils.number(FuelCalculator.convertEfficiency(result.mileageKmPerL, EfficiencyUnit.MPG_UK), 1)}")
                    SummaryRow("Safe Range (excl. reserve)", FormatUtils.distance(result.safeRangeBeforeReserveKm, unit, 0))
                    SummaryRow("Reserve Range", FormatUtils.distance(result.reserveRangeKm, unit, 0))
                    SummaryRow("Cost to Fill Full Tank", FormatUtils.money(result.fullTankCost, currency))
                    SummaryRow("Est. CO₂ Emitted", "${FormatUtils.number(result.co2Kg, 1)} kg")
                }
            }
        } else {
            Text(
                text = "Enter a current odometer reading greater than the previous reading and valid fuel values.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun RangeAndTripForm(state: MainUiState) {
    val vehicle = state.selectedVehicle
    val unit = state.settings.efficiencyUnit
    val currency = state.settings.currencySymbol
    val tankCapL = vehicle?.tankCapacityLiters ?: 40.0
    val reserveL = vehicle?.reserveLiters ?: 5.0
    val defaultMileage = state.summary.averageMileageKmPerL ?: 16.0
    val defaultPrice = state.summary.latestPricePerLiter ?: 104.0
    val initialFraction = if (state.summary.currentFuelLevelPercent > 0.0) {
        (state.summary.currentFuelLevelPercent / 100.0).toFloat().coerceIn(0f, 1f)
    } else 0.5f

    var mileageText by remember(vehicle?.id, defaultMileage, unit) {
        mutableStateOf(FormatUtils.number(FuelCalculator.convertEfficiency(defaultMileage, unit), 2))
    }
    var priceText by remember(vehicle?.id, defaultPrice, unit) {
        mutableStateOf(FormatUtils.number(FuelCalculator.convertPricePerUnit(defaultPrice, unit), 2))
    }
    var fuelSliderFraction by remember(vehicle?.id, initialFraction) { mutableStateOf(initialFraction) }
    var tripDistText by remember { mutableStateOf("250") }
    var passengers by remember { mutableIntStateOf(1) }

    val activeMileageKmPerL = FormatUtils.parseDouble(mileageText)?.let { input ->
        when (unit) {
            EfficiencyUnit.KM_PER_L -> input
            EfficiencyUnit.L_PER_100KM -> if (input > 0.0) 100.0 / input else 0.0
            EfficiencyUnit.MPG_US -> input / FuelCalculator.KMPL_TO_MPG_US
            EfficiencyUnit.MPG_UK -> input / FuelCalculator.KMPL_TO_MPG_UK
        }
    } ?: defaultMileage

    val activePricePerLiter = FormatUtils.parseDouble(priceText)?.let {
        FuelCalculator.priceInputToPerLiter(it, unit)
    } ?: defaultPrice

    val remaining = FuelCalculator.computeRemainingRange(
        mileageKmPerL = activeMileageKmPerL,
        fuelRemainingLiters = tankCapL * fuelSliderFraction,
        tankCapacityLiters = tankCapL,
        reserveLiters = reserveL,
        pricePerLiter = activePricePerLiter
    )

    val tripDistKm = FormatUtils.parseDouble(tripDistText)?.let {
        FuelCalculator.distanceInputToKm(it, unit)
    }
    val trip = tripDistKm?.let {
        FuelCalculator.computeTripEstimate(
            tripDistanceKm = it,
            mileageKmPerL = activeMileageKmPerL,
            pricePerLiter = activePricePerLiter,
            tankCapacityLiters = tankCapL,
            passengers = passengers,
            fuelType = vehicle?.fuelType ?: FuelType.PETROL
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
                    text = "Assumptions (${vehicle?.name ?: "Custom"})",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = mileageText,
                        onValueChange = { mileageText = it },
                        label = { Text("Mileage (${unit.label})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("Price ($currency/${FormatUtils.volumeUnitLabel(unit, vehicle?.fuelType)})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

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
                    Text("Tank Range Estimator", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${(fuelSliderFraction * 100).toInt()}% tank",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (remaining?.isInReserve == true) AccentAmber else MaterialTheme.colorScheme.primary
                    )
                }

                Slider(
                    value = fuelSliderFraction,
                    onValueChange = { fuelSliderFraction = it },
                    valueRange = 0f..1f
                )

                if (remaining != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Est. Tank Range", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = FormatUtils.distance(remaining.estimatedRemainingKm, unit, 0),
                                style = MaterialTheme.typography.headlineSmall,
                                color = if (remaining.isInReserve) AccentAmber else AccentGreen
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Cost to Fill Up", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = FormatUtils.money(remaining.costToFillUp, currency, 0),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SummaryRow("Fuel Left in Tank", FormatUtils.volume(remaining.fuelRemainingLiters, unit, vehicle?.fuelType))
                    SummaryRow(
                        if (remaining.isInReserve) "Status" else "Distance Before Reserve",
                        if (remaining.isInReserve) "ON RESERVE — refuel soon"
                        else FormatUtils.distance(remaining.distanceToReserveKm, unit, 0)
                    )
                    SummaryRow("Fuel Needed to Full", FormatUtils.volume(remaining.litersToFillUp, unit, vehicle?.fuelType))
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Trip Fuel Cost & Split", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = tripDistText,
                    onValueChange = { tripDistText = it },
                    label = { Text("Trip Distance (${unit.distanceLabel})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Split Between People", style = MaterialTheme.typography.bodyMedium)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { if (passengers > 1) passengers-- },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp)
                        ) { Text("-") }
                        Text("$passengers", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(
                            onClick = { if (passengers < 20) passengers++ },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp)
                        ) { Text("+") }
                    }
                }

                if (trip != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SummaryRow("Fuel Required", FormatUtils.volume(trip.fuelRequiredLiters, unit, vehicle?.fuelType))
                    SummaryRow("Total Trip Cost", FormatUtils.money(trip.totalFuelCost, currency))
                    SummaryRow("Cost per Person", FormatUtils.money(trip.costPerPerson, currency))
                    SummaryRow("Cost per ${unit.distanceLabel}", FormatUtils.costPerDistance(trip.costPerKm, unit, currency))
                    SummaryRow(
                        "Tanks Needed / Refuel Stops",
                        "${FormatUtils.number(trip.tanksRequired, 2)} tanks (${trip.refuelingStops} stops)"
                    )
                    SummaryRow("Est. Trip CO₂", "${FormatUtils.number(trip.co2Kg, 1)} kg")
                }
            }
        }
    }
}

@Composable
private fun PreviewCol(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}
