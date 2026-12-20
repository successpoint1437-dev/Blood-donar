package com.example.core

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

object LocationHelper {
    fun hasCoarseLocationPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    suspend fun getApproximateLocationOrDefault(context: Context): Pair<Double, Double> {
        if (!hasCoarseLocationPermission(context)) {
            return Pair(BloodCompatibility.DEFAULT_LAT, BloodCompatibility.DEFAULT_LNG)
        }
        return try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val loc = client.lastLocation.await()
            if (loc != null) {
                Pair(loc.latitude, loc.longitude)
            } else {
                Pair(BloodCompatibility.DEFAULT_LAT, BloodCompatibility.DEFAULT_LNG)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Pair(BloodCompatibility.DEFAULT_LAT, BloodCompatibility.DEFAULT_LNG)
        }
    }
}
