package com.example.apex.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TripDao {

    @Insert
    suspend fun insertTrip(trip: TripEntity): Long

    @Insert
    suspend fun insertWaypoints(waypoints: List<WaypointEntity>)

    @Query("SELECT * FROM trips ORDER BY startedAtMs DESC")
    fun observeTrips(): Flow<List<TripEntity>>

    @Query("SELECT * FROM trips WHERE id = :tripId")
    fun observeTrip(tripId: Long): Flow<TripEntity?>

    @Query("SELECT * FROM waypoints WHERE tripId = :tripId ORDER BY timeMs ASC")
    fun observeWaypoints(tripId: Long): Flow<List<WaypointEntity>>

    @Query("DELETE FROM trips WHERE id = :tripId")
    suspend fun deleteTrip(tripId: Long)

    @Query(
        "SELECT COUNT(*) AS drives, COALESCE(SUM(distanceMeters), 0.0) AS distanceMeters, " +
            "COALESCE(MAX(maxSpeedKmh), 0.0) AS maxSpeedKmh, " +
            "COALESCE(SUM(durationMs), 0) AS durationMs FROM trips"
    )
    fun observeGarageTotals(): Flow<GarageTotals>

    @Query(
        "SELECT COUNT(*) AS drives, COALESCE(SUM(distanceMeters), 0.0) AS distanceMeters " +
            "FROM trips WHERE startedAtMs >= :sinceMs"
    )
    fun observeSince(sinceMs: Long): Flow<WeeklyTotals>
}
