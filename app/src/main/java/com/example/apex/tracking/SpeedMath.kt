package com.example.apex.tracking

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Pure math + formatting helpers for GPS speed tracking. */
object SpeedMath {

    private const val EARTH_RADIUS_M = 6_371_000.0

    /** Great-circle distance in meters between two lat/lng points. */
    fun haversineMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2) * sin(dLng / 2)
        return 2 * EARTH_RADIUS_M * asin(sqrt(a))
    }

    /** m/s -> km/h */
    fun kmh(metersPerSecond: Double): Double = metersPerSecond * 3.6

    /** Exponential moving average used to smooth the speed display. */
    fun smooth(previous: Double, instant: Double, alpha: Double = 0.35): Double =
        previous + alpha * (instant - previous)

    fun formatSpeed(kmh: Double): String = String.format("%.1f km/h", kmh)

    fun formatDistance(meters: Double): String =
        if (meters < 1_000) String.format("%.0f m", meters)
        else String.format("%.2f km", meters / 1_000)

    fun formatDuration(ms: Long): String {
        val totalSeconds = ms / 1_000
        val h = totalSeconds / 3_600
        val m = (totalSeconds % 3_600) / 60
        val s = totalSeconds % 60
        return if (h > 0) String.format("%d:%02d:%02d", h, m, s)
        else String.format("%02d:%02d", m, s)
    }
}
