package com.example.apex.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Aggregate stats for the "Garage" card. Column aliases match the class names. */
data class GarageTotals(
    val drives: Int,
    val distanceMeters: Double,
    val maxSpeedKmh: Double,
    val durationMs: Long,
)

data class WeeklyTotals(
    val drives: Int,
    val distanceMeters: Double,
)

/** Summary row for one completed drive. */
@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val startedAtMs: Long,
    val endedAtMs: Long,
    val durationMs: Long,
    val distanceMeters: Double,
    val maxSpeedKmh: Double,
    val avgMovingKmh: Double,
    val avgOverallKmh: Double,
    val pointCount: Int,
)

/** One GPS fix belonging to a trip (used for the speed chart and future maps). */
@Entity(
    tableName = "waypoints",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("tripId")],
)
data class WaypointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val tripId: Long,
    val timeMs: Long,
    val lat: Double,
    val lng: Double,
    val altitude: Double,
    val speedKmh: Double,
)
