package com.fuelpulse.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.fuelpulse.app.MainActivity
import com.fuelpulse.app.R
import com.fuelpulse.app.data.AccentColor
import com.fuelpulse.app.data.FuelCalculator
import com.fuelpulse.app.data.FuelRepository
import com.fuelpulse.app.ui.FormatUtils

class FuelPulseWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, FuelPulseWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                for (id in ids) {
                    updateWidget(context, manager, id)
                }
            }
        }

        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val repo = FuelRepository(context)
            val settings = repo.settings.value
            val vehicles = repo.vehicles.value
            val selected = vehicles.firstOrNull { it.id == settings.selectedVehicleId }
                ?: vehicles.firstOrNull()
            val entries = if (selected != null) {
                repo.entries.value.filter { it.vehicleId == selected.id }
            } else emptyList()
            val metrics = if (selected != null) {
                FuelCalculator.computeEntryMetrics(entries, selected.tankCapacityLiters)
            } else emptyList()
            val summary = if (selected != null) {
                FuelCalculator.computeSummary(selected, metrics)
            } else null

            val warningAlert = FuelCalculator.computeDocumentAlerts(selected)
                .firstOrNull { it.isWarningWindow }

            val unit = settings.efficiencyUnit
            val currency = settings.currencySymbol
            val accent = settings.accentColor
            val bgRes = when (accent) {
                AccentColor.TEAL -> R.drawable.widget_bg_teal
                AccentColor.BLUE -> R.drawable.widget_bg_blue
                AccentColor.EMERALD -> R.drawable.widget_bg_emerald
                AccentColor.AMBER -> R.drawable.widget_bg_amber
                AccentColor.CRIMSON -> R.drawable.widget_bg_crimson
                AccentColor.VIOLET -> R.drawable.widget_bg_violet
            }

            val views = RemoteViews(context.packageName, R.layout.widget_overview).apply {
                setInt(R.id.widget_root, "setBackgroundResource", bgRes)
                setTextViewText(R.id.widget_vehicle_name, selected?.name ?: "ETHRA")
                setTextViewText(
                    R.id.widget_mileage_value,
                    FormatUtils.efficiencyValue(summary?.averageMileageKmPerL, unit)
                )
                setTextViewText(R.id.widget_mileage_unit, unit.label)
                setTextViewText(
                    R.id.widget_tank_range,
                    FormatUtils.distance(summary?.estimatedCurrentTankRangeKm, unit, 0)
                )
                setTextViewText(
                    R.id.widget_fuel_pct,
                    if ((summary?.currentFuelInTankLiters ?: 0.0) > 0.0) {
                        "${summary!!.currentFuelLevelPercent.toInt()}% tank"
                    } else "No fills"
                )
                setTextViewText(
                    R.id.widget_fuel_in_tank,
                    FormatUtils.volume(summary?.currentFuelInTankLiters, unit, selected?.fuelType)
                )
                setTextViewText(
                    R.id.widget_cost_per_km,
                    FormatUtils.costPerDistance(summary?.averageCostPerKm, unit, currency)
                )
                setTextViewText(
                    R.id.widget_full_range,
                    FormatUtils.distance(summary?.estimatedFullTankRangeKm, unit, 0)
                )

                // Document expiry countdown pill if within 31 days or expired
                if (warningAlert != null) {
                    val alertText = if (warningAlert.isExpired) {
                        "⚠ ${warningAlert.type.shortLabel} EXPIRED — tap to renew"
                    } else {
                        "⚠ ${warningAlert.type.shortLabel}: ${FuelCalculator.formatCountdown(warningAlert.millisRemaining)}"
                    }
                    setViewVisibility(R.id.widget_expiry_banner, View.VISIBLE)
                    setTextViewText(R.id.widget_expiry_banner, alertText)
                    setInt(
                        R.id.widget_expiry_banner,
                        "setBackgroundResource",
                        if (warningAlert.isUrgent) R.drawable.widget_expiry_bg_urgent else R.drawable.widget_expiry_bg_warn
                    )
                    val openDocsIntent = Intent(context, MainActivity::class.java).apply {
                        action = "com.fuelpulse.app.ACTION_OPEN_DOCS"
                        putExtra(MainActivity.EXTRA_OPEN_TAB, MainActivity.TAB_DOCS)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }
                    val docsPending = PendingIntent.getActivity(
                        context,
                        1,
                        openDocsIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    setOnClickPendingIntent(R.id.widget_expiry_banner, docsPending)
                } else {
                    setViewVisibility(R.id.widget_expiry_banner, View.GONE)
                }

                // Tapping anywhere else on widget opens straight to Add / Calc (Reserve mode)
                val openAddIntent = Intent(context, MainActivity::class.java).apply {
                    action = "com.fuelpulse.app.ACTION_OPEN_ADD_CALC"
                    putExtra(MainActivity.EXTRA_OPEN_TAB, MainActivity.TAB_CALC)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    0,
                    openAddIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
