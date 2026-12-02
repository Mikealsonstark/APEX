# Keep Room-generated implementations and annotation metadata safe from shrinking.
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**
