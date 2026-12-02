package com.example.apex.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [TripEntity::class, WaypointEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class TripDatabase : RoomDatabase() {

    abstract fun trips(): TripDao

    companion object {
        fun build(context: Context): TripDatabase =
            Room.databaseBuilder(context, TripDatabase::class.java, "apex-trips.db")
                .build()
    }
}
