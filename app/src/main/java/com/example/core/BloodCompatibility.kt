package com.example.core

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object BloodCompatibility {
    val ALL_GROUPS = listOf("O-", "O+", "A-", "A+", "B-", "B+", "AB-", "AB+")

    /** Compatible donor blood groups for a given recipient blood group (whole blood RBC). */
    fun compatibleDonorsFor(recipientGroup: String): List<String> = when (recipientGroup) {
        "O-" -> listOf("O-")
        "O+" -> listOf("O-", "O+")
        "A-" -> listOf("O-", "A-")
        "A+" -> listOf("O-", "O+", "A-", "A+")
        "B-" -> listOf("O-", "B-")
        "B+" -> listOf("O-", "O+", "B-", "B+")
        "AB-" -> listOf("O-", "A-", "B-", "AB-")
        "AB+" -> listOf("O-", "O+", "A-", "A+", "B-", "B+", "AB-", "AB+")
        else -> listOf(recipientGroup)
    }

    /** Recipient blood groups that can receive from a given donor blood group. */
    fun compatibleRecipientsFor(donorGroup: String): List<String> = when (donorGroup) {
        "O-" -> ALL_GROUPS
        "O+" -> listOf("O+", "A+", "B+", "AB+")
        "A-" -> listOf("A-", "A+", "AB-", "AB+")
        "A+" -> listOf("A+", "AB+")
        "B-" -> listOf("B-", "B+", "AB-", "AB+")
        "B+" -> listOf("B+", "AB+")
        "AB-" -> listOf("AB-", "AB+")
        "AB+" -> listOf("AB+")
        else -> listOf(donorGroup)
    }

    fun isCompatible(donorGroup: String, recipientGroup: String): Boolean =
        donorGroup in compatibleDonorsFor(recipientGroup)

    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (r * c * 10.0).roundToInt() / 10.0
    }

    fun formatDistance(km: Double): String = when {
        km < 1.0 -> "${(km * 1000).roundToInt()} m away"
        else -> String.format("%.1f km away", km)
    }

    // Approximate area coordinates for privacy-safe donor placement & map centering
    val DEFAULT_CITY = "Bengaluru"
    const val DEFAULT_LAT = 12.9716
    const val DEFAULT_LNG = 77.5946

    val AREA_COORDINATES = mapOf(
        "Indiranagar" to Pair(12.9784, 77.6408),
        "Koramangala" to Pair(12.9352, 77.6245),
        "MG Road" to Pair(12.9756, 77.6066),
        "Jayanagar" to Pair(12.9250, 77.5938),
        "Whitefield" to Pair(12.9698, 77.7499),
        "Malleshwaram" to Pair(13.0031, 77.5643),
        "HSR Layout" to Pair(12.9121, 77.6446),
        "Hebbal" to Pair(13.0358, 77.5970),
        "Rajajinagar" to Pair(12.9982, 77.5530),
        "Banashankari" to Pair(12.9255, 77.5468)
    )

    fun approximateCoordsForArea(area: String): Pair<Double, Double> {
        val exact = AREA_COORDINATES.entries.firstOrNull {
            area.contains(it.key, ignoreCase = true) || it.key.contains(area, ignoreCase = true)
        }?.value
        if (exact != null) return exact
        return Pair(DEFAULT_LAT, DEFAULT_LNG)
    }
}
