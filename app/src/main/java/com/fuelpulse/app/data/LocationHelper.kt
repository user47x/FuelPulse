package com.fuelpulse.app.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import java.util.Locale
import java.util.concurrent.Executors

object LocationHelper {
    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun fetchStationName(
        context: Context,
        onResult: (stationName: String?, error: String?) -> Unit
    ) {
        if (!hasLocationPermission(context)) {
            onResult(null, "Location permission not granted")
            return
        }
        val appContext = context.applicationContext
        val lm = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (lm == null) {
            onResult(null, "Location service unavailable")
            return
        }

        // First pick best recent last-known fix (< 10 min old) for instant autofill
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        val bestLast = providers.mapNotNull { provider ->
            runCatching {
                if (lm.isProviderEnabled(provider)) lm.getLastKnownLocation(provider) else null
            }.getOrNull()
        }.maxByOrNull { it.time }

        val tenMinutesMs = 10L * 60L * 1000L
        if (bestLast != null && System.currentTimeMillis() - bestLast.time <= tenMinutesMs) {
            reverseGeocode(appContext, bestLast, onResult)
            return
        }

        // Otherwise request a single fresh update with an 8-second timeout
        val activeProvider = when {
            runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false) ->
                LocationManager.NETWORK_PROVIDER
            runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false) ->
                LocationManager.GPS_PROVIDER
            else -> null
        }

        if (activeProvider == null) {
            if (bestLast != null) {
                reverseGeocode(appContext, bestLast, onResult)
            } else {
                onResult(null, "Turn on GPS to auto-fill station")
            }
            return
        }

        var delivered = false
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                if (delivered) return
                delivered = true
                runCatching { lm.removeUpdates(this) }
                reverseGeocode(appContext, location, onResult)
            }

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }

        val timeoutRunnable = Runnable {
            if (!delivered) {
                delivered = true
                runCatching { lm.removeUpdates(listener) }
                if (bestLast != null) {
                    reverseGeocode(appContext, bestLast, onResult)
                } else {
                    onResult(null, "GPS timed out — enter station manually")
                }
            }
        }

        try {
            lm.requestLocationUpdates(activeProvider, 0L, 0f, listener, Looper.getMainLooper())
            mainHandler.postDelayed(timeoutRunnable, 8000L)
        } catch (e: Exception) {
            if (bestLast != null) {
                reverseGeocode(appContext, bestLast, onResult)
            } else {
                onResult(null, "Could not read GPS location")
            }
        }
    }

    private fun reverseGeocode(
        context: Context,
        location: Location,
        onResult: (String?, String?) -> Unit
    ) {
        val fallbackCoords = String.format(Locale.US, "%.4f, %.4f", location.latitude, location.longitude)
        if (!Geocoder.isPresent()) {
            mainHandler.post { onResult(fallbackCoords, null) }
            return
        }
        val geocoder = Geocoder(context, Locale.getDefault())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                geocoder.getFromLocation(location.latitude, location.longitude, 1) { addresses ->
                    val label = formatAddress(addresses.firstOrNull()) ?: fallbackCoords
                    mainHandler.post { onResult(label, null) }
                }
            } catch (_: Exception) {
                mainHandler.post { onResult(fallbackCoords, null) }
            }
        } else {
            ioExecutor.execute {
                val label = try {
                    @Suppress("DEPRECATION")
                    val list = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                    formatAddress(list?.firstOrNull()) ?: fallbackCoords
                } catch (_: Exception) {
                    fallbackCoords
                }
                mainHandler.post { onResult(label, null) }
            }
        }
    }

    private fun formatAddress(addr: android.location.Address?): String? {
        if (addr == null) return null
        val feature = addr.featureName?.takeIf { it.isNotBlank() && !it.all { ch -> ch.isDigit() } }
        val thorough = addr.thoroughfare?.takeIf { it.isNotBlank() }
        val subLoc = addr.subLocality?.takeIf { it.isNotBlank() }
        val loc = addr.locality?.takeIf { it.isNotBlank() }

        val parts = listOfNotNull(feature ?: thorough, subLoc ?: loc)
            .distinctBy { it.lowercase(Locale.US) }
        return if (parts.isNotEmpty()) parts.joinToString(", ") else loc ?: addr.getAddressLine(0)
    }
}
