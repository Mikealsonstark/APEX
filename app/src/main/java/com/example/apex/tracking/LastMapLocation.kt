package com.example.apex.tracking

import android.content.Context

/** Remembers the last GPS fix so the map can restore its camera on launch. */
object LastMapLocation {

    private const val PREFS = "apex_settings"
    private const val KEY = "last_map_position" // "lat,lng"

    fun save(context: Context, lat: Double, lng: Double) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, "$lat,$lng")
            .apply()
    }

    /** Returns (lat, lng) of the last known position, or null if none yet. */
    fun load(context: Context): Pair<Double, Double>? {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, null) ?: return null
        val parts = raw.split(",")
        if (parts.size != 2) return null
        val lat = parts[0].toDoubleOrNull() ?: return null
        val lng = parts[1].toDoubleOrNull() ?: return null
        return lat to lng
    }
}
