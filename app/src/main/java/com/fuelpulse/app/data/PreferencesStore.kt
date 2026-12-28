package com.fuelpulse.app.data

import android.content.Context

class PreferencesStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): AppSettings = AppSettings(
        selectedVehicleId = prefs.getLong(KEY_SELECTED_VEHICLE, -1L),
        efficiencyUnit = EfficiencyUnit.fromName(prefs.getString(KEY_EFFICIENCY_UNIT, EfficiencyUnit.KM_PER_L.name)),
        currencySymbol = prefs.getString(KEY_CURRENCY_SYMBOL, "₹") ?: "₹",
        themeMode = ThemeMode.fromName(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)),
        accentColor = AccentColor.fromName(prefs.getString(KEY_ACCENT_COLOR, AccentColor.TEAL.name))
    )

    fun save(settings: AppSettings) {
        prefs.edit()
            .putLong(KEY_SELECTED_VEHICLE, settings.selectedVehicleId)
            .putString(KEY_EFFICIENCY_UNIT, settings.efficiencyUnit.name)
            .putString(KEY_CURRENCY_SYMBOL, settings.currencySymbol)
            .putString(KEY_THEME_MODE, settings.themeMode.name)
            .putString(KEY_ACCENT_COLOR, settings.accentColor.name)
            .apply()
    }

    fun isFirstLaunch(): Boolean = prefs.getBoolean(KEY_FIRST_LAUNCH, true)

    fun markFirstLaunchDone() {
        prefs.edit().putBoolean(KEY_FIRST_LAUNCH, false).apply()
    }

    companion object {
        private const val PREFS_NAME = "fuelpulse_settings"
        private const val KEY_SELECTED_VEHICLE = "selected_vehicle_id"
        private const val KEY_EFFICIENCY_UNIT = "efficiency_unit"
        private const val KEY_CURRENCY_SYMBOL = "currency_symbol"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_ACCENT_COLOR = "accent_color"
        private const val KEY_FIRST_LAUNCH = "first_launch"
    }
}
