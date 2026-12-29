package com.fuelpulse.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fuelpulse.app.ui.MainViewModel
import com.fuelpulse.app.ui.components.AppIcons
import com.fuelpulse.app.ui.screens.CalcMode
import com.fuelpulse.app.ui.screens.CalculatorScreen
import com.fuelpulse.app.ui.screens.DashboardScreen
import com.fuelpulse.app.ui.screens.HistoryScreen
import com.fuelpulse.app.ui.screens.SettingsScreen
import com.fuelpulse.app.ui.theme.FuelPulseTheme

private enum class AppTab(val label: String, val icon: ImageVector) {
    HOME("Overview", AppIcons.Home),
    CALC("Add / Calc", AppIcons.Calculator),
    HISTORY("History", AppIcons.History),
    SETTINGS("Vehicles", AppIcons.Car)
}

class MainActivity : ComponentActivity() {
    private var openCalcTrigger by mutableIntStateOf(0)
    private var openDocsTrigger by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleDeepLink(intent)
        setContent {
            val vm: MainViewModel = viewModel()
            val state by vm.uiState.collectAsState()

            FuelPulseTheme(
                themeMode = state.settings.themeMode,
                accentColor = state.settings.accentColor
            ) {
                FuelPulseApp(
                    vm = vm,
                    state = state,
                    openCalcTrigger = openCalcTrigger,
                    openDocsTrigger = openDocsTrigger
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLink(intent)
    }

    private fun handleDeepLink(intent: Intent?) {
        when (intent?.getStringExtra(EXTRA_OPEN_TAB)) {
            TAB_CALC -> openCalcTrigger++
            TAB_DOCS -> openDocsTrigger++
        }
    }

    companion object {
        const val EXTRA_OPEN_TAB = "com.fuelpulse.app.OPEN_TAB"
        const val TAB_CALC = "CALC"
        const val TAB_DOCS = "DOCS"
    }
}

@Composable
private fun FuelPulseApp(
    vm: MainViewModel,
    state: com.fuelpulse.app.ui.MainUiState,
    openCalcTrigger: Int,
    openDocsTrigger: Int
) {
    var activeTab by remember { mutableStateOf(AppTab.HOME) }
    var requestedCalcMode by remember { mutableStateOf(CalcMode.LOG) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(openCalcTrigger) {
        if (openCalcTrigger > 0) {
            vm.clearEditingEntry()
            requestedCalcMode = CalcMode.LOG
            activeTab = AppTab.CALC
        }
    }

    LaunchedEffect(openDocsTrigger) {
        if (openDocsTrigger > 0) {
            vm.clearEditingEntry()
            requestedCalcMode = CalcMode.DOCS
            activeTab = AppTab.CALC
        }
    }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.consumeToast()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (activeTab == AppTab.HOME || activeTab == AppTab.HISTORY) {
                FloatingActionButton(
                    onClick = {
                        vm.clearEditingEntry()
                        requestedCalcMode = CalcMode.LOG
                        activeTab = AppTab.CALC
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(AppIcons.Add, contentDescription = "Log Fill-Up")
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                AppTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = activeTab == tab,
                        onClick = {
                            if (tab != AppTab.CALC && state.editingEntry != null) {
                                vm.clearEditingEntry()
                            }
                            activeTab = tab
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Crossfade(targetState = activeTab, label = "tabCrossfade") { tab ->
            when (tab) {
                AppTab.HOME -> DashboardScreen(
                    state = state,
                    onSelectVehicle = vm::selectVehicle,
                    onOpenQuickLog = {
                        vm.clearEditingEntry()
                        requestedCalcMode = CalcMode.LOG
                        activeTab = AppTab.CALC
                    },
                    onOpenRangeCalc = {
                        requestedCalcMode = CalcMode.RANGE
                        activeTab = AppTab.CALC
                    },
                    onOpenDocs = {
                        vm.clearEditingEntry()
                        requestedCalcMode = CalcMode.DOCS
                        activeTab = AppTab.CALC
                    },
                    contentPadding = innerPadding
                )
                AppTab.CALC -> CalculatorScreen(
                    state = state,
                    initialMode = requestedCalcMode,
                    onModeConsumed = { requestedCalcMode = CalcMode.LOG },
                    onSaveEntry = { odo, qty, price, total, fillType, fuelType, station, notes, ts ->
                        val ok = vm.saveEntry(odo, qty, price, total, fillType, fuelType, station, notes, ts)
                        if (ok) activeTab = AppTab.HOME
                        ok
                    },
                    onUpdateDocumentExpiry = vm::updateDocumentExpiry,
                    onShowMessage = vm::showMessage,
                    onCancelEdit = {
                        vm.clearEditingEntry()
                        activeTab = AppTab.HISTORY
                    },
                    contentPadding = innerPadding
                )
                AppTab.HISTORY -> HistoryScreen(
                    state = state,
                    onEditEntry = { entry ->
                        vm.startEditingEntry(entry)
                        requestedCalcMode = CalcMode.LOG
                        activeTab = AppTab.CALC
                    },
                    onDeleteEntry = vm::deleteEntry,
                    onExportCsv = vm::exportCsv,
                    contentPadding = innerPadding
                )
                AppTab.SETTINGS -> SettingsScreen(
                    state = state,
                    onSelectVehicle = vm::selectVehicle,
                    onAddVehicle = vm::addVehicle,
                    onUpdateVehicle = vm::updateVehicle,
                    onDeleteVehicle = vm::deleteVehicle,
                    onSetEfficiencyUnit = vm::setEfficiencyUnit,
                    onSetCurrency = vm::setCurrencySymbol,
                    onSetThemeMode = vm::setThemeMode,
                    onSetAccentColor = vm::setAccentColor,
                    onLoadDemoData = vm::loadDemoData,
                    onClearAllData = vm::clearAllData,
                    onExportCsv = vm::exportCsv,
                    contentPadding = innerPadding
                )
            }
        }
    }
}
